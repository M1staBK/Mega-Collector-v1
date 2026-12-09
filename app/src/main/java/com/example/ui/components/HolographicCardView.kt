package com.example.ui.components

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.MisprintAnomaly
import com.example.model.OwnedCard
import com.example.model.SkinRarity
import com.example.model.SkinVoiceLines
import com.example.ui.sensors.CardTiltState
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.CardBackDeep
import com.example.ui.theme.CollectorTheme
import com.example.ui.theme.MisprintMagenta
import com.example.ui.theme.MisprintNeon
import com.example.ui.theme.MoonlightNight
import com.example.ui.theme.MoonlightSilverBlue
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.StudioGoldBright
import kotlin.math.roundToInt

/**
 * The card. [turntableRotationY] spins it around its vertical axis: 0 is the front, 180 is the back. Left out, the
 * card is drawn on its own (grids, pack opening). When it is given, the card is drawn in real 3D perspective with
 * a solid edge: the near side of the card looks larger, the thickness is a proper extruded rounded rectangle, and
 * the front, the edge and the back all move as ONE solid object when the card is tilted.
 */
@Composable
fun HolographicCardView(
    card: OwnedCard,
    modifier: Modifier = Modifier,
    tiltState: CardTiltState? = null,
    interactiveTilt: Boolean = false,
    compact: Boolean = false,
    turntableRotationY: Float = Float.NaN
) {
    if (turntableRotationY.isNaN()) {
        HolographicCardFace(card, modifier, tiltState, interactiveTilt, compact)
        return
    }
    val angle = ((turntableRotationY % 360f) + 360f) % 360f
    val pitch = tiltState?.pitchDegrees ?: 0f
    val roll = tiltState?.rollDegrees ?: 0f
    CardTurntable3D(
        yawDegrees = -(angle + roll),
        pitchDegrees = pitch,
        stockColor = androidx.compose.ui.graphics.lerp(Color(0xFFF1EAD8), card.rarity.primaryColor, 0.16f),
        thickness = 5.dp,
        modifier = modifier,
        front = { HolographicCardFace(card, Modifier, tiltState, interactiveTilt, compact, applyTilt = false) },
        back = {
            CardBackView(
                rarityHint = card.rarity,
                isMisprint = card.isMisprint,
                showTeaserLabel = false,
                seedKey = "${card.catalogId}|${card.serialCode}|${card.instanceId}"
            )
        }
    )
}

/**
 * Draws a card (front or back) as a solid 3D slab. The face is recorded once and projected with a perspective
 * transform; the edge is built from the card's rounded outline with the same projection, so the edge always fits
 * the faces exactly, at any spin and tilt.
 */
@Composable
private fun CardTurntable3D(
    yawDegrees: Float,
    pitchDegrees: Float,
    stockColor: Color,
    thickness: Dp,
    modifier: Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit
) {
    val yaw = Math.toRadians(yawDegrees.toDouble()).toFloat()
    val pitchRad = Math.toRadians(pitchDegrees.toDouble()).toFloat()
    val cosY = kotlin.math.cos(yaw)
    val sinY = kotlin.math.sin(yaw)
    val cosP = kotlin.math.cos(pitchRad)
    val sinP = kotlin.math.sin(pitchRad)
    val facingFront = cosY * cosP >= 0f

    Box(
        modifier = modifier.drawWithContent {
            val w = size.width
            val h = size.height
            if (w < 2f || h < 2f) {
                drawContent()
                return@drawWithContent
            }
            val cx = w / 2f
            val cy = h / 2f
            val camera = w * 3.2f
            val half = thickness.toPx() / 2f
            fun project(x: Float, y: Float, z: Float): Offset {
                val x1 = x * cosY + z * sinY
                val z1 = -x * sinY + z * cosY
                val y2 = y * cosP - z1 * sinP
                val z2 = y * sinP + z1 * cosP
                val k = camera / (camera - z2)
                return Offset(cx + x1 * k, cy + y2 * k)
            }

            // outline of the card: a rounded rectangle, with outward normals
            val hw = w / 2f
            val hh = h / 2f
            val r = (18f * density).coerceAtMost(minOf(w, h) / 4f)
            val outline = ArrayList<FloatArray>()
            val seg = 6
            fun arc(ax: Float, ay: Float, from: Double, to: Double) {
                for (i in 0..seg) {
                    val a = from + (to - from) * i / seg
                    val c = kotlin.math.cos(a).toFloat()
                    val s = kotlin.math.sin(a).toFloat()
                    outline.add(floatArrayOf(ax + r * c, ay + r * s, c, s))
                }
            }
            arc(hw - r, -hh + r, -Math.PI / 2, 0.0)
            arc(hw - r, hh - r, 0.0, Math.PI / 2)
            arc(-hw + r, hh - r, Math.PI / 2, Math.PI)
            arc(-hw + r, -hh + r, Math.PI, 3 * Math.PI / 2)

            // the edge: visible side quads, far to near
            class Side(val depth: Float, val path: Path, val color: Color, val p0: FloatArray, val p1: FloatArray)
            val sides = ArrayList<Side>()
            for (i in outline.indices) {
                val p0 = outline[i]
                val p1 = outline[(i + 1) % outline.size]
                val nx = (p0[2] + p1[2]) / 2f
                val ny = (p0[3] + p1[3]) / 2f
                val nx1 = nx * cosY
                val nz1 = -nx * sinY
                val ny2 = ny * cosP - nz1 * sinP
                val nz2 = ny * sinP + nz1 * cosP
                if (nz2 <= 0.001f) continue
                val mx = (p0[0] + p1[0]) / 2f
                val my = (p0[1] + p1[1]) / 2f
                val depth = my * sinP + (-mx * sinY) * cosP
                val path = Path().apply {
                    val a = project(p0[0], p0[1], half)
                    val b = project(p1[0], p1[1], half)
                    val c = project(p1[0], p1[1], -half)
                    val d = project(p0[0], p0[1], -half)
                    moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); lineTo(d.x, d.y); close()
                }
                val light = (nx1 * -0.35f + ny2 * -0.45f + nz2 * 0.82f).coerceIn(0f, 1f)
                val shade = 0.70f + 0.34f * light
                val color = Color(
                    red = (stockColor.red * shade).coerceIn(0f, 1f),
                    green = (stockColor.green * shade).coerceIn(0f, 1f),
                    blue = (stockColor.blue * shade).coerceIn(0f, 1f)
                )
                sides.add(Side(depth, path, color, p0, p1))
            }
            sides.sortBy { it.depth }
            for (sd in sides) {
                drawPath(sd.path, sd.color)
                drawPath(sd.path, sd.color, style = Stroke(width = 1f))
                for (k in 1..3) {
                    val zk = -half + 2f * half * k / 4f
                    drawLine(
                        color = Color.Black.copy(alpha = 0.10f),
                        start = project(sd.p0[0], sd.p0[1], zk),
                        end = project(sd.p1[0], sd.p1[1], zk),
                        strokeWidth = 1f
                    )
                }
            }

            // the face turned toward the viewer
            if (kotlin.math.abs(cosY * cosP) > 0.015f) {
                val src = floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h)
                val dst = FloatArray(8)
                val corners = if (facingFront) {
                    arrayOf(
                        floatArrayOf(-hw, -hh, half), floatArrayOf(hw, -hh, half),
                        floatArrayOf(hw, hh, half), floatArrayOf(-hw, hh, half)
                    )
                } else {
                    // seen from behind, the card's right side is on the viewer's left
                    arrayOf(
                        floatArrayOf(hw, -hh, -half), floatArrayOf(-hw, -hh, -half),
                        floatArrayOf(-hw, hh, -half), floatArrayOf(hw, hh, -half)
                    )
                }
                for (i in 0 until 4) {
                    val o = project(corners[i][0], corners[i][1], corners[i][2])
                    dst[i * 2] = o.x
                    dst[i * 2 + 1] = o.y
                }
                val m = android.graphics.Matrix()
                if (m.setPolyToPoly(src, 0, dst, 0, 4)) {
                    // draw the card itself straight through the perspective transform
                    drawIntoCanvas { canvas ->
                        canvas.save()
                        canvas.nativeCanvas.concat(m)
                        this@drawWithContent.drawContent()
                        canvas.restore()
                    }
                }
            }
        }
    ) {
        if (facingFront) front() else back()
    }
}

@Composable
private fun HolographicCardFace(
    card: OwnedCard,
    modifier: Modifier = Modifier,
    tiltState: CardTiltState? = null,
    interactiveTilt: Boolean = false,
    compact: Boolean = false,
    applyTilt: Boolean = true
) {
    val pitch = tiltState?.pitchDegrees ?: 0f
    val roll = tiltState?.rollDegrees ?: 0f
    val density = LocalDensity.current.density
    // STANDARD: smaller framed art on an auto-filled background. FULL_ART: edge to edge (some Epic / Luckybox
    // skins). POP_OUT: Collector and Legend, the hero breaks out of the frame in 3D.
    val rosterVersion = FullArtRoster.version
    val cardStyle = remember(card.rarity, card.heroName, card.skinName, rosterVersion) { cardStyleFor(card) }
    val generatedArt = rememberGeneratedArt(card.imageUrl, enabled = cardStyle != CardStyle.STANDARD)
    val isFullArtLegend = cardStyle != CardStyle.STANDARD
    val popPad = if (cardStyle == CardStyle.POP_OUT) (if (compact) 6.dp else 10.dp) else 0.dp

    val infiniteTransition = rememberInfiniteTransition(label = "card_holo")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (card.isMisprint) 2000 else 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val glitchJitter by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 260, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "misprint_glitch"
    )

    val isHoloCard = card.isHolographicEdition
    val borderBrush = if (card.isMisprint) {
        val a = card.misprintAnomaly?.accentA ?: MisprintNeon
        val b = card.misprintAnomaly?.accentB ?: MisprintMagenta
        Brush.linearGradient(
            colors = listOf(a, StudioGoldBright, b, SkyAzure, a),
            start = Offset(roll * 12f, pitch * 12f),
            end = Offset(420f + roll * 18f, 640f + pitch * 18f)
        )
    } else if (isHoloCard) {
        Brush.linearGradient(
            colors = listOf(
                SkyAzure,
                Color(0xFFFDE047),
                MisprintMagenta,
                Color(0xFF34D399),
                card.rarity.primaryColor
            ),
            start = Offset(roll * 14f + shimmerShift * 180f, pitch * 14f),
            end = Offset(440f + roll * 14f, 620f + pitch * 14f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                card.rarity.primaryColor,
                Color(0xFFFFF3C4).copy(alpha = 0.90f),
                card.rarity.primaryColor.copy(alpha = 0.85f),
                card.rarity.secondaryColor
            ),
            start = Offset(roll * 10f, pitch * 10f),
            end = Offset(420f + roll * 10f, 600f + pitch * 10f)
        )
    }

    val dragModifier = if (interactiveTilt && tiltState != null) {
        Modifier.pointerInput(tiltState) {
            detectDragGestures(
                onDragEnd = { tiltState.releaseDrag() },
                onDragCancel = { tiltState.releaseDrag() }
            ) { change, dragAmount ->
                change.consume()
                tiltState.updateFromDrag(dragAmount.x, dragAmount.y)
            }
        }
    } else {
        Modifier
    }

    val voiceQuote = remember(card.heroName, card.skinName, card.rarity, card.role) {
        SkinVoiceLines.quoteFor(
            heroName = card.heroName,
            skinName = card.skinName,
            rarity = card.rarity,
            role = card.role
        )
    }

    val imageColorFilter = remember(card.misprintAnomaly) {
        colorFilterForAnomaly(card.misprintAnomaly)
    }

    val cardShape = RoundedCornerShape(if (compact) 14.dp else 18.dp)
    val framePad = if (compact) 5.dp else 7.dp
    val artCorner = RoundedCornerShape(if (compact) 9.dp else 12.dp)

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(0.665f)
            .then(dragModifier)
            .graphicsLayer {
                rotationX = if (applyTilt) pitch else 0f
                rotationY = if (applyTilt) roll else 0f
                cameraDistance = 14f * density
            }
            .shadow(
                elevation = if (compact) 5.dp else 10.dp,
                shape = cardShape,
                ambientColor = card.rarity.primaryColor.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.42f)
            )
            .clip(cardShape)
            .background(Color(0xFF191924))
            .let { base ->
                if (isFullArtLegend) {
                    // Legend skins render Full Art edge-to-edge with NO frame edges
                    base
                } else {
                    base.border(
                        width = if (card.isMisprint) (if (compact) 2.dp else 2.6.dp) else if (compact) 1.5.dp else 2.2.dp,
                        brush = borderBrush,
                        shape = cardShape
                    )
                }
            }
    ) {
        val narrowMiniCard = compact && maxWidth < 135.dp
        // Header row (tag, stars, rarity logo) sits above the art on regular cards and over the art on full arts
        val headerH = when {
            narrowMiniCard -> 15.dp
            compact -> 18.dp
            else -> 38.dp
        }
        val tagText = when {
            card.isMisprint -> "1/1"
            isHoloCard && isFullArtLegend -> if (compact) "HOLO ART" else "HOLO\nFULLART"
            isHoloCard -> "HOLO"
            isFullArtLegend -> "FULLART"
            else -> "BASE"
        }
        val tagAccent = if (card.isMisprint) MisprintNeon else card.rarity.primaryColor

        if (isFullArtLegend) {
            // FULL-ART RENDER. The background is auto-filled from the art itself, so nothing ever looks empty.
            AutoFillBackdrop(
                imageUrl = card.imageUrl,
                accent = card.rarity.primaryColor,
                colorFilter = imageColorFilter,
                modifier = Modifier.fillMaxSize()
            )
            if (cardStyle == CardStyle.POP_OUT) {
                PopOutArt(
                    imageUrl = card.imageUrl,
                    description = "${card.heroName} ${card.skinName} 3D full art ${card.rarity.displayName} skin",
                    colorFilter = imageColorFilter,
                    compact = compact,
                    generatedArt = generatedArt,
                    frameBrush = borderBrush,
                    offsetX = (-roll * 0.55f).roundToInt(),
                    offsetY = (pitch * 0.55f).roundToInt()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset {
                            IntOffset(
                                x = (-roll * 0.55f).roundToInt(),
                                y = (pitch * 0.55f).roundToInt()
                            )
                        }
                ) {
                    if (card.imageUrl.isNotBlank()) {
                        val request = rememberMlbbImageRequest(card.imageUrl, compact = compact)
                        val fallbackPainter = painterResource(id = R.drawable.bg_mlbb_card_art)
                        AsyncImage(
                            model = generatedArt ?: request,
                            contentDescription = "${card.heroName} ${card.skinName} full art ${card.rarity.displayName} skin",
                            contentScale = ContentScale.Crop,
                            placeholder = fallbackPainter,
                            error = fallbackPainter,
                            colorFilter = imageColorFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        SkinFallbackArt(modifier = Modifier.fillMaxSize())
                    }
                }
            }

            // Smooth bottom vignette for readable quote, signature & standout nameplate
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.40f to Color.Transparent,
                            0.66f to Color(0xB814141F),
                            1.0f to Color(0xF212131C)
                        )
                    )
            )

            // Subtle centered geometric chevron watermark behind footer
            CenterChevronWatermark(
                accentColor = card.rarity.primaryColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (compact) 8.dp else 16.dp)
                    .size(width = if (compact) 36.dp else 68.dp, height = if (compact) 22.dp else 40.dp)
            )

            CardTopBar(
                card = card,
                tag = tagText,
                tagAccent = tagAccent,
                compact = compact,
                narrowMiniCard = narrowMiniCard,
                modifier = Modifier.align(Alignment.TopStart)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        horizontal = (if (compact) 6.dp else 11.dp) + popPad,
                        vertical = (if (compact) 5.dp else 10.dp) + popPad
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
            ) {
                VoiceQuotePlaque(
                    voiceQuote = voiceQuote,
                    heroName = card.heroName,
                    accentColor = card.rarity.primaryColor,
                    compact = compact,
                    narrowMiniCard = narrowMiniCard,
                    translucentFullArt = true
                )
                CardStarsRow(card = card, compact = compact, narrowMiniCard = narrowMiniCard)
                CardFooterRow(
                    card = card,
                    compact = compact,
                    narrowMiniCard = narrowMiniCard
                )
            }
        } else {
            // STANDARD TCG-INSPIRED CARD FRAME: Matte slate-charcoal body, framed top art, clean quote box, bold footer
            // Auto-filled background: the art's own colours stretched over the whole card, kept dark for the text
            AutoFillBackdrop(
                imageUrl = card.imageUrl,
                accent = card.rarity.primaryColor,
                colorFilter = imageColorFilter,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x24101018),
                            0.30f to Color(0x3314141F),
                            0.60f to Color(0x6612131C),
                            0.85f to Color(0x9912131C),
                            1.0f to Color(0xB30E0F16)
                        )
                    )
            )
            // Subtle ambient rarity sheen across the dark slate body
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                card.rarity.primaryColor.copy(alpha = 0.09f),
                                Color.Transparent
                            ),
                            center = Offset(300f, 520f),
                            radius = 520f
                        )
                    )
            )

            if (!compact) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .border(1.dp, card.rarity.primaryColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                )
            }
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = framePad, top = headerH, end = framePad)
                        .aspectRatio(WIDE_CARD_ART_ASPECT)
                        .clip(artCorner)
                        .background(Color(0xFF0E1019))
                        .border(
                            width = if (compact) 1.dp else 1.4.dp,
                            brush = borderBrush,
                            shape = artCorner
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset {
                                IntOffset(
                                    x = (-roll * 0.45f).roundToInt(),
                                    y = (pitch * 0.45f).roundToInt()
                                )
                            }
                    ) {
                        if (card.imageUrl.isNotBlank()) {
                            val request = rememberMlbbWideImageRequest(card.imageUrl, compact = compact)
                            val fallbackPainter = painterResource(id = R.drawable.bg_mlbb_card_art)
                            AsyncImage(
                                model = request,
                                contentDescription = "${card.heroName} ${card.skinName} skin card",
                                contentScale = ContentScale.Crop,
                                placeholder = fallbackPainter,
                                error = fallbackPainter,
                                colorFilter = imageColorFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            SkinFallbackArt(modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // Subtle centered geometric chevron watermark behind lower footer gap
                    CenterChevronWatermark(
                        accentColor = card.rarity.primaryColor,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (compact) 6.dp else 14.dp)
                            .size(width = if (compact) 36.dp else 68.dp, height = if (compact) 22.dp else 40.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = framePad,
                                vertical = if (compact) (if (narrowMiniCard) 2.5.dp else 4.dp) else 8.dp
                            ),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            VoiceQuotePlaque(
                                voiceQuote = voiceQuote,
                                heroName = card.heroName,
                                accentColor = card.rarity.primaryColor,
                                compact = compact,
                                narrowMiniCard = narrowMiniCard,
                                translucentFullArt = false
                            )
                            CardStarsRow(card = card, compact = compact, narrowMiniCard = narrowMiniCard)
                        }
                        CardFooterRow(
                            card = card,
                            compact = compact,
                            narrowMiniCard = narrowMiniCard
                        )
                    }
                }
            }

            CardTopBar(
                card = card,
                tag = tagText,
                tagAccent = tagAccent,
                compact = compact,
                narrowMiniCard = narrowMiniCard,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }

        // Layer 3: Gyroscope-reactive specular sheen + Collectible Holographic Prism (strictly Collector & Legend only!)
        val foilGold = StudioGoldBright
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val glareCenterX = size.width * (0.5f + (roll / 36f)).coerceIn(-0.3f, 1.3f)
                    val glareCenterY = size.height * (0.5f - (pitch / 36f)).coerceIn(-0.3f, 1.3f)
                    val glareIntensity = when {
                        card.isMisprint -> 0.34f
                        isHoloCard -> 0.30f
                        card.rarity.tierRank >= 5 -> 0.22f
                        card.rarity.tierRank >= 3 -> 0.16f
                        else -> 0.10f
                    }

                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = glareIntensity),
                                card.rarity.primaryColor.copy(alpha = glareIntensity * 0.48f),
                                Color.Transparent
                            ),
                            center = Offset(glareCenterX, glareCenterY),
                            radius = size.maxDimension * 0.72f
                        ),
                        blendMode = BlendMode.Screen
                    )

                    if (isHoloCard) {
                        // True Prismatic Holographic Foil (strictly >= Collector): Multi-band rainbow sweep + diamond refraction grid + sparkles
                        val sweepOffset = (shimmerShift + roll * 0.032f) * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF38BDF8).copy(alpha = 0.20f),
                                    Color(0xFF34D399).copy(alpha = 0.16f),
                                    foilGold.copy(alpha = 0.22f),
                                    MisprintMagenta.copy(alpha = 0.20f),
                                    Color(0xFFFB7185).copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                start = Offset(sweepOffset - size.width * 0.55f, 0f),
                                end = Offset(sweepOffset + size.width * 0.55f, size.height)
                            ),
                            blendMode = BlendMode.Plus
                        )

                        // Etched diagonal diamond lattice refraction lines
                        val step = size.width / 8f
                        val tiltShift = roll * 1.6f
                        val latticeAlpha = if (compact) 0.07f else 0.09f
                        for (i in -4..12) {
                            val xStart = i * step + tiltShift
                            drawLine(
                                color = Color.White.copy(alpha = latticeAlpha),
                                start = Offset(xStart, 0f),
                                end = Offset(xStart + size.height * 0.55f, size.height),
                                strokeWidth = 1.2f
                            )
                            drawLine(
                                color = SkyAzure.copy(alpha = latticeAlpha * 0.9f),
                                start = Offset(xStart + size.height * 0.55f, 0f),
                                end = Offset(xStart, size.height),
                                strokeWidth = 1.2f
                            )
                        }

                        // Twinkling starlight sparkles
                        val sparklePositions = listOf(
                            Offset(size.width * 0.20f, size.height * 0.18f),
                            Offset(size.width * 0.78f, size.height * 0.28f),
                            Offset(size.width * 0.34f, size.height * 0.48f),
                            Offset(size.width * 0.66f, size.height * 0.62f),
                            Offset(size.width * 0.24f, size.height * 0.78f)
                        )
                        sparklePositions.forEachIndexed { idx, pt ->
                            val phase = ((shimmerShift + idx * 0.27f) % 1f).coerceIn(0f, 1f)
                            val pulse = kotlin.math.sin(phase * Math.PI).toFloat().coerceIn(0f, 1f)
                            if (pulse > 0.15f) {
                                val arm = (if (compact) 5.dp else 8.dp).toPx() * pulse
                                drawLine(
                                    color = Color.White.copy(alpha = 0.72f * pulse),
                                    start = Offset(pt.x - arm, pt.y),
                                    end = Offset(pt.x + arm, pt.y),
                                    strokeWidth = 1.8f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = 0.72f * pulse),
                                    start = Offset(pt.x, pt.y - arm),
                                    end = Offset(pt.x, pt.y + arm),
                                    strokeWidth = 1.8f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    } else if (card.isMisprint) {
                        val sweepOffset = (shimmerShift + roll * 0.025f) * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    SkyAzure.copy(alpha = 0.16f),
                                    MisprintMagenta.copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                start = Offset(sweepOffset - size.width * 0.45f, 0f),
                                end = Offset(sweepOffset + size.width * 0.45f, size.height)
                            ),
                            blendMode = BlendMode.Plus
                        )
                    }
                }
        )

        // Layer 4: 1-of-1 Misprint Glitch Scanlines (muted soft anomaly accent)
        if (card.isMisprint) {
            val scanColor = card.misprintAnomaly?.accentA ?: MisprintNeon
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stripeCount = 14
                val step = size.height / stripeCount
                for (i in 0 until stripeCount) {
                    if (i % 2 == 0) {
                        val y = i * step + glitchJitter * 1.4f
                        drawLine(
                            color = scanColor.copy(alpha = 0.11f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.6f
                        )
                    }
                }
            }
        }
    }
}

private enum class CardStyle { STANDARD, FULL_ART, POP_OUT }

/** Only skins on the full-art roster (100 at most) get a full art. Collector and Legend ones pop out of the frame. */
private fun cardStyleFor(card: OwnedCard): CardStyle = when {
    !FullArtRoster.contains(card.heroName, card.skinName) -> CardStyle.STANDARD
    card.rarity.tierRank >= 6 -> CardStyle.POP_OUT
    else -> CardStyle.FULL_ART
}

/**
 * "Generative fill" look without any server: the art is decoded tiny and stretched over the whole card, which
 * turns it into a soft extension of its own colours, then a dark scrim and a rarity glow keep text readable.
 */
@Composable
private fun AutoFillBackdrop(
    imageUrl: String,
    accent: Color,
    colorFilter: ColorFilter?,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Box(modifier = modifier.background(Color(0xFF14151E))) {
        if (imageUrl.isNotBlank()) {
            val request = remember(imageUrl) {
                coil.request.ImageRequest.Builder(context.applicationContext)
                    .data(mlbbCompactSquareDataUrl(imageUrl))
                    .size(64, 64)
                    .precision(coil.size.Precision.INEXACT)
                    .transformations(SmoothBlurTransformation())
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                colorFilter = colorFilter ?: androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                    androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(1.25f) }
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.3f
                        scaleY = 1.3f
                        alpha = 0.95f
                    }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(300f, 160f),
                        radius = 620f
                    )
                )
        )
    }
}

/** Big rarity label under the art: name in a glossy pill, a star row for the tier, fading lines either side. */
@Composable
private fun RarityRibbon(
    card: OwnedCard,
    compact: Boolean,
    narrowMiniCard: Boolean,
    modifier: Modifier = Modifier
) {
    val rarity = card.rarity
    val accent = rarity.primaryColor
    val maxTier = SkinRarity.entries.maxOf { it.tierRank }
    val textShadow = androidx.compose.ui.text.TextStyle(
        shadow = androidx.compose.ui.graphics.Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, 1.5f),
            blurRadius = 3f
        )
    )
    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compact) 4.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.85f))))
        )
        androidx.compose.foundation.layout.Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.96f), rarity.secondaryColor.copy(alpha = 0.96f))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                .padding(
                    horizontal = if (compact) 8.dp else 14.dp,
                    vertical = if (compact) 1.5.dp else 3.dp
                )
        ) {
            Text(
                text = rarity.displayName.uppercase(),
                color = Color.White,
                style = textShadow,
                fontFamily = com.example.ui.theme.FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = when {
                    narrowMiniCard -> 8.sp
                    compact -> 9.5.sp
                    else -> 13.sp
                },
                letterSpacing = 1.4.sp,
                maxLines = 1
            )
            if (!narrowMiniCard) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                Text(
                    text = "★".repeat(rarity.tierRank) + "☆".repeat(maxTier - rarity.tierRank),
                    color = Color(0xFFFFF3C4),
                    style = textShadow,
                    fontSize = if (compact) 7.sp else 10.sp,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.85f), Color.Transparent)))
        )
    }
}

/**
 * Full art in a frame, with the hero breaking out of it. The same picture is drawn twice in a box that is a
 * little bigger than the frame window: once clipped to the window, and once on top with a soft oval mask, so the
 * head and shoulders cross the frame border at the top while the rest stays inside.
 */
@Composable
private fun PopOutArt(
    imageUrl: String,
    description: String,
    colorFilter: ColorFilter?,
    compact: Boolean,
    generatedArt: java.io.File?,
    frameBrush: Brush,
    offsetX: Int,
    offsetY: Int,
    modifier: Modifier = Modifier
) {
    val inset = if (compact) 8.dp else 12.dp
    val bleedSide = if (compact) 4.dp else 7.dp
    val bleedTop = if (compact) 6.dp else 10.dp
    val corner = if (compact) 10.dp else 14.dp
    val frameWidth = if (compact) 1.8.dp else 2.6.dp
    val maxShiftPx = with(LocalDensity.current) { (bleedSide - 1.dp).toPx() }
    val shiftX = offsetX.toFloat().coerceIn(-maxShiftPx, maxShiftPx).roundToInt()
    val shiftY = offsetY.toFloat().coerceIn(-maxShiftPx, maxShiftPx).roundToInt()

    val art: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(shiftX, shiftY) }
        ) {
            if (imageUrl.isNotBlank()) {
                val request = rememberMlbbImageRequest(imageUrl, compact = compact)
                val fallbackPainter = painterResource(id = R.drawable.bg_mlbb_card_art)
                AsyncImage(
                    model = generatedArt ?: request,
                    contentDescription = description,
                    contentScale = ContentScale.Crop,
                    placeholder = fallbackPainter,
                    error = fallbackPainter,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                SkinFallbackArt(modifier = Modifier.fillMaxSize())
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = (inset - bleedSide).coerceAtLeast(0.dp),
                end = (inset - bleedSide).coerceAtLeast(0.dp),
                top = (inset - bleedTop).coerceAtLeast(0.dp),
                bottom = inset
            )
    ) {
        // 1) the picture, clipped to the frame window
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val l = bleedSide.toPx()
                    val tp = bleedTop.toPx()
                    val windowPath = androidx.compose.ui.graphics.Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                l, tp, size.width - l, size.height, corner.toPx(), corner.toPx()
                            )
                        )
                    }
                    clipPath(windowPath) { this@drawWithContent.drawContent() }
                }
        ) { art() }

        // 2) the frame border
        Canvas(modifier = Modifier.fillMaxSize()) {
            val l = bleedSide.toPx()
            val tp = bleedTop.toPx()
            drawRoundRect(
                brush = frameBrush,
                topLeft = Offset(l, tp),
                size = androidx.compose.ui.geometry.Size(size.width - 2 * l, size.height - tp),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = frameWidth.toPx())
            )
        }

        // 3) the same picture on top of the frame, only inside a soft oval around the hero
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.30f
                    val rx = size.width * 0.40f
                    val ry = size.height * 0.40f
                    if (rx < 1f || ry < 1f) return@drawWithContent
                    withTransform({ scale(1f, ry / rx, Offset(cx, cy)) }) {
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color.Black,
                                0.60f to Color.Black,
                                1.0f to Color.Transparent,
                                center = Offset(cx, cy),
                                radius = rx
                            ),
                            topLeft = Offset(-size.width * 3f, -size.height * 3f),
                            size = androidx.compose.ui.geometry.Size(size.width * 7f, size.height * 7f),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
        ) { art() }
    }
}

@Composable
private fun CenterChevronWatermark(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        val outerChevron = Path().apply {
            moveTo(0f, h * 0.12f)
            lineTo(w * 0.34f, h * 0.12f)
            lineTo(cx, h * 0.74f)
            lineTo(w * 0.66f, h * 0.12f)
            lineTo(w, h * 0.12f)
            lineTo(cx, h * 0.98f)
            close()
        }
        drawPath(
            path = outerChevron,
            color = Color.White.copy(alpha = 0.08f)
        )
        drawPath(
            path = outerChevron,
            color = accentColor.copy(alpha = 0.10f),
            style = Stroke(width = w * 0.025f, join = StrokeJoin.Miter)
        )

        val innerChevron = Path().apply {
            moveTo(w * 0.30f, h * 0.10f)
            lineTo(cx, h * 0.48f)
            lineTo(w * 0.70f, h * 0.10f)
        }
        drawPath(
            path = innerChevron,
            color = Color.White.copy(alpha = 0.10f),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun HoloEditionTopTag(
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF131829),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(SkyAzure, StudioGoldBright, MisprintMagenta)
            )
        ),
        modifier = modifier
    ) {
        Text(
            text = "HOLO",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                fontSize = if (compact) 7.5.sp else 9.5.sp
            ),
            color = StudioGoldBright,
            modifier = Modifier.padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = 2.dp
            )
        )
    }
}

@Composable
private fun MisprintTopTag(
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MisprintMagenta.copy(alpha = 0.92f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, StudioGoldBright),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = "Misprint",
                tint = StudioGoldBright,
                modifier = Modifier.size(if (compact) 10.dp else 12.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "1/1",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 8.sp else 10.sp
                ),
                color = Color.White
            )
        }
    }
}

@Composable
private fun VoiceQuotePlaque(
    voiceQuote: String,
    heroName: String,
    accentColor: Color,
    compact: Boolean,
    narrowMiniCard: Boolean,
    translucentFullArt: Boolean
) {
    Surface(
        color = Color(0xFF282538).copy(alpha = if (translucentFullArt) 0.78f else 0.90f),
        shape = RoundedCornerShape(if (compact) 7.dp else 11.dp),
        border = BorderStroke(
            width = if (compact) 0.75.dp else 1.dp,
            color = accentColor.copy(alpha = 0.58f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) (if (narrowMiniCard) 5.dp else 7.dp) else 12.dp,
                    vertical = if (compact) (if (narrowMiniCard) 2.5.dp else 3.5.dp) else 6.5.dp
                )
        ) {
            Text(
                text = "“$voiceQuote”",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    fontSize = when {
                        narrowMiniCard -> 8.sp
                        compact -> 9.5.sp
                        else -> 12.5.sp
                    },
                    lineHeight = when {
                        narrowMiniCard -> 10.sp
                        compact -> 11.5.sp
                        else -> 17.sp
                    },
                    letterSpacing = 0.1.sp
                ),
                color = Color(0xFFF8FAFC),
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "— $heroName",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = StudioGoldBright.copy(alpha = 0.96f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun CardFooterRow(
    card: OwnedCard,
    compact: Boolean,
    narrowMiniCard: Boolean
) {
    val dotColor = if (card.isMisprint) (card.misprintAnomaly?.accentA ?: MisprintNeon) else card.rarity.primaryColor
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 2.dp else 5.dp)
    ) {
        Text(
            text = card.skinName,
            style = when {
                narrowMiniCard -> MaterialTheme.typography.titleSmall.copy(
                    fontSize = 11.sp, lineHeight = 12.5.sp, fontWeight = FontWeight.ExtraBold
                )
                compact -> MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp, lineHeight = 15.5.sp, fontWeight = FontWeight.ExtraBold
                )
                else -> MaterialTheme.typography.titleLarge.copy(
                    fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold
                )
            },
            color = Color.White,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 5.dp else 10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = card.heroName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = when {
                            narrowMiniCard -> 8.sp
                            compact -> 10.sp
                            else -> 16.sp
                        },
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (card.isMisprint && card.misprintAnomaly != null && !compact) {
                    Text(
                        text = "• ${card.misprintAnomaly.title.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = card.misprintAnomaly.accentA,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (!narrowMiniCard) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 5.dp),
                    modifier = Modifier
                        .widthIn(max = if (compact) 70.dp else 150.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x66000000))
                        .border(if (compact) 0.8.dp else 1.4.dp, dotColor, RoundedCornerShape(999.dp))
                        .padding(
                            horizontal = if (compact) 5.dp else 9.dp,
                            vertical = if (compact) 1.dp else 3.dp
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 3.dp else 6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = card.role.ifBlank { "Hero" },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compact) 7.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** One gold star per rarity tier, centred under the quote with fading lines either side. */
@Composable
private fun CardStarsRow(card: OwnedCard, compact: Boolean, narrowMiniCard: Boolean) {
    val rarity = card.rarity
    val shadow = androidx.compose.ui.text.TextStyle(
        shadow = androidx.compose.ui.graphics.Shadow(
            color = Color.Black.copy(alpha = 0.6f),
            offset = Offset(0f, 2f),
            blurRadius = 4f
        )
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compact) 2.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, rarity.primaryColor.copy(alpha = 0.8f))))
        )
        Text(
            text = "★".repeat(rarity.tierRank),
            color = StudioGoldBright,
            style = shadow,
            fontSize = when {
                narrowMiniCard -> 6.sp
                compact -> 8.sp
                else -> 17.sp
            },
            letterSpacing = if (compact) 1.sp else 3.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = if (compact) 4.dp else 10.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(rarity.primaryColor.copy(alpha = 0.8f), Color.Transparent)))
        )
    }
}

/** Header strip: tag pill (BASE / HOLO / FULLART), star pill, and the rarity logo tab in the top-right corner. */
@Composable
private fun CardTopBar(
    card: OwnedCard,
    tag: String,
    tagAccent: Color,
    compact: Boolean,
    narrowMiniCard: Boolean,
    modifier: Modifier = Modifier
) {
    val rarity = card.rarity
    val pad = when {
        narrowMiniCard -> 4.dp
        compact -> 5.dp
        else -> 9.dp
    }
    val badgeW = when {
        narrowMiniCard -> 26.dp
        compact -> 32.dp
        else -> 62.dp
    }
    val badgeH = when {
        narrowMiniCard -> 27.dp
        compact -> 34.dp
        else -> 66.dp
    }
    Box(modifier = modifier.fillMaxWidth()) {
        // tag pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = pad, top = pad)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0x66000000))
                .border(if (compact) 0.8.dp else 1.4.dp, tagAccent.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                .padding(
                    horizontal = if (compact) 5.dp else 11.dp,
                    vertical = if (compact) 1.dp else 4.dp
                )
        ) {
            Text(
                text = tag,
                color = Color.White,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = when {
                    narrowMiniCard -> 5.5.sp
                    compact -> 6.5.sp
                    else -> 11.sp
                },
                lineHeight = when {
                    narrowMiniCard -> 6.5.sp
                    compact -> 7.5.sp
                    else -> 12.sp
                },
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2
            )
        }

        // rarity logo tab (our own emblem)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = badgeW, height = badgeH)
                .clip(RoundedCornerShape(bottomStart = if (compact) 10.dp else 20.dp))
                .background(Color(0xD90B0C14))
                .border(
                    if (compact) 0.9.dp else 1.5.dp,
                    rarity.primaryColor,
                    RoundedCornerShape(bottomStart = if (compact) 10.dp else 20.dp)
                )
        ) {
            RarityLogoSymbol(
                rarity = rarity,
                modifier = Modifier.size(
                    when {
                        narrowMiniCard -> 17.dp
                        compact -> 20.dp
                        else -> 34.dp
                    }
                )
            )
            if (!narrowMiniCard) {
                Spacer(modifier = Modifier.height(if (compact) 1.dp else 3.dp))
                Text(
                    text = rarity.displayName.uppercase(),
                    color = rarity.primaryColor,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 4.8.sp else 9.sp,
                    letterSpacing = if (compact) 0.2.sp else 0.4.sp,
                    maxLines = 1
                )
            }
        }
    }
}

private fun colorFilterForAnomaly(anomaly: MisprintAnomaly?): ColorFilter? {
    return when (anomaly) {
        MisprintAnomaly.INVERTED_CHROMA -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.8f, 0f, 0.4f, 0f, 180f,
                    0.2f, -0.8f, 0f, 0f, 190f,
                    0f, 0.3f, -0.8f, 0f, 220f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MisprintAnomaly.GOLD_FOIL_BLEED -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(1.38f) }
        )
        MisprintAnomaly.PRISMATIC_GHOST -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.75f, 0.15f, 0.25f, 0f, 16f,
                    0.15f, 0.85f, 0.2f, 0f, 18f,
                    0.2f, 0.2f, 1.05f, 0f, 26f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MisprintAnomaly.DOUBLE_STAMP_ERROR -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.15f, 0f, 0f, 0f, 8f,
                    0f, 1.02f, 0.08f, 0f, 0f,
                    0.12f, 0f, 1.15f, 0f, 12f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MisprintAnomaly.VOID_GLITCH -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.65f, 0.1f, 0.35f, 0f, 0f,
                    0.1f, 0.55f, 0.25f, 0f, 0f,
                    0.3f, 0.15f, 1.1f, 0f, 20f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MisprintAnomaly.CRIMSON_ECLIPSE -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.28f, 0.1f, 0f, 0f, 14f,
                    0f, 0.72f, 0f, 0f, 0f,
                    0f, 0f, 0.78f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MisprintAnomaly.HOLO_SHATTER -> ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(1.5f) }
        )
        MisprintAnomaly.SEPIA_RELIC -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.85f, 0.35f, 0.12f, 0f, 12f,
                    0.25f, 0.72f, 0.10f, 0f, 6f,
                    0.10f, 0.22f, 0.55f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MisprintAnomaly.EMERALD_OVERPRINT -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.75f, 0.15f, 0f, 0f, 0f,
                    0.15f, 1.24f, 0.15f, 0f, 12f,
                    0f, 0.2f, 0.88f, 0f, 6f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        MisprintAnomaly.STARLIGHT_NEGATIVE -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.78f, 0.12f, 0.32f, 0f, 18f,
                    0.18f, 0.82f, 0.28f, 0f, 16f,
                    0.35f, 0.20f, 1.20f, 0f, 30f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        null -> null
    }
}

@Composable
fun RarityLogoBadge(
    rarity: SkinRarity,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    narrowMiniCard: Boolean = false
) {
    val iconSize = when {
        narrowMiniCard -> 18.dp
        compact -> 23.dp
        else -> 36.dp
    }
    Column(
        modifier = modifier.padding(bottom = if (compact) 1.dp else 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RarityLogoSymbol(
            rarity = rarity,
            modifier = Modifier.size(iconSize)
        )
        Spacer(modifier = Modifier.height(if (compact) 1.5.dp else 3.dp))
        Text(
            text = rarity.displayName.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = when {
                    narrowMiniCard -> 5.8.sp
                    compact -> 7.sp
                    else -> 9.5.sp
                },
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (compact) 0.4.sp else 0.7.sp
            ),
            color = rarity.primaryColor,
            maxLines = 1
        )
    }
}

/**
 * Custom Canvas emblems styled after in-game MLBB skin tag crests for every rarity tier.
 */
@Composable
fun RarityLogoSymbol(
    rarity: SkinRarity,
    modifier: Modifier = Modifier
) {
    val crownGold = StudioGoldBright
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = size.minDimension * 0.43f
        val primary = rarity.primaryColor
        val secondary = rarity.secondaryColor
        val highlight = Color.White.copy(alpha = 0.90f)

        when (rarity) {
            SkinRarity.COMMON -> {
                // Classic brushed steel shield + center rivet
                val shield = Path().apply {
                    moveTo(cx, cy - r * 0.9f)
                    lineTo(cx + r * 0.78f, cy - r * 0.48f)
                    lineTo(cx + r * 0.65f, cy + r * 0.45f)
                    lineTo(cx, cy + r * 0.92f)
                    lineTo(cx - r * 0.65f, cy + r * 0.45f)
                    lineTo(cx - r * 0.78f, cy - r * 0.48f)
                    close()
                }
                drawPath(shield, color = primary.copy(alpha = 0.35f))
                drawPath(shield, color = primary, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
                drawCircle(color = highlight, radius = r * 0.24f)
            }

            SkinRarity.UNCOMMON -> {
                // MLBB Elite/Season-style winged emerald badge
                val wings = Path().apply {
                    moveTo(cx - r * 1.02f, cy - r * 0.25f)
                    lineTo(cx - r * 0.38f, cy - r * 0.1f)
                    lineTo(cx, cy - r * 0.85f)
                    lineTo(cx + r * 0.38f, cy - r * 0.1f)
                    lineTo(cx + r * 1.02f, cy - r * 0.25f)
                    lineTo(cx + r * 0.65f, cy + r * 0.45f)
                    lineTo(cx, cy + r * 0.9f)
                    lineTo(cx - r * 0.65f, cy + r * 0.45f)
                    close()
                }
                drawPath(wings, color = primary.copy(alpha = 0.38f))
                drawPath(wings, color = primary, style = Stroke(width = w * 0.075f, join = StrokeJoin.Round))
                // Inner emerald diamond crystal
                val gem = Path().apply {
                    moveTo(cx, cy - r * 0.4f)
                    lineTo(cx + r * 0.32f, cy + r * 0.08f)
                    lineTo(cx, cy + r * 0.56f)
                    lineTo(cx - r * 0.32f, cy + r * 0.08f)
                    close()
                }
                drawPath(gem, color = highlight)
            }

            SkinRarity.SPECIAL -> {
                // MLBB Special-style sapphire faceted shield + dual swept crystal wings
                val crest = Path().apply {
                    moveTo(cx - r * 1.05f, cy - r * 0.42f)
                    lineTo(cx - r * 0.48f, cy - r * 0.18f)
                    lineTo(cx, cy - r * 0.95f)
                    lineTo(cx + r * 0.48f, cy - r * 0.18f)
                    lineTo(cx + r * 1.05f, cy - r * 0.42f)
                    lineTo(cx + r * 0.72f, cy + r * 0.36f)
                    lineTo(cx, cy + r * 0.96f)
                    lineTo(cx - r * 0.72f, cy + r * 0.36f)
                    close()
                }
                drawPath(
                    crest,
                    brush = Brush.verticalGradient(listOf(primary, secondary))
                )
                drawPath(crest, color = crownGold, style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
                val core = Path().apply {
                    moveTo(cx, cy - r * 0.42f)
                    lineTo(cx + r * 0.35f, cy)
                    lineTo(cx, cy + r * 0.48f)
                    lineTo(cx - r * 0.35f, cy)
                    close()
                }
                drawPath(core, color = highlight)
            }

            SkinRarity.EPIC -> {
                // MLBB Epic-style violet-gold horned crest with swept pinions
                val leftWing = Path().apply {
                    moveTo(cx - r * 1.08f, cy - r * 0.62f)
                    lineTo(cx - r * 0.4f, cy - r * 0.25f)
                    lineTo(cx - r * 0.28f, cy + r * 0.45f)
                    lineTo(cx - r * 0.85f, cy + r * 0.15f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(cx + r * 1.08f, cy - r * 0.62f)
                    lineTo(cx + r * 0.4f, cy - r * 0.25f)
                    lineTo(cx + r * 0.28f, cy + r * 0.45f)
                    lineTo(cx + r * 0.85f, cy + r * 0.15f)
                    close()
                }
                drawPath(leftWing, color = crownGold)
                drawPath(rightWing, color = crownGold)
                val coreGem = Path().apply {
                    moveTo(cx, cy - r * 0.98f)
                    lineTo(cx + r * 0.56f, cy)
                    lineTo(cx, cy + r * 0.98f)
                    lineTo(cx - r * 0.56f, cy)
                    close()
                }
                drawPath(coreGem, brush = Brush.linearGradient(listOf(primary, secondary)))
                drawPath(coreGem, color = highlight, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
                drawCircle(color = crownGold, radius = r * 0.20f)
            }

            SkinRarity.LUCKYBOX -> {
                // MLBB Luckybox rose-gold treasure prism crest with ribbon wings
                val wings = Path().apply {
                    moveTo(cx - r * 1.08f, cy - r * 0.35f)
                    lineTo(cx - r * 0.55f, cy - r * 0.65f)
                    lineTo(cx, cy - r * 0.25f)
                    lineTo(cx + r * 0.55f, cy - r * 0.65f)
                    lineTo(cx + r * 1.08f, cy - r * 0.35f)
                    lineTo(cx + r * 0.8f, cy + r * 0.55f)
                    lineTo(cx, cy + r * 0.95f)
                    lineTo(cx - r * 0.8f, cy + r * 0.55f)
                    close()
                }
                drawPath(wings, brush = Brush.linearGradient(listOf(primary, crownGold)))
                drawPath(wings, color = highlight, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
                drawCircle(color = Color(0xFF1A1025), radius = r * 0.38f)
                drawCircle(color = crownGold, radius = r * 0.24f)
            }

            SkinRarity.COLLECTOR -> {
                // MLBB Collector imperial golden pagoda & triple laurel wings
                val lowerWing = Path().apply {
                    moveTo(cx - r * 1.12f, cy - r * 0.15f)
                    lineTo(cx - r * 0.42f, cy - r * 0.45f)
                    lineTo(cx, cy - r * 1.02f)
                    lineTo(cx + r * 0.42f, cy - r * 0.45f)
                    lineTo(cx + r * 1.12f, cy - r * 0.15f)
                    lineTo(cx + r * 0.72f, cy + r * 0.62f)
                    lineTo(cx, cy + r * 0.98f)
                    lineTo(cx - r * 0.72f, cy + r * 0.62f)
                    close()
                }
                drawPath(lowerWing, brush = Brush.verticalGradient(listOf(crownGold, primary)))
                drawPath(lowerWing, color = highlight, style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
                val innerDiamond = Path().apply {
                    moveTo(cx, cy - r * 0.52f)
                    lineTo(cx + r * 0.36f, cy + r * 0.05f)
                    lineTo(cx, cy + r * 0.62f)
                    lineTo(cx - r * 0.36f, cy + r * 0.05f)
                    close()
                }
                drawPath(innerDiamond, color = Color(0xFF3A1F0A))
                drawCircle(color = highlight, radius = r * 0.18f, center = Offset(cx, cy + r * 0.05f))
            }

            SkinRarity.LEGEND -> {
                // MLBB Legend crimson-gold triple seraph wings + spiked crown + radiant star jewel
                val seraph = Path().apply {
                    moveTo(cx - r * 1.15f, cy - r * 0.45f)
                    lineTo(cx - r * 0.68f, cy - r * 0.18f)
                    lineTo(cx - r * 0.92f, cy - r * 0.78f)
                    lineTo(cx - r * 0.38f, cy - r * 0.38f)
                    lineTo(cx, cy - r * 1.05f)
                    lineTo(cx + r * 0.38f, cy - r * 0.38f)
                    lineTo(cx + r * 0.92f, cy - r * 0.78f)
                    lineTo(cx + r * 0.68f, cy - r * 0.18f)
                    lineTo(cx + r * 1.15f, cy - r * 0.45f)
                    lineTo(cx + r * 0.76f, cy + r * 0.46f)
                    lineTo(cx, cy + r * 1.0f)
                    lineTo(cx - r * 0.76f, cy + r * 0.46f)
                    close()
                }
                drawPath(seraph, brush = Brush.verticalGradient(listOf(crownGold, primary, secondary)))
                drawPath(seraph, color = highlight, style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
                drawCircle(color = highlight, radius = r * 0.25f, center = Offset(cx, cy + r * 0.08f))
                drawCircle(color = crownGold, radius = r * 0.15f, center = Offset(cx, cy - r * 1.05f))
            }
        }
    }
}

/** The pack theme of the cards on screen (pack opening); card backs use it so they match the pack. */
val LocalPackBackTheme = androidx.compose.runtime.compositionLocalOf<com.example.model.PackSatinTheme?> { null }

private fun cardBackRes(themeId: String): Int = when (themeId) {
    "azure_silk" -> R.drawable.card_back_azure_silk
    "rose_champagne" -> R.drawable.card_back_rose_champagne
    "emerald_foil" -> R.drawable.card_back_emerald_foil
    "amethyst_velvet" -> R.drawable.card_back_amethyst_velvet
    "ruby_crimson" -> R.drawable.card_back_ruby_crimson
    "amber_sunburst" -> R.drawable.card_back_amber_sunburst
    "moonlight_platinum" -> R.drawable.card_back_moonlight_platinum
    else -> R.drawable.card_back_art
}

@Composable
fun CardBackView(
    rarityHint: SkinRarity,
    isMisprint: Boolean,
    modifier: Modifier = Modifier,
    showTeaserLabel: Boolean = true,
    packTheme: com.example.model.PackSatinTheme? = null,
    seedKey: String? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "card_back_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.68f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isMisprint || rarityHint.tierRank >= 5) 650 else 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val frameColor = when {
        isMisprint -> MisprintNeon
        rarityHint.tierRank >= SkinRarity.EPIC.tierRank -> rarityHint.primaryColor
        else -> StudioGoldBright
    }
    val shape = RoundedCornerShape(18.dp)
    val accent = CollectorTheme.colors.accentPrimary
    // Pack opening: the colour of the pack being opened. Anywhere else (your collection) there is no pack,
    // so every card gets its own stable pack colour, like cards that came from many different packs.
    val allThemes = com.example.model.PackSatinTheme.ALL
    val backTheme = packTheme
        ?: LocalPackBackTheme.current
        ?: allThemes[Math.floorMod((seedKey ?: rarityHint.name).hashCode(), allThemes.size)]
    Box(
        modifier = modifier
            .aspectRatio(0.665f)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = accent.copy(alpha = 0.20f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(Color(0xFF0B0812)),
        contentAlignment = Alignment.Center
    ) {
        // The back is the pack's own design: same gold frame, M emblem and lightning as the booster pack
        Image(
            painter = painterResource(id = cardBackRes(backTheme.id)),
            contentDescription = "Card back, same design as the pack",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        // soft diagonal sheen so it catches the light like foil
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.05f)
                        )
                    )
                )
        )

        if (showTeaserLabel) {
            val teaserText = when {
                isMisprint -> "1/1 ANOMALY PULSE"
                rarityHint.tierRank >= SkinRarity.COLLECTOR.tierRank -> "MYTHIC AURA DETECTED"
                rarityHint.tierRank >= SkinRarity.EPIC.tierRank -> "HIGH FOIL RESONANCE"
                else -> "TAP, SWIPE, OR PINCH"
            }
            Surface(
                color = MoonlightNight.copy(alpha = 0.9f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, frameColor.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
            ) {
                Text(
                    text = teaserText,
                    style = MaterialTheme.typography.labelSmall,
                    color = frameColor.copy(alpha = pulse),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun SkinFallbackArt(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = R.drawable.bg_mlbb_card_art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MoonlightNight.copy(alpha = 0.22f))
        )
    }
}
