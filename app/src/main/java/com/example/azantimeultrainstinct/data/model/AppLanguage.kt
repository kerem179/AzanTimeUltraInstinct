package com.example.azantimeultrainstinct.data.model

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    TURKISH("tr", "Türkçe"),
    GERMAN("de", "Deutsch")
}

object AppStrings {
    fun get(language: AppLanguage): StringMap = when (language) {
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.TURKISH -> TurkishStrings
        AppLanguage.GERMAN -> GermanStrings
    }
}

interface StringMap {
    // Navigation & App Bar
    val navPrayers: String
    val navQibla: String
    val navTasbih: String
    val navMore: String
    val navSettings: String

    // Prayer Names
    val prayerFajr: String
    val prayerSunrise: String
    val prayerDhuhr: String
    val prayerAsr: String
    val prayerMaghrib: String
    val prayerIsha: String

    // Home Screen & Cards
    val detectingLocation: String
    val unableToLoad: String
    val retryGps: String
    val autoGpsActive: String
    val locationSet: String
    val detectedLocation: String
    val hijriDateLabel: String
    val gregorianDateLabel: String
    val nextAzan: String
    val upcomingPrayer: String
    val remaining: String
    val todaysPrayers: String
    val nextAzanLabel: String
    val ayahOfTheDay: String
    val enableGpsTitle: String
    val enableGpsDesc: String
    val enableButton: String

    // Suhoor & Iftar Card
    val suhoorIftarTitle: String
    val suhoorEndLabel: String
    val iftarTimeLabel: String

    // Tasbih Screen
    val tasbihTitle: String
    val subhanallah: String
    val alhamdulillah: String
    val allahuakbar: String
    val customDhikr: String
    val resetCounter: String
    val dhikrCompleted: String
    val totalCountLabel: String

    // Qibla Screen
    val qiblaCompassTitle: String
    val facingQibla: String
    val directlyAligned: String
    fun turnRight(degrees: Int): String
    val rotateClockwise: String
    fun turnLeft(degrees: Int): String
    val rotateCounterClockwise: String
    val targetQibla: String
    val phoneHeading: String
    val distanceLabel: String
    val kmSuffix: String
    val holdFlatNotice: String

    // Settings Screen
    val autoGpsTitle: String
    val autoGpsDesc: String
    val detectButton: String
    val prayerSettingsHeader: String
    val calculationMethodTitle: String
    val autoMethodOptionTitle: String
    val autoMethodOptionSub: String
    val generalSettingsHeader: String
    val appLanguageTitle: String

    // More / Quran Screen
    val moreSubtitle: String
    val quranTitle: String
    val quranSubtitle: String
    val quranFeatureDesc: String
    val continueReading: String
    val searchSurahHint: String
    val versesLabel: String
    val quranLoadError: String
    val retryButton: String
    val previousSurah: String
    val nextSurah: String
    val reciterLabel: String
    val chooseReciter: String
    val audioError: String
}

object EnglishStrings : StringMap {
    override val navPrayers = "Prayer Times"
    override val navQibla = "Qibla"
    override val navTasbih = "Tasbih"
    override val navMore = "More"
    override val navSettings = "Settings"

    override val prayerFajr = "Fajr"
    override val prayerSunrise = "Sunrise"
    override val prayerDhuhr = "Dhuhr"
    override val prayerAsr = "Asr"
    override val prayerMaghrib = "Maghrib"
    override val prayerIsha = "Isha"

    override val detectingLocation = "Detecting Location & Fetching Prayer Times..."
    override val unableToLoad = "Unable to load Prayer Times"
    override val retryGps = "Retry GPS Sync"
    override val autoGpsActive = "Auto GPS Active"
    override val locationSet = "Location Set"
    override val detectedLocation = "Detected Location"
    override val hijriDateLabel = "Hijri Date"
    override val gregorianDateLabel = "Gregorian"
    override val nextAzan = "NEXT AZAN"
    override val upcomingPrayer = "Upcoming Prayer"
    override val remaining = "Remaining"
    override val todaysPrayers = "TODAY'S PRAYERS"
    override val nextAzanLabel = "Next Azan"
    override val ayahOfTheDay = "AYAH OF THE DAY"
    override val enableGpsTitle = "Auto GPS Location"
    override val enableGpsDesc = "Enable GPS to get exact local prayer times"
    override val enableButton = "Enable"

    override val suhoorIftarTitle = "FASTING TIMES (SUHOOR & IFTAR)"
    override val suhoorEndLabel = "Suhoor Ends (Fajr)"
    override val iftarTimeLabel = "Iftar Time (Maghrib)"

    override val tasbihTitle = "DIGITAL TASBIH"
    override val subhanallah = "SubhanAllah"
    override val alhamdulillah = "Alhamdulillah"
    override val allahuakbar = "Allahu Akbar"
    override val customDhikr = "Astaghfirullah"
    override val resetCounter = "Reset"
    override val dhikrCompleted = "Target of 33 Reached!"
    override val totalCountLabel = "Total Count"

    override val qiblaCompassTitle = "QIBLA COMPASS"
    override val facingQibla = "Facing Qibla (Kaaba)"
    override val directlyAligned = "You are directly aligned with Mecca"
    override fun turnRight(degrees: Int) = "Turn Right $degrees°"
    override val rotateClockwise = "Rotate phone clockwise to face Mecca"
    override fun turnLeft(degrees: Int) = "Turn Left $degrees°"
    override val rotateCounterClockwise = "Rotate phone counter-clockwise to face Mecca"
    override val targetQibla = "Target Qibla"
    override val phoneHeading = "Phone Heading"
    override val distanceLabel = "Distance"
    override val kmSuffix = "km"
    override val holdFlatNotice = "Hold phone flat & away from magnets for best accuracy"

    override val autoGpsTitle = "Automatic GPS Location"
    override val autoGpsDesc = "Recalculates exact high-precision prayer times based on device coordinates"
    override val detectButton = "Detect"
    override val prayerSettingsHeader = "PRAYER SETTINGS"
    override val calculationMethodTitle = "Calculation Method"
    override val autoMethodOptionTitle = "Auto (Recommended - Location Based)"
    override val autoMethodOptionSub = "Automatically picks official authority for your country (Diyanet for Turkey, ISNA for North America, etc.)"
    override val generalSettingsHeader = "GENERAL SETTINGS"
    override val appLanguageTitle = "App Language / Sprache"

    override val moreSubtitle = "Explore extra features and resources"
    override val quranTitle = "Al-Quran"
    override val quranSubtitle = "114 Surahs • Read & Listen"
    override val quranFeatureDesc = "Browse Arabic text, translations, and audio recitations"
    override val continueReading = "Continue"
    override val searchSurahHint = "Search Surah name or number..."
    override val versesLabel = "verses"
    override val quranLoadError = "Unable to load Quran"
    override val retryButton = "Retry"
    override val previousSurah = "Previous"
    override val nextSurah = "Next"
    override val reciterLabel = "Reciter"
    override val chooseReciter = "Choose Reciter"
    override val audioError = "Unable to play audio"
}

object TurkishStrings : StringMap {
    override val navPrayers = "Ezan Vakitleri"
    override val navQibla = "Kıble"
    override val navTasbih = "Zikirmatik"
    override val navMore = "Daha Fazla"
    override val navSettings = "Ayarlar"

    override val prayerFajr = "İmsak"
    override val prayerSunrise = "Güneş"
    override val prayerDhuhr = "Öğle"
    override val prayerAsr = "İkindi"
    override val prayerMaghrib = "Akşam"
    override val prayerIsha = "Yatsı"

    override val detectingLocation = "Konum Tespit Ediliyor & Vakitler Alınıyor..."
    override val unableToLoad = "Ezan Vakitleri Yüklenemedi"
    override val retryGps = "GPS'i Yeniden Senkronize Et"
    override val autoGpsActive = "Otomatik GPS Aktif"
    override val locationSet = "Konum Ayarlandı"
    override val detectedLocation = "Tespit Edilen Konum"
    override val hijriDateLabel = "Hicri Tarih"
    override val gregorianDateLabel = "Miladi Tarih"
    override val nextAzan = "SONRAKİ EZAN"
    override val upcomingPrayer = "Gelecek Vakit"
    override val remaining = "Kalan Süre"
    override val todaysPrayers = "BUGÜNKÜ VAKİTLER"
    override val nextAzanLabel = "Sıradaki Ezan"
    override val ayahOfTheDay = "GÜNÜN AYETİ"
    override val enableGpsTitle = "Otomatik GPS Konumu"
    override val enableGpsDesc = "Tam ezan vakitleri için GPS'i etkinleştirin"
    override val enableButton = "Etkinleştir"

    override val suhoorIftarTitle = "ORUÇ VAKİTLERİ (SAHUR & İFTAR)"
    override val suhoorEndLabel = "Sahur Bitiş (İmsak)"
    override val iftarTimeLabel = "İftar Vakti (Akşam)"

    override val tasbihTitle = "DİJİTAL ZİKİRMATİK"
    override val subhanallah = "Süphanallah"
    override val alhamdulillah = "Elhamdülillah"
    override val allahuakbar = "Allahü Ekber"
    override val customDhikr = "Estağfirullah"
    override val resetCounter = "Sıfırla"
    override val dhikrCompleted = "33 Hedefine Ulaşıldı!"
    override val totalCountLabel = "Toplam Sayı"

    override val qiblaCompassTitle = "KIBLE PUSULASI"
    override val facingQibla = "Kıble Yönündesiniz (Kâbe)"
    override val directlyAligned = "Mekke yönüyle tam hizalandınız"
    override fun turnRight(degrees: Int) = "Sağa Dön $degrees°"
    override val rotateClockwise = "Mekke'ye hizalanmak için telefonu saat yönünde çevirin"
    override fun turnLeft(degrees: Int) = "Sola Dön $degrees°"
    override val rotateCounterClockwise = "Mekke'ye hizalanmak için telefonu saat yönünün tersine çevirin"
    override val targetQibla = "Hedef Kıble"
    override val phoneHeading = "Telefon Yönü"
    override val distanceLabel = "Mesafe"
    override val kmSuffix = "km"
    override val holdFlatNotice = "En iyi hassasiyet için telefonu düz tutun ve mıknatıslardan uzak tutun"

    override val autoGpsTitle = "Otomatik GPS Konumu"
    override val autoGpsDesc = "Cihaz koordinatlarına göre yüksek hassasiyetli ezan vakitlerini hesaplar"
    override val detectButton = "Tespit Et"
    override val prayerSettingsHeader = "EZAN AYARLARI"
    override val calculationMethodTitle = "Hesaplama Yöntemi"
    override val autoMethodOptionTitle = "Otomatik (Önerilen - Konuma Göre)"
    override val autoMethodOptionSub = "Ülkenize özel resmi kurumu otomatik seçer (Türkiye için Diyanet, ABD için ISNA vb.)"
    override val generalSettingsHeader = "GENEL AYARLAR"
    override val appLanguageTitle = "Uygulama Dili / App Language"

    override val moreSubtitle = "Ek özellikleri ve kaynakları keşfedin"
    override val quranTitle = "Kur'an-ı Kerim"
    override val quranSubtitle = "114 Sure • Oku ve Dinle"
    override val quranFeatureDesc = "Arapça metin, meal ve sesli tilavet"
    override val continueReading = "Devam et"
    override val searchSurahHint = "Sure adı veya numarası ara..."
    override val versesLabel = "ayet"
    override val quranLoadError = "Kur'an yüklenemedi"
    override val retryButton = "Tekrar Dene"
    override val previousSurah = "Önceki"
    override val nextSurah = "Sonraki"
    override val reciterLabel = "Kari"
    override val chooseReciter = "Kari Seç"
    override val audioError = "Ses oynatılamadı"
}

object GermanStrings : StringMap {
    override val navPrayers = "Gebetszeiten"
    override val navQibla = "Qibla"
    override val navTasbih = "Tasbih"
    override val navMore = "Mehr"
    override val navSettings = "Einstellungen"

    override val prayerFajr = "Fadschr"
    override val prayerSunrise = "Sonnenaufgang"
    override val prayerDhuhr = "Dhuhr"
    override val prayerAsr = "Asr"
    override val prayerMaghrib = "Maghrib"
    override val prayerIsha = "Ischa"

    override val detectingLocation = "Standort wird ermittelt & Gebetszeiten geladen..."
    override val unableToLoad = "Gebetszeiten konnten nicht geladen werden"
    override val retryGps = "GPS-Synchronisierung wiederholen"
    override val autoGpsActive = "Auto-GPS aktiv"
    override val locationSet = "Standort eingestellt"
    override val detectedLocation = "Ermittelter Standort"
    override val hijriDateLabel = "Islamischer Kalender"
    override val gregorianDateLabel = "Gregorianisch"
    override val nextAzan = "NÄCHSTES GEBET"
    override val upcomingPrayer = "Nächstes Gebet"
    override val remaining = "Verbleibend"
    override val todaysPrayers = "HEUTIGE GEBETSZEITEN"
    override val nextAzanLabel = "Nächstes Gebet"
    override val ayahOfTheDay = "VERS DES TAGES"
    override val enableGpsTitle = "Automatischer GPS-Standort"
    override val enableGpsDesc = "Aktivieren Sie GPS für exakte lokale Gebetszeiten"
    override val enableButton = "Aktivieren"

    override val suhoorIftarTitle = "FASTENZEITEN (SUHOOR & IFTAR)"
    override val suhoorEndLabel = "Suhoor Ende (Fadschr)"
    override val iftarTimeLabel = "Iftar Zeit (Maghrib)"

    override val tasbihTitle = "DIGITALER TASBIH"
    override val subhanallah = "SubhanAllah"
    override val alhamdulillah = "Alhamdulillah"
    override val allahuakbar = "Allahu Akbar"
    override val customDhikr = "Astaghfirullah"
    override val resetCounter = "Zurücksetzen"
    override val dhikrCompleted = "Ziel von 33 Erreicht!"
    override val totalCountLabel = "Gesamtzahl"

    override val qiblaCompassTitle = "QIBLA-KOMPASS"
    override val facingQibla = "Richtung Kaaba (Qibla)"
    override val directlyAligned = "Sie sind genau nach Mekka ausgerichtet"
    override fun turnRight(degrees: Int) = "Nach rechts drehen $degrees°"
    override val rotateClockwise = "Drehen Sie das Telefon im Uhrzeigersinn nach Mekka"
    override fun turnLeft(degrees: Int) = "Nach links drehen $degrees°"
    override val rotateCounterClockwise = "Drehen Sie das Telefon gegen den Uhrzeigersinn nach Mekka"
    override val targetQibla = "Ziel-Qibla"
    override val phoneHeading = "Telefon-Ausrichtung"
    override val distanceLabel = "Entfernung"
    override val kmSuffix = "km"
    override val holdFlatNotice = "Für beste Genauigkeit Telefon flach und fern von Magneten halten"

    override val autoGpsTitle = "Automatischer GPS-Standort"
    override val autoGpsDesc = "Berechnet exakte Gebetszeiten basierend auf Gerätekoordinaten"
    override val detectButton = "Ermitteln"
    override val prayerSettingsHeader = "GEBETS-EINSTELLUNGEN"
    override val calculationMethodTitle = "Berechnungsmethode"
    override val autoMethodOptionTitle = "Auto (Empfohlen - Standortbasiert)"
    override val autoMethodOptionSub = "Wählt automatisch die offizielle Behörde für Ihr Land (Diyanet für Türkei, ISNA für Nordamerika usw.)"
    override val generalSettingsHeader = "ALLGEMEINE EINSTELLUNGEN"
    override val appLanguageTitle = "App-Sprache / Language"

    override val moreSubtitle = "Weitere Funktionen und Inhalte entdecken"
    override val quranTitle = "Der Koran"
    override val quranSubtitle = "114 Suren • Lesen & Anhören"
    override val quranFeatureDesc = "Arabischer Text, Übersetzung und Audio-Rezitation"
    override val continueReading = "Fortsetzen"
    override val searchSurahHint = "Surenname oder Nummer suchen..."
    override val versesLabel = "Verse"
    override val quranLoadError = "Koran konnte nicht geladen werden"
    override val retryButton = "Erneut versuchen"
    override val previousSurah = "Zurück"
    override val nextSurah = "Weiter"
    override val reciterLabel = "Rezitator"
    override val chooseReciter = "Rezitator wählen"
    override val audioError = "Audio konnte nicht abgespielt werden"
}
