package com.example.ui.admin

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.cloud.UserAccountDoc
import com.example.domain.astronomy.CosmicEarthGlobeEngine
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Interactive native real-tile Satellite & Street Map for Super Admin.
 * Supports pinch/drag pan & zoom (Z2..Z18), multi-provider fallback, golden great-circle arcs
 * to Makkah, and direct tap-to-select on every user location pin.
 */
@Composable
fun AdminRealSatelliteMapViewport(
    markers: List<AdminGeoMarker>,
    selectedMarker: AdminGeoMarker?,
    centerLat: Double,
    centerLon: Double,
    zoomLevel: Double,
    layer: AdminMapTileLayer,
    viewportHeight: Dp,
    onViewportChange: (Double, Double, Double) -> Unit,
    onCycleLayer: () -> Unit,
    onSelectMarker: (AdminGeoMarker) -> Unit,
    onFocusMakkah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val scope = rememberCoroutineScope()
    var canvasSize by remember { mutableStateOf(IntSize(900, 700)) }
    val loadedTiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val inFlightKeys = remember { mutableSetOf<String>() }
    var loadedCount by remember { mutableIntStateOf(0) }
    var failedCount by remember { mutableIntStateOf(0) }
    var retryNonce by remember { mutableIntStateOf(0) }

    val intZoom = floor(zoomLevel).toInt().coerceIn(2, 18)
    val scaleFactor = 2.0.pow(zoomLevel - intZoom)
    val renderedTilePx = 256.0 * scaleFactor
    val maxTiles = 1 shl intZoom

    val centerWorldX = AdminMercatorMath.lonToWorldX(centerLon, zoomLevel)
    val centerWorldY = AdminMercatorMath.latToWorldY(centerLat, zoomLevel)

    val halfW = (canvasSize.width / 2.0).coerceAtLeast(150.0)
    val halfH = (canvasSize.height / 2.0).coerceAtLeast(150.0)
    val minTileX = floor((centerWorldX - halfW) / renderedTilePx).toInt()
    val maxTileX = ceil((centerWorldX + halfW) / renderedTilePx).toInt()
    val minTileY = floor((centerWorldY - halfH) / renderedTilePx).toInt().coerceIn(0, maxTiles - 1)
    val maxTileY = ceil((centerWorldY + halfH) / renderedTilePx).toInt().coerceIn(0, maxTiles - 1)

    LaunchedEffect(layer, intZoom, minTileX, maxTileX, minTileY, maxTileY, retryNonce) {
        val toFetch = mutableListOf<Triple<Int, Int, Int>>()
        val baseZ = (intZoom - 2).coerceAtLeast(2)
        if (baseZ < intZoom) {
            val (bx, by) = AdminMercatorMath.tileXY(centerLat, centerLon, baseZ)
            val bMax = 1 shl baseZ
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val tx = ((bx + dx) % bMax + bMax) % bMax
                    val ty = (by + dy).coerceIn(0, bMax - 1)
                    toFetch += Triple(baseZ, tx, ty)
                }
            }
        }
        for (ty in minTileY..maxTileY) {
            for (txRaw in minTileX..maxTileX) {
                val tx = ((txRaw % maxTiles) + maxTiles) % maxTiles
                toFetch += Triple(intZoom, tx, ty)
            }
        }

        toFetch.distinct().forEach { (z, tx, ty) ->
            val key = "${layer.id}/$z/$tx/$ty"
            val cached = AdminMapTileFetcher.getCached(key)
            if (cached != null) {
                if (loadedTiles[key] == null) {
                    loadedTiles[key] = cached
                    loadedCount++
                }
            } else if (inFlightKeys.add(key)) {
                scope.launch {
                    try {
                        val img = AdminMapTileFetcher.fetchTile(layer, z, tx, ty)
                        if (img != null) {
                            loadedTiles[key] = img
                            loadedCount++
                            if (loadedTiles.size > 160) {
                                val oldest = loadedTiles.keys.firstOrNull { !it.startsWith("${layer.id}/$intZoom/") }
                                if (oldest != null) loadedTiles.remove(oldest)
                            }
                        } else {
                            failedCount++
                        }
                    } finally {
                        inFlightKeys.remove(key)
                    }
                }
            }
        }
    }

    val geodesicForSelected = remember(selectedMarker?.id) {
        selectedMarker?.let {
            if (it.distanceToKaabaKm > 15.0) {
                CosmicEarthGlobeEngine.computeGeodesicToKaaba(it.latDeg, it.lonDeg, steps = 40)
            } else emptyList()
        }.orEmpty()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(viewportHeight)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF051829))
            .border(1.1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(centerLat, centerLon, zoomLevel) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newZoom = (zoomLevel + ln(zoom.toDouble().coerceIn(0.5, 2.0)) / ln(2.0)).coerceIn(2.0, 18.0)
                    val wx = AdminMercatorMath.lonToWorldX(centerLon, newZoom) - pan.x
                    val wy = AdminMercatorMath.latToWorldY(centerLat, newZoom) - pan.y
                    val newLon = AdminMercatorMath.worldXToLon(wx, newZoom)
                    val newLat = AdminMercatorMath.worldYToLat(wy, newZoom)
                    onViewportChange(newLat, newLon, newZoom)
                }
            }
            .pointerInput(markers, centerLat, centerLon, zoomLevel, canvasSize) {
                detectTapGestures { tapOffset ->
                    val cx = canvasSize.width / 2.0
                    val cy = canvasSize.height / 2.0
                    val worldW = AdminMercatorMath.TILE_SIZE * 2.0.pow(zoomLevel)
                    val cwx = AdminMercatorMath.lonToWorldX(centerLon, zoomLevel)
                    val cwy = AdminMercatorMath.latToWorldY(centerLat, zoomLevel)
                    val hitRadiusPx = 42.dp.toPx()

                    val hit = markers.minByOrNull { m ->
                        var dx = AdminMercatorMath.lonToWorldX(m.lonDeg, zoomLevel) - cwx
                        if (dx > worldW / 2.0) dx -= worldW
                        if (dx < -worldW / 2.0) dx += worldW
                        val sx = (cx + dx).toFloat()
                        val sy = (cy + (AdminMercatorMath.latToWorldY(m.latDeg, zoomLevel) - cwy)).toFloat()
                        hypot(tapOffset.x - sx, tapOffset.y - sy)
                    }
                    if (hit != null) {
                        var dx = AdminMercatorMath.lonToWorldX(hit.lonDeg, zoomLevel) - cwx
                        if (dx > worldW / 2.0) dx -= worldW
                        if (dx < -worldW / 2.0) dx += worldW
                        val sx = (cx + dx).toFloat()
                        val sy = (cy + (AdminMercatorMath.latToWorldY(hit.latDeg, zoomLevel) - cwy)).toFloat()
                        if (hypot(tapOffset.x - sx, tapOffset.y - sy) <= hitRadiusPx) {
                            onSelectMarker(hit)
                        }
                    }
                }
            }
            .testTag("admin_real_satellite_map")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2.0
            val cy = h / 2.0
            val worldW = AdminMercatorMath.TILE_SIZE * 2.0.pow(zoomLevel)

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2A48), Color(0xFF041425)),
                    center = Offset(w / 2f, h / 2f),
                    radius = w.coerceAtLeast(h)
                )
            )

            // Real streamed map tiles with parent fallback so zooming never blanks out
            for (ty in minTileY..maxTileY) {
                for (txRaw in minTileX..maxTileX) {
                    val tx = ((txRaw % maxTiles) + maxTiles) % maxTiles
                    val dstLeft = (cx + (txRaw * renderedTilePx - centerWorldX)).roundToInt()
                    val dstTop = (cy + (ty * renderedTilePx - centerWorldY)).roundToInt()
                    val dstSize = ceil(renderedTilePx).toInt() + 1

                    val key = "${layer.id}/$intZoom/$tx/$ty"
                    val tileBmp = loadedTiles[key] ?: AdminMapTileFetcher.getCached(key)
                    if (tileBmp != null) {
                        drawImage(
                            image = tileBmp,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(dstSize, dstSize)
                        )
                    } else {
                        var drewParent = false
                        for (dz in 1..3) {
                            val pz = intZoom - dz
                            if (pz < 2) break
                            val shift = 1 shl dz
                            val px = tx / shift
                            val py = ty / shift
                            val pKey = "${layer.id}/$pz/$px/$py"
                            val pBmp = loadedTiles[pKey] ?: AdminMapTileFetcher.getCached(pKey)
                            if (pBmp != null) {
                                val subW = pBmp.width / shift
                                val subH = pBmp.height / shift
                                drawImage(
                                    image = pBmp,
                                    srcOffset = IntOffset((tx % shift) * subW, (ty % shift) * subH),
                                    srcSize = IntSize(subW.coerceAtLeast(1), subH.coerceAtLeast(1)),
                                    dstOffset = IntOffset(dstLeft, dstTop),
                                    dstSize = IntSize(dstSize, dstSize)
                                )
                                drewParent = true
                                break
                            }
                        }
                        if (!drewParent) {
                            drawRect(
                                color = Color(0xFF1E3A5F).copy(alpha = 0.25f),
                                topLeft = Offset(dstLeft.toFloat(), dstTop.toFloat()),
                                size = Size(dstSize.toFloat(), dstSize.toFloat()),
                                style = Stroke(width = 0.8f)
                            )
                        }
                    }
                }
            }

            fun toScreen(lat: Double, lon: Double): Offset {
                var dx = AdminMercatorMath.lonToWorldX(lon, zoomLevel) - centerWorldX
                if (dx > worldW / 2.0) dx -= worldW
                if (dx < -worldW / 2.0) dx += worldW
                return Offset(
                    (cx + dx).toFloat(),
                    (cy + (AdminMercatorMath.latToWorldY(lat, zoomLevel) - centerWorldY)).toFloat()
                )
            }

            // Golden great-circle arc from selected marker to Makkah
            if (geodesicForSelected.size >= 2) {
                val path = Path()
                geodesicForSelected.forEachIndexed { idx, pt ->
                    val off = toScreen(pt.latDeg, pt.lonDeg)
                    if (idx == 0) path.moveTo(off.x, off.y) else path.lineTo(off.x, off.y)
                }
                drawPath(
                    path = path,
                    color = AdminPalette.GoldLuxe.copy(alpha = 0.35f),
                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = AdminPalette.GoldLuxe,
                    style = Stroke(
                        width = 3f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
            }

            // Makkah Kaaba golden anchor beacon
            val kaabaOff = toScreen(CosmicEarthGlobeEngine.KAABA_LAT, CosmicEarthGlobeEngine.KAABA_LON)
            if (kaabaOff.x in -50f..(w + 50f) && kaabaOff.y in -50f..(h + 50f)) {
                drawCircle(AdminPalette.GoldLuxe.copy(alpha = 0.30f), radius = 16.dp.toPx(), center = kaabaOff)
                drawCircle(AdminPalette.GoldLuxe, radius = 7.dp.toPx(), center = kaabaOff)
                drawRect(
                    color = Color(0xFF0A0A0A),
                    topLeft = Offset(kaabaOff.x - 4.dp.toPx(), kaabaOff.y - 4.dp.toPx()),
                    size = Size(8.dp.toPx(), 8.dp.toPx())
                )
            }

            // Real user location markers
            markers.forEach { marker ->
                val off = toScreen(marker.latDeg, marker.lonDeg)
                if (off.x in -40f..(w + 40f) && off.y in -40f..(h + 40f)) {
                    val isSel = selectedMarker?.id == marker.id
                    val dotColor = when {
                        isSel -> AdminPalette.AccentCyan
                        marker.isDefaultFallback -> AdminPalette.AccentAmber
                        else -> AdminPalette.AccentEmerald
                    }
                    val outerR = if (isSel) 15.dp.toPx() else 10.dp.toPx()
                    val innerR = if (isSel) 6.5.dp.toPx() else 5.dp.toPx()

                    drawCircle(dotColor.copy(alpha = if (isSel) 0.42f else 0.28f), radius = outerR, center = off)
                    drawCircle(Color(0xFF041425), radius = innerR + 1.8.dp.toPx(), center = off)
                    drawCircle(dotColor, radius = innerR, center = off)
                    if (isSel) {
                        drawCircle(Color.White, radius = 2.4.dp.toPx(), center = off)
                    }
                }
            }

            // Subtle precision center crosshair
            val crosshairLen = 6.dp.toPx()
            val cOff = Offset(w / 2f, h / 2f)
            drawLine(Color.White.copy(alpha = 0.35f), Offset(cOff.x - crosshairLen, cOff.y), Offset(cOff.x + crosshairLen, cOff.y), 1.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.35f), Offset(cOff.x, cOff.y - crosshairLen), Offset(cOff.x, cOff.y + crosshairLen), 1.dp.toPx())
        }

        // Top HUD: Zoom readout & Layer switcher
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC041529))
                    .border(0.9.dp, AdminPalette.GoldLuxe.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.SatelliteAlt, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Z${String.format(Locale.US, "%.1f", zoomLevel)} · ${markers.sumOf { it.count }}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC041529))
                    .border(0.9.dp, AdminPalette.AccentEmerald.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleLayer)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("admin_map_cycle_layer_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Layers, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = L10n.pick(lang, layer.labelAr, layer.labelEn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.GoldLuxe
                    )
                }
            }
        }

        // Right-side map controls (all 48.dp touch targets)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AdminMapIconControl(Icons.Rounded.Add, "Zoom In") {
                onViewportChange(centerLat, centerLon, (zoomLevel + 1.3).coerceAtMost(18.0))
            }
            AdminMapIconControl(Icons.Rounded.Remove, "Zoom Out") {
                onViewportChange(centerLat, centerLon, (zoomLevel - 1.3).coerceAtLeast(2.0))
            }
            AdminMapIconControl(Icons.Rounded.MyLocation, "Focus Makkah", onFocusMakkah)
            AdminMapIconControl(Icons.Rounded.Refresh, "Reload Tiles") { retryNonce++ }
        }

        // Bottom coordinates + loading / offline indicator
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xC8041529))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "%.4f°, %.4f°", centerLat, centerLon),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF93C5FD)
                )
            }
            when {
                loadedCount == 0 && failedCount == 0 -> {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xC8041529))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp, color = AdminPalette.GoldLuxe)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = L10n.pick(lang, "جاري تحميل الخريطة...", "Loading tiles..."),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.GoldLuxe
                        )
                    }
                }
                loadedCount == 0 && failedCount > 0 -> {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xCC5A1212))
                            .clickable { retryNonce++ }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = L10n.pick(lang, "بلا إنترنت · إعادة المحاولة", "Offline · Retry"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xC8041529))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = L10n.pick(lang, "اضغط على أي نقطة للتفاصيل", "Tap any pin to inspect"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Real Interactive 3D Rotating Earth Globe with continent coastlines, ocean gradient,
 * live solar Day/Night terminator, golden arcs to Makkah, and exact user pins.
 */
@Composable
fun AdminReal3DEarthSphereViewport(
    markers: List<AdminGeoMarker>,
    selectedMarker: AdminGeoMarker?,
    camLat: Double,
    camLon: Double,
    viewportHeight: Dp,
    onCameraChange: (Double, Double) -> Unit,
    onSelectMarker: (AdminGeoMarker) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var autoRotate by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(autoRotate, camLat, camLon) {
        while (isActive && autoRotate) {
            delay(45L)
            onCameraChange(camLat, ((camLon + 0.40 + 180.0) % 360.0) - 180.0)
        }
    }
    LaunchedEffect(Unit) {
        while (isActive) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val subsolar = remember(nowMillis) { CosmicEarthGlobeEngine.computeSubsolarPoint(nowMillis) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(viewportHeight)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.radialGradient(listOf(Color(0xFF0A2447), Color(0xFF030B1A), Color(0xFF01040C)))
            )
            .border(1.1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .pointerInput(camLat, camLon) {
                detectDragGestures(
                    onDragStart = { autoRotate = false },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val nextLon = ((camLon - dragAmount.x * 0.40 + 540.0) % 360.0) - 180.0
                        val nextLat = (camLat + dragAmount.y * 0.35).coerceIn(-75.0, 75.0)
                        onCameraChange(nextLat, nextLon)
                    }
                )
            }
            .testTag("admin_real_3d_globe")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = size.minDimension * 0.41f

            // Atmospheric glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x5038BDF8), Color(0x201D4ED8), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius * 1.24f
                ),
                radius = radius * 1.24f,
                center = Offset(cx, cy)
            )

            // Ocean sphere shading
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1D6FB8), Color(0xFF0E417A), Color(0xFF051C3D)),
                    center = Offset(cx - radius * 0.25f, cy - radius * 0.25f),
                    radius = radius * 1.35f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Graticule lines
            for (lat in -60..60 step 30) {
                val p = Path()
                var started = false
                for (lon in -180..180 step 6) {
                    val proj = CosmicEarthGlobeEngine.projectOrthographic(lat.toDouble(), lon.toDouble(), camLat, camLon)
                    if (proj.isVisible) {
                        val sx = cx + proj.x * radius
                        val sy = cy + proj.y * radius
                        if (!started) { p.moveTo(sx, sy); started = true } else p.lineTo(sx, sy)
                    } else started = false
                }
                drawPath(p, Color(0xFF93C5FD).copy(alpha = 0.16f), style = Stroke(width = 1f))
            }
            for (lon in -150..180 step 30) {
                val p = Path()
                var started = false
                for (lat in -84..84 step 6) {
                    val proj = CosmicEarthGlobeEngine.projectOrthographic(lat.toDouble(), lon.toDouble(), camLat, camLon)
                    if (proj.isVisible) {
                        val sx = cx + proj.x * radius
                        val sy = cy + proj.y * radius
                        if (!started) { p.moveTo(sx, sy); started = true } else p.lineTo(sx, sy)
                    } else started = false
                }
                drawPath(p, Color(0xFF93C5FD).copy(alpha = 0.16f), style = Stroke(width = 1f))
            }

            // Real continent outlines
            AdminWorldContinents.polygons.forEach { poly ->
                val p = Path()
                var started = false
                var vis = 0
                poly.forEach { (lat, lon) ->
                    val proj = CosmicEarthGlobeEngine.projectOrthographic(lat, lon, camLat, camLon)
                    if (proj.z >= -0.05f) {
                        vis++
                        val sx = cx + proj.x * radius
                        val sy = cy + proj.y * radius
                        if (!started) { p.moveTo(sx, sy); started = true } else p.lineTo(sx, sy)
                    } else started = false
                }
                if (vis >= 3) {
                    drawPath(p, Color(0xFF1F7A5A).copy(alpha = 0.78f))
                    drawPath(p, Color(0xFF6EE7B7).copy(alpha = 0.85f), style = Stroke(width = 1.4f))
                }
            }

            // Real solar Day/Night terminator overlay
            for (lat in -75..75 step 10) {
                for (lon in -175..175 step 10) {
                    if (!CosmicEarthGlobeEngine.isPointInDaylight(lat.toDouble(), lon.toDouble(), subsolar)) {
                        val proj = CosmicEarthGlobeEngine.projectOrthographic(lat.toDouble(), lon.toDouble(), camLat, camLon)
                        if (proj.isVisible) {
                            drawCircle(
                                color = Color(0x46020817),
                                radius = radius * 0.082f,
                                center = Offset(cx + proj.x * radius, cy + proj.y * radius)
                            )
                        }
                    }
                }
            }

            // Great-circle golden arcs from each user marker to Makkah
            markers.forEach { marker ->
                if (marker.distanceToKaabaKm > 15.0) {
                    val arc = CosmicEarthGlobeEngine.computeGeodesicToKaaba(marker.latDeg, marker.lonDeg, steps = 28)
                    val path = Path()
                    var started = false
                    arc.forEach { pt ->
                        val proj = CosmicEarthGlobeEngine.projectOrthographic(pt.latDeg, pt.lonDeg, camLat, camLon)
                        if (proj.isVisible) {
                            val sx = cx + proj.x * radius
                            val sy = cy + proj.y * radius
                            if (!started) { path.moveTo(sx, sy); started = true } else path.lineTo(sx, sy)
                        } else started = false
                    }
                    val isSel = selectedMarker?.id == marker.id
                    drawPath(
                        path,
                        AdminPalette.GoldLuxe.copy(alpha = if (isSel) 0.90f else 0.42f),
                        style = Stroke(width = if (isSel) 2.6f else 1.4f, cap = StrokeCap.Round)
                    )
                }
            }

            // Makkah Kaaba golden hub
            val mProj = CosmicEarthGlobeEngine.projectOrthographic(
                CosmicEarthGlobeEngine.KAABA_LAT,
                CosmicEarthGlobeEngine.KAABA_LON,
                camLat,
                camLon
            )
            if (mProj.isVisible) {
                val mOff = Offset(cx + mProj.x * radius, cy + mProj.y * radius)
                drawCircle(AdminPalette.GoldLuxe.copy(alpha = 0.36f), radius = 12.dp.toPx(), center = mOff)
                drawCircle(AdminPalette.GoldLuxe, radius = 5.dp.toPx(), center = mOff)
            }

            // Real user markers
            markers.forEach { marker ->
                val proj = CosmicEarthGlobeEngine.projectOrthographic(marker.latDeg, marker.lonDeg, camLat, camLon)
                if (proj.isVisible) {
                    val off = Offset(cx + proj.x * radius, cy + proj.y * radius)
                    val isSel = selectedMarker?.id == marker.id
                    val dotColor = when {
                        isSel -> AdminPalette.AccentCyan
                        marker.isDefaultFallback -> AdminPalette.AccentAmber
                        else -> AdminPalette.AccentEmerald
                    }
                    drawCircle(dotColor.copy(alpha = if (isSel) 0.45f else 0.30f), radius = if (isSel) 11.dp.toPx() else 7.dp.toPx(), center = off)
                    drawCircle(dotColor, radius = if (isSel) 4.6.dp.toPx() else 3.2.dp.toPx(), center = off)
                }
            }

            // Crisp atmospheric rim
            drawCircle(
                color = Color(0xFF60A5FA).copy(alpha = 0.72f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Top controls
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCC041529))
                    .border(0.9.dp, AdminPalette.GoldLuxe.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Public, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = L10n.pick(lang, "قارات حقيقية · ليل ونهار حي", "Real Continents · Live Day/Night"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                AdminMapIconControl(
                    icon = if (autoRotate) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Auto Rotate"
                ) { autoRotate = !autoRotate }
                AdminMapIconControl(
                    icon = Icons.Rounded.MyLocation,
                    contentDescription = "Focus Makkah"
                ) {
                    autoRotate = false
                    onCameraChange(CosmicEarthGlobeEngine.KAABA_LAT, CosmicEarthGlobeEngine.KAABA_LON)
                }
            }
        }

        // Bottom live subsolar readout
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC041529))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = L10n.pick(
                    lang,
                    "اسحب ٣٦٠° · الشمس الآن فوق (${String.format(Locale.US, "%.1f°", subsolar.latitudeDeg)}, ${String.format(Locale.US, "%.1f°", subsolar.longitudeDeg)})",
                    "Drag 360° · Sun over (${String.format(Locale.US, "%.1f°", subsolar.latitudeDeg)}, ${String.format(Locale.US, "%.1f°", subsolar.longitudeDeg)})"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.GoldLuxe
            )
        }
    }
}

@Composable
private fun AdminMapIconControl(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0xC8041529))
    ) {
        Icon(icon, contentDescription = contentDescription, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(20.dp))
    }
}

/**
 * Rich detail panel for the currently selected user / cluster marker with reverse-geocoded place name,
 * precision accuracy badge, distance/bearing to Makkah, and 1-tap Street Zoom / Maps / Copy / Message.
 */
@Composable
fun AdminSelectedMarkerDetailPanel(
    marker: AdminGeoMarker,
    onZoomStreet: () -> Unit,
    onMessageUser: ((UserAccountDoc) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var resolvedPlace by remember(marker.latDeg, marker.lonDeg, lang.isRtl) { mutableStateOf<String?>(null) }

    LaunchedEffect(marker.latDeg, marker.lonDeg, lang.isRtl) {
        resolvedPlace = resolveAdminPlaceName(
            context = context,
            lat = marker.latDeg,
            lon = marker.lonDeg,
            locale = if (lang.isRtl) Locale("ar") else Locale.ENGLISH
        )
    }

    val title = L10n.pick(lang, marker.cityAr, marker.cityEn)
    val user = marker.primaryUser

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AdminPalette.GoldLuxe.copy(alpha = 0.09f))
            .border(0.9.dp, AdminPalette.GoldLuxe.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (marker.count == 1) user.displayName.ifBlank { title } else title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.GoldLuxe,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (marker.verifiedCount > 0) {
                        Icon(Icons.Rounded.Verified, null, tint = AdminPalette.AccentCyan, modifier = Modifier.size(15.dp))
                    }
                }
                if (marker.count == 1 && user.email.isNotBlank()) {
                    Text(
                        text = "$title · ${user.email}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = L10n.pick(lang, "${marker.count} مستخدمين في هذا الموقع", "${marker.count} users at this coordinate"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.TextSecondary
                    )
                }
            }
            AdminStatusBadge(
                label = if (marker.isDefaultFallback) {
                    L10n.pick(lang, "افتراضي", "DEFAULT")
                } else {
                    L10n.pick(lang, "موقع دقيق", "EXACT GPS")
                },
                color = if (marker.isDefaultFallback) AdminPalette.AccentAmber else AdminPalette.AccentEmerald
            )
        }

        // Exact coordinates + Geocoded address + Kaaba distance
        Text(
            text = String.format(
                Locale.US,
                "%.5f°, %.5f°  ·  %s %.0f km  ·  Qibla %.1f°",
                marker.latDeg,
                marker.lonDeg,
                L10n.pick(lang, "عن الكعبة", "Kaaba"),
                marker.distanceToKaabaKm,
                marker.qiblaBearingDeg
            ),
            style = MaterialTheme.typography.labelSmall,
            color = AdminPalette.AccentCyan,
            fontWeight = FontWeight.SemiBold
        )
        if (!resolvedPlace.isNullOrBlank()) {
            Text(
                text = L10n.pick(lang, "العنوان التقريبي: $resolvedPlace", "Area: $resolvedPlace"),
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 1-tap Precision Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onZoomStreet,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.ZoomIn, null, modifier = Modifier.size(16.dp), tint = AdminPalette.GoldLuxe)
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "شارع", "Street"), style = MaterialTheme.typography.labelSmall, maxLines = 1, color = AdminPalette.GoldLuxe)
            }
            OutlinedButton(
                onClick = {
                    openAdminExternalMap(context, marker.latDeg, marker.lonDeg, title)
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Map, null, modifier = Modifier.size(16.dp), tint = AdminPalette.AccentEmerald)
                Spacer(modifier = Modifier.width(4.dp))
                Text(L10n.pick(lang, "خرائط", "Maps"), style = MaterialTheme.typography.labelSmall, maxLines = 1, color = AdminPalette.AccentEmerald)
            }
            IconButton(
                onClick = {
                    copyAdminCoordinates(context, marker.latDeg, marker.lonDeg, title)
                    Toast.makeText(
                        context,
                        L10n.pick(lang, "تم نسخ الإحداثيات", "Coordinates copied"),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Coordinates", tint = AdminPalette.AccentCyan, modifier = Modifier.size(18.dp))
            }
            if (onMessageUser != null) {
                IconButton(
                    onClick = { onMessageUser(user) },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AdminPalette.AccentEmerald.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Message User", tint = AdminPalette.AccentEmerald, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/**
 * Full-screen interactive satellite/street map & 3D globe explorer for Super Admin.
 */
@Composable
fun AdminFullScreenGeoDialog(
    markers: List<AdminGeoMarker>,
    initialMarker: AdminGeoMarker?,
    initialMode: Int,
    onMessageUser: ((UserAccountDoc) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var mode by remember { mutableIntStateOf(initialMode) } // 0 = Satellite Map, 1 = 3D Globe
    var layer by remember { mutableStateOf(AdminMapTileLayer.SATELLITE_HYBRID) }
    var selected by remember { mutableStateOf(initialMarker ?: markers.firstOrNull()) }
    var centerLat by remember { mutableDoubleStateOf(selected?.latDeg ?: CosmicEarthGlobeEngine.KAABA_LAT) }
    var centerLon by remember { mutableDoubleStateOf(selected?.lonDeg ?: CosmicEarthGlobeEngine.KAABA_LON) }
    var zoom by remember { mutableDoubleStateOf(if (selected != null) 7.5 else 3.2) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF040D18))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GpsFixed, null, tint = AdminPalette.GoldLuxe)
                    Text(
                        text = L10n.pick(lang, "خريطة المستخدمين الحقيقية الكاملة", "Full-Screen User Geo Atlas"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminPalette.TextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AdminPalette.TextPrimary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminFilterPill(
                    label = L10n.pick(lang, "قمر صناعي / شوارع", "Satellite / Map"),
                    selected = mode == 0,
                    onClick = { mode = 0 }
                )
                AdminFilterPill(
                    label = L10n.pick(lang, "كرة أرضية ٣D", "3D Earth"),
                    selected = mode == 1,
                    onClick = { mode = 1 }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (mode == 0) {
                    AdminRealSatelliteMapViewport(
                        markers = markers,
                        selectedMarker = selected,
                        centerLat = centerLat,
                        centerLon = centerLon,
                        zoomLevel = zoom,
                        layer = layer,
                        viewportHeight = 600.dp,
                        modifier = Modifier.fillMaxSize(),
                        onViewportChange = { lat, lon, z ->
                            centerLat = lat; centerLon = lon; zoom = z
                        },
                        onCycleLayer = {
                            val all = AdminMapTileLayer.entries
                            layer = all[(all.indexOf(layer) + 1) % all.size]
                        },
                        onSelectMarker = { m ->
                            selected = m
                            centerLat = m.latDeg
                            centerLon = m.lonDeg
                            if (zoom < 10.0) zoom = 11.5
                        },
                        onFocusMakkah = {
                            centerLat = CosmicEarthGlobeEngine.KAABA_LAT
                            centerLon = CosmicEarthGlobeEngine.KAABA_LON
                            zoom = 13.0
                        }
                    )
                } else {
                    AdminReal3DEarthSphereViewport(
                        markers = markers,
                        selectedMarker = selected,
                        camLat = centerLat,
                        camLon = centerLon,
                        viewportHeight = 600.dp,
                        modifier = Modifier.fillMaxSize(),
                        onCameraChange = { lat, lon ->
                            centerLat = lat; centerLon = lon
                        },
                        onSelectMarker = { m ->
                            selected = m
                            centerLat = m.latDeg
                            centerLon = m.lonDeg
                        }
                    )
                }
            }

            if (markers.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(markers.take(20), key = { it.id }) { m ->
                        AdminFilterPill(
                            label = L10n.pick(lang, m.displayTitleAr, m.displayTitleEn),
                            selected = selected?.id == m.id,
                            onClick = {
                                selected = m
                                centerLat = m.latDeg
                                centerLon = m.lonDeg
                                if (mode == 0 && zoom < 11.0) zoom = 12.5
                            }
                        )
                    }
                }
            }

            selected?.let { m ->
                AdminSelectedMarkerDetailPanel(
                    marker = m,
                    onZoomStreet = {
                        mode = 0
                        centerLat = m.latDeg
                        centerLon = m.lonDeg
                        zoom = 15.8
                    },
                    onMessageUser = onMessageUser?.let { cb ->
                        { u -> onDismiss(); cb(u) }
                    }
                )
            }
        }
    }
}

/**
 * Dedicated per-user live Satellite/Street Map Inspector launched directly from AdminUsersTab.
 */
@Composable
fun AdminUserLocationInspectorDialog(
    user: UserAccountDoc,
    onMessageUser: ((UserAccountDoc) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val marker = remember(user.uid, user.latitude, user.longitude, user.cityName) {
        buildAdminGeoMarkers(listOf(user)).first()
    }
    var layer by remember { mutableStateOf(AdminMapTileLayer.SATELLITE_HYBRID) }
    var centerLat by remember(marker) { mutableDoubleStateOf(marker.latDeg) }
    var centerLon by remember(marker) { mutableDoubleStateOf(marker.lonDeg) }
    var zoom by remember { mutableDoubleStateOf(14.5) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF071322))
                .border(1.2.dp, AdminPalette.GoldLuxe.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.GpsFixed, null, tint = AdminPalette.GoldLuxe)
                    Column {
                        Text(
                            text = L10n.pick(lang, "موقع المستخدم الدقيق على الخريطة", "Exact User Location on Map"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AdminPalette.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.displayName.ifBlank { user.email },
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.GoldLuxe,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AdminPalette.TextPrimary)
                }
            }

            AdminRealSatelliteMapViewport(
                markers = listOf(marker),
                selectedMarker = marker,
                centerLat = centerLat,
                centerLon = centerLon,
                zoomLevel = zoom,
                layer = layer,
                viewportHeight = 290.dp,
                onViewportChange = { lat, lon, z ->
                    centerLat = lat; centerLon = lon; zoom = z
                },
                onCycleLayer = {
                    val all = AdminMapTileLayer.entries
                    layer = all[(all.indexOf(layer) + 1) % all.size]
                },
                onSelectMarker = {
                    centerLat = marker.latDeg
                    centerLon = marker.lonDeg
                },
                onFocusMakkah = {
                    centerLat = CosmicEarthGlobeEngine.KAABA_LAT
                    centerLon = CosmicEarthGlobeEngine.KAABA_LON
                    zoom = 13.0
                }
            )

            AdminSelectedMarkerDetailPanel(
                marker = marker,
                onZoomStreet = {
                    centerLat = marker.latDeg
                    centerLon = marker.lonDeg
                    zoom = 16.5
                },
                onMessageUser = onMessageUser?.let { cb ->
                    { u -> onDismiss(); cb(u) }
                }
            )

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminPalette.GoldLuxe,
                    contentColor = Color.Black
                )
            ) {
                Text(L10n.pick(lang, "إغلاق", "Close"), fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
