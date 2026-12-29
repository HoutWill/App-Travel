package com.example.travelapp.core.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

object ExternalLinkHelper {
    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
        }
    }
}
