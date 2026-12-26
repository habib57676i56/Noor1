package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.domain.model.CityLocation
import com.example.domain.prayer.CityCatalog
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

object LocationHelper {

    private const val TARGET_HIGH_ACCURACY_METERS = 25f
    private const val MAX_FRESH_FIX_AGE_MS = 20_000L

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun hasFineLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Multi-stage high-precision GPS acquisition:
     * 1. Requests active high-accuracy Fused Location fixes (locking immediately once <= 25m fresh fix arrives,
     *    or keeping the sharpest accuracy fix obtained within the active window).
     * 2. Falls back to single-shot getCurrentLocation(PRIORITY_HIGH_ACCURACY), then fresh lastLocation,
     *    then Android LocationManager providers (GPS -> Network -> Passive).
     * 3. Reverse-geocodes in Arabic + English in parallel (using Android 13+ async API on API 33+),
     *    preserving exact 6-decimal GPS coordinates, altitude, horizontal accuracy, and ISO country code.
     */
    @SuppressLint("MissingPermission")
    suspend fun detectCurrentCity(context: Context): CityLocation? {
        if (!hasLocationPermission(context)) return null
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val hasFine = hasFineLocationPermission(context)
        val priority = if (hasFine) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        // Stage 1: Active high-accuracy GPS refinement window (up to 6.5s; returns immediately on <= 25m fresh fix)
        val activeRefinedFix = requestRefinedActiveFix(
            fusedClient = fusedClient,
            priority = priority,
            hasFine = hasFine
        )

        // Stage 2: Single-shot current location fallback if active refinement produced no fix
        val currentShotFix = if (activeRefinedFix != null) {
            activeRefinedFix
        } else {
            requestCurrentLocationSingleShot(fusedClient, priority)
        }

        // Stage 3: Compare against LocationManager GPS/Network fallback and choose the sharpest fresh fix
        val fallbackFix = readBestLocationManagerFallback(context)
        val location = chooseMostAccurateLocation(currentShotFix, fallbackFix) ?: return null

        val lat = location.latitude
        val lon = location.longitude
        if (!lat.isFinite() || !lon.isFinite() || (lat == 0.0 && lon == 0.0)) return null

        val altitudeMeters = if (location.hasAltitude() && location.altitude.isFinite()) {
            location.altitude.coerceIn(0.0, 5500.0)
        } else {
            0.0
        }
        val accuracyMeters = if (location.hasAccuracy() && location.accuracy.isFinite() && location.accuracy > 0f) {
            location.accuracy
        } else {
            0f
        }
        val tzId = TimeZone.getDefault().id

        // Parallel Arabic + English reverse geocoding
        val (geoAr, geoEn) = coroutineScope {
            val arJob = async { reverseGeocode(context, lat, lon, Locale("ar")) }
            val enJob = async { reverseGeocode(context, lat, lon, Locale.ENGLISH) }
            arJob.await() to enJob.await()
        }

        val nearestCatalog = CityCatalog.nearestCityWithinKm(lat, lon, maxDistanceKm = 45.0)
        val countryCode = geoEn.countryCode
            ?: geoAr.countryCode
            ?: ""

        val cityAr = geoAr.city ?: geoEn.city ?: nearestCatalog?.nameAr ?: "موقعي الحالي"
        val cityEn = geoEn.city ?: geoAr.city ?: nearestCatalog?.nameEn ?: "Current Location"
        val countryAr = geoAr.country ?: geoEn.country ?: nearestCatalog?.countryAr ?: ""
        val countryEn = geoEn.country ?: geoAr.country ?: nearestCatalog?.countryEn ?: ""

        return CityLocation(
            id = "gps_${String.format(Locale.US, "%.6f_%.6f", lat, lon)}",
            nameAr = cityAr,
            nameEn = cityEn,
            countryAr = countryAr,
            countryEn = countryEn,
            latitude = lat,
            longitude = lon,
            timezoneId = tzId,
            countryCode = countryCode,
            elevationMeters = altitudeMeters,
            accuracyMeters = accuracyMeters
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestRefinedActiveFix(
        fusedClient: FusedLocationProviderClient,
        priority: Int,
        hasFine: Boolean
    ): Location? {
        var bestFix: Location? = null
        val targetAccuracy = if (hasFine) TARGET_HIGH_ACCURACY_METERS else 120f
        val completedFix = withTimeoutOrNull(6_500L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val request = LocationRequest.Builder(priority, 400L)
                    .setMinUpdateIntervalMillis(250L)
                    .setWaitForAccurateLocation(hasFine)
                    .setGranularity(
                        if (hasFine) Granularity.GRANULARITY_FINE else Granularity.GRANULARITY_COARSE
                    )
                    .setMaxUpdates(10)
                    .build()

                var callbackRef: LocationCallback? = null
                val callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        val now = System.currentTimeMillis()
                        for (loc in result.locations) {
                            bestFix = chooseMostAccurateLocation(bestFix, loc)
                            val ageMs = kotlin.math.abs(now - loc.time)
                            val acc = if (loc.hasAccuracy()) loc.accuracy else Float.MAX_VALUE
                            if (ageMs <= MAX_FRESH_FIX_AGE_MS && acc <= targetAccuracy) {
                                callbackRef?.let { fusedClient.removeLocationUpdates(it) }
                                if (cont.isActive) cont.resume(bestFix)
                                return
                            }
                        }
                    }
                }
                callbackRef = callback

                cont.invokeOnCancellation {
                    fusedClient.removeLocationUpdates(callback)
                }

                fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
                    .addOnFailureListener {
                        fusedClient.removeLocationUpdates(callback)
                        if (cont.isActive) cont.resume(bestFix)
                    }
            }
        }
        return completedFix ?: bestFix
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocationSingleShot(
        fusedClient: FusedLocationProviderClient,
        priority: Int
    ): Location? = withTimeoutOrNull(6_000L) {
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(priority, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        if (cont.isActive) cont.resume(loc)
                    } else {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) cont.resume(last)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            if (cont.isActive) cont.resume(last)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
        }
    }

    private fun chooseMostAccurateLocation(a: Location?, b: Location?): Location? {
        if (a == null) return b
        if (b == null) return a
        val timeDelta = b.time - a.time
        val isMuchNewer = timeDelta > 120_000L
        val isMuchOlder = timeDelta < -120_000L
        if (isMuchNewer) return b
        if (isMuchOlder) return a
        val accA = if (a.hasAccuracy() && a.accuracy > 0f) a.accuracy else Float.MAX_VALUE
        val accB = if (b.hasAccuracy() && b.accuracy > 0f) b.accuracy else Float.MAX_VALUE
        return if (accB < accA) b else a
    }

    @SuppressLint("MissingPermission")
    private fun readBestLocationManagerFallback(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val candidate = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            best = chooseMostAccurateLocation(best, candidate)
        }
        return best
    }

    /**
     * Instant zero-blocking read of the freshest cached device coordinates when permission is already granted.
     * Used on launch/resume to match live sky & weather immediately without waiting for a GPS lock.
     */
    @SuppressLint("MissingPermission")
    fun readQuickCachedCoordinates(context: Context): Pair<Double, Double>? {
        if (!hasLocationPermission(context)) return null
        val loc = readBestLocationManagerFallback(context) ?: return null
        if (!loc.latitude.isFinite() || !loc.longitude.isFinite()) return null
        if (loc.latitude == 0.0 && loc.longitude == 0.0) return null
        return loc.latitude to loc.longitude
    }

    private data class ReverseGeoResult(
        val city: String? = null,
        val country: String? = null,
        val countryCode: String? = null
    )

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(
        context: Context,
        lat: Double,
        lon: Double,
        locale: Locale
    ): ReverseGeoResult = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext ReverseGeoResult()
            val geocoder = Geocoder(context, locale)
            val addr: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine<Address?> { cont ->
                        geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                }
            } else {
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
            if (addr == null) return@withContext ReverseGeoResult()
            val city = addr.locality?.takeIf { it.isNotBlank() }
                ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
                ?: addr.adminArea?.takeIf { it.isNotBlank() }
            val country = addr.countryName?.takeIf { it.isNotBlank() }
            val countryCode = addr.countryCode?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)
            ReverseGeoResult(city = city, country = country, countryCode = countryCode)
        } catch (_: Exception) {
            ReverseGeoResult()
        }
    }
}
