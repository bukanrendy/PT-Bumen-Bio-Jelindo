package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class GeoPoint(val lat: Double, val lng: Double)

fun Context.hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentLocation(context: Context): GeoPoint? {
    if (!context.hasLocationPermission()) return null
    val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
    return try {
        val cts = CancellationTokenSource()
        val current = client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
        if (current != null) {
            GeoPoint(current.latitude, current.longitude)
        } else {
            val last = client.lastLocation.await()
            last?.let { GeoPoint(it.latitude, it.longitude) }
        }
    } catch (_: Exception) {
        try {
            val last = client.lastLocation.await()
            last?.let { GeoPoint(it.latitude, it.longitude) }
        } catch (_: Exception) {
            null
        }
    }
}

@SuppressLint("MissingPermission")
fun observeDriverGps(context: Context, intervalMs: Long = 5000L): Flow<GeoPoint> = callbackFlow {
    if (!context.hasLocationPermission()) {
        close()
        return@callbackFlow
    }
    val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
        .setMinUpdateIntervalMillis(3000L)
        .setMinUpdateDistanceMeters(5f)
        .build()
    val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { loc ->
                trySend(GeoPoint(loc.latitude, loc.longitude))
            }
        }
    }
    client.requestLocationUpdates(request, callback, Looper.getMainLooper())
    awaitClose { client.removeLocationUpdates(callback) }
}

@Suppress("DEPRECATION")
suspend fun reverseGeocodeAddress(context: Context, lat: Double, lng: Double): String? =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val geocoder = android.location.Geocoder(context.applicationContext, java.util.Locale.forLanguageTag("id-ID"))
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        val line = list.firstOrNull()?.getAddressLine(0)
                        if (cont.isActive) cont.resumeWith(Result.success(line))
                    }
                }
            } else {
                geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0)
            }
        } catch (_: Exception) {
            null
        }
    }

