package com.example.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.Coil
import coil.compose.AsyncImage
import com.example.model.CardBinderDesign
import com.example.model.OwnedCard
import com.example.ui.theme.CollectorTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

/** A tab on the edge of the binder that filters it to one kind of card. */
data class BinderBookmark(
    val key: String,
    val label: String,
    val color: Color,
    val count: Int
)

private const val CARDS_PER_PAGE = 4

/**
 * The collection as a ring binder: one big page with four cards (2 x 2), metal rings on the left,
 * and bookmarks on the right edge. Drag a page (or use the arrows) and it swings over the rings
 * and away off the left edge of the screen, revealing the next page.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PremiumBinder(
    binder: CardBinderDesign,
    cards: List<OwnedCard>,
    totalCollected: Int,
    bookmarks: List<BinderBookmark>,
    selectedBookmark: String,
    onSelectBookmark: (String) -> Unit,
    onInspectCard: (Long) -> Unit,
    onButtonClickSfx: () -> Unit,
    modifier: Modifier = Modifier,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val context = LocalContext.current
    val palette = CollectorTheme.colors
    val dark = palette.isDark
    val titleColor = if (dark) Color.White else palette.ink
    val subColor = if (dark) Color(0xFF9AA7BD) else Color(0xFF6B6558)
    val controlColor = if (dark) Color.White else palette.ink
    val accent = if (dark) binder.trimGold else palette.accentPrimary

    val pages = remember(cards) { cards.chunked(CARDS_PER_PAGE) }
    val pageCount = pages.size
    // Leaf 0 is the cover, leaves 1..pageCount are card pages, the last leaf is the back cover.
    val lastLeaf = pageCount + 1

    var cur by remember { mutableStateOf(0) }
    val flip = remember { Animatable(0f) }
    var searchOpen by remember { mutableStateOf(searchQuery.isNotBlank()) }
    var jumpOpen by remember { mutableStateOf(false) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    // Load the pictures of the pages around the current one ahead of time.
    LaunchedEffect(cur, pages) {
        val loader = Coil.imageLoader(context.applicationContext)
        // a small window, so the visible page isn't queued behind dozens of off-screen pictures
        val first = (cur - 1).coerceAtLeast(1)
        val last = (cur + 2).coerceAtMost(pageCount)
        for (leaf in first..last) {
            pages.getOrNull(leaf - 1)?.forEach { card ->
                loader.enqueue(buildMlbbCardImageRequest(context, card.imageUrl, crossfadeMs = 0, compact = true))
            }
        }
    }

    // A new bookmark starts at its first page (or stays closed if the binder is still closed).
    LaunchedEffect(selectedBookmark) {
        flip.snapTo(0f)
        if (cur > 0) cur = 1
    }

    // Typing in the search opens the binder on the first matching page
    LaunchedEffect(searchQuery) {
        flip.snapTo(0f)
        if (searchQuery.isNotBlank() || cur > 0) cur = 1
    }

    fun jumpTo(page: Int) {
        if (flip.value != 0f) return
        onButtonClickSfx()
        scope.launch {
            flip.snapTo(0f)
            cur = page.coerceIn(0, lastLeaf)
        }
    }

    fun goNext() {
        if (cur >= lastLeaf || flip.value != 0f) return
        onButtonClickSfx()
        scope.launch {
            flip.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
            cur += 1
            flip.snapTo(0f)
        }
    }

    fun goPrevious() {
        if (cur <= 0 || flip.value != 0f) return
        onButtonClickSfx()
        scope.launch {
            flip.animateTo(-1f, tween(480, easing = FastOutSlowInEasing))
            cur -= 1
            flip.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .drawDesk(binder, dark)
    ) {
        val spineW = 30.dp
        val tabW = 22.dp
        val gap = 12.dp
        val padStart = 34.dp
        val padEnd = 14.dp
        val padTop = 12.dp
        val padBottom = 22.dp
        val pageW: Dp = maxWidth - spineW - tabW + 8.dp
        val availH = (maxHeight - 96.dp).coerceAtLeast(320.dp)
        val cardWFromWidth = (pageW - padStart - padEnd - gap) / 2
        val cardHFromHeight = (availH - padTop - padBottom - gap) / 2
        val cardW: Dp = minOf(cardWFromWidth, cardHFromHeight * 0.665f)
        val cardH: Dp = cardW / 0.665f
        val pageH: Dp = cardH * 2 + gap + padTop + padBottom
        val pageLeft = spineW - 4.dp
        val pageWpx = with(density) { pageW.toPx() }

        val activeMark = bookmarks.firstOrNull { it.key == selectedBookmark }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---------------------------------------------------- header line
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (searchOpen) {
                    BinderSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        textColor = titleColor,
                        hintColor = subColor,
                        accent = accent,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = binder.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = titleColor
                        )
                        Text(
                            text = "${activeMark?.label ?: "ALL"}  •  ${cards.size} cards  •  $totalCollected collected",
                            style = MaterialTheme.typography.labelSmall,
                            color = subColor
                        )
                    }
                }
                Icon(
                    imageVector = if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (searchOpen) "Close search" else "Search cards",
                    tint = accent,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            onButtonClickSfx()
                            if (searchOpen) {
                                onSearchQueryChange("")
                                searchOpen = false
                            } else {
                                searchOpen = true
                            }
                        }
                        .padding(8.dp)
                        .testTag("binder_search_toggle")
                )
                if (cur > 0) {
                    Text(
                        text = "Close binder",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .clickable {
                                onButtonClickSfx()
                                scope.launch {
                                    flip.snapTo(0f)
                                    cur = 0
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("binder_close_cover")
                    )
                }
            }

            // ----------------------------------------------------- the stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pageH + 12.dp)
                        .pointerInput(cur, lastLeaf, pageWpx) {
                            var total = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { total = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    total += dragAmount
                                    val f = when {
                                        total < 0f && cur < lastLeaf -> (-total / pageWpx).coerceIn(0f, 1f)
                                        total > 0f && cur > 0 -> -(total / pageWpx).coerceIn(0f, 1f)
                                        else -> 0f
                                    }
                                    scope.launch { flip.snapTo(f) }
                                },
                                onDragEnd = {
                                    val f = flip.value
                                    val target = when {
                                        f > 0.3f -> 1f
                                        f < -0.3f -> -1f
                                        else -> 0f
                                    }
                                    scope.launch {
                                        flip.animateTo(target, tween(260, easing = FastOutSlowInEasing))
                                        if (target != 0f) {
                                            cur += target.toInt()
                                            flip.snapTo(0f)
                                        }
                                    }
                                },
                                onDragCancel = { scope.launch { flip.animateTo(0f, tween(200)) } }
                            )
                        }
                        .pointerInput(cur) {
                            detectTapGestures(onTap = { if (cur == 0) goNext() })
                        }
                        .testTag("premium_binder")
                ) {
                    // soft shadow, stacked pages and the cover slab behind the page
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val left = pageLeft.toPx()
                        val top = 6.dp.toPx()
                        val w = pageW.toPx()
                        val h = pageH.toPx()
                        for (i in 1..16) {
                            val grow = i * 2.6f.dp.toPx()
                            drawRoundRect(
                                color = Color.Black.copy(alpha = if (dark) 0.030f else 0.020f),
                                topLeft = Offset(left - grow * 0.8f, top - grow * 0.4f + 16.dp.toPx()),
                                size = Size(w + grow * 1.6f, h + grow * 0.8f),
                                cornerRadius = CornerRadius(14.dp.toPx() + grow)
                            )
                        }
                        // the cover and the pages already turned, seen as a dark slab on the left
                        drawRoundRect(
                            color = binder.coverSecondary,
                            topLeft = Offset(0f, top + 4.dp.toPx()),
                            size = Size(left + 26.dp.toPx(), h),
                            cornerRadius = CornerRadius(14.dp.toPx())
                        )
                        for (i in 1..3) {
                            drawLine(
                                color = Color.White.copy(alpha = 0.10f),
                                start = Offset(left - i * 4.dp.toPx(), top + 18.dp.toPx()),
                                end = Offset(left - i * 4.dp.toPx(), top + h - 14.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        // stacked page edges on the bottom and right
                        for (i in 3 downTo 1) {
                            drawRoundRect(
                                color = Color(0xFFEFE7D2),
                                topLeft = Offset(left + i * 1.7.dp.toPx(), top + i * 1.7.dp.toPx()),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(6.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0x33000000).copy(alpha = 0.2f),
                                topLeft = Offset(left + i * 1.7.dp.toPx(), top + i * 1.7.dp.toPx()),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                style = Stroke(width = 0.8.dp.toPx())
                            )
                        }
                    }

                    // ---- the leaves around the current page stay composed, so nothing reloads while turning
                    val firstLeaf = (cur - 1).coerceAtLeast(0)
                    val lastShown = (cur + 1).coerceAtMost(lastLeaf)
                    for (i in firstLeaf..lastShown) {
                        key(i) {
                            BinderLeaf(
                                i = i,
                                cur = cur,
                                flip = flip,
                                pageW = pageW,
                                pageH = pageH,
                                pageLeft = pageLeft,
                                backColor = if (i == 0) binder.coverSecondary else Color(0xFFEDE5D0),
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset(x = pageLeft)
                            ) {
                                when {
                                    i == 0 -> LeatherCover(binder = binder, totalCollected = totalCollected)
                                    i >= lastLeaf -> BackCover(binder = binder)
                                    else -> PaperPage(
                                        cards = pages.getOrNull(i - 1).orEmpty(),
                                        pageNumber = i,
                                        binder = binder,
                                        cardW = cardW,
                                        cardH = cardH,
                                        padStart = padStart,
                                        padEnd = padEnd,
                                        padTop = padTop,
                                        padBottom = padBottom,
                                        gap = gap,
                                        onCardClick = { card ->
                                            if (flip.value == 0f && i == cur) {
                                                onButtonClickSfx()
                                                onInspectCard(card.instanceId)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // metal rings: they stay put while the pages turn over them
                    SpineRings(
                        pageH = pageH,
                        ringColor = binder.ringColor,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = 4.dp, y = 0.dp)
                            .size(54.dp, pageH)
                            .zIndex(1000f)
                    )

                    // bookmarks on the right edge of the page
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = pageLeft + pageW - 10.dp)
                            .size(tabW, pageH)
                            .padding(vertical = 6.dp)
                            .zIndex(2000f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        bookmarks.forEach { mark ->
                            BookmarkTab(
                                mark = mark,
                                dark = dark,
                                selected = mark.key == selectedBookmark,
                                enabled = mark.count > 0 || mark.key == "ALL",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onButtonClickSfx()
                                    onSelectBookmark(mark.key)
                                }
                            )
                        }
                    }

                    if (cards.isEmpty() && searchQuery.isNotBlank()) {
                        Text(
                            text = "No cards match \u201C${searchQuery.trim()}\u201D",
                            style = MaterialTheme.typography.titleSmall,
                            color = titleColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 48.dp)
                                .zIndex(3000f)
                        )
                    }
                }
            }

            // ------------------------------------------------------ controls
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = { goPrevious() },
                                onLongClick = {
                                    if (pageCount > 0) {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                        jumpOpen = true
                                    }
                                }
                            )
                            .testTag("binder_prev")
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Previous page (hold to jump to a page)",
                            tint = if (cur > 0) controlColor else controlColor.copy(alpha = 0.25f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = when {
                            cur == 0 -> if (totalCollected == 0) "Open a pack to fill your binder" else "Tap the cover to open"
                            cur >= lastLeaf -> "End of binder"
                            else -> "Page $cur of ${maxOf(pageCount, 1)}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = subColor,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = { goNext() },
                                onLongClick = {
                                    if (pageCount > 0) {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                        jumpOpen = true
                                    }
                                }
                            )
                            .testTag("binder_next")
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Next page (hold to jump to a page)",
                            tint = if (cur < lastLeaf) controlColor else controlColor.copy(alpha = 0.25f),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Hold an arrow: every page as a shortcut number
                if (jumpOpen && pageCount > 0) {
                    androidx.compose.ui.window.Popup(
                        popupPositionProvider = AboveCenterPositionProvider,
                        onDismissRequest = { jumpOpen = false },
                        properties = androidx.compose.ui.window.PopupProperties(focusable = true)
                    ) {
                        PageJumpPad(
                            pageCount = pageCount,
                            current = cur,
                            dark = dark,
                            accent = accent,
                            textColor = controlColor,
                            onPick = { page ->
                                jumpOpen = false
                                jumpTo(page)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * One leaf of the binder. A leaf keeps its content while the binder is turned, so images are never
 * rebuilt mid-flip. Turning swings the leaf in 3D around the rings (left edge), over to the left and
 * off the screen.
 * Everything that changes per frame is read inside graphicsLayer, so turning recomposes nothing.
 */
@Composable
private fun BinderLeaf(
    i: Int,
    cur: Int,
    flip: Animatable<Float, AnimationVector1D>,
    pageW: Dp,
    pageH: Dp,
    pageLeft: Dp,
    backColor: Color,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    fun angleOf(f: Float): Float = when {
        i == cur -> if (f > 0f) f * 180f else 0f
        i == cur - 1 -> if (f < 0f) 180f + f * 180f else 180f
        i < cur - 1 -> 180f
        else -> 0f
    }
    val backward by remember(cur) { derivedStateOf { flip.value < 0f } }
    // The leaf being turned is always on top; otherwise the lower leaf sits above the higher one.
    val z = when {
        i == cur -> if (!backward) 500f else 100f - i
        i == cur - 1 -> if (backward) 500f else 0f
        i < cur - 1 -> 0f
        else -> 100f - i
    }
    Box(
        modifier = modifier
            .size(pageW, pageH)
            .zIndex(z)
            .graphicsLayer {
                val a = angleOf(flip.value)
                // 3D turn around the rings: past 90 degrees the leaf lies to the left of the rings,
                // and it slides out by the rings' width so it ends fully off the left edge.
                transformOrigin = TransformOrigin(0f, 0.5f)
                cameraDistance = 14f * density
                rotationY = -a
                translationX = -(a / 180f) * pageLeft.toPx()
                alpha = if (a >= 179f) 0f else 1f
            }
    ) {
        content()
        // back of the leaf, seen once it has turned past half way
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(4f)
                .graphicsLayer { alpha = if (angleOf(flip.value) > 90f) 1f else 0f }
                .background(backColor)
        )
        // shade while the leaf is moving
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(5f)
                .graphicsLayer {
                    val rad = Math.toRadians(angleOf(flip.value).toDouble()).toFloat()
                    alpha = (0.35f * sin(rad)).coerceAtLeast(0f)
                }
                .background(Color.Black)
        )
    }
}

/** Soft desk: dark slate in dark mode, warm pearl in light mode, with a faint glow in the binder's colour. */
private fun Modifier.drawDesk(binder: CardBinderDesign, dark: Boolean): Modifier =
    this
        .background(
            Brush.verticalGradient(
                if (dark) listOf(Color(0xFF0B0F1C), Color(0xFF070A14), Color(0xFF05070E))
                else listOf(Color(0xFFFBF8F1), Color(0xFFF2EDE0), Color(0xFFEAE4D4))
            )
        )
        .background(
            Brush.radialGradient(
                listOf(binder.coverPrimary.copy(alpha = if (dark) 0.28f else 0.12f), Color.Transparent)
            )
        )

// ------------------------------------------------------------------ faces

@Composable
private fun LeatherCover(binder: CardBinderDesign, totalCollected: Int) {
    val shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(Brush.linearGradient(listOf(binder.coverPrimary, binder.coverSecondary)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 22.dp.toPx()
            drawRoundRect(
                color = binder.trimGold.copy(alpha = 0.85f),
                topLeft = Offset(inset + 24.dp.toPx(), inset),
                size = Size(size.width - inset * 2 - 24.dp.toPx(), size.height - inset * 2),
                cornerRadius = CornerRadius(10.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 34.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (binder.emblem != null) {
                Text(text = binder.emblem, fontSize = 34.sp)
            } else {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = binder.trimGold,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = binder.name.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = binder.trimGold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$totalCollected CARDS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun BackCover(binder: CardBinderDesign) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp))
            .background(Brush.linearGradient(listOf(binder.coverSecondary, binder.coverPrimary)))
    )
}

@Composable
private fun PaperPage(
    cards: List<OwnedCard>,
    pageNumber: Int,
    binder: CardBinderDesign,
    cardW: Dp,
    cardH: Dp,
    padStart: Dp,
    padEnd: Dp,
    padTop: Dp,
    padBottom: Dp,
    gap: Dp,
    onCardClick: (OwnedCard) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp))
            .background(Color(0xFFF7F1E3))
    ) {
        // shadow of the rings on the page, like the fold of a real page
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(36.dp)
                .background(
                    Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent))
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = padStart, end = padEnd, top = padTop, bottom = padBottom),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            for (row in 0 until 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (col in 0 until 2) {
                        val card = cards.getOrNull(row * 2 + col)
                        BinderSlot(
                            card = card,
                            accent = binder.trimGold,
                            cardW = cardW,
                            cardH = cardH,
                            onClick = { if (card != null) onCardClick(card) }
                        )
                    }
                }
            }
        }
        Text(
            text = "$pageNumber",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF8A7F66),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 5.dp)
        )
    }
}

@Composable
private fun BinderSlot(
    card: OwnedCard?,
    accent: Color,
    cardW: Dp,
    cardH: Dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = Modifier
            .size(cardW, cardH)
            .clip(shape)
            .background(Color(0x14000000))
            .clickable(enabled = card != null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (card != null) {
            BinderCardFace(card = card, frame = accent, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = accent.copy(alpha = 0.25f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** The real card in miniature: same frame, rarity ribbon, foil and full-art styles as everywhere else in the app. */
@Composable
private fun BinderCardFace(card: OwnedCard, frame: Color, modifier: Modifier) {
    Box(modifier = modifier.clip(RoundedCornerShape(9.dp))) {
        HolographicCardView(
            card = card,
            compact = true,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Metal rings along the left edge. They straddle the cover strip and the page. */
@Composable
private fun SpineRings(
    pageH: Dp,
    ringColor: Color,
    modifier: Modifier
) {
    Box(modifier = modifier) {
        listOf(0.17f, 0.50f, 0.83f).forEach { fraction ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(y = pageH * fraction - 8.dp)
                    .size(54.dp, 16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.95f), ringColor, Color(0xFF475569))
                        )
                    )
                    .border(1.dp, Color(0x80000000), RoundedCornerShape(8.dp))
            )
        }
    }
}

@Composable
private fun BookmarkTab(
    mark: BinderBookmark,
    selected: Boolean,
    enabled: Boolean,
    dark: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val pullOut = if (selected) 8.dp else 0.dp
    val shape = RoundedCornerShape(topEnd = 9.dp, bottomEnd = 9.dp)
    val paper = if (dark) Color(0xFF2A3142) else Color(0xFFF3ECDA)
    val ink = if (dark) Color(0xFFE5E9F2) else Color(0xFF2B2A26)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset(x = pullOut)
            .clip(shape)
            .background(if (selected) paper else paper.copy(alpha = 0.92f))
            .border(
                BorderStroke(
                    if (selected) 1.2.dp else 0.5.dp,
                    if (selected) mark.color else ink.copy(alpha = 0.18f)
                ),
                shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("binder_bookmark_${mark.key}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(if (selected) 7.dp else 4.dp)
                .background(mark.color.copy(alpha = if (enabled) 1f else 0.3f))
        )
        Text(
            text = mark.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.ExtraBold),
            color = ink.copy(alpha = if (enabled) 1f else 0.4f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .padding(start = 4.dp)
                .rotate(90f)
        )
    }
}

private object AboveCenterPositionProvider : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect,
        windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        popupContentSize: androidx.compose.ui.unit.IntSize
    ): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceIn(12, (windowSize.width - popupContentSize.width - 12).coerceAtLeast(12))
        val y = (anchorBounds.top - popupContentSize.height - 8).coerceAtLeast(12)
        return IntOffset(x, y)
    }
}

/** The pop-up of page numbers: tap one to jump straight to that page. */
@Composable
private fun PageJumpPad(
    pageCount: Int,
    current: Int,
    dark: Boolean,
    accent: Color,
    textColor: Color,
    onPick: (Int) -> Unit
) {
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(
        initialFirstVisibleItemIndex = (((current - 1).coerceAtLeast(0)) / 5 * 5 - 5).coerceAtLeast(0)
    )
    Column(
        modifier = Modifier
            .width(292.dp)
            .shadow(14.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(if (dark) Color(0xFF1B1D2B) else Color(0xFFFFFCF5))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Jump to page",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                modifier = Modifier.weight(1f)
            )
            listOf("Cover" to 0, "End" to pageCount + 1).forEach { (label, target) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                        .clickable { onPick(target) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(5),
            state = gridState,
            modifier = Modifier.heightIn(max = 236.dp)
        ) {
            items(pageCount) { index ->
                val page = index + 1
                val selected = page == current
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(3.dp)
                        .aspectRatio(1.15f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent else accent.copy(alpha = 0.12f))
                        .clickable { onPick(page) }
                ) {
                    Text(
                        text = page.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) (if (dark) Color.Black else Color.White) else textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun BinderSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    textColor: Color,
    hintColor: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(textColor.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = "Search skin or hero",
                    style = MaterialTheme.typography.bodyMedium,
                    color = hintColor
                )
            }
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = textColor),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onSearch = { focusManager.clearFocus() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .testTag("binder_search_field")
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear search",
                tint = hintColor,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}
