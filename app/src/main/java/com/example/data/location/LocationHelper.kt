package com.example.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.example.domain.model.SavedLocation
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationSettingsRequest
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

sealed interface LocationSettingsStatus {
    data object Satisfied : LocationSettingsStatus
    data class ResolutionRequired(val exception: ResolvableApiException) : LocationSettingsStatus
    data object Unavailable : LocationSettingsStatus
}

object LocationHelper {

    const val TRAVEL_THRESHOLD_METERS = 5_000f

    suspend fun checkLocationSettings(context: Context): LocationSettingsStatus =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { cont ->
                val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 10_000L)
                    .setMinUpdateIntervalMillis(5_000L)
                    .build()
                val settingsRequest = LocationSettingsRequest.Builder()
                    .addLocationRequest(request)
                    .setAlwaysShow(true)
                    .build()

                runCatching {
                    LocationServices.getSettingsClient(context)
                        .checkLocationSettings(settingsRequest)
                        .addOnSuccessListener {
                            if (cont.isActive) cont.resume(LocationSettingsStatus.Satisfied)
                        }
                        .addOnFailureListener { exception ->
                            if (!cont.isActive) return@addOnFailureListener
                            if (exception is ResolvableApiException) {
                                cont.resume(LocationSettingsStatus.ResolutionRequired(exception))
                            } else if (isAnyLocationProviderEnabled(context)) {
                                cont.resume(LocationSettingsStatus.Satisfied)
                            } else {
                                cont.resume(LocationSettingsStatus.Unavailable)
                            }
                        }
                }.onFailure {
                    if (cont.isActive) {
                        cont.resume(
                            if (isAnyLocationProviderEnabled(context)) {
                                LocationSettingsStatus.Satisfied
                            } else {
                                LocationSettingsStatus.Unavailable
                            }
                        )
                    }
                }
            }
        }

    fun isAnyLocationProviderEnabled(context: Context): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(
        context: Context,
        previousLocation: SavedLocation? = null
    ): Result<SavedLocation> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fused = LocationServices.getFusedLocationProviderClient(context)
                val androidLoc = fetchCurrentFix(fused, Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                    ?: fetchCurrentFix(fused, Priority.PRIORITY_HIGH_ACCURACY)
                    ?: fetchLastFusedLocation(fused)
                    ?: fetchLastManagerLocation(context)
                    ?: error("تعذّر تحديد الموقع الحالي. تأكّد من تشغيل خدمة الموقع أو اختر مدينتك يدويًا.")

                val address = reverseGeocodeArabic(context, androidLoc.latitude, androidLoc.longitude)
                val city = address?.locality?.takeIf { it.isNotBlank() }
                    ?: address?.subAdminArea?.takeIf { it.isNotBlank() }
                val governorate = address?.adminArea?.takeIf { it.isNotBlank() }
                val country = address?.countryName?.takeIf { it.isNotBlank() }.orEmpty()
                val countryCode = address?.countryCode?.takeIf { it.isNotBlank() }.orEmpty()

                val isNearPrevious = previousLocation != null &&
                    distanceMeters(
                        previousLocation.latitude,
                        previousLocation.longitude,
                        androidLoc.latitude,
                        androidLoc.longitude
                    ) < TRAVEL_THRESHOLD_METERS

                val resolvedCityAndGov = buildCityAndGovernorate(city, governorate)
                val finalCityName = when {
                    resolvedCityAndGov.isNotEmpty() -> resolvedCityAndGov
                    isNearPrevious && previousLocation != null -> previousLocation.cityName
                    else -> "موقعك الحالي"
                }
                val finalCountry = when {
                    country.isNotEmpty() -> country
                    isNearPrevious && previousLocation != null -> previousLocation.countryName
                    else -> ""
                }
                val finalCountryCode = when {
                    countryCode.isNotEmpty() -> countryCode
                    isNearPrevious && previousLocation != null -> previousLocation.countryCode
                    else -> ""
                }

                SavedLocation(
                    cityName = finalCityName,
                    countryName = finalCountry,
                    countryCode = finalCountryCode,
                    latitude = androidLoc.latitude,
                    longitude = androidLoc.longitude,
                    timeZoneId = TimeZone.getDefault().id,
                    isFromGps = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
        }

    fun buildCityAndGovernorate(city: String?, governorate: String?): String =
        listOfNotNull(city, governorate)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .joinToString("، ")

    fun formatDisplayLabel(location: SavedLocation): String =
        listOf(location.cityName, location.countryName)
            .flatMap { it.split("،") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .joinToString("، ")

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val result = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, result)
        return result[0]
    }

    fun hasSignificantTravel(
        previous: SavedLocation?,
        current: SavedLocation,
        thresholdMeters: Float = TRAVEL_THRESHOLD_METERS
    ): Boolean {
        if (previous == null) return true
        if (previous.timeZoneId != current.timeZoneId) return true
        return distanceMeters(
            previous.latitude,
            previous.longitude,
            current.latitude,
            current.longitude
        ) >= thresholdMeters
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentFix(
        fused: com.google.android.gms.location.FusedLocationProviderClient,
        priority: Int
    ): Location? = suspendCancellableCoroutine { cont ->
        val tokenSource = CancellationTokenSource()
        cont.invokeOnCancellation { tokenSource.cancel() }
        runCatching {
            fused.getCurrentLocation(priority, tokenSource.token)
                .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchLastFusedLocation(
        fused: com.google.android.gms.location.FusedLocationProviderClient
    ): Location? = suspendCancellableCoroutine { cont ->
        runCatching {
            fused.lastLocation
                .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchLastManagerLocation(context: Context): Location? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocodeArabic(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(latitude, longitude, 1) { list ->
                        if (cont.isActive) cont.resume(list.firstOrNull())
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull() }.getOrNull()
        }
    }
}
