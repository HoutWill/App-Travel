package com.example.travelapp.core.util

import android.content.Context
import android.net.Uri

enum class SocialPlatform(val label: String) {
    PINTEREST("Pinterest"),
}

object SocialSearchHelper {
    fun openPinterestSearch(context: Context, query: String) {
        val q = Uri.encode(query)
        ExternalLinkHelper.openUrl(context, "https://www.pinterest.com/search/videos/?q=$q")
    }

    fun openPinterestPin(context: Context, pinId: String) {
        val clean = pinId.filter { it.isDigit() }
        ExternalLinkHelper.openUrl(context, "https://www.pinterest.com/pin/$clean/")
    }

    fun openPinterestProfile(context: Context, username: String) {
        val clean = username.trim().removePrefix("@").removePrefix("/").removeSuffix("/")
        ExternalLinkHelper.openUrl(context, "https://www.pinterest.com/$clean/")
    }

    fun openTikTok(context: Context, query: String) {
        val q = Uri.encode(query)
        ExternalLinkHelper.openUrl(context, "https://www.tiktok.com/search?q=$q")
    }

    fun openYouTube(context: Context, query: String) {
        val q = Uri.encode(query)
        ExternalLinkHelper.openUrl(context, "https://www.youtube.com/results?search_query=$q")
    }

    fun openFacebook(context: Context, query: String) {
        val q = Uri.encode(query)
        ExternalLinkHelper.openUrl(context, "https://www.facebook.com/search/top/?q=$q")
    }

    fun openPlatform(context: Context, platform: SocialPlatform, query: String) {
        when (platform) {
            SocialPlatform.PINTEREST -> openPinterestSearch(context, query)
        }
    }
}
