package com.example.azantimeultrainstinct.data.api

import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.azantimeultrainstinct.data.model.CalculationMethod
import com.example.azantimeultrainstinct.data.model.GregorianDate
import com.example.azantimeultrainstinct.data.model.HijriDate
import com.example.azantimeultrainstinct.data.model.LocationInfo
import com.example.azantimeultrainstinct.data.model.PrayerTimings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class PrayerResponseData(
    val timings: PrayerTimings,
    val hijriDate: HijriDate,
    val gregorianDate: GregorianDate,
    val location: LocationInfo
)

class PrayerTimeRepository(private val context: Context) {

    private val geoPrefs = context.getSharedPreferences("azan_geo_cache", Context.MODE_PRIVATE)

    suspend fun getPrayerTimes(
        latitude: Double,
        longitude: Double,
        method: CalculationMethod = CalculationMethod.MWL,
        knownLocation: LocationInfo? = null
    ): Result<PrayerResponseData> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = System.currentTimeMillis() / 1000
            val urlString = "https://api.aladhan.com/v1/timings/$timestamp?latitude=$latitude&longitude=$longitude&method=${method.id}"
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                doInput = true
            }

            val jsonString = try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("API returned HTTP error ${connection.responseCode}")
                }
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
            val root = JSONObject(jsonString)
            if (root.getInt("code") != 200) {
                throw Exception("API error: ${root.optString("status")}")
            }

            val dataObj = root.getJSONObject("data")
            val timingsObj = dataObj.getJSONObject("timings")

            // Clean timing strings (API sometimes appends " (EST)")
            fun cleanTime(raw: String): String = raw.split(" ").firstOrNull() ?: raw

            val timings = PrayerTimings(
                fajr = cleanTime(timingsObj.getString("Fajr")),
                sunrise = cleanTime(timingsObj.getString("Sunrise")),
                dhuhr = cleanTime(timingsObj.getString("Dhuhr")),
                asr = cleanTime(timingsObj.getString("Asr")),
                sunset = cleanTime(timingsObj.getString("Sunset")),
                maghrib = cleanTime(timingsObj.getString("Maghrib")),
                isha = cleanTime(timingsObj.getString("Isha")),
                imsak = cleanTime(timingsObj.getString("Imsak")),
                midnight = cleanTime(timingsObj.getString("Midnight"))
            )

            val dateObj = dataObj.getJSONObject("date")
            val hijriObj = dateObj.getJSONObject("hijri")
            val hijriMonthObj = hijriObj.getJSONObject("month")
            val designationObj = hijriObj.getJSONObject("designation")

            val hijriDate = HijriDate(
                day = hijriObj.getString("day"),
                monthEn = hijriMonthObj.getString("en"),
                monthAr = hijriMonthObj.optString("ar", ""),
                year = hijriObj.getString("year"),
                designation = designationObj.optString("abbreviation", "AH")
            )

            val gregObj = dateObj.getJSONObject("gregorian")
            val gregMonthObj = gregObj.getJSONObject("month")

            val gregorianDate = GregorianDate(
                date = gregObj.getString("date"),
                format = gregObj.optString("format", "DD-MM-YYYY"),
                day = gregObj.getString("day"),
                monthEn = gregMonthObj.getString("en"),
                year = gregObj.getString("year")
            )

            val metaObj = dataObj.getJSONObject("meta")
            val timezone = metaObj.optString("timezone", "")

            val (cityName, countryName) = if (knownLocation != null && knownLocation.city.isNotBlank()) {
                knownLocation.city to knownLocation.country
            } else {
                resolveLocationNames(latitude, longitude, timezone)
            }

            val locationInfo = LocationInfo(
                latitude = latitude,
                longitude = longitude,
                city = cityName,
                country = countryName,
                timezone = timezone
            )

            PrayerResponseData(
                timings = timings,
                hijriDate = hijriDate,
                gregorianDate = gregorianDate,
                location = locationInfo
            )
        }
    }

    private fun resolveLocationNames(latitude: Double, longitude: Double, timezoneFallback: String): Pair<String, String> {
        val cacheKey = String.format(Locale.US, "%.2f,%.2f", latitude, longitude)
        val cachedCity = geoPrefs.getString("city_$cacheKey", null)
        val cachedCountry = geoPrefs.getString("country_$cacheKey", null)
        if (!cachedCity.isNullOrBlank()) {
            return Pair(cachedCity, cachedCountry.orEmpty())
        }

        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val city = address.locality ?: address.subAdminArea ?: address.adminArea ?: ""
                val country = address.countryName ?: ""
                if (city.isNotBlank()) {
                    geoPrefs.edit()
                        .putString("city_$cacheKey", city)
                        .putString("country_$cacheKey", country)
                        .apply()
                }
                Pair(city, country)
            } else {
                Pair(timezoneFallback.substringAfter("/").replace("_", " "), "")
            }
        } catch (e: Exception) {
            Pair(timezoneFallback.substringAfter("/").replace("_", " "), "")
        }
    }
}
