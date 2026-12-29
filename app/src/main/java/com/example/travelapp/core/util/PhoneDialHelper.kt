package com.example.travelapp.core.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

object PhoneDialHelper {
    fun dial(context: Context, phoneNumber: String) {
        val clean = phoneNumber.replace(" ", "")
        try {
            val intent = Intent(Intent.ACTION_DIAL, "tel:$clean".toUri())
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open phone dialer", Toast.LENGTH_SHORT).show()
        }
    }
}
