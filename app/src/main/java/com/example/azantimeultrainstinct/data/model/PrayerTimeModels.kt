package com.example.azantimeultrainstinct.data.model

data class PrayerTimings(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val sunset: String,
    val maghrib: String,
    val isha: String,
    val imsak: String,
    val midnight: String
)

data class HijriDate(
    val day: String,
    val monthEn: String,
    val monthAr: String,
    val year: String,
    val designation: String
) {
    fun formatted(): String = "$day $monthEn ($monthAr) $year $designation"
}

data class GregorianDate(
    val date: String,
    val format: String,
    val day: String,
    val monthEn: String,
    val year: String
)

data class LocationInfo(
    val latitude: Double,
    val longitude: Double,
    val city: String = "",
    val country: String = "",
    val timezone: String = ""
)

enum class CalculationMethod(val id: Int, val displayName: String) {
    MWL(3, "Muslim World League"),
    ISNA(2, "ISNA (North America)"),
    EGYPTIAN(5, "Egyptian General Authority"),
    UMM_AL_QURA(4, "Umm Al-Qura (Makkah)"),
    DUBAI(8, "Dubai"),
    QATAR(10, "Qatar"),
    TURKEY(13, "Diyanet (Turkey)"),
    SINGAPORE(11, "MUIS (Singapore)"),
    TEHRAN(7, "Institute of Geophysics (Tehran)"),
    KARACHI(1, "University of Islamic Sciences, Karachi");

    companion object {
        fun autoDetectForCountry(countryName: String, timezone: String): CalculationMethod {
            val countryLower = countryName.lowercase(java.util.Locale.getDefault())
            val tzLower = timezone.lowercase(java.util.Locale.getDefault())

            return when {
                countryLower.contains("turkey") || countryLower.contains("türkiye") || tzLower.contains("istanbul") -> TURKEY
                countryLower.contains("saudi") || countryLower.contains("arabia") || tzLower.contains("riyadh") -> UMM_AL_QURA
                countryLower.contains("emirates") || countryLower.contains("dubai") || tzLower.contains("dubai") -> DUBAI
                countryLower.contains("qatar") || tzLower.contains("qatar") -> QATAR
                countryLower.contains("egypt") || tzLower.contains("cairo") -> EGYPTIAN
                countryLower.contains("united states") || countryLower.contains("canada") || countryLower.contains("america") -> ISNA
                countryLower.contains("pakistan") || countryLower.contains("india") || countryLower.contains("bangladesh") || tzLower.contains("karachi") -> KARACHI
                countryLower.contains("singapore") || countryLower.contains("malaysia") || countryLower.contains("indonesia") -> SINGAPORE
                countryLower.contains("iran") || tzLower.contains("tehran") -> TEHRAN
                else -> MWL
            }
        }
    }
}

data class PrayerItem(
    val type: PrayerType,
    val timeFormatted: String,
    val timestampMs: Long
)

enum class PrayerType(
    val displayName: String,
    val turkishName: String,
    val germanName: String,
    val isAzan: Boolean
) {
    FAJR("Fajr", "İmsak", "Fadschr", true),
    SUNRISE("Sunrise", "Güneş", "Sonnenaufgang", false),
    DHUHR("Dhuhr", "Öğle", "Dhuhr", true),
    ASR("Asr", "İkindi", "Asr", true),
    MAGHRIB("Maghrib", "Akşam", "Maghrib", true),
    ISHA("Isha", "Yatsı", "Ischa", true);

    fun localizedName(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> turkishName
        AppLanguage.GERMAN -> germanName
        AppLanguage.ENGLISH -> displayName
    }

    fun fullLabel(language: AppLanguage): String = when (language) {
        AppLanguage.TURKISH -> "$turkishName ($displayName)"
        AppLanguage.GERMAN -> "$germanName ($displayName)"
        AppLanguage.ENGLISH -> "$displayName ($turkishName)"
    }
}

data class NextPrayerInfo(
    val prayerType: PrayerType,
    val timeFormatted: String,
    val timeRemainingMs: Long,
    val progress: Float
)
