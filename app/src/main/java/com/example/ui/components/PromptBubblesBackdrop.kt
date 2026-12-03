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

private const val BUBBLE_GAP_SEC = 0.85f
private const val BUBBLE_LIFE_SEC = 6.2f
private const val GOLDEN_ANGLE = 2.3999631f // radians, spreads bubbles evenly in every direction

/**
 * Soft bluish soap bubbles that pop out of the centre of the screen, grow from tiny to full size and
 * drift out to every edge before they pop. They sit BEHIND the loading logo and text, so they stay
 * translucent. All motion runs in the draw phase (no recomposition per frame).
 */
@Composable
fun PromptBubblesBackdrop(modifier: Modifier = Modifier) {
    val palette = CollectorTheme.colors
    val count = LOADING_PROMPTS.size
    val cycleSec = BUBBLE_GAP_SEC * count
    val transition = rememberInfiniteTransition(label = "prompt_bubbles")
    val clock by transition.animateFloat(
        initialValue = 0f,
        targetValue = cycleSec,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (cycleSec * 1000).toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "prompt_bubbles_clock"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val reachPx = sqrt(widthPx * widthPx + heightPx * heightPx) * 0.5f

        LOADING_PROMPTS.forEachIndexed { index, prompt ->
            val angle = index * GOLDEN_ANGLE
            val dirX = cos(angle)
            val dirY = sin(angle)
            // each bubble flies a slightly different distance so they do not all pop on one ring
            val travelPx = reachPx * (0.72f + 0.28f * ((index * 5) % 7) / 6f)

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = maxWidth * 0.58f)
                    .graphicsLayer {
                        val local = (clock + index * BUBBLE_GAP_SEC) % cycleSec
                        val p = local / BUBBLE_LIFE_SEC
                        if (p > 1f) {
                            alpha = 0f
                        } else {
                            val easeOut = 1f - (1f - p) * (1f - p)
                            translationX = dirX * travelPx * easeOut
                            translationY = dirY * travelPx * easeOut
                            // tiny at the centre, full size near the edge, then a little swell as it pops
                            val grow = 0.05f + 0.95f * p * sqrt(p)
                            val swell = if (p > 0.88f) 1f + (p - 0.88f) / 0.12f * 0.18f else 1f
                            scaleX = grow * swell
                            scaleY = grow * swell
                            val fadeIn = (p / 0.10f).coerceIn(0f, 1f)
                            val fadeOut = ((1f - p) / 0.22f).coerceIn(0f, 1f)
                            alpha = 0.62f * fadeIn * fadeOut
                        }
                    }
                    .drawBehind {
                        val r = 26.dp.toPx().coerceAtMost(size.height / 2f)
                        val corner = CornerRadius(r, r)
                        // watery body: nearly clear in the middle, bluer toward the rim
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFEAF6FF).copy(alpha = 0.08f),
                                    Color(0xFF9AD2FF).copy(alpha = 0.16f),
                                    Color(0xFF5FAEFF).copy(alpha = 0.34f)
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
                                    Color(0xFF7CC4FF).copy(alpha = 0.35f),
                                    Color.White.copy(alpha = 0.22f),
                                    Color(0xFF7CC4FF).copy(alpha = 0.60f)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            cornerRadius = corner,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                        // small light glint on the upper-left, like a real bubble
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.55f),
                            topLeft = Offset(r * 0.55f, 5.dp.toPx()),
                            size = Size(size.width * 0.20f, 3.dp.toPx()),
                            cornerRadius = CornerRadius(3.dp.toPx())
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
