package com.hlabane.tvhome

object Config {
    const val DISPLAY_NAME = "HLABANE"
    // Optional: shown under the name. Leave empty to hide it.
    const val DEVICE_EMAIL = ""
    // Used for weather and the location chip until the TV gives a real location.
    const val HOME_LABEL = "Barberton"
    const val HOME_LAT = -25.787
    const val HOME_LON = 31.054

    // Netflix and DStv do not share watch data with other apps, so edit these by hand.
    // Optional artwork: drop recent_art.jpg / live_art.jpg into app/src/main/res/drawable-nodpi/
    const val RECENT_TITLE = "Interstellar"
    const val RECENT_TIME_LEFT = "2h 17m left"
    const val RECENT_PROGRESS = 0.22f
    const val LIVE_TITLE = "Premier League Live"
    const val LIVE_SUBTITLE = "SuperSport Grandstand"
}
