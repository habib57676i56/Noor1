package com.example.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.cloud.UserAccountDoc
import com.example.domain.astronomy.CosmicEarthGlobeEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

enum class AdminMapTileLayer(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    SATELLITE_HYBRID("ghybrid", "قمر صناعي + أسماء", "Satellite Hybrid"),
    SATELLITE_CLEAN("esri", "قمر صناعي صافي", "Clean Satellite"),
    STREET_MAP("osm", "خريطة شوارع", "Street Map")
}

/**
 * Keyless native tile streaming engine (HttpURLConnection + BitmapFactory + LRU Cache).
 * Zero WebView, zero CORS issues, automatic multi-provider fallback.
 */
object AdminMapTileFetcher {
    private val memoryCache = object : LruCache<String, ImageBitmap>(180) {}
    private val fetchSemaphore = Semaphore(8)

    fun getCached(key: String): ImageBitmap? = synchronized(memoryCache) { memoryCache.get(key) }

    fun candidateUrls(layer: AdminMapTileLayer, z: Int, x: Int, y: Int): List<String> {
        val sub = (x + y) and 3
        return when (layer) {
            AdminMapTileLayer.SATELLITE_HYBRID -> listOf(
                "https://mt$sub.google.com/vt/lyrs=y&hl=ar&x=$x&y=$y&z=$z",
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x",
                "https://tile.openstreetmap.org/$z/$x/$y.png"
            )
            AdminMapTileLayer.SATELLITE_CLEAN -> listOf(
                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$x",
                "https://mt$sub.google.com/vt/lyrs=s&x=$x&y=$y&z=$z",
                "https://tile.openstreetmap.org/$z/$x/$y.png"
            )
            AdminMapTileLayer.STREET_MAP -> listOf(
                "https://tile.openstreetmap.org/$z/$x/$y.png",
                "https://mt$sub.google.com/vt/lyrs=m&hl=ar&x=$x&y=$y&z=$z"
            )
        }
    }

    suspend fun fetchTile(layer: AdminMapTileLayer, z: Int, x: Int, y: Int): ImageBitmap? {
        val key = "${layer.id}/$z/$x/$y"
        getCached(key)?.let { return it }
        return fetchSemaphore.withPermit {
            getCached(key)?.let { return@withPermit it }
            withContext(Dispatchers.IO) {
                for (urlStr in candidateUrls(layer, z, x, y)) {
                    val bmp = downloadBitmap(urlStr)
                    if (bmp != null) {
                        val img = bmp.asImageBitmap()
                        synchronized(memoryCache) { memoryCache.put(key, img) }
                        return@withContext img
                    }
                }
                null
            }
        }
    }

    private fun downloadBitmap(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "NoorIslamicApp/4.2 (Android; Admin Geo Monitor)")
                setRequestProperty("Accept", "image/webp,image/png,image/jpeg,image/*;q=0.8")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}

object AdminMercatorMath {
    const val TILE_SIZE = 256.0

    fun lonToWorldX(lon: Double, zoom: Double): Double =
        ((lon + 180.0) / 360.0) * TILE_SIZE * 2.0.pow(zoom)

    fun latToWorldY(lat: Double, zoom: Double): Double {
        val clamped = lat.coerceIn(-85.05112878, 85.05112878)
        val rad = Math.toRadians(clamped)
        return ((1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0) * TILE_SIZE * 2.0.pow(zoom)
    }

    fun worldXToLon(worldX: Double, zoom: Double): Double {
        val n = TILE_SIZE * 2.0.pow(zoom)
        var lon = (worldX / n) * 360.0 - 180.0
        while (lon > 180.0) lon -= 360.0
        while (lon < -180.0) lon += 360.0
        return lon
    }

    fun worldYToLat(worldY: Double, zoom: Double): Double {
        val n = TILE_SIZE * 2.0.pow(zoom)
        val yNorm = (worldY / n).coerceIn(0.0, 1.0)
        val rad = atan(sinh(PI * (1.0 - 2.0 * yNorm)))
        return Math.toDegrees(rad).coerceIn(-85.0511, 85.0511)
    }

    fun tileXY(lat: Double, lon: Double, z: Int): Pair<Int, Int> {
        val n = 1 shl z
        val x = floor(((lon + 180.0) / 360.0) * n).toInt().coerceIn(0, n - 1)
        val rad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        val y = floor((1.0 - asinh(tan(rad)) / PI) / 2.0 * n).toInt().coerceIn(0, n - 1)
        return x to y
    }
}

/**
 * Simplified real-world continent coastlines (lat, lon) for the live 3D rotating Earth globe.
 */
object AdminWorldContinents {
    val polygons: List<List<Pair<Double, Double>>> = listOf(
        // Africa
        listOf(
            35.8 to -5.5, 37.0 to 10.2, 32.8 to 13.2, 31.2 to 29.9, 30.0 to 32.5,
            22.0 to 36.8, 12.6 to 43.3, 11.8 to 51.3, 2.0 to 45.3, -10.5 to 40.5,
            -25.9 to 32.6, -34.4 to 18.5, -22.0 to 14.3, -6.0 to 12.2, 4.0 to 9.5,
            5.0 to -4.0, 14.7 to -17.4, 21.0 to -17.0, 30.4 to -9.6, 35.8 to -5.5
        ),
        // Arabian Peninsula + Middle East + Asia
        listOf(
            30.0 to 32.5, 29.5 to 35.0, 21.4 to 39.2, 12.8 to 43.5, 14.5 to 49.5,
            22.5 to 59.8, 26.2 to 56.2, 29.9 to 48.0, 27.0 to 56.5, 25.0 to 67.0,
            20.0 to 72.8, 8.1 to 77.5, 16.0 to 81.0, 22.0 to 89.0, 16.0 to 97.5,
            1.3 to 103.8, 10.5 to 107.0, 21.0 to 108.0, 31.2 to 121.5, 39.9 to 119.5,
            35.0 to 129.0, 43.0 to 135.0, 55.0 to 138.0, 66.0 to 170.0, 72.0 to 130.0,
            73.0 to 80.0, 68.0 to 60.0, 55.0 to 58.0, 42.0 to 48.0, 41.0 to 29.0,
            36.8 to 27.5, 36.0 to 36.0, 31.5 to 34.5, 30.0 to 32.5
        ),
        // Europe
        listOf(
            36.1 to -5.4, 38.7 to -9.1, 43.4 to -8.4, 43.4 to -1.8, 48.4 to -4.5,
            51.0 to 2.0, 53.5 to 8.5, 57.5 to 10.5, 63.0 to 10.0, 70.5 to 25.0,
            68.0 to 42.0, 60.0 to 55.0, 47.0 to 40.0, 41.0 to 29.0, 37.9 to 23.7,
            40.5 to 18.0, 44.5 to 12.5, 43.5 to 7.0, 41.3 to 2.2, 36.1 to -5.4
        ),
        // North America
        listOf(
            70.0 to -162.0, 60.0 to -165.0, 58.0 to -136.0, 48.5 to -124.5, 34.0 to -118.5,
            23.0 to -109.5, 16.0 to -95.0, 9.0 to -79.5, 18.5 to -88.0, 21.5 to -87.0,
            26.0 to -97.0, 29.5 to -90.0, 25.2 to -80.3, 35.0 to -75.5, 44.5 to -66.5,
            52.0 to -56.0, 62.0 to -75.0, 69.0 to -95.0, 71.0 to -130.0, 70.0 to -162.0
        ),
        // South America
        listOf(
            10.5 to -75.5, 11.0 to -63.0, 5.0 to -52.5, -1.5 to -48.5, -6.0 to -35.0,
            -23.0 to -43.0, -34.5 to -58.0, -54.5 to -68.0, -45.0 to -75.0, -18.0 to -71.0,
            -5.0 to -81.0, 5.0 to -77.5, 10.5 to -75.5
        ),
        // Australia
        listOf(
            -12.5 to 130.8, -11.5 to 142.5, -20.0 to 148.5, -33.9 to 151.2,
            -38.0 to 145.0, -35.0 to 136.0, -32.0 to 115.8, -22.0 to 114.0, -12.5 to 130.8
        ),
        // Maritime SE Asia
        listOf(
            5.5 to 95.3, -6.0 to 105.8, -8.5 to 116.0, -7.0 to 112.0, -3.5 to 106.0, 2.0 to 99.5, 5.5 to 95.3
        ),
        // Greenland
        listOf(
            60.0 to -44.0, 68.0 to -53.0, 78.0 to -68.0, 82.0 to -35.0, 72.0 to -22.0, 60.0 to -44.0
        )
    )
}

data class AdminGeoMarker(
    val id: String,
    val primaryUser: UserAccountDoc,
    val members: List<UserAccountDoc>,
    val latDeg: Double,
    val lonDeg: Double,
    val cityAr: String,
    val cityEn: String,
    val isDefaultFallback: Boolean,
    val distanceToKaabaKm: Double,
    val qiblaBearingDeg: Double
) {
    val count: Int get() = members.size
    val verifiedCount: Int get() = members.count { it.verified }
    val displayTitleAr: String
        get() = if (count == 1) primaryUser.displayName.ifBlank { cityAr } else "$cityAr ($count)"
    val displayTitleEn: String
        get() = if (count == 1) primaryUser.displayName.ifBlank { cityEn } else "$cityEn ($count)"
}

/**
 * Groups users accurately by rounded coordinate (~11m precision when exact GPS is synced,
 * or exact city fallback) so distinct user locations never collapse into one coarse dot.
 */
fun buildAdminGeoMarkers(users: List<UserAccountDoc>): List<AdminGeoMarker> {
    if (users.isEmpty()) return emptyList()
    val grouped = users.groupBy { u ->
        val lat = u.latitude.takeIf { it.isFinite() && it in -85.0..85.0 } ?: CosmicEarthGlobeEngine.KAABA_LAT
        val lon = u.longitude.takeIf { it.isFinite() && it in -180.0..180.0 } ?: CosmicEarthGlobeEngine.KAABA_LON
        // Group within ~0.002 deg (~220m) so distinct neighborhoods/users appear accurately
        String.format(Locale.US, "%.3f,%.3f", lat, lon)
    }

    return grouped.entries.map { (key, members) ->
        val sample = members.first()
        val lat = sample.latitude.takeIf { it.isFinite() && it in -85.0..85.0 } ?: CosmicEarthGlobeEngine.KAABA_LAT
        val lon = sample.longitude.takeIf { it.isFinite() && it in -180.0..180.0 } ?: CosmicEarthGlobeEngine.KAABA_LON
        val isFallback = kotlin.math.abs(lat - CosmicEarthGlobeEngine.KAABA_LAT) < 0.0005 &&
            kotlin.math.abs(lon - CosmicEarthGlobeEngine.KAABA_LON) < 0.0005 &&
            sample.cityName.contains("makkah", ignoreCase = true)
        AdminGeoMarker(
            id = key,
            primaryUser = sample,
            members = members,
            latDeg = lat,
            lonDeg = lon,
            cityAr = sample.cityNameAr.ifBlank { sample.cityName.ifBlank { "مكة المكرمة" } },
            cityEn = sample.cityName.ifBlank { sample.cityNameAr.ifBlank { "Makkah" } },
            isDefaultFallback = isFallback,
            distanceToKaabaKm = CosmicEarthGlobeEngine.distanceToKaabaKm(lat, lon),
            qiblaBearingDeg = CosmicEarthGlobeEngine.qiblaBearingDegrees(lat, lon)
        )
    }.sortedByDescending { it.count }
}

/**
 * Resolves a human-readable street / neighborhood / city / country label on demand
 * via Android's Geocoder on Dispatchers.IO. Safe offline (returns null on failure).
 */
suspend fun resolveAdminPlaceName(
    context: Context,
    lat: Double,
    lon: Double,
    locale: Locale = Locale("ar")
): String? = withContext(Dispatchers.IO) {
    if (!Geocoder.isPresent()) return@withContext null
    runCatching {
        val geocoder = Geocoder(context, locale)
        val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(lat, lon, 1) { list ->
                    if (cont.isActive) cont.resume(list.firstOrNull())
                }
            }
        } else {
            @Suppress("DEPRECATION")
            geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
        }
        address?.let { addr ->
            listOfNotNull(
                addr.subLocality?.takeIf { it.isNotBlank() },
                addr.locality?.takeIf { it.isNotBlank() } ?: addr.subAdminArea?.takeIf { it.isNotBlank() },
                addr.adminArea?.takeIf { it.isNotBlank() },
                addr.countryName?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(" · ").takeIf { it.isNotBlank() }
        }
    }.getOrNull()
}

fun openAdminExternalMap(context: Context, lat: Double, lon: Double, label: String) {
    val encoded = Uri.encode(label.ifBlank { "NOOR User Location" })
    val geoUri = Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)", lat, lon, lat, lon, encoded))
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
    runCatching {
        context.startActivity(geoIntent)
    }.onFailure {
        val webUri = Uri.parse(String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f", lat, lon))
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
    }
}

fun copyAdminCoordinates(context: Context, lat: Double, lon: Double, label: String) {
    val coords = String.format(Locale.US, "%.6f, %.6f", lat, lon)
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label.ifBlank { "Coordinates" }, coords))
}
