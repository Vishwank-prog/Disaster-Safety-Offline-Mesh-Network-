package com.example.offlinemesh

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await

object LocationHelper {
    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(context: Context) =
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation.await()
        } catch (e: Exception) {
            null
        }
}
