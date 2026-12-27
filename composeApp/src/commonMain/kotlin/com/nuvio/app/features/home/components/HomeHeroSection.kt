package com.nuvio.app.features.home.components
import com.nuvio.app.core.ui.glass.liquidTouch

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.LocalVerticalBarPadding
import com.nuvio.app.core.ui.ScreenActivityEffect
import com.nuvio.app.core.ui.appearance.LocalAppearanceSettings
import com.nuvio.app.core.ui.focusedAlignment
import com.nuvio.app.core.ui.heroStretchHeight
import com.nuvio.app.core.ui.heroStretchZoom
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.ott.NavPlayOttColors
import com.nuvio.app.core.ui.ott.NavPlayOttDimens
import com.nuvio.app.core.ui.ott.OttBrandWatermark
import com.nuvio.app.core.ui.ott.OttPrimaryButton
import com.nuvio.app.core.ui.rememberBackdropFocusState
import com.nuvio.app.core.ui.revealAlpha
import com.nuvio.app.core.ui.withVerticalBar
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.home.stableKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val HERO_BACKGROUND_PARALLAX = 0.055f
private const val HERO_CONTENT_PARALLAX = 0.18f
private const val HERO_SCROLL_PARALLAX = 0.25f
private const val HERO_SCROLL_DOWN_SCALE_MULTIPLIER = 0.0001f
private const val HERO_SCROLL_UP_SCALE_MULTIPLIER = 0.0018f
private const val HERO_SCROLL_MAX_SCALE = 1.25f
private const val HERO_SWIPE_THRESHOLD_FRACTION = 0.16f
private const val HERO_SWIPE_VELOCITY_THRESHOLD = 300f
private const val HERO_AUTO_SCROLL_INTERVAL_MS = 5_000L
private const val MOBILE_HERO_VIEWPORT_RATIO = 0.64f
private const val MOBILE_HERO_MIN_HEIGHT_DP = 400f
private const val MOBILE_HERO_MAX_HEIGHT_DP = 520f

internal data class HomeHeroLayout(
    val isTablet: Boolean,
    val heroHeight: Dp,
    val contentMaxWidth: Dp,
    val contentWidthFraction: Float,
    val contentHorizontalPadding: Dp,
    val contentVerticalPadding: Dp,
    val bottomFadeHeight: Dp,
    val logoWidthFraction: Float,
)

@Composable
fun HomeHeroSection(
    items: List<MetaPreview>,
    modifier: Modifier = Modifier,
    viewportHeight: Dp? = null,
    mobileBelowSectionHeightHint: Dp? = null,
    listState: LazyListState? = null,
    stretchPx: () -> Float = { 0f },
    showImdbRating: Boolean = true,
    showMdbListRatings: Boolean = false,
    isItemSaved: (MetaPreview) -> Boolean = { false },
    onItemClick: ((MetaPreview) -> Unit)? = null,
    onAddClick: ((MetaPreview) -> Unit)? = null,
    onDownloadClick: ((MetaPreview) -> Unit)? = null,
) {
    if (items.isEmpty()) return

    val pagerState = key(items.size) {
        rememberPagerState(
            initialPage = if (items.size > 1) {
                Int.MAX_VALUE / 2 - (Int.MAX_VALUE / 2) % items.size
            } else {
                0
            },
            pageCount = { if (items.size > 1) Int.MAX_VALUE else 1 },
        )
    }
    val coroutineScope = rememberCoroutineScope()
    val autoScrollPage = pagerState.settledPage

    LaunchedEffect(pagerState) {
        pagerState.scrollToPage(pagerState.currentPage)
    }

    ScreenActivityEffect(pagerState) { active ->
        if (!active) {
            pagerState.stopScroll(MutatePriority.PreventUserInput)
            pagerState.scrollToPage(pagerState.currentPage)
        }
    }

    ScreenActivityEffect(autoScrollPage, items.size) { active ->
        if (!active || items.size <= 1) return@ScreenActivityEffect
        delay(HERO_AUTO_SCROLL_INTERVAL_MS)
        while (pagerState.isScrollInProgress) {
            delay(100L)
        }
        val nextPage = pagerState.currentPage + 1
        pagerState.animateScrollToPage(nextPage)
    }

    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val heroAppearance = LocalAppearanceSettings.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (heroAppearance.homeHeroParallaxEnabled && heroAppearance.animationsEnabled) {
                    val itemHeight = size.height.coerceAtLeast(1f)
                    val offsetPx = when {
                        listState == null -> 0f
                        listState.firstVisibleItemIndex > 0 -> itemHeight
                        else -> listState.firstVisibleItemScrollOffset.toFloat()
                    }
                    val progress = (offsetPx / itemHeight).coerceIn(0f, 1f)
                    val intensity = heroAppearance.home3dScrollIntensity.coerceIn(0f, 1.5f)
                    translationY = -offsetPx * 0.18f * intensity
                    val s = 1f - progress * 0.07f * intensity
                    scaleX = s
                    scaleY = s
                    rotationX = progress * 6.5f * intensity
                    cameraDistance = 11f * density
                }
            },
    ) {
        val containerMaxWidth = maxWidth
        val layout = homeHeroLayout(
            maxWidthDp = maxWidth.value,
            viewportHeightDp = viewportHeight?.value,
            mobileBelowSectionHeightHintDp = mobileBelowSectionHeightHint?.value,
        )
        val density = LocalDensity.current
        val heroWidthPx = with(density) { maxWidth.toPx() }
        val heroHeightPx = with(density) { layout.heroHeight.toPx() }
        val scrollOffsetPx by remember(listState, heroHeightPx) {
            derivedStateOf {
                when {
                    listState == null -> 0f
                    listState.firstVisibleItemIndex > 0 -> heroHeightPx
                    else -> listState.firstVisibleItemScrollOffset.toFloat()
                }
            }
        }
        val currentPage = pagerState.currentPage
        val visiblePages = listOf(
            currentPage,
            (currentPage - 1).coerceAtLeast(0),
            (currentPage + 1).coerceAtMost(pagerState.pageCount - 1),
        ).distinct()
            .mapNotNull { index ->
                val pageOffset = heroPageOffset(pagerState, index)
                val visibility = (1f - abs(pageOffset)).coerceIn(0f, 1f)
                if (visibility <= 0f) null
                else HeroPageLayer(itemIndex = index % items.size, visibility = visibility, offset = pageOffset)
            }
            .sortedBy(HeroPageLayer::visibility)
        val currentItem = visiblePages.lastOrNull()?.itemIndex?.let(items::get) ?: items[currentPage % items.size]

        if (layout.isTablet) {
            // Hidden pager backing tablet gesture state cleanly
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .graphicsLayer { alpha = 0f },
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        if (!layout.isTablet) {
            // === MOBILE: CinemaOS Full-Bleed Edge-to-Edge Blackish Hero ===
            val heroHeight = layout.heroHeight.coerceIn(420.dp, 540.dp)
            val appearance = LocalAppearanceSettings.current

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
                    .background(NavPlayOttColors.Background)
                    .clipToBounds(),
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = items.size > 1,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val item = items[page % items.size]
                    val backdropUrl = item.banner ?: item.poster
                    val backdropFocus = rememberBackdropFocusState(backdropUrl)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .liquidTouch(
                                enabled = onItemClick != null,
                                maxTiltDegrees = 0f,
                                maxShiftPx = 0f,
                                showWave = false,
                            ) {
                                onItemClick?.invoke(item)
                            },
                    ) {
                        AsyncImage(
                            model = backdropUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            alignment = backdropFocus.focusedAlignment(Alignment.TopCenter),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = backdropFocus.revealAlpha
                                },
                            onSuccess = { state -> backdropFocus.onImageLoaded(state.result.image) },
                            onError = { backdropFocus.onImageFailed() },
                        )
                    }
                }

                // CinemaOS blackish vertical vignette fading seamlessly into #09090B
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to NavPlayOttColors.Background.copy(alpha = 0.42f),
                                    0.35f to Color.Transparent,
                                    0.65f to NavPlayOttColors.Background.copy(alpha = 0.68f),
                                    0.88f to NavPlayOttColors.Background.copy(alpha = 0.94f),
                                    1.0f to NavPlayOttColors.Background,
                                ),
                            ),
                        ),
                )

                val isSaved = isItemSaved(currentItem)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    var logoFailed by remember(currentItem.stableKey()) { mutableStateOf(false) }
                    val logoUrl = currentItem.logo?.takeIf { it.isNotBlank() }
                    if (logoUrl != null && !logoFailed) {
                        AsyncImage(
                            model = logoUrl,
                            contentDescription = currentItem.name,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .height(56.dp),
                            onError = { logoFailed = true },
                        )
                    } else {
                        Text(
                            text = currentItem.name,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = NavPlayOttColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val rating = currentItem.imdbRating?.takeIf { it.isNotBlank() && appearance.showRatings }
                        if (rating != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFF5C518).copy(alpha = 0.18f))
                                    .border(0.8.dp, Color(0xFFF5C518).copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "IMDb $rating",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE047),
                                    maxLines = 1,
                                )
                            }
                        }
                        val metaParts = buildList {
                            currentItem.releaseInfo?.take(4)?.takeIf { it.isNotBlank() }?.let { add(it) }
                            add(currentItem.type.replaceFirstChar { it.uppercase() })
                            currentItem.genres.take(2).filter { it.isNotBlank() }.forEach { add(it) }
                        }
                        Text(
                            text = metaParts.joinToString(" · "),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = NavPlayOttColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // CinemaOS crisp white primary Play pill
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(NavPlayOttColors.BrandBlue)
                                .liquidTouch(enabled = onItemClick != null) {
                                    onItemClick?.invoke(currentItem)
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play",
                                tint = Color(0xFF09090B),
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Play",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF09090B),
                            )
                        }

                        // Watchlist pill
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(NavPlayOttColors.Card.copy(alpha = 0.85f))
                                .border(
                                    1.dp,
                                    if (isSaved) NavPlayOttColors.BrandBlue else Color.White.copy(alpha = 0.16f),
                                    CircleShape,
                                )
                                .liquidTouch(enabled = onAddClick != null || onItemClick != null) {
                                    (onAddClick ?: onItemClick)?.invoke(currentItem)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = if (isSaved) "In Watchlist" else "Add to Watchlist",
                                tint = NavPlayOttColors.TextPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        // Info pill
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(NavPlayOttColors.Card.copy(alpha = 0.85f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .liquidTouch(enabled = onItemClick != null) {
                                    onItemClick?.invoke(currentItem)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Details",
                                tint = NavPlayOttColors.TextPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    if (items.size > 1) {
                        val visibleDots = items.size.coerceAtMost(8)
                        val activeDot = currentPage % items.size
                        Row(
                            modifier = Modifier.padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(visibleDots) { dotIndex ->
                                val isActive = (activeDot % visibleDots) == dotIndex
                                Box(
                                    modifier = Modifier
                                        .liquidTouch {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(
                                                    heroPageForItem(pagerState.currentPage, dotIndex, items.size),
                                                )
                                            }
                                        }
                                        .clip(CircleShape)
                                        .background(
                                            if (isActive) NavPlayOttColors.BrandBlue else Color.White.copy(alpha = 0.28f),
                                        )
                                        .width(if (isActive) 18.dp else 5.dp)
                                        .height(4.dp),
                                )
                            }
                        }
                    }
                }
            }
            return@BoxWithConstraints
        }

        // === TABLET / WIDE: Cinematic Edge-to-Edge Landscape Hero ===
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .homeHeroPagerGesture(
                    pagerState = pagerState,
                    itemCount = items.size,
                    coroutineScope = coroutineScope,
                )
                .heroStretchHeight(layout.heroHeight, stretchPx)
                .clipToBounds(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(layout.heroHeight)
                    .heroStretchZoom(stretchPx)
                    .clipToBounds(),
            ) {
                visiblePages.forEach { layer ->
                    key("backdrop-${layer.itemIndex}") {
                        val item = items[layer.itemIndex]
                        val backdropUrl = item.banner ?: item.poster
                        val backdropFocus = rememberBackdropFocusState(backdropUrl)
                        AsyncImage(
                            model = backdropUrl,
                            contentDescription = item.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = layer.visibility * backdropFocus.revealAlpha
                                    translationX = -layer.offset * heroWidthPx * HERO_BACKGROUND_PARALLAX
                                    translationY = heroBackgroundScrollTranslationY(scrollOffsetPx)
                                    val s = heroBackgroundScrollScale(scrollOffsetPx)
                                    scaleX = s
                                    scaleY = s
                                },
                            alignment = backdropFocus.focusedAlignment(Alignment.TopCenter),
                            contentScale = ContentScale.Crop,
                            onSuccess = { state -> backdropFocus.onImageLoaded(state.result.image) },
                            onError = { backdropFocus.onImageFailed() },
                        )
                    }
                }
            }

            OttBrandWatermark(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = statusBarTopPadding + 18.dp, end = 24.dp),
                alpha = 0.56f,
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.48f to NavPlayOttColors.Background.copy(alpha = 0.16f),
                                0.80f to NavPlayOttColors.Background.copy(alpha = 0.78f),
                                1.0f to NavPlayOttColors.Background,
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(PaddingValues(horizontal = layout.contentHorizontalPadding).withVerticalBar())
                    .padding(vertical = layout.contentVerticalPadding),
                horizontalAlignment = Alignment.Start,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(layout.contentWidthFraction)
                        .widthIn(max = layout.contentMaxWidth),
                ) {
                    val appearance = LocalAppearanceSettings.current
                    HeroContentBlock(
                        item = currentItem,
                        layout = layout,
                        showImdbRating = showImdbRating && appearance.showRatings,
                        showMdbListRatings = showMdbListRatings && appearance.showRatings,
                        onItemClick = onItemClick,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OttPrimaryButton(
                        text = "Watch Now",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { onItemClick?.invoke(currentItem) },
                        height = 46.dp,
                    )
                    if (onDownloadClick != null) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NavPlayOttColors.Elevated.copy(alpha = 0.90f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                                .liquidTouch{ onDownloadClick.invoke(currentItem) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Download",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    val isSaved = isItemSaved(currentItem)
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NavPlayOttColors.Elevated.copy(alpha = 0.90f))
                            .border(
                                0.8.dp,
                                if (isSaved) NavPlayOttColors.BrandCyan else Color.White.copy(alpha = 0.24f),
                                RoundedCornerShape(10.dp),
                            )
                            .liquidTouch{ (onAddClick ?: onItemClick)?.invoke(currentItem) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = "Watchlist",
                            tint = if (isSaved) NavPlayOttColors.BrandCyan else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

private data class HeroPageLayer(
    val itemIndex: Int,
    val visibility: Float,
    val offset: Float,
)

private fun heroPageOffset(
    pagerState: PagerState,
    page: Int,
): Float = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

internal fun heroPageForItem(currentPage: Int, itemIndex: Int, itemCount: Int): Int {
    val page = currentPage.toLong() - currentPage % itemCount + itemIndex
    return listOf(page - itemCount, page, page + itemCount)
        .filter { it in 0L until Int.MAX_VALUE.toLong() }
        .minBy { abs(it - currentPage) }
        .toInt()
}

@Composable
fun HomeHeroReservedSpace(
    modifier: Modifier = Modifier,
    viewportHeight: Dp? = null,
    mobileBelowSectionHeightHint: Dp? = null,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val layout = homeHeroLayout(
            maxWidthDp = maxWidth.value,
            viewportHeightDp = viewportHeight?.value,
            mobileBelowSectionHeightHintDp = mobileBelowSectionHeightHint?.value,
        )
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(layout.heroHeight),
        )
    }
}

@Composable
private fun HeroContentBlock(
    item: MetaPreview,
    layout: HomeHeroLayout,
    showImdbRating: Boolean,
    showMdbListRatings: Boolean,
    onItemClick: ((MetaPreview) -> Unit)?,
) {
    var logoLoadError by remember(item.type, item.id, item.logo) { mutableStateOf(false) }
    val logoUrl = item.logo?.takeIf { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        horizontalAlignment = Alignment.Start,
    ) {
        if (logoUrl != null && !logoLoadError) {
            AsyncImage(
                model = logoUrl,
                contentDescription = item.name,
                modifier = Modifier
                    .fillMaxWidth(layout.logoWidthFraction)
                    .aspectRatio(2.6f)
                    .liquidTouch(enabled = onItemClick != null) { onItemClick?.invoke(item) },
                alignment = Alignment.CenterStart,
                contentScale = ContentScale.Fit,
                onError = { logoLoadError = true },
            )
        } else {
            Text(
                text = item.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidTouch(enabled = onItemClick != null) { onItemClick?.invoke(item) },
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        HomeHeroMetaRows(
            item = item,
            isTablet = true,
            showImdbRating = showImdbRating,
            showMdbListRatings = showMdbListRatings,
        )
    }
}

internal fun homeHeroLayout(
    maxWidthDp: Float,
    viewportHeightDp: Float? = null,
    mobileBelowSectionHeightHintDp: Float? = null,
): HomeHeroLayout =
    when {
        maxWidthDp >= 1200f -> HomeHeroLayout(
            isTablet = true,
            heroHeight = (maxWidthDp * 0.42f).dp.coerceIn(360.dp, 460.dp),
            contentMaxWidth = 640.dp,
            contentWidthFraction = 0.56f,
            contentHorizontalPadding = 56.dp,
            contentVerticalPadding = 24.dp,
            bottomFadeHeight = 190.dp,
            logoWidthFraction = 0.58f,
        )
        maxWidthDp >= 840f -> HomeHeroLayout(
            isTablet = true,
            heroHeight = (maxWidthDp * 0.46f).dp.coerceIn(340.dp, 420.dp),
            contentMaxWidth = 560.dp,
            contentWidthFraction = 0.62f,
            contentHorizontalPadding = 40.dp,
            contentVerticalPadding = 22.dp,
            bottomFadeHeight = 180.dp,
            logoWidthFraction = 0.56f,
        )
        maxWidthDp >= 600f -> HomeHeroLayout(
            isTablet = true,
            heroHeight = (maxWidthDp * 0.58f).dp.coerceIn(320.dp, 380.dp),
            contentMaxWidth = 520.dp,
            contentWidthFraction = 0.72f,
            contentHorizontalPadding = 32.dp,
            contentVerticalPadding = 18.dp,
            bottomFadeHeight = 170.dp,
            logoWidthFraction = 0.54f,
        )
        else -> HomeHeroLayout(
            isTablet = false,
            heroHeight = mobileHeroHeight(
                maxWidthDp = maxWidthDp,
                viewportHeightDp = viewportHeightDp,
                mobileBelowSectionHeightHintDp = mobileBelowSectionHeightHintDp,
            ),
            contentMaxWidth = 480.dp,
            contentWidthFraction = 1f,
            contentHorizontalPadding = 16.dp,
            contentVerticalPadding = 16.dp,
            bottomFadeHeight = 200.dp,
            logoWidthFraction = 0.72f,
        )
    }

internal fun mobileHeroDeckCardHeight(heroHeight: Dp): Dp =
    (heroHeight * 0.85f).coerceIn(340.dp, 460.dp)

private fun mobileHeroHeight(
    maxWidthDp: Float,
    viewportHeightDp: Float?,
    mobileBelowSectionHeightHintDp: Float?,
): Dp {
    val viewportDrivenHeight = viewportHeightDp?.let { (it * MOBILE_HERO_VIEWPORT_RATIO).dp }
    val widthFallbackHeight = (maxWidthDp * 1.15f).dp
    val baseHeight = viewportDrivenHeight ?: widthFallbackHeight
    return baseHeight.coerceIn(MOBILE_HERO_MIN_HEIGHT_DP.dp, MOBILE_HERO_MAX_HEIGHT_DP.dp)
}

private fun heroBackgroundScrollScale(scrollOffsetPx: Float): Float {
    val scaleIncrease = if (scrollOffsetPx < 0f) {
        abs(scrollOffsetPx) * HERO_SCROLL_UP_SCALE_MULTIPLIER
    } else {
        scrollOffsetPx * HERO_SCROLL_DOWN_SCALE_MULTIPLIER
    }
    return (1f + scaleIncrease).coerceAtMost(HERO_SCROLL_MAX_SCALE)
}

private fun heroBackgroundScrollTranslationY(scrollOffsetPx: Float): Float =
    scrollOffsetPx * HERO_SCROLL_PARALLAX

private fun Modifier.homeHeroPagerGesture(
    pagerState: PagerState,
    itemCount: Int,
    coroutineScope: CoroutineScope,
): Modifier {
    if (itemCount <= 1) return this

    return pointerInput(pagerState, itemCount) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            val widthPx = size.width.toFloat().takeIf { it > 0f } ?: return@awaitEachGesture
            val velocityTracker = VelocityTracker().apply {
                addPosition(down.uptimeMillis, down.position)
            }
            val startPage = pagerState.currentPage
            var totalDx = 0f
            var totalDy = 0f
            var dragging = false

            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                velocityTracker.addPosition(change.uptimeMillis, change.position)

                if (!change.pressed) {
                    if (dragging) {
                        val targetPage = resolveHeroTargetPage(
                            startPage = startPage,
                            pageCount = pagerState.pageCount,
                            totalDx = totalDx,
                            velocityX = velocityTracker.calculateVelocity().x,
                            widthPx = widthPx,
                        )
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    }
                    break
                }

                val delta = change.position - change.previousPosition
                totalDx += delta.x
                totalDy += delta.y

                if (!dragging) {
                    val horizontalDrag =
                        abs(totalDx) > viewConfiguration.touchSlop && abs(totalDx) > abs(totalDy)
                    val verticalDrag =
                        abs(totalDy) > viewConfiguration.touchSlop && abs(totalDy) > abs(totalDx)
                    when {
                        verticalDrag -> break
                        horizontalDrag -> dragging = true
                        else -> continue
                    }
                }

                pagerState.dispatchRawDelta(-delta.x)
                change.consume()
            }
        }
    }
}

private fun resolveHeroTargetPage(
    startPage: Int,
    pageCount: Int,
    totalDx: Float,
    velocityX: Float,
    widthPx: Float,
): Int {
    val thresholdPassed = abs(totalDx) > widthPx * HERO_SWIPE_THRESHOLD_FRACTION ||
        abs(velocityX) > HERO_SWIPE_VELOCITY_THRESHOLD
    if (!thresholdPassed) return startPage

    val currentPage = startPage.coerceIn(0, pageCount - 1)
    return when {
        totalDx > 0f -> (currentPage - 1).coerceAtLeast(0)
        totalDx < 0f -> (currentPage + 1).coerceAtMost(pageCount - 1)
        else -> currentPage
    }
}
