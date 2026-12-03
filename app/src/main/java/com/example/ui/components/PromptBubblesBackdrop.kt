package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CollectorTheme
import com.example.ui.theme.NunitoFontFamily
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/** Made-up "build prompts" that float up behind the loading screen. They only need to look fun. */
private val LOADING_PROMPTS = listOf(
    "make the card art stop being so zoomed in 🔍",
    "add a gyroscope foil that shimmers when I tilt",
    "pack opening with a real torn-foil animation",
    "daily quest chest, but make it feel satisfying",
    "real-time trading between collectors 🤝",
    "recycle my duplicates in the forge for coins",
    "1-of-1 misprint cards, super rare ✨",
    "streak flame for daily rewards 🔥",
    "sound effects when a mythic drops 🔊",
    "dark mode that's actually easy on the eyes",
    "arcade quiz: guess the hero from the skin",
    "sync every skin from mlbbdex daily",
    "make the texts match the app font",
    "leaderboard for the top collectors 🏆",
    "fix the build and push it 🙏",
    "show me all the cards, nothing cropped"
)

private const val WAVES_PER_CYCLE = 4
private const val WAVE_GAP_SEC = 1.1f
private const val BUBBLES_PER_WAVE = 12
private const val ORBS_PER_WAVE = 34
private const val BUBBLE_LIFE_SEC = 3.3f
private const val CYCLE_SEC = WAVES_PER_CYCLE * WAVE_GAP_SEC

/** Cheap repeatable "random" number in 0..1 so every bubble gets its own angle, distance and size. */
private fun rnd(i: Int, salt: Float): Float {
    val x = sin(i * 12.9898f + salt * 78.233f) * 43758.547f
    return x - floor(x)
}

private val BubbleBlueLight = Color(0xFFEAF6FF)
private val BubbleBlueMid = Color(0xFF9AD2FF)
private val BubbleBlueDeep = Color(0xFF5FAEFF)

/**
 * Piñata burst: waves of soft bluish bubbles explode out of the centre of the screen in every direction,
 * start tiny, grow large as they fly to the edges, and pop. Prompt bubbles and lots of tiny plain bubbles
 * fly together so the screen feels full. Everything sits BEHIND the logo and text, and all motion runs
 * in the draw phase (no recomposition per frame).
 */
@Composable
fun PromptBubblesBackdrop(modifier: Modifier = Modifier) {
    val palette = CollectorTheme.colors
    val transition = rememberInfiniteTransition(label = "pinata_bubbles")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = CYCLE_SEC,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (CYCLE_SEC * 1000).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pinata_bubbles_clock"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val reachPx = sqrt(widthPx * widthPx + heightPx * heightPx) * 0.5f

        // Tiny plain bubbles: one canvas, many orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val total = WAVES_PER_CYCLE * ORBS_PER_WAVE
            for (j in 0 until total) {
                val wave = j / ORBS_PER_WAVE
                val start = wave * WAVE_GAP_SEC + (j % ORBS_PER_WAVE) * 0.012f
                val local = ((clock - start) % CYCLE_SEC + CYCLE_SEC) % CYCLE_SEC
                val p = local / BUBBLE_LIFE_SEC
                if (p > 1f) continue
                val angle = rnd(j, 1.7f) * 6.2831855f
                val ease = 1f - (1f - p) * (1f - p) * (1f - p)
                val dist = reachPx * (0.45f + 0.75f * rnd(j, 2.3f)) * ease
                val x = cx + cos(angle) * dist
                val y = cy + sin(angle) * dist + heightPx * 0.07f * p * p
                val radius = (3f + 15f * rnd(j, 3.1f)).dp.toPx() * (0.25f + 0.85f * p)
                val a = 0.62f * (p / 0.06f).coerceIn(0f, 1f) * ((1f - p) / 0.28f).coerceIn(0f, 1f)
                val c = Offset(x, y)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BubbleBlueLight.copy(alpha = 0.06f * a),
                            BubbleBlueMid.copy(alpha = 0.22f * a),
                            BubbleBlueDeep.copy(alpha = 0.50f * a)
                        ),
                        center = c,
                        radius = radius
                    ),
                    radius = radius,
                    center = c
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f * a),
                    radius = radius,
                    center = c,
                    style = Stroke(width = 1.1.dp.toPx())
                )
                val glint = Offset(x - radius * 0.34f, y - radius * 0.36f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.75f * a), Color.Transparent),
                        center = glint,
                        radius = radius * 0.42f
                    ),
                    radius = radius * 0.42f,
                    center = glint
                )
            }
        }

        // Prompt bubbles: the same burst, but each one carries a made-up prompt
        val total = WAVES_PER_CYCLE * BUBBLES_PER_WAVE
        for (index in 0 until total) {
            val wave = index / BUBBLES_PER_WAVE
            val slot = index % BUBBLES_PER_WAVE
            val start = wave * WAVE_GAP_SEC + slot * 0.03f
            val angle = slot.toFloat() / BUBBLES_PER_WAVE * 6.2831855f + wave * 0.7f + (rnd(index, 4.1f) - 0.5f) * 0.5f
            val dirX = cos(angle)
            val dirY = sin(angle)
            val travelPx = reachPx * (0.62f + 0.48f * rnd(index, 5.3f))
            val sizeMul = 0.62f + 0.75f * rnd(index, 6.7f)
            val spin = (rnd(index, 7.9f) - 0.5f) * 44f
            val prompt = LOADING_PROMPTS[index % LOADING_PROMPTS.size]

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = maxWidth * 0.5f)
                    .graphicsLayer {
                        val local = ((clock - start) % CYCLE_SEC + CYCLE_SEC) % CYCLE_SEC
                        val p = local / BUBBLE_LIFE_SEC
                        if (p > 1f) {
                            alpha = 0f
                        } else {
                            // explosive start, then slowing down; a little gravity so it feels like confetti
                            val burst = 1f - (1f - p) * (1f - p) * (1f - p)
                            translationX = dirX * travelPx * burst
                            translationY = dirY * travelPx * burst + heightPx * 0.08f * p * p
                            rotationZ = spin * burst
                            // tiny at the centre, large near the edge, a little swell as it pops
                            val grow = 0.07f + 1.0f * (1f - (1f - p) * (1f - p))
                            val swell = if (p > 0.9f) 1f + (p - 0.9f) / 0.1f * 0.2f else 1f
                            scaleX = sizeMul * grow * swell
                            scaleY = sizeMul * grow * swell
                            alpha = 0.78f * (p / 0.05f).coerceIn(0f, 1f) * ((1f - p) / 0.22f).coerceIn(0f, 1f)
                        }
                    }
                    .drawBehind {
                        val r = 26.dp.toPx().coerceAtMost(size.height / 2f)
                        val corner = CornerRadius(r, r)
                        // watery body: nearly clear in the middle, bluer toward the rim
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BubbleBlueLight.copy(alpha = 0.08f),
                                    BubbleBlueMid.copy(alpha = 0.16f),
                                    BubbleBlueDeep.copy(alpha = 0.34f)
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = size.maxDimension * 0.62f
                            ),
                            cornerRadius = corner
                        )
                        // thin, shimmering rim
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.75f),
                                    BubbleBlueMid.copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0.22f),
                                    BubbleBlueMid.copy(alpha = 0.60f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            cornerRadius = corner,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        // soft round light spot on the upper left, like a real bubble (no hard lines)
                        val spot = Offset(size.width * 0.20f, size.height * 0.30f)
                        val spotR = size.minDimension * 0.34f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                                center = spot,
                                radius = spotR
                            ),
                            radius = spotR,
                            center = spot
                        )
                    }
            ) {
                Text(
                    text = prompt,
                    color = palette.ink.copy(alpha = 0.92f),
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp)
                )
            }
        }
    }
}

/** Small drawn "burst" mark in Claude's terracotta, used next to the "with the help of Claude" credit. */
@Composable
fun ClaudeSparkMark(modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val outer = this.size.minDimension / 2f
        val rays = 12
        for (i in 0 until rays) {
            val ang = (Math.PI * 2 * i / rays).toFloat()
            // Alternate long/short rays so it reads as the Claude burst rather than a plain asterisk
            val len = if (i % 2 == 0) outer else outer * 0.78f
            val inner = outer * 0.16f
            drawLine(
                color = Color(0xFFD97757),
                start = Offset(c.x + cos(ang) * inner, c.y + sin(ang) * inner),
                end = Offset(c.x + cos(ang) * len, c.y + sin(ang) * len),
                strokeWidth = outer * 0.26f,
                cap = StrokeCap.Round
            )
        }
    }
}
