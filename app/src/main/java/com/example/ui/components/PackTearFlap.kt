package com.example.ui.components

import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Where a point of the torn-off top strip of a booster pack goes.
 *
 * While tearing, the torn part of the strip is one rigid flap hinged at the tear front: it swings up and
 * towards the viewer and its free end rises, so it peels like foil instead of shearing. Once the tear has
 * crossed the pack, the whole strip spins off in an arc ([flyProgress] 0..1).
 *
 * Reused for every vertex of a frame, so [set] per frame and read the result fields after [place].
 */
class PackTearFlap {
    var x = 0f; private set
    var y = 0f; private set
    var z = 0f; private set
    var nx = 0f; private set
    var ny = 0f; private set
    var nz = 0f; private set

    private var packW = 0f
    private var packH = 0f
    private var tearFront = 0f
    private var lift = 0f
    private var direction = 1f
    private var flyProgress = 0f

    /** Per-frame values: pack size (px), tear progress 0..1 (the front is at progress / 0.8). */
    fun set(packW: Float, packH: Float, tearProgress: Float, peelDirX: Float, flyProgress: Float) {
        this.packW = packW
        this.packH = packH
        tearFront = (tearProgress / 0.8f).coerceIn(0f, 1f)
        lift = tearFront.pow(0.8f)
        direction = if (peelDirX >= 0f) 1f else -1f
        this.flyProgress = flyProgress.coerceIn(0f, 1f)
    }

    /** Places a strip vertex in pack-local space; [uAlong] = its position across the pack (0 = left). */
    fun place(px: Float, py: Float, pz: Float, pnx: Float, pny: Float, pnz: Float, uAlong: Float) {
        val s = if (direction > 0f) uAlong else 1f - uAlong
        val d = (tearFront - s).coerceAtLeast(0f) * packW * FLAP_WIDTH   // distance from the hinge
        val a = direction * MAX_LIFT_RAD * lift
        val ca = cos(a)
        val sa = sin(a)
        // only the distance from the hinge swings round, so foil at the hinge (d = 0) stays exactly in place
        val hingeX = px + direction * d
        val rx = px - hingeX
        x = hingeX + rx * ca
        z = pz - rx * sa
        y = py - d * FREE_END_RISE * tearFront
        nx = pnx * ca + pnz * sa
        nz = -pnx * sa + pnz * ca
        ny = pny
        if (flyProgress > 0f) flyOff()
    }

    /** Opacity of the strip: solid until it is far away. */
    fun alpha(): Float = (1f - (flyProgress - 0.75f) / 0.25f).coerceIn(0f, 1f)

    private fun flyOff() {
        val f = flyProgress
        val spin = Math.toRadians((direction * FLY_SPIN_DEG * f).toDouble())
        val cs = cos(spin).toFloat()
        val sn = sin(spin).toFloat()
        // spin around the strip's middle (pack centre line, 12% down from the top)
        val ry = y + packH * STRIP_CENTRE_FROM_MIDDLE
        val rx = x
        x = rx * cs - ry * sn + direction * f * packW * 0.85f
        y = rx * sn + ry * cs - packH * STRIP_CENTRE_FROM_MIDDLE + (-0.42f * f + 0.55f * f * f) * packH
        z += f * packW * 0.25f
        val n = nx * cs - ny * sn
        ny = nx * sn + ny * cs
        nx = n
    }

    private companion object {
        const val FLAP_WIDTH = 0.9f                     // the pack body is about 90% of the canvas width
        val MAX_LIFT_RAD = Math.toRadians(38.0).toFloat()
        const val FREE_END_RISE = 0.34f
        const val FLY_SPIN_DEG = 40f
        const val STRIP_CENTRE_FROM_MIDDLE = 0.38f
    }
}
