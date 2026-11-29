package com.example.ui.components

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The tear line of a booster pack, traced by the finger.
 *
 * Each point of the line is fixed once, when the tear front reaches it, at the height the finger is at
 * that moment (with a limited slope), and it gets its own random roughness then. So turning the finger
 * mid-swipe only steers the part still to come, nothing already torn moves or jitters, and the ripped
 * edge is different every time: ragged for a slow drag, cleaner for a quick swipe.
 *
 * Heights are fractions of the pack height (0 = top), positions across the pack are 0..1 (0 = left).
 */
class PackTearPath(private val points: Int = 84, private val random: Random = Random.Default) {

    private val height = FloatArray(points + 1)
    private val rough = FloatArray(points + 1)
    private var wander = 0f
    private var doneIndex = -1

    /** +1 tearing left to right, -1 right to left, 0 not decided yet (decided once per swipe). */
    var direction = 0
        private set

    /** How far the tear has gone along its direction, 0..1. */
    var front = 0f
        private set

    /** Height of the tip of the tear. */
    var tipHeight = DEFAULT_HEIGHT
        private set

    init {
        start(DEFAULT_HEIGHT)
    }

    /** A new swipe: a flat, untorn line at the finger's height. */
    fun start(fingerHeight: Float) {
        tipHeight = fingerHeight.coerceIn(MIN_HEIGHT, MAX_HEIGHT)
        height.fill(tipHeight)
        rough.fill(0f)
        wander = 0f
        doneIndex = -1
        direction = 0
        front = 0f
    }

    /** Locks the tear direction from the first clear sideways movement. */
    fun lockDirection(dragX: Float) {
        if (direction == 0 && abs(dragX) > DIRECTION_LOCK_PX) direction = if (dragX > 0f) 1 else -1
    }

    /** Position along the tear (0 = where it starts) of a point at [across] (0 = left edge). */
    fun alongOf(across: Float): Float = if (direction >= 0) across else 1f - across

    /**
     * Moves the tear front to [newFront] (it never goes back) and steers the newly torn part towards
     * [fingerHeight].
     */
    fun advance(newFront: Float, fingerHeight: Float) {
        val to = max(front, newFront).coerceIn(0f, 1f)
        val target = fingerHeight.coerceIn(MIN_HEIGHT, MAX_HEIGHT)
        val maxStep = MAX_SLOPE / points
        val speed = to - front
        val toIndex = floor(to * points).toInt()
        for (k in doneIndex + 1..toIndex) {
            // the line eases towards the finger's height (a smooth curve, not a kinked zigzag)
            tipHeight += ((target - tipHeight) * HEIGHT_FOLLOW).coerceIn(-maxStep, maxStep)
            val i = indexOf(k.toFloat() / points)
            height[i] = tipHeight
            rough[i] = nextRoughness(speed)
        }
        doneIndex = max(doneIndex, toIndex)
        front = to
    }

    /** Smooth height of the tear line at [across] (no roughness). */
    fun heightAt(across: Float): Float = sample(height, across)

    /** Height of the ripped edge at [across]: the line plus its roughness. Both torn pieces use this. */
    fun edgeAt(across: Float): Float = sample(height, across) + sample(rough, across)

    private fun indexOf(along: Float): Int {
        val k = (along.coerceIn(0f, 1f) * points).roundToInt()
        return if (direction >= 0) k else points - k
    }

    private fun sample(values: FloatArray, across: Float): Float {
        val f = across.coerceIn(0f, 1f) * points
        val i = min(points - 1, f.toInt())
        val t = f - i
        return values[i] * (1f - t) + values[i + 1] * t
    }

    /** A small random walk (neighbouring bits belong together) plus a rare snag of a foil fibre. */
    private fun nextRoughness(speed: Float): Float {
        val calm = (speed / 0.06f).coerceIn(0f, 1f)
        val amp = ROUGH_SLOW + (ROUGH_FAST - ROUGH_SLOW) * calm
        wander = (wander * 0.55f + (random.nextFloat() * 2f - 1f) * amp).coerceIn(-amp * 1.6f, amp * 1.6f)
        val snag = if (random.nextFloat() < SNAG_CHANCE * (1f - calm * 0.6f)) {
            (random.nextFloat() * 2f - 1f) * SNAG_SIZE
        } else 0f
        return wander + snag
    }

    companion object {
        const val DEFAULT_HEIGHT = 0.2f
        private const val MIN_HEIGHT = 0.06f      // just under the top crimp
        private const val MAX_HEIGHT = 0.85f      // the finger may go almost anywhere down the pack
        private const val MAX_SLOPE = 2.2f        // pack heights per pack width: steep diagonal rips are fine
        private const val DIRECTION_LOCK_PX = 8f
        private const val HEIGHT_FOLLOW = 0.22f   // share of the gap to the finger closed per point
        private const val ROUGH_SLOW = 0.0026f    // slow, hesitant drag: ragged edge
        private const val ROUGH_FAST = 0.0008f    // quick swipe: cleaner rip
        private const val SNAG_CHANCE = 0.03f
        private const val SNAG_SIZE = 0.004f
    }
}
