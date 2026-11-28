package com.example.data.remote

import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** How hard one server may be hit: a minimum gap between request starts and a cap on parallel requests. */
data class RequestPolicy(val minIntervalMs: Long, val maxInFlight: Int)

/**
 * A first-come-first-served queue in front of one server. A request takes a ticket and starts only when
 * it is first in line, fewer than [RequestPolicy.maxInFlight] requests are running, and the minimum gap
 * since the previous start has passed (or a cooldown ordered after a "too many requests" answer is
 * over). So requests are paced to stay under the server's limit instead of running into it.
 *
 * Blocking: it is called from OkHttp's worker threads.
 */
class RequestGate(private val policy: () -> RequestPolicy, private val clock: () -> Long = ::nowMs) {
    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private var nextTicket = 0L
    private var serving = 0L
    private var inFlight = 0
    private var nextStartAt = 0L
    private val skipped = HashSet<Long>()   // tickets of calls cancelled while queued

    // Extra gap learnt from the server: doubles (up to 2 s) each time it says "too many requests", shrinks a little
    // with every request it accepts. So the queue finds a pace the server takes instead of guessing one.
    private var learntGapMs = 0L

    /** Waits for this request's turn; [isCanceled] lets a cancelled call leave the queue. */
    fun enter(isCanceled: () -> Boolean) {
        lock.withLock {
            val ticket = nextTicket++
            try {
                while (true) {
                    if (isCanceled()) throw IOException("Canceled while queued")
                    val p = policy()
                    val now = clock()
                    val myTurn = ticket == serving
                    val slotFree = inFlight < p.maxInFlight
                    val gapLeft = nextStartAt - now
                    if (myTurn && slotFree && gapLeft <= 0) {
                        serving++
                        while (skipped.remove(serving)) serving++
                        inFlight++
                        nextStartAt = now + p.minIntervalMs + learntGapMs
                        changed.signalAll()
                        return
                    }
                    // re-check at least every 250 ms so a cancelled call doesn't sit in the queue
                    changed.await(if (myTurn && slotFree) gapLeft.coerceIn(1L, 250L) else 250L, TimeUnit.MILLISECONDS)
                }
            } catch (e: Throwable) {
                // give up the place in line, or everyone behind this ticket would wait forever
                if (ticket >= serving) skip(ticket)
                throw e
            }
        }
    }

    /** A request finished (or failed): frees its slot. */
    fun leave() {
        lock.withLock {
            inFlight = (inFlight - 1).coerceAtLeast(0)
            changed.signalAll()
        }
    }

    /** The server accepted a request: ease the learnt gap back down a little. */
    fun accepted() {
        lock.withLock {
            learntGapMs = if (learntGapMs < MIN_LEARNT_GAP_MS) 0L else learntGapMs * 9 / 10
        }
    }

    /**
     * The server said "too many requests": nobody in this queue starts for [ms], and the pace slows down.
     * A server usually refuses several in-flight requests at the same moment; that counts as one
     * refusal, so the pace slows down once, not once per request caught in it.
     */
    fun coolDown(ms: Long) {
        lock.withLock {
            val now = clock()
            val alreadyCoolingDown = nextStartAt > now
            nextStartAt = maxOf(nextStartAt, now + ms)
            if (!alreadyCoolingDown) {
                learntGapMs = (if (learntGapMs == 0L) FIRST_LEARNT_GAP_MS else learntGapMs * 2).coerceAtMost(MAX_LEARNT_GAP_MS)
            }
            changed.signalAll()
        }
    }

    /** Current extra gap between requests, learnt from "too many requests" answers. */
    val currentLearntGapMs: Long get() = lock.withLock { learntGapMs }

    /** Called with the lock held. */
    private fun skip(ticket: Long) {
        skipped.add(ticket)
        while (skipped.remove(serving)) serving++
        changed.signalAll()
    }

    private companion object {
        const val FIRST_LEARNT_GAP_MS = 400L
        const val MAX_LEARNT_GAP_MS = 2_000L
        const val MIN_LEARNT_GAP_MS = 20L

        fun nowMs(): Long = System.nanoTime() / 1_000_000L
    }
}

/**
 * One [RequestGate] per server for the whole app, so every client that talks to the same server
 * (API calls, images) waits in the same line. Clients declare the policy of the servers they use.
 */
object RequestGates {
    private val DEFAULT_POLICY = RequestPolicy(minIntervalMs = 0L, maxInFlight = 6)
    private val policies = ConcurrentHashMap<String, RequestPolicy>()
    private val gates = ConcurrentHashMap<String, RequestGate>()

    fun declare(host: String, policy: RequestPolicy) {
        policies[host] = policy
    }

    /** The queue for [host]; it always uses the host's current policy, even if declared later. */
    fun forHost(host: String): RequestGate =
        gates.getOrPut(host) { RequestGate({ policies[host] ?: DEFAULT_POLICY }) }
}
