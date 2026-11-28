package com.example.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import coil.Coil
import com.example.data.local.MegaCollectorDatabase
import com.example.data.local.PlayerPreferencesStore
import com.example.data.remote.MobaMetaRepository
import com.example.data.repository.CollectorRepository
import com.example.model.MetaHeroStats
import com.example.model.MetaRankFilter
import com.example.ui.components.buildMlbbCardImageRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Once a day, at the same time, the app refreshes everything it shows from the web and keeps it on the
 * phone: the skin catalog (MLBBDex), the meta tier list for every rank, counters and builds of the top
 * heroes, and the pictures of the player's cards. The Meta tab and the binder then open instantly.
 */
object DailySyncScheduler {
    private const val UNIQUE_NAME = "moba_companion_daily_sync"

    /** Local time of day when the sync runs (24h clock). Quiet hours, usually while charging overnight. */
    const val SYNC_HOUR = 4
    const val SYNC_MINUTE = 0

    /** On app start: books the next run unless one is already booked. */
    fun schedule(context: Context) = enqueueNext(context, ExistingWorkPolicy.KEEP)

    /**
     * At the end of a run: books the next one. A run is a one-off job that books its successor, so it
     * always aims at [SYNC_HOUR]:[SYNC_MINUTE] instead of drifting like a 24h repeating job. APPEND
     * queues it behind the running job (REPLACE would cancel the job that is booking it).
     */
    fun scheduleAfterRun(context: Context) = enqueueNext(context, ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enqueueNext(context: Context, policy: ExistingWorkPolicy) {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, SYNC_HOUR)
            set(Calendar.MINUTE, SYNC_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val delayMs = next.timeInMillis - now.timeInMillis
        val request = OneTimeWorkRequestBuilder<DailySyncWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(UNIQUE_NAME, policy, request)
    }
}

class DailySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        var anySuccess = false

        val db = MegaCollectorDatabase.getInstance(ctx)
        val repository = CollectorRepository(db.collectorDao(), PlayerPreferencesStore(ctx))

        // 1) skin catalog and card art links from MLBBDex
        val skinResult = runCatching { repository.syncSkinsFromApi() }.getOrNull()
        if (skinResult?.isSuccess == true) anySuccess = true

        // 2) meta tier lists for every rank, then counters and builds for the top heroes
        val meta = MobaMetaRepository(ctx, alwaysFresh = true)
        var allRankHeroes: List<MetaHeroStats> = emptyList()
        for (rank in MetaRankFilter.entries) {
            val res = meta.fetchMetaHeroStats(rank, emptyList(), forceRefresh = true)
            res.onSuccess { heroes ->
                anySuccess = true
                if (rank == MetaRankFilter.ALL) allRankHeroes = heroes
            }
            delay(400L)
        }
        allRankHeroes.take(20).forEach { hero ->
            meta.fetchHeroMetaDetail(hero, emptyList())
            delay(300L)
        }

        // 3) pictures: hero icons and the player's cards (rarest first), straight into the image cache
        val urls = LinkedHashSet<String>()
        allRankHeroes.forEach { if (it.iconUrl.isNotBlank()) urls.add(it.iconUrl) }
        val owned = runCatching { repository.ownedCardsFlow.first() }.getOrDefault(emptyList())
        owned.groupBy { it.catalogId }
            .map { (_, copies) -> copies.maxByOrNull { it.rarity.ordinal }!! }
            .sortedByDescending { it.rarity.ordinal }
            .take(300)
            .forEach { if (it.imageUrl.isNotBlank()) urls.add(it.imageUrl) }

        val loader = Coil.imageLoader(ctx)
        withTimeoutOrNull(7 * 60_000L) {
            urls.toList().chunked(6).forEach { batch ->
                coroutineScope {
                    batch.map { url ->
                        async { runCatching { loader.execute(buildMlbbCardImageRequest(ctx, url, 0, true)) } }
                    }.awaitAll()
                }
            }
        }

        if (!anySuccess) return Result.retry()
        DailySyncScheduler.scheduleAfterRun(ctx)
        return Result.success()
    }
}
