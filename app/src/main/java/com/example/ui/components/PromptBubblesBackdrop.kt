package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CollectorTheme
import com.example.ui.theme.NunitoFontFamily
import kotlin.math.cos
import kotlin.math.sin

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

private const val BUBBLE_GAP_SEC = 1.15f
private const val BUBBLE_LIFE_SEC = 7.5f

/**
 * Chat-style bubbles that drift upward and fade out. Meant to sit BEHIND the loading logo and text,
 * so they stay soft and low-contrast. All motion runs in the draw phase (no recomposition per frame).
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
        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
        val startY = heightPx * 1.02f
        val endY = -heightPx * 0.08f

        LOADING_PROMPTS.forEachIndexed { index, prompt ->
            val fromRight = index % 2 == 1
            // Spread bubbles over a few lanes so neighbours do not stack on top of each other
            val lanePadding: Dp = (10 + (index * 37 % 5) * 14).dp
            Surface(
                color = if (fromRight) palette.accentPrimary.copy(alpha = 0.20f) else palette.frostSurface.copy(alpha = 0.55f),
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (fromRight) 18.dp else 4.dp,
                    bottomEnd = if (fromRight) 4.dp else 18.dp
                ),
                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = if (fromRight) 0.35f else 0.22f)),
                modifier = Modifier
                    .align(if (fromRight) Alignment.TopEnd else Alignment.TopStart)
                    .padding(
                        start = if (fromRight) 0.dp else lanePadding,
                        end = if (fromRight) lanePadding else 0.dp
                    )
                    .widthIn(max = maxWidth * 0.66f)
                    .graphicsLayer {
                        val local = (clock + index * BUBBLE_GAP_SEC) % cycleSec
                        val p = local / BUBBLE_LIFE_SEC
                        if (p > 1f) {
                            alpha = 0f
                        } else {
                            val fadeIn = (p / 0.14f).coerceIn(0f, 1f)
                            val fadeOut = ((1f - p) / 0.30f).coerceIn(0f, 1f)
                            alpha = 0.55f * fadeIn * fadeOut
                            translationY = startY + (endY - startY) * p
                            translationX = sin((p * 6.2831855f * 1.5f) + index) * 10.dp.toPx()
                            val pop = 0.86f + 0.14f * fadeIn
                            scaleX = pop
                            scaleY = pop
                        }
                    }
            ) {
                Text(
                    text = prompt,
                    color = palette.ink,
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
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
