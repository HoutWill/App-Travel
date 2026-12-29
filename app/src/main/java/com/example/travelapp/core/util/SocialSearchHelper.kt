package com.example.travelapp.core.util

import android.content.Context
import android.net.Uri

enum class SocialPlatform(val label: String) {
    TIKTOK("TikTok"),
    YOUTUBE("YouTube"),
    FACEBOOK("Facebook"),
}

object SocialSearchHelper {
    fun openTikTok(context: Context, query: String) {
        val q = Uri.encode(query)
        ExternalLinkHelper.openUrl(context, "https://www.tiktok.com/search?q=$q")
    }

    fun openTikTokProfile(context: Context, handle: String) {
        val clean = handle.trim().removePrefix("@")
        ExternalLinkHelper.openUrl(context, "https://www.tiktok.com/@$clean")
    }

    fun openTikTokVideo(context: Context, handle: String, videoId: String) {
        val clean = handle.trim().removePrefix("@")
        ExternalLinkHelper.openUrl(context, "https://www.tiktok.com/@$clean/video/$videoId")
    }

    fun openYouTube(context: Context, query: String) {
        val q = Uri.encode(query)
        ExternalLinkHelper.openUrl(context, "https://www.youtube.com/results?search_query=$q")
    }

    fun openYouTubeChannel(context: Context, handle: String) {
        val clean = handle.trim().removePrefix("@")
        ExternalLinkHelper.openUrl(context, "https://www.youtube.com/@$clean")
    }

    fun openYouTubeVideo(context: Context, videoId: String) {
        ExternalLinkHelper.openUrl(context, "https://www.youtube.com/watch?v=$videoId")
    }

    fun openFacebook(context: Context, query: String) {
        val q = Uri.encode(query)
        ExternalLinkHelper.openUrl(context, "https://www.facebook.com/search/top/?q=$q")
    }

    fun openFacebookPage(context: Context, pageSlug: String) {
        val clean = pageSlug.trim().removePrefix("/")
        ExternalLinkHelper.openUrl(context, "https://www.facebook.com/$clean")
    }

    fun openPlatform(context: Context, platform: SocialPlatform, query: String) {
        when (platform) {
            SocialPlatform.TIKTOK -> openTikTok(context, query)
            SocialPlatform.YOUTUBE -> openYouTube(context, query)
            SocialPlatform.FACEBOOK -> openFacebook(context, query)
        }
    }
}
