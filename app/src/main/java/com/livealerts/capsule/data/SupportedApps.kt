package com.livealerts.capsule.data

/** [key] is a package name, or a "feature:*" key for system-level sources. */
data class SupportedApp(val label: String, val key: String, val group: String)

object SupportedApps {
    const val FEATURE_CALLS = "feature:calls"
    const val FEATURE_CLOCK = "feature:clock"
    const val FEATURE_SCREEN_RECORD = "feature:screen_record"
    const val FEATURE_HOTSPOT = "feature:hotspot"
    const val FEATURE_PROGRESS = "feature:live_updates"
    const val FEATURE_CHARGING = "feature:charging"

    const val SPOTIFY = "com.spotify.music"
    const val YT_MUSIC = "com.google.android.apps.youtube.music"
    const val APPLE_MUSIC = "com.apple.android.music"
    const val JIOSAAVN = "com.jio.media.jiobeats"
    const val YOUTUBE = "com.google.android.youtube"

    const val ZOMATO = "com.application.zomato"
    const val SWIGGY = "in.swiggy.android"
    const val BLINKIT = "com.grofers.customerapp"
    const val ZEPTO = "com.zeptoconsumerapp"
    const val OLA = "com.olacabs.customer"
    const val UBER = "com.ubercab"
    const val MAPS = "com.google.android.apps.maps"

    val clockPackages = setOf("com.google.android.deskclock", "com.android.deskclock")
    val knownMedia = setOf(SPOTIFY, YT_MUSIC, APPLE_MUSIC, JIOSAAVN, YOUTUBE)

    val all = listOf(
        SupportedApp("Spotify", SPOTIFY, "Media"),
        SupportedApp("YouTube Music", YT_MUSIC, "Media"),
        SupportedApp("Apple Music", APPLE_MUSIC, "Media"),
        SupportedApp("JioSaavn", JIOSAAVN, "Media"),
        SupportedApp("YouTube", YOUTUBE, "Media"),
        SupportedApp("Clock timers & stopwatch", FEATURE_CLOCK, "System"),
        SupportedApp("Phone & WhatsApp calls", FEATURE_CALLS, "System"),
        SupportedApp("Screen recording", FEATURE_SCREEN_RECORD, "System"),
        SupportedApp("Hotspot", FEATURE_HOTSPOT, "System"),
        SupportedApp("Charging", FEATURE_CHARGING, "System"),
        SupportedApp("Android Live Updates / progress", FEATURE_PROGRESS, "System"),
        SupportedApp("Zomato", ZOMATO, "Delivery & rides"),
        SupportedApp("Swiggy", SWIGGY, "Delivery & rides"),
        SupportedApp("Blinkit", BLINKIT, "Delivery & rides"),
        SupportedApp("Zepto", ZEPTO, "Delivery & rides"),
        SupportedApp("Ola", OLA, "Delivery & rides"),
        SupportedApp("Uber", UBER, "Delivery & rides"),
        SupportedApp("Google Maps navigation", MAPS, "Delivery & rides")
    )
}
