package com.example.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.domain.model.SavedLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Result<SavedLocation> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fused = LocationServices.getFusedLocationProviderClient(context)
                val androidLoc = suspendCancellableCoroutine<android.location.Location?> { cont ->
                    fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                        .addOnSuccessListener { loc ->
                            if (loc != null) {
                                cont.resume(loc)
                            } else {
                                fused.lastLocation
                                    .addOnSuccessListener { last -> cont.resume(last) }
                                    .addOnFailureListener { cont.resume(null) }
                            }
                        }
                        .addOnFailureListener {
                            fused.lastLocation
                                .addOnSuccessListener { last -> cont.resume(last) }
                                .addOnFailureListener { cont.resume(null) }
                        }
                } ?: error("تعذّر تحديد الموقع الحالي. تأكّد من تشغيل خدمة الموقع أو اختر مدينتك يدويًا.")

                val address = reverseGeocodeArabic(context, androidLoc.latitude, androidLoc.longitude)
                val city = address?.locality
                    ?: address?.subAdminArea
                    ?: address?.adminArea
                    ?: "موقعك الحالي"
                val country = address?.countryName ?: ""
                val countryCode = address?.countryCode ?: ""
                SavedLocation(
                    cityName = city,
                    countryName = country,
                    countryCode = countryCode,
                    latitude = androidLoc.latitude,
                    longitude = androidLoc.longitude,
                    timeZoneId = TimeZone.getDefault().id,
                    isFromGps = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
        }

    private suspend fun reverseGeocodeArabic(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("ar"))
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(latitude, longitude, 1) { list ->
                        cont.resume(list.firstOrNull())
                    }
                }.onFailure { cont.resume(null) }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull() }.getOrNull()
        }
    }
}
