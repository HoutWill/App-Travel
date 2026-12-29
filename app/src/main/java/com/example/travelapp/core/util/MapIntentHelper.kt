package com.example.travelapp.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object MapIntentHelper {
    fun openDirections(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String,
    ) {
        val encodedLabel = Uri.encode(label)
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        val geoIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
        }
        val fallbackUri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude"
        )
        val fallbackIntent = Intent(Intent.ACTION_VIEW, fallbackUri)

        try {
            if (geoIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(geoIntent)
            } else {
                context.startActivity(fallbackIntent)
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open maps", Toast.LENGTH_SHORT).show()
        }
    }

    fun searchNearby(context: Context, query: String) {
        val encoded = Uri.encode(query)
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
            setPackage("com.google.android.apps.maps")
        }
        val fallbackIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded"),
        )
        try {
            if (geoIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(geoIntent)
            } else {
                context.startActivity(fallbackIntent)
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open maps", Toast.LENGTH_SHORT).show()
        }
    }
}
