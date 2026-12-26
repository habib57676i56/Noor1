package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.weather.WeatherSkyCondition
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Data item rendered inside the iOS 27 Liquid Glass interactive draggable bottom dock.
 */
data class Ios27DockTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Pure RTL/LTR geometric math for mapping touch coordinates to visual tabs and
 * computing optical lens magnification proximity across the Liquid Glass capsule.
 */
object Ios27LiquidGlassDockMath {
    fun visualCenterXForTab(
        tabIndex: Int,
        tabCount: Int,
        dockWidthPx: Float,
        isRtl: Boolean
    ): Float {
        if (tabCount <= 0 || dockWidthPx <= 0f) return 0f
        val safeIndex = tabIndex.coerceIn(0, tabCount - 1)
        val visualSlot = if (isRtl) (tabCount - 1 - safeIndex) else safeIndex
        val slotWidth = dockWidthPx / tabCount.toFloat()
        return (visualSlot + 0.5f) * slotWidth
    }

    fun tabIndexForPointerX(
        pointerX: Float,
        tabCount: Int,
        dockWidthPx: Float,
        isRtl: Boolean
    ): Int {
        if (tabCount <= 1 || dockWidthPx <= 0f) return 0
        val clampedX = pointerX.coerceIn(0f, (dockWidthPx - 0.001f).coerceAtLeast(0f))
        val visualSlot = ((clampedX / dockWidthPx) * tabCount).toInt().coerceIn(0, tabCount - 1)
        return if (isRtl) (tabCount - 1 - visualSlot) else visualSlot
    }

    fun clampDropletCenterX(
        pointerX: Float,
        tabCount: Int,
        dockWidthPx: Float
    ): Float {
        if (tabCount <= 0 || dockWidthPx <= 0f) return 0f
        val halfSlot = (dockWidthPx / tabCount.toFloat()) * 0.5f
        val edgeMargin = halfSlot * 0.78f
        return pointerX.coerceIn(edgeMargin, (dockWidthPx - edgeMargin).coerceAtLeast(edgeMargin))
    }

    fun lensProximity(
        tabCenterX: Float,
        dropletCenterX: Float,
        slotWidthPx: Float
    ): Float {
        if (slotWidthPx <= 0f) return 0f
        return (1f - abs(tabCenterX - dropletCenterX) / (slotWidthPx * 0.92f)).coerceIn(0f, 1f)
    }
}

/**
 * iOS 27 Photos-inspired interactive Liquid Glass bottom navigation dock.
 *
 * Interaction model:
 * - Tap any tab -> liquid glass lens springs elastically onto that tab.
 * - Press & hold anywhere on the dock (or slide horizontally) -> the crystalline refractive
 *   droplet inflates with haptic feedback, stretches dynamically with finger velocity,
 *   magnifies icons & labels underneath like convex liquid glass, and snaps smoothly to the
 *   highlighted tab on release. Fully RTL (Arabic) and LTR (English) aware.
 */
@Composable
fun Ios27LiquidGlassBottomDock(
    tabs: List<Ios27DockTabItem>,
    selectedRoute: String,
    onSelectTab: (Ios27DockTabItem) -> Unit,
    modifier: Modifier = Modifier,
    ambientSkyPhase: NoorSkyPhase = NoorSkyPhase.NIGHT,
    weatherCondition: WeatherSkyCondition = WeatherSkyCondition.CLEAR,
    isPrayerImminent: Boolean = false
) {
    if (tabs.isEmpty()) return

    val noorColors = LocalNoorColors.current
    val visualSettings = LocalNoorVisualSettings.current
    val isDark = noorColors.isDark
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val selectedIndex = remember(tabs, selectedRoute) {
        tabs.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    }

    val latestTabs by rememberUpdatedState(tabs)
    val latestIsRtl by rememberUpdatedState(isRtl)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)

    var dockWidthPx by remember { mutableFloatStateOf(0f) }
    var isDraggingLiquid by remember { mutableStateOf(false) }
    var dragCenterPx by remember { mutableFloatStateOf(0f) }
    var dragVelocityPx by remember { mutableFloatStateOf(0f) }
    var hoveredTabIndex by remember { mutableIntStateOf(selectedIndex) }
    val detentPulse = remember { Animatable(0f) }

    val restingCenterPx = remember(selectedIndex, tabs.size, dockWidthPx, isRtl) {
        Ios27LiquidGlassDockMath.visualCenterXForTab(
            tabIndex = selectedIndex,
            tabCount = tabs.size,
            dockWidthPx = dockWidthPx,
            isRtl = isRtl
        )
    }

    // Smooth elastic spring when resting/snapping; direct liquid tracking when dragging.
    // Stored as State<Float> (never delegated via `by`) so animation ticks never recompose the dock tree.
    val animatedCenterPxState = animateFloatAsState(
        targetValue = if (isDraggingLiquid) dragCenterPx else restingCenterPx,
        animationSpec = if (isDraggingLiquid) {
            spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "ios27_liquid_center_x"
    )

    // Raised convex Liquid Glass bubble bloom when held/dragged (iOS Photos magnifying pill)
    val liquidBloomState = animateFloatAsState(
        targetValue = if (isDraggingLiquid) 1f else 0f,
        animationSpec = if (isDraggingLiquid) {
            spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "ios27_liquid_bloom"
    )

    val velocityStretchState = animateFloatAsState(
        targetValue = if (isDraggingLiquid) {
            (abs(dragVelocityPx) / 24f).coerceIn(0f, 0.26f)
        } else {
            0f
        },
        animationSpec = spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMedium),
        label = "ios27_liquid_stretch"
    )

    val refractionShiftState = animateFloatAsState(
        targetValue = if (isDraggingLiquid) {
            (dragVelocityPx / 16f).coerceIn(-1f, 1f)
        } else {
            0f
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "ios27_liquid_refraction_shift"
    )

    val activeIconColor = if (isDark) GoldBright else noorColors.goldAccent
    val inactiveIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
        alpha = if (isDark) 0.80f else 0.72f
    )
    val dockTopColor = noorColors.glassDockTop
    val dockBottomColor = noorColors.glassDockBottom
    val dockBorderTop = noorColors.glassBorderTop
    val dockBorderBottom = noorColors.glassBorderBottom
    val specularTop = noorColors.glassSpecularTop
    val primaryTint = MaterialTheme.colorScheme.primary
    val iconLiftUnitPx = with(density) { 1.dp.toPx() }

    // Ultra-refined atmospheric harmony tint: the frosted dock subtly absorbs live sky & weather tone
    val rawSkyTint = when {
        weatherCondition in listOf(
            WeatherSkyCondition.RAIN,
            WeatherSkyCondition.STORM,
            WeatherSkyCondition.DRIZZLE
        ) -> if (isDark) Color(0xFF4A6B82) else Color(0xFF6B8DA3)
        weatherCondition == WeatherSkyCondition.CLOUDY || weatherCondition == WeatherSkyCondition.FOG ->
            if (isDark) Color(0xFF6C7D87) else Color(0xFF9AA8B0)
        ambientSkyPhase == NoorSkyPhase.DAWN -> if (isDark) Color(0xFFD1956A) else Color(0xFFE5AE85)
        ambientSkyPhase == NoorSkyPhase.GOLDEN_HOUR -> if (isDark) Color(0xFFCFA24A) else Color(0xFFE8C472)
        ambientSkyPhase == NoorSkyPhase.MORNING -> if (isDark) Color(0xFF5FA391) else Color(0xFF7BBAA7)
        else -> if (isDark) Color(0xFF284B78) else Color(0xFF52729C)
    }
    val skyHarmonyTint by animateColorAsState(
        targetValue = rawSkyTint,
        animationSpec = tween(durationMillis = 1000),
        label = "ios27_sky_harmony_tint"
    )

    // Calm breathing glow pulse only when the next prayer is within 15 minutes
    val imminentPulseAlpha = if (isPrayerImminent) {
        val pulseTransition = rememberInfiniteTransition(label = "prayer_imminent_dot")
        val animVal by pulseTransition.animateFloat(
            initialValue = 0.42f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "prayer_imminent_alpha"
        )
        animVal
    } else 0f

    // Outer container provides generous unclipped headroom so the raised Liquid Glass bubble floats cleanly
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(78.dp)
            .onSizeChanged { sz ->
                dockWidthPx = sz.width.toFloat()
            }
            .pointerInput(tabs.size) {
                val touchSlopPx = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat()
                    val currentTabs = latestTabs
                    if (width <= 1f || currentTabs.isEmpty()) return@awaitEachGesture

                    val downX = down.position.x
                    val initialTab = Ios27LiquidGlassDockMath.tabIndexForPointerX(
                        pointerX = downX,
                        tabCount = currentTabs.size,
                        dockWidthPx = width,
                        isRtl = latestIsRtl
                    )

                    var enteredLiquidMode = false
                    var releasedEarly = false
                    var cancelled = false
                    var lastX = downX
                    var activeTab = initialTab

                    // Phase 1: Wait up to 105ms for press-and-hold OR immediate horizontal slide
                    val waitOutcome = withTimeoutOrNull(105L) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                releasedEarly = true
                                break
                            }

                            val dxFromDown = change.position.x - downX
                            val dyFromDown = change.position.y - down.position.y
                            if (abs(dxFromDown) > touchSlopPx * 0.35f &&
                                abs(dxFromDown) >= abs(dyFromDown) * 0.75f
                            ) {
                                // Immediate horizontal glide across the Liquid Glass dock
                                enteredLiquidMode = true
                                change.consume()
                                lastX = change.position.x
                                dragCenterPx = Ios27LiquidGlassDockMath.clampDropletCenterX(
                                    pointerX = lastX,
                                    tabCount = currentTabs.size,
                                    dockWidthPx = width
                                )
                                activeTab = Ios27LiquidGlassDockMath.tabIndexForPointerX(
                                    pointerX = lastX,
                                    tabCount = currentTabs.size,
                                    dockWidthPx = width,
                                    isRtl = latestIsRtl
                                )
                                hoveredTabIndex = activeTab
                                dragVelocityPx = dxFromDown
                                isDraggingLiquid = true
                                scope.launch {
                                    detentPulse.snapTo(0.85f)
                                    detentPulse.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                break
                            }
                        }
                        true
                    }

                    // If timeout elapsed while finger is still pressed -> Press-and-Hold Liquid Glass activated!
                    if (waitOutcome == null && !releasedEarly && !enteredLiquidMode) {
                        enteredLiquidMode = true
                        dragCenterPx = Ios27LiquidGlassDockMath.clampDropletCenterX(
                            pointerX = downX,
                            tabCount = currentTabs.size,
                            dockWidthPx = width
                        )
                        activeTab = initialTab
                        hoveredTabIndex = activeTab
                        dragVelocityPx = 0f
                        isDraggingLiquid = true
                        scope.launch {
                            detentPulse.snapTo(1f)
                            detentPulse.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.46f, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }

                    // Quick tap path: release happened cleanly before hold/slide threshold
                    if (releasedEarly && !enteredLiquidMode) {
                        hoveredTabIndex = initialTab
                        if (initialTab != latestSelectedIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        latestOnSelectTab(currentTabs[initialTab])
                        return@awaitEachGesture
                    }

                    // Phase 2: Continuous real-time Liquid Glass finger tracking until lift
                    if (enteredLiquidMode) {
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                                    break
                                }

                                change.consume()
                                val currentX = change.position.x
                                val deltaX = currentX - lastX
                                lastX = currentX

                                dragVelocityPx = dragVelocityPx * 0.55f + deltaX * 0.45f
                                dragCenterPx = Ios27LiquidGlassDockMath.clampDropletCenterX(
                                    pointerX = currentX,
                                    tabCount = currentTabs.size,
                                    dockWidthPx = width
                                )

                                val nextTab = Ios27LiquidGlassDockMath.tabIndexForPointerX(
                                    pointerX = currentX,
                                    tabCount = currentTabs.size,
                                    dockWidthPx = width,
                                    isRtl = latestIsRtl
                                )
                                if (nextTab != activeTab) {
                                    activeTab = nextTab
                                    hoveredTabIndex = nextTab
                                    scope.launch {
                                        detentPulse.snapTo(0.9f)
                                        detentPulse.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        } catch (_: Throwable) {
                            cancelled = true
                        } finally {
                            isDraggingLiquid = false
                            dragVelocityPx = 0f
                            if (!cancelled && activeTab in currentTabs.indices) {
                                latestOnSelectTab(currentTabs[activeTab])
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Layer 1 & 2: Frosted Floating Glass Capsule + Raised iOS Liquid Glass Magnifying Bubble
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            val animatedCenterPx = animatedCenterPxState.value
            val liquidBloom = liquidBloomState.value.coerceIn(0f, 1.35f)
            val clampedBloom = liquidBloom.coerceIn(0f, 1f)
            val velocityStretch = velocityStretchState.value
            val refractionShift = refractionShiftState.value
            val detent = detentPulse.value.coerceIn(0f, 1.2f)
            val useRefraction = visualSettings.effectsGlassRefractionEnabled

            // Subtle physical swell & settle of the outer dock capsule when finger holds the glass bar
            val baseCapsuleInsetY = 8.dp.toPx()
            val capsuleExpandX = w * 0.008f * clampedBloom
            val capsuleExpandY = 1.8.dp.toPx() * clampedBloom
            val capsuleLeft = -capsuleExpandX
            val capsuleWidth = w + capsuleExpandX * 2f
            val capsuleTop = baseCapsuleInsetY - capsuleExpandY
            val capsuleHeight = (h - baseCapsuleInsetY * 2f) + capsuleExpandY * 2f
            val capsuleRadius = capsuleHeight * 0.5f
            val capsuleTopLeft = Offset(capsuleLeft, capsuleTop)
            val capsuleSize = Size(capsuleWidth, capsuleHeight)

            // 1. Soft floating ambient shadow halo underneath the glass capsule
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF041C16).copy(alpha = (if (isDark) 0.30f else 0.13f) + clampedBloom * 0.04f),
                        Color.Transparent
                    ),
                    startY = capsuleTop + capsuleHeight * 0.45f,
                    endY = h + 6.dp.toPx()
                ),
                topLeft = Offset(capsuleLeft + 6.dp.toPx(), capsuleTop + 5.dp.toPx()),
                size = Size(capsuleWidth - 12.dp.toPx(), capsuleHeight),
                cornerRadius = CornerRadius(capsuleRadius, capsuleRadius)
            )

            // 2. Main translucent frosted glass capsule body (gently dims on hold so the raised lens gleams)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        dockTopColor.copy(alpha = (if (isDark) 0.90f else 0.93f) - clampedBloom * 0.06f),
                        dockBottomColor.copy(alpha = (if (isDark) 0.95f else 0.97f) - clampedBloom * 0.03f)
                    ),
                    startY = capsuleTop,
                    endY = capsuleTop + capsuleHeight
                ),
                topLeft = capsuleTopLeft,
                size = capsuleSize,
                cornerRadius = CornerRadius(capsuleRadius, capsuleRadius)
            )

            // 3. Subtle atmospheric sky-harmony & frosted glass shimmer wash (never overpowering)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        skyHarmonyTint.copy(alpha = if (isDark) 0.14f else 0.11f),
                        Color.White.copy(alpha = if (isDark) 0.04f else 0.28f),
                        GoldPrimary.copy(alpha = if (isDark) 0.04f else 0.05f)
                    ),
                    start = Offset(capsuleLeft, capsuleTop),
                    end = Offset(capsuleLeft + capsuleWidth, capsuleTop + capsuleHeight)
                ),
                topLeft = capsuleTopLeft,
                size = capsuleSize,
                cornerRadius = CornerRadius(capsuleRadius, capsuleRadius)
            )

            // 4. Crisp beveled glass outer border + delicate inner concave rim hairline
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        lerp(dockBorderTop, skyHarmonyTint, 0.28f).copy(alpha = (if (isDark) 0.56f else 0.88f) + clampedBloom * 0.10f),
                        GoldPrimary.copy(alpha = if (isDark) 0.26f else 0.24f),
                        dockBorderBottom.copy(alpha = if (isDark) 0.30f else 0.46f)
                    ),
                    start = Offset(capsuleLeft, capsuleTop),
                    end = Offset(capsuleLeft + capsuleWidth, capsuleTop + capsuleHeight)
                ),
                topLeft = capsuleTopLeft,
                size = capsuleSize,
                cornerRadius = CornerRadius(capsuleRadius, capsuleRadius),
                style = Stroke(width = 1.15.dp.toPx())
            )
            drawRoundRect(
                color = Color.White.copy(alpha = if (isDark) 0.07f else 0.32f),
                topLeft = Offset(capsuleLeft + 1.4.dp.toPx(), capsuleTop + 1.4.dp.toPx()),
                size = Size(capsuleWidth - 2.8.dp.toPx(), capsuleHeight - 2.8.dp.toPx()),
                cornerRadius = CornerRadius((capsuleRadius - 1.4.dp.toPx()).coerceAtLeast(0f)),
                style = Stroke(width = 0.65.dp.toPx())
            )

            // 5. Top specular glass reflection hairline across the capsule (blended softly with live sky)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        lerp(specularTop, skyHarmonyTint, 0.22f).copy(alpha = if (isDark) 0.54f else 0.84f),
                        Color.Transparent
                    ),
                    startX = capsuleLeft + capsuleWidth * 0.10f,
                    endX = capsuleLeft + capsuleWidth * 0.90f
                ),
                start = Offset(capsuleLeft + capsuleWidth * 0.10f, capsuleTop + 1.35.dp.toPx()),
                end = Offset(capsuleLeft + capsuleWidth * 0.90f, capsuleTop + 1.35.dp.toPx()),
                strokeWidth = 1.3.dp.toPx(),
                cap = StrokeCap.Round
            )

            // 6. MOVING iOS PHOTOS-STYLE RAISED LIQUID GLASS MAGNIFYING DROPLET
            val slotW = w / tabs.size.toFloat()
            val centerX = if (animatedCenterPx > 0f) {
                animatedCenterPx
            } else {
                Ios27LiquidGlassDockMath.visualCenterXForTab(
                    tabIndex = selectedIndex,
                    tabCount = tabs.size,
                    dockWidthPx = w,
                    isRtl = isRtl
                )
            }
            val centerY = h * 0.5f

            val baseLensW = (slotW * 0.88f).coerceAtLeast(56.dp.toPx())
            val baseLensH = (h - baseCapsuleInsetY * 2f) - 10.dp.toPx()

            // Authentic constant-area jelly stretch: inflates cleanly above & below the capsule when held
            val stretchFactor = velocityStretch * 0.48f
            val lensW = baseLensW * (1f + stretchFactor + liquidBloom * 0.22f + detent * 0.07f)
            val lensH = (baseLensH + 15.dp.toPx() * liquidBloom + 2.5.dp.toPx() * detent) *
                (1f - velocityStretch * 0.14f)
            val lensRadius = lensH * 0.5f
            val horizontalEdgeAllowance = 6.dp.toPx() * clampedBloom
            val lensLeft = (centerX - lensW * 0.5f).coerceIn(
                -horizontalEdgeAllowance + 2.dp.toPx(),
                (w - lensW + horizontalEdgeAllowance - 2.dp.toPx()).coerceAtLeast(-horizontalEdgeAllowance + 2.dp.toPx())
            )
            val lensTop = centerY - lensH * 0.5f
            val lensSize = Size(lensW, lensH)
            val lensCorner = CornerRadius(lensRadius, lensRadius)

            // 6a. Dual-layer floating drop shadow cast beneath the raised glass bubble on hold
            if (clampedBloom > 0.02f) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = (if (isDark) 0.42f else 0.18f) * clampedBloom),
                    topLeft = Offset(lensLeft + 1.dp.toPx(), lensTop + 4.5.dp.toPx() * clampedBloom),
                    size = Size(lensW - 2.dp.toPx(), lensH),
                    cornerRadius = lensCorner
                )
                drawRoundRect(
                    color = Color(0xFF0A241D).copy(alpha = (if (isDark) 0.24f else 0.09f) * clampedBloom),
                    topLeft = Offset(lensLeft - 2.dp.toPx(), lensTop + 2.dp.toPx() * clampedBloom),
                    size = Size(lensW + 4.dp.toPx(), lensH + 3.dp.toPx() * clampedBloom),
                    cornerRadius = CornerRadius(lensRadius + 2.dp.toPx(), lensRadius + 2.dp.toPx())
                )
            }

            // 6b. Ultra-clear convex glass body — transparent center for sharp magnification, luminous rim wash
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.09f + clampedBloom * 0.04f),
                            primaryTint.copy(alpha = 0.20f - clampedBloom * 0.06f),
                            Color.White.copy(alpha = 0.12f + clampedBloom * 0.12f),
                            GoldBright.copy(alpha = 0.14f + clampedBloom * 0.10f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.58f - clampedBloom * 0.20f),
                            Color.White.copy(alpha = 0.42f - clampedBloom * 0.08f),
                            Color(0xFFEAF7F3).copy(alpha = 0.46f + clampedBloom * 0.14f),
                            GoldPrimary.copy(alpha = 0.16f + clampedBloom * 0.08f)
                        )
                    },
                    center = Offset(
                        lensLeft + lensW * (0.5f + if (useRefraction) refractionShift * 0.16f else 0f),
                        lensTop + lensH * (0.36f - clampedBloom * 0.04f)
                    ),
                    radius = lensW * (0.72f + clampedBloom * 0.12f)
                ),
                topLeft = Offset(lensLeft, lensTop),
                size = lensSize,
                cornerRadius = lensCorner
            )

            // 6c. Whisper-thin optical dispersion rim (pure bent pearl-ice vs warm champagne — refined, never rainbow/tacky)
            if (useRefraction && clampedBloom > 0.03f) {
                val prismShift = refractionShift * 1.8.dp.toPx()
                val prismAlpha = (if (isDark) 0.28f else 0.24f) * clampedBloom
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFC2EEFA).copy(alpha = prismAlpha),
                            Color.Transparent,
                            Color.Transparent,
                            Color(0xFFFFE1BA).copy(alpha = prismAlpha * 0.92f)
                        ),
                        startX = lensLeft,
                        endX = lensLeft + lensW
                    ),
                    topLeft = Offset(lensLeft + prismShift * 0.30f, lensTop),
                    size = lensSize,
                    cornerRadius = lensCorner,
                    style = Stroke(width = 1.45.dp.toPx() * clampedBloom)
                )
            }

            // 6d. Top curved meniscus glare highlight (slides dynamically with finger velocity)
            val glareShiftX = if (useRefraction) refractionShift * lensW * 0.07f else 0f
            val glareW = lensW * (0.64f + clampedBloom * 0.08f)
            val glareH = lensH * (0.30f + clampedBloom * 0.04f)
            val glareLeft = (lensLeft + (lensW - glareW) * 0.5f + glareShiftX).coerceIn(
                lensLeft + 5.dp.toPx(),
                (lensLeft + lensW - glareW - 5.dp.toPx()).coerceAtLeast(lensLeft + 5.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (if (isDark) 0.36f else 0.84f) + clampedBloom * 0.16f),
                        Color.White.copy(alpha = 0.0f)
                    ),
                    startY = lensTop + 1.8.dp.toPx(),
                    endY = lensTop + 1.8.dp.toPx() + glareH
                ),
                topLeft = Offset(glareLeft, lensTop + 1.8.dp.toPx()),
                size = Size(glareW, glareH),
                cornerRadius = CornerRadius(glareH * 0.5f, glareH * 0.5f)
            )

            // 6e. Delicate lower internal caustic reflection arc (sells real convex glass thickness)
            val bottomArcMargin = lensW * 0.22f
            val bottomArcY = lensTop + lensH - 2.6.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = (if (isDark) 0.28f else 0.65f) + clampedBloom * 0.24f),
                        GoldBright.copy(alpha = (if (isDark) 0.20f else 0.24f) + clampedBloom * 0.22f),
                        Color.Transparent
                    ),
                    startX = lensLeft + bottomArcMargin,
                    endX = lensLeft + lensW - bottomArcMargin
                ),
                start = Offset(lensLeft + bottomArcMargin, bottomArcY),
                end = Offset(lensLeft + lensW - bottomArcMargin, bottomArcY),
                strokeWidth = (1.2.dp.toPx() + 0.9.dp.toPx() * clampedBloom),
                cap = StrokeCap.Round
            )

            // 6f. Crisp beveled crystal outer rim stroke
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (if (isDark) 0.60f else 0.92f) + clampedBloom * 0.08f),
                        GoldBright.copy(alpha = 0.42f + clampedBloom * 0.22f),
                        Color.White.copy(alpha = (if (isDark) 0.34f else 0.72f) + clampedBloom * 0.16f)
                    ),
                    start = Offset(lensLeft, lensTop),
                    end = Offset(lensLeft + lensW, lensTop + lensH)
                ),
                topLeft = Offset(lensLeft, lensTop),
                size = lensSize,
                cornerRadius = lensCorner,
                style = Stroke(width = 1.25.dp.toPx() + clampedBloom * 0.55.dp.toPx())
            )
        }

        // Layer 3: Tab Icons & Labels with real-time convex optical lens magnification
        val slotWidthPx = if (dockWidthPx > 0f) dockWidthPx / tabs.size.toFloat() else 0f

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = if (isDraggingLiquid) hoveredTabIndex == index else selectedIndex == index
                val tabCenterX = remember(index, tabs.size, dockWidthPx, isRtl) {
                    Ios27LiquidGlassDockMath.visualCenterXForTab(
                        tabIndex = index,
                        tabCount = tabs.size,
                        dockWidthPx = dockWidthPx,
                        isRtl = isRtl
                    )
                }
                val proximityFraction by remember(
                    tabCenterX,
                    slotWidthPx,
                    restingCenterPx,
                    isSelected
                ) {
                    derivedStateOf {
                        val currentDropletCenter = if (animatedCenterPxState.value > 0f) {
                            animatedCenterPxState.value
                        } else {
                            restingCenterPx
                        }
                        if (slotWidthPx > 0f) {
                            Ios27LiquidGlassDockMath.lensProximity(
                                tabCenterX = tabCenterX,
                                dropletCenterX = currentDropletCenter,
                                slotWidthPx = slotWidthPx
                            )
                        } else {
                            if (isSelected) 1f else 0f
                        }
                    }
                }
                val isHighlighted = proximityFraction > 0.52f
                val tintColor = lerp(inactiveIconColor, activeIconColor, proximityFraction)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag(tab.testTag)
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = selectedIndex == index
                            contentDescription = tab.label
                            onClick {
                                onSelectTab(tab)
                                true
                            }
                        }
                        .graphicsLayer {
                            val currentDropletCenter = if (animatedCenterPxState.value > 0f) {
                                animatedCenterPxState.value
                            } else {
                                restingCenterPx
                            }
                            val proximity = if (slotWidthPx > 0f) {
                                Ios27LiquidGlassDockMath.lensProximity(
                                    tabCenterX = tabCenterX,
                                    dropletCenterX = currentDropletCenter,
                                    slotWidthPx = slotWidthPx
                                )
                            } else {
                                if (isSelected) 1f else 0f
                            }
                            val bloom = liquidBloomState.value.coerceIn(0f, 1.3f)
                            val detent = detentPulse.value.coerceIn(0f, 1.2f)
                            val scale = 1f + 0.10f * proximity + 0.17f * bloom * proximity + 0.05f * detent * proximity
                            scaleX = scale
                            scaleY = scale
                            translationY = -((1.4f * proximity + 2.6f * bloom * proximity) * iconLiftUnitPx)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Icon(
                            imageVector = if (isHighlighted) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = null,
                            tint = tintColor,
                            modifier = Modifier.size(23.dp)
                        )
                        if (isPrayerImminent && tab.route == "prayers") {
                            Box(
                                modifier = Modifier
                                    .offset(x = 3.dp, y = (-1).dp)
                                    .size(5.dp)
                                    .alpha(imminentPulseAlpha)
                                    .background(GoldBright, CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = tintColor,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            lineHeight = 13.sp
                        ),
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
