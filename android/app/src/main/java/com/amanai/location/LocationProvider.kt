package com.amanai.location

import android.annotation.SuppressLint
import android.content.Context
import com.amanai.network.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

class LocationProvider(context: Context) {
    private val client = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location {
        return try {
            val loc = client.lastLocation.await()
            if (loc != null) {
                Location(loc.latitude, loc.longitude)
            } else {
                // Request active high-accuracy fresh location
                val cts = CancellationTokenSource()
                val freshLoc = client.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cts.token
                ).await()
                if (freshLoc != null) {
                    Location(freshLoc.latitude, freshLoc.longitude)
                } else {
                    Location(31.6295, -7.9811) // Realistic default coordinate (Marrakech)
                }
            }
        } catch (e: Exception) {
            Location(31.6295, -7.9811)
        }
    }
}
