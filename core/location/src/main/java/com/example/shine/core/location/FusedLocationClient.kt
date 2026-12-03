package com.example.shine.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.shine.core.model.UserLocation
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import com.google.android.gms.location.LocationResult as GmsLocationResult

internal class FusedLocationClient @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocationClient {

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    override fun observeLocationEnabled(): Flow<Boolean> = callbackFlow {
        trySend(isLocationEnabled())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                trySend(isLocationEnabled())
            }
        }

        val filter = IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                addAction(LocationManager.MODE_CHANGED_ACTION)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): LocationResult {
        if (!hasLocationPermission()) return LocationResult.PermissionDenied
        if (!isLocationEnabled()) return LocationResult.LocationDisabled

        val approximateOnly = isApproximateOnly()
        val request = CurrentLocationRequest.Builder()
            .setPriority(locationPriority(approximateOnly))
            .build()
        val tokenSource = CancellationTokenSource()

        return try {
            val location = fusedLocationClient.getCurrentLocation(request, tokenSource.token)
                .await(tokenSource)
                ?: fusedLocationClient.lastLocation.await()

            if (location != null) {
                LocationResult.Success(location.toUserLocation(isApproximate = approximateOnly))
            } else {
                LocationResult.Unavailable
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            LocationResult.PermissionDenied
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get current location", e)
            LocationResult.Unavailable
        }
    }

    @SuppressLint("MissingPermission")
    override fun observeLocationUpdates(intervalMillis: Long): Flow<UserLocation> = callbackFlow {
        if (!hasLocationPermission() || !isLocationEnabled()) {
            close()
            return@callbackFlow
        }

        val approximateOnly = isApproximateOnly()
        val priority = locationPriority(approximateOnly)
        val receivedLiveUpdate = AtomicBoolean(false)

        // Emit cached last location once for immediate UI feedback unless a live fix already arrived.
        fusedLocationClient.lastLocation.addOnSuccessListener { cachedLocation ->
            if (!receivedLiveUpdate.get()) {
                cachedLocation?.let { location ->
                    trySend(location.toUserLocation(isApproximate = approximateOnly))
                }
            }
        }

        val request = LocationRequest.Builder(priority, intervalMillis)
            .setMinUpdateDistanceMeters(LocationConstants.MIN_UPDATE_DISTANCE_METERS)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: GmsLocationResult) {
                result.lastLocation?.let { location ->
                    receivedLiveUpdate.set(true)
                    trySend(location.toUserLocation(isApproximate = isApproximateOnly()))
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(
            request,
            callback,
            Looper.getMainLooper(),
        ).addOnFailureListener { error ->
            Log.w(TAG, "Failed to request location updates", error)
            close()
        }

        awaitClose {
            fusedLocationClient.removeLocationUpdates(callback)
        }
    }

    private fun isLocationEnabled(): Boolean {
        val locationManager = context.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(locationManager)
    }

    private fun hasLocationPermission(): Boolean =
        hasFineLocationPermission() || hasCoarseLocationPermission()

    private fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    private fun hasCoarseLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    private fun isApproximateOnly(): Boolean =
        !hasFineLocationPermission() && hasCoarseLocationPermission()

    private fun locationPriority(approximateOnly: Boolean): Int =
        if (approximateOnly) {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        } else {
            Priority.PRIORITY_HIGH_ACCURACY
        }

    private companion object {
        private const val TAG = "FusedLocationClient"
    }
}

internal fun Location.toUserLocation(isApproximate: Boolean): UserLocation = UserLocation(
    latitude = latitude,
    longitude = longitude,
    accuracyMeters = if (hasAccuracy()) accuracy else null,
    timestampMillis = time,
    isApproximate = isApproximate,
)
