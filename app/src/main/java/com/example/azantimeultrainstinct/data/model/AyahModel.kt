package com.example.azantimeultrainstinct.data.model

data class AyahOfTheDay(
    val number: Int,
    val arabicText: String,
    val translation: String,
    val surahNumber: Int,
    val surahNameArabic: String,
    val surahNameEnglish: String,
    val ayahNumberInSurah: Int
) {
    val referenceText: String
        get() = "Surah $surahNameEnglish [$surahNumber:$ayahNumberInSurah]"
}
