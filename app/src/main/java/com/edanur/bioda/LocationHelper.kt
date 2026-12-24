package com.edanur.bioda


import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class LocationHelper(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private var cancellationTokenSource: CancellationTokenSource? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun fetchCurrentLocation(
        onSuccess: (Location) -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (!hasLocationPermission()) {
            onUnavailable()
            return
        }

        cancellationTokenSource?.cancel()
        val tokenSource = CancellationTokenSource()
        cancellationTokenSource = tokenSource

        try {
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).addOnSuccessListener { location ->
                if (location != null) {
                    onSuccess(location)
                } else {
                    onUnavailable()
                }
            }.addOnFailureListener {
                onUnavailable()
            }
        } catch (_: SecurityException) {
            onUnavailable()
        }
    }

    fun cancel() {
        cancellationTokenSource?.cancel()
        cancellationTokenSource = null
    }
}