package com.example.exitalarm.geofence

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

object GeofenceHelper {
    private const val HOME_ID = "HOME_EXIT_ZONE"

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, GeofenceExitReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            4001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    fun registerHomeZone(
        context: Context,
        lat: Double,
        lng: Double,
        radiusMeters: Float = 100f,
        onResult: (Boolean, String) -> Unit
    ) {
        val client = LocationServices.getGeofencingClient(context)
        val geofence = Geofence.Builder()
            .setRequestId(HOME_ID)
            .setCircularRegion(lat, lng, radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(0)
            .addGeofence(geofence)
            .build()

        client.addGeofences(request, pendingIntent(context))
            .addOnSuccessListener { onResult(true, "تم تثبيت نطاق البيت (${radiusMeters.toInt()}م)") }
            .addOnFailureListener { onResult(false, "تعذر التثبيت: ${it.localizedMessage}") }
    }
}
