package com.example.azantimeultrainstinct.data.api

import com.example.azantimeultrainstinct.data.model.AppLanguage
import com.example.azantimeultrainstinct.data.model.AyahOfTheDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import kotlin.random.Random

class AyahRepository {

    suspend fun getAyahOfTheDay(
        language: AppLanguage,
        randomize: Boolean = false
    ): Result<AyahOfTheDay> = withContext(Dispatchers.IO) {
        runCatching {
            val ayahNumber = if (randomize) {
                Random.nextInt(1, 6237)
            } else {
                val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                ((dayOfYear * 17 + 42) % 6236) + 1
            }

            val translationEdition = when (language) {
                AppLanguage.ENGLISH -> "en.sahih"
                AppLanguage.TURKISH -> "tr.diyanet"
                AppLanguage.GERMAN -> "de.bubenheim"
            }
            val urlString = "https://api.alquran.cloud/v1/ayah/$ayahNumber/editions/quran-uthmani,$translationEdition"
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                doInput = true
            }

            val responseText = try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("HTTP ${connection.responseCode} while fetching Ayah")
                }
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
            val root = JSONObject(responseText)

            if (root.getInt("code") != 200) {
                throw Exception("API Error: ${root.optString("status")}")
            }

            val dataArray = root.getJSONArray("data")
            if (dataArray.length() < 2) {
                throw Exception("Incomplete Ayah data received")
            }

            val arabicObj = dataArray.getJSONObject(0)
            val translationObj = dataArray.getJSONObject(1)

            val surahObj = arabicObj.getJSONObject("surah")

            AyahOfTheDay(
                number = arabicObj.getInt("number"),
                arabicText = arabicObj.getString("text"),
                translation = translationObj.getString("text"),
                surahNumber = surahObj.getInt("number"),
                surahNameArabic = surahObj.getString("name"),
                surahNameEnglish = surahObj.getString("englishName"),
                ayahNumberInSurah = arabicObj.getInt("numberInSurah")
            )
        }
    }
}
