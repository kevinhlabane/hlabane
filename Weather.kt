package com.hlabane.tvhome

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class Place(val label: String, val lat: Double, val lon: Double)
data class Weather(val tempC: Int, val label: String)

fun hasLocationPermission(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

@Suppress("DEPRECATION")
suspend fun resolvePlace(ctx: Context): Place = withContext(Dispatchers.IO) {
    val fallback = Place(Config.HOME_LABEL, Config.HOME_LAT, Config.HOME_LON)
    if (!hasLocationPermission(ctx)) return@withContext fallback
    val manager = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val best: Location? = runCatching {
        manager.getProviders(true).mapNotNull { manager.getLastKnownLocation(it) }.maxByOrNull { it.time }
    }.getOrNull() ?: return@withContext fallback
    val loc = best ?: return@withContext fallback
    val name = runCatching {
        if (Geocoder.isPresent()) Geocoder(ctx, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
            ?.firstOrNull()?.let { it.locality ?: it.subAdminArea ?: it.adminArea } else null
    }.getOrNull()
    Place(name ?: "${"%.2f".format(loc.latitude)}, ${"%.2f".format(loc.longitude)}", loc.latitude, loc.longitude)
}

suspend fun fetchWeather(lat: Double, lon: Double): Weather? = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        val current = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).getJSONObject("current")
        Weather(Math.round(current.getDouble("temperature_2m")).toInt(), describe(current.getInt("weather_code")))
    }.getOrNull()
}

private fun describe(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    in 51..57 -> "Drizzle"
    in 61..67 -> "Rain"
    in 71..77 -> "Snow"
    in 80..82 -> "Showers"
    85, 86 -> "Snow showers"
    in 95..99 -> "Thunderstorm"
    else -> "Cloudy"
}
