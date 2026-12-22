package com.example.azantimeultrainstinct.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.azantimeultrainstinct.data.api.AyahRepository
import com.example.azantimeultrainstinct.data.api.PrayerResponseData
import com.example.azantimeultrainstinct.data.api.PrayerTimeRepository
import com.example.azantimeultrainstinct.data.api.QuranRepository
import com.example.azantimeultrainstinct.data.audio.QuranAudioPlayer
import com.example.azantimeultrainstinct.data.model.AppLanguage
import com.example.azantimeultrainstinct.data.model.AyahOfTheDay
import com.example.azantimeultrainstinct.data.model.CalculationMethod
import com.example.azantimeultrainstinct.data.model.GregorianDate
import com.example.azantimeultrainstinct.data.model.HijriDate
import com.example.azantimeultrainstinct.data.model.LocationInfo
import com.example.azantimeultrainstinct.data.model.NextPrayerInfo
import com.example.azantimeultrainstinct.data.model.PrayerItem
import com.example.azantimeultrainstinct.data.model.PrayerTimings
import com.example.azantimeultrainstinct.data.model.PrayerType
import com.example.azantimeultrainstinct.data.model.QuranAudioState
import com.example.azantimeultrainstinct.data.model.QuranWordTiming
import com.example.azantimeultrainstinct.data.model.QuranReciter
import com.example.azantimeultrainstinct.data.model.QuranVerse
import com.example.azantimeultrainstinct.data.model.SurahInfo
import com.example.azantimeultrainstinct.location.LocationHelper
import com.example.azantimeultrainstinct.sensors.QiblaCompassManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

sealed interface PrayerUiState {
    object Loading : PrayerUiState
    data class Success(
        val responseData: PrayerResponseData,
        val prayerItems: List<PrayerItem>,
        val method: CalculationMethod,
        val isGpsActive: Boolean
    ) : PrayerUiState
    data class Error(val message: String) : PrayerUiState
}

class PrayerTimeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PrayerTimeRepository(application)
    private val ayahRepository = AyahRepository()
    private val quranRepository = QuranRepository(application)
    private val locationHelper = LocationHelper(application)
    private val qiblaManager = QiblaCompassManager(application)

    private val prefs = application.getSharedPreferences("azan_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow<PrayerUiState>(PrayerUiState.Loading)
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    private val _nextPrayer = MutableStateFlow<NextPrayerInfo?>(null)
    val nextPrayer: StateFlow<NextPrayerInfo?> = _nextPrayer.asStateFlow()

    private val _nextPrayerType = MutableStateFlow<PrayerType?>(null)
    val nextPrayerType: StateFlow<PrayerType?> = _nextPrayerType.asStateFlow()

    private val _ayahState = MutableStateFlow<AyahOfTheDay?>(null)
    val ayahState: StateFlow<AyahOfTheDay?> = _ayahState.asStateFlow()

    private val _azimuth = MutableStateFlow(0f)
    val azimuth: StateFlow<Float> = _azimuth.asStateFlow()

    private val _qiblaBearing = MutableStateFlow(0f)
    val qiblaBearing: StateFlow<Float> = _qiblaBearing.asStateFlow()

    private var lastKnownLocation: LocationInfo = loadCachedLocation()

    private val _userLocation = MutableStateFlow(lastKnownLocation)
    val userLocation: StateFlow<LocationInfo> = _userLocation.asStateFlow()

    private val _appLanguage = MutableStateFlow(loadLanguage())
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _isAutoMethod = MutableStateFlow(prefs.getBoolean("key_auto_method", true))
    val isAutoMethod: StateFlow<Boolean> = _isAutoMethod.asStateFlow()

    private val _freeTasbihCount = MutableStateFlow(prefs.getInt("key_free_tasbih_count", 0))
    val freeTasbihCount: StateFlow<Int> = _freeTasbihCount.asStateFlow()

    // Quran (More tab) state — loaded lazily when user opens MoreScreen
    private val _surahs = MutableStateFlow<List<SurahInfo>>(emptyList())
    val surahs: StateFlow<List<SurahInfo>> = _surahs.asStateFlow()

    private val _isLoadingSurahs = MutableStateFlow(false)
    val isLoadingSurahs: StateFlow<Boolean> = _isLoadingSurahs.asStateFlow()

    private val _surahsError = MutableStateFlow<String?>(null)
    val surahsError: StateFlow<String?> = _surahsError.asStateFlow()

    private val _selectedSurahVerses = MutableStateFlow<List<QuranVerse>>(emptyList())
    val selectedSurahVerses: StateFlow<List<QuranVerse>> = _selectedSurahVerses.asStateFlow()
    private var selectedReaderSurahId: Int? = null

    private var audioTimingSurahId: Int? = null
    private var audioWordTimingsByVerse: Map<Int, List<QuranWordTiming>> = emptyMap()

    private val _isLoadingVerses = MutableStateFlow(false)
    val isLoadingVerses: StateFlow<Boolean> = _isLoadingVerses.asStateFlow()

    private val _versesError = MutableStateFlow<String?>(null)
    val versesError: StateFlow<String?> = _versesError.asStateFlow()

    private val _lastReadSurahId = MutableStateFlow(prefs.getInt("key_last_surah_id", 0).takeIf { it > 0 })
    val lastReadSurahId: StateFlow<Int?> = _lastReadSurahId.asStateFlow()

    private val _arabicFontSizeSp = MutableStateFlow(prefs.getFloat("key_quran_font_sp", 24f).coerceIn(18f, 36f))
    val arabicFontSizeSp: StateFlow<Float> = _arabicFontSizeSp.asStateFlow()

    private val audioPlayer = QuranAudioPlayer(
        onCompleted = { completedId ->
            val next = _surahs.value.firstOrNull { it.id == completedId + 1 }
            if (next != null) {
                playSurah(next)
            }
        }
    )
    val quranAudioState: StateFlow<QuranAudioState> = audioPlayer.state

    private var loadedSurahsLanguage: AppLanguage? = null
    private var currentMethod: CalculationMethod = loadCachedMethod()
    private var timerJob: Job? = null
    private var loadJob: Job? = null
    private var compassJob: Job? = null
    private var versesJob: Job? = null
    private var audioFetchJob: Job? = null
    private var calendarWarmJob: Job? = null
    private var appIsVisible = false
    private var latestPrayerItems: List<PrayerItem>? = null

    init {
        val savedReciterId = prefs.getInt("key_quran_reciter_id", QuranReciter.DEFAULT_RECITERS.first().id)
        val savedReciter = QuranReciter.DEFAULT_RECITERS.firstOrNull { it.id == savedReciterId }
            ?: QuranReciter.DEFAULT_RECITERS.first()
        audioPlayer.setReciter(savedReciter)

        _qiblaBearing.value = QiblaCompassManager.calculateQiblaBearing(
            lastKnownLocation.latitude,
            lastKnownLocation.longitude
        )

        // Show cached prayer times & daily ayah immediately on startup (no loading screen wait)
        loadCachedPrayerData()?.let { cached ->
            val items = buildPrayerItems(cached.timings, cached.location.timezone)
            _uiState.value = PrayerUiState.Success(
                responseData = cached,
                prayerItems = items,
                method = currentMethod,
                isGpsActive = locationHelper.hasLocationPermission()
            )
            startCountdownTimer(items)
        }
        loadCachedPrayerCalendarForToday()
        loadCachedAyah(_appLanguage.value)?.let { _ayahState.value = it }

        // Refresh in background without blocking the UI
        loadPrayerTimesWithGps(showLoadingIfEmpty = _uiState.value !is PrayerUiState.Success)
        if (_ayahState.value == null) {
            fetchAyah()
        }
    }

    fun incrementFreeTasbih() {
        val nextFree = _freeTasbihCount.value + 1
        _freeTasbihCount.value = nextFree
        prefs.edit().putInt("key_free_tasbih_count", nextFree).apply()
    }

    fun resetFreeTasbih() {
        _freeTasbihCount.value = 0
        prefs.edit().putInt("key_free_tasbih_count", 0).apply()
    }

    fun setAppLanguage(language: AppLanguage) {
        if (_appLanguage.value == language) return
        prefs.edit().putString("key_language", language.name).apply()
        _appLanguage.value = language
        val cached = loadCachedAyah(language)
        if (cached != null) {
            _ayahState.value = cached
        } else {
            fetchAyah()
        }
        selectedReaderSurahId?.let(::loadSurahVerses)
    }

    private fun loadLanguage(): AppLanguage {
        val saved = prefs.getString("key_language", AppLanguage.ENGLISH.name)
        return try {
            AppLanguage.valueOf(saved ?: AppLanguage.ENGLISH.name)
        } catch (e: Exception) {
            AppLanguage.ENGLISH
        }
    }

    fun fetchAyah(randomize: Boolean = false) {
        viewModelScope.launch {
            val lang = _appLanguage.value
            ayahRepository.getAyahOfTheDay(lang, randomize).onSuccess { ayah ->
                _ayahState.value = ayah
                if (!randomize) {
                    saveCachedAyah(lang, ayah)
                }
            }
        }
    }

    fun loadSurahsIfNeeded(force: Boolean = false) {
        val lang = _appLanguage.value
        if (!force && loadedSurahsLanguage == lang && _surahs.value.isNotEmpty()) return

        viewModelScope.launch {
            _isLoadingSurahs.value = true
            _surahsError.value = null
            quranRepository.getSurahs(lang)
                .onSuccess { list ->
                    _surahs.value = list
                    loadedSurahsLanguage = lang
                    quranAudioState.value.surahId
                        ?.let { activeSurahId -> list.firstOrNull { it.id == activeSurahId } }
                        ?.let(audioPlayer::updateSurahInfo)
                }
                .onFailure { error ->
                    _surahsError.value = error.localizedMessage ?: "Network error"
                }
            _isLoadingSurahs.value = false
        }
    }

    fun loadSurahVerses(chapterId: Int) {
        selectedReaderSurahId = chapterId
        _lastReadSurahId.value = chapterId
        prefs.edit().putInt("key_last_surah_id", chapterId).apply()

        versesJob?.cancel()
        versesJob = viewModelScope.launch {
            _isLoadingVerses.value = true
            _versesError.value = null
            _selectedSurahVerses.value = emptyList()
            quranRepository.getSurahVerses(chapterId, _appLanguage.value)
                .onSuccess { list ->
                    val timings = if (audioTimingSurahId == chapterId) audioWordTimingsByVerse else emptyMap()
                    _selectedSurahVerses.value = list.map { verse ->
                        verse.copy(wordTimings = timings[verse.verseNumber].orEmpty())
                    }
                }
                .onFailure { error ->
                    _versesError.value = error.localizedMessage ?: "Failed to load Surah"
                }
            _isLoadingVerses.value = false
        }
    }

    fun clearSelectedSurah() {
        versesJob?.cancel()
        selectedReaderSurahId = null
        _selectedSurahVerses.value = emptyList()
        _versesError.value = null
        _isLoadingVerses.value = false
    }

    fun adjustArabicFontSize(deltaSp: Float) {
        val next = (_arabicFontSizeSp.value + deltaSp).coerceIn(18f, 36f)
        _arabicFontSizeSp.value = next
        prefs.edit().putFloat("key_quran_font_sp", next).apply()
    }

    fun selectReciter(reciter: QuranReciter) {
        prefs.edit().putInt("key_quran_reciter_id", reciter.id).apply()
        val currentState = quranAudioState.value
        val wasActiveSurahId = currentState.surahId
        val shouldRestart = wasActiveSurahId != null && (currentState.isPlaying || currentState.isBuffering)
        audioPlayer.setReciter(reciter)
        if (shouldRestart) {
            _surahs.value.firstOrNull { it.id == wasActiveSurahId }?.let { playSurah(it, reciter) }
        }
    }

    fun playOrToggleSurah(surah: SurahInfo) {
        val current = quranAudioState.value
        if (current.surahId == surah.id && current.error == null && (current.isPlaying || current.durationMs > 0)) {
            audioPlayer.togglePlayPause()
        } else {
            playSurah(surah)
        }
    }

    fun playSurah(surah: SurahInfo, reciter: QuranReciter = quranAudioState.value.reciter) {
        audioFetchJob?.cancel()
        _lastReadSurahId.value = surah.id
        prefs.edit().putInt("key_last_surah_id", surah.id).apply()
        audioTimingSurahId = null
        audioWordTimingsByVerse = emptyMap()
        _selectedSurahVerses.value = _selectedSurahVerses.value.map { verse ->
            verse.copy(wordTimings = emptyList())
        }
        audioPlayer.startBuffering(surah, reciter)

        audioFetchJob = viewModelScope.launch {
            quranRepository.getTimedChapterAudio(surah.id, reciter.name)
                .onSuccess { timedAudio ->
                    audioTimingSurahId = surah.id
                    audioWordTimingsByVerse = timedAudio.wordTimingsByVerse
                    if (_selectedSurahVerses.value.firstOrNull()?.verseKey?.startsWith("${surah.id}:") == true) {
                        _selectedSurahVerses.value = _selectedSurahVerses.value.map { verse ->
                            verse.copy(wordTimings = timedAudio.wordTimingsByVerse[verse.verseNumber].orEmpty())
                        }
                    }
                    audioPlayer.playUrl(timedAudio.audioUrl, surah, reciter)
                }
                .onFailure {
                    // Preserve playback if this reciter is not available in the timed catalogue.
                    quranRepository.getChapterAudioUrl(surah.id, reciter.id)
                        .onSuccess { url -> audioPlayer.playUrl(url, surah, reciter) }
                        .onFailure { error ->
                            audioPlayer.setError(error.localizedMessage ?: "Unable to load audio")
                        }
                }
        }
    }

    fun toggleAudioPlayPause() {
        val current = quranAudioState.value
        if (current.error != null && current.surahId != null) {
            _surahs.value.firstOrNull { it.id == current.surahId }?.let { playSurah(it) }
        } else {
            audioPlayer.togglePlayPause()
        }
    }

    fun seekAudioTo(positionMs: Int) {
        audioPlayer.seekTo(positionMs)
    }

    fun seekAudioBy(deltaMs: Int) {
        audioPlayer.seekBy(deltaMs)
    }

    fun stopAudio() {
        audioFetchJob?.cancel()
        audioPlayer.stop()
    }

    override fun onCleared() {
        audioFetchJob?.cancel()
        calendarWarmJob?.cancel()
        timerJob?.cancel()
        audioPlayer.release()
        super.onCleared()
    }

    fun setAutoCalculationMethod(isAuto: Boolean) {
        prefs.edit().putBoolean("key_auto_method", isAuto).apply()
        _isAutoMethod.value = isAuto
        if (isAuto) {
            val detected = CalculationMethod.autoDetectForCountry(
                lastKnownLocation.country,
                lastKnownLocation.timezone
            )
            currentMethod = detected
            saveCachedMethod(detected)
        }
        loadPrayerTimes(lastKnownLocation.latitude, lastKnownLocation.longitude, isGps = locationHelper.hasLocationPermission())
    }

    fun setCalculationMethod(method: CalculationMethod) {
        prefs.edit().putBoolean("key_auto_method", false).apply()
        _isAutoMethod.value = false
        currentMethod = method
        saveCachedMethod(method)
        loadPrayerTimes(lastKnownLocation.latitude, lastKnownLocation.longitude, isGps = locationHelper.hasLocationPermission())
    }

    fun loadPrayerTimesWithGps(showLoadingIfEmpty: Boolean = true) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (showLoadingIfEmpty && _uiState.value !is PrayerUiState.Success) {
                _uiState.value = PrayerUiState.Loading
            }
            val location = locationHelper.getCurrentLocation()
            if (location != null) {
                val movedSignificantly =
                    kotlin.math.abs(location.latitude - lastKnownLocation.latitude) > 0.02 ||
                        kotlin.math.abs(location.longitude - lastKnownLocation.longitude) > 0.02
                lastKnownLocation = if (movedSignificantly) {
                    LocationInfo(location.latitude, location.longitude)
                } else {
                    lastKnownLocation.copy(latitude = location.latitude, longitude = location.longitude)
                }
                _userLocation.value = lastKnownLocation
                saveCachedLocation(lastKnownLocation)
                fetchAndApplyPrayerTimes(location.latitude, location.longitude, isGps = true)
            } else {
                fetchAndApplyPrayerTimes(lastKnownLocation.latitude, lastKnownLocation.longitude, isGps = false)
            }
        }
    }

    private fun loadPrayerTimes(latitude: Double, longitude: Double, isGps: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            fetchAndApplyPrayerTimes(latitude, longitude, isGps)
        }
    }

    private suspend fun fetchAndApplyPrayerTimes(latitude: Double, longitude: Double, isGps: Boolean) {
        _qiblaBearing.value = QiblaCompassManager.calculateQiblaBearing(latitude, longitude)

        val knownLoc = lastKnownLocation.takeIf { it.city.isNotBlank() }
        repository.getPrayerTimes(latitude, longitude, currentMethod, knownLocation = knownLoc)
            .onSuccess { initialData ->
                lastKnownLocation = initialData.location
                _userLocation.value = initialData.location
                saveCachedLocation(initialData.location)

                val effectiveMethod = if (_isAutoMethod.value) {
                    CalculationMethod.autoDetectForCountry(initialData.location.country, initialData.location.timezone)
                } else {
                    currentMethod
                }

                val finalData = if (_isAutoMethod.value && effectiveMethod != currentMethod) {
                    currentMethod = effectiveMethod
                    saveCachedMethod(effectiveMethod)
                    repository.getPrayerTimes(
                        latitude,
                        longitude,
                        effectiveMethod,
                        knownLocation = initialData.location
                    ).getOrElse { initialData }
                } else {
                    saveCachedMethod(currentMethod)
                    initialData
                }

                saveCachedPrayerData(finalData)
                val items = buildPrayerItems(finalData.timings, finalData.location.timezone)
                warmPrayerCalendar(finalData.location, currentMethod)
                _uiState.value = PrayerUiState.Success(
                    responseData = finalData,
                    prayerItems = items,
                    method = currentMethod,
                    isGpsActive = isGps
                )
                startCountdownTimer(items)
            }
            .onFailure { error ->
                val zone = lastKnownLocation.timezone.takeIf(String::isNotBlank)
                    ?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
                val today = Calendar.getInstance(zone)
                repository.getCachedPrayerTimesForDate(
                    latitude = latitude,
                    longitude = longitude,
                    method = currentMethod,
                    date = today,
                    knownLocation = lastKnownLocation
                ).onSuccess { offlineData ->
                    lastKnownLocation = offlineData.location
                    _userLocation.value = offlineData.location
                    val items = buildPrayerItems(offlineData.timings, offlineData.location.timezone)
                    _uiState.value = PrayerUiState.Success(
                        responseData = offlineData,
                        prayerItems = items,
                        method = currentMethod,
                        isGpsActive = isGps
                    )
                    startCountdownTimer(items)
                }.onFailure {
                    if (_uiState.value !is PrayerUiState.Success) {
                        _uiState.value = PrayerUiState.Error(error.localizedMessage ?: "Failed to load prayer times")
                    }
                }
            }
    }

    fun startCompass() {
        if (compassJob?.isActive == true) return
        compassJob = viewModelScope.launch {
            qiblaManager.getAzimuthFlow().collectLatest { heading ->
                _azimuth.value = heading
            }
        }
    }

    fun stopCompass() {
        compassJob?.cancel()
        compassJob = null
    }

    fun onAppForegrounded() {
        appIsVisible = true
        latestPrayerItems?.let(::startCountdownTimer)
    }

    fun onAppBackgrounded() {
        appIsVisible = false
        timerJob?.cancel()
        timerJob = null
    }

    private fun loadCachedPrayerCalendarForToday() {
        viewModelScope.launch {
            val timezone = lastKnownLocation.timezone.takeIf(String::isNotBlank)
                ?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
            val today = Calendar.getInstance(timezone)
            repository.getCachedPrayerTimesForDate(
                lastKnownLocation.latitude,
                lastKnownLocation.longitude,
                currentMethod,
                today,
                lastKnownLocation
            ).onSuccess { cached ->
                val currentDate = (_uiState.value as? PrayerUiState.Success)
                    ?.responseData?.gregorianDate?.date
                if (currentDate != cached.gregorianDate.date) {
                    lastKnownLocation = cached.location
                    _userLocation.value = cached.location
                    val items = buildPrayerItems(cached.timings, cached.location.timezone)
                    _uiState.value = PrayerUiState.Success(
                        responseData = cached,
                        prayerItems = items,
                        method = currentMethod,
                        isGpsActive = locationHelper.hasLocationPermission()
                    )
                    startCountdownTimer(items)
                }
            }
        }
    }

    private fun warmPrayerCalendar(location: LocationInfo, method: CalculationMethod) {
        calendarWarmJob?.cancel()
        calendarWarmJob = viewModelScope.launch {
            val timezone = location.timezone.takeIf(String::isNotBlank)
                ?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
            val currentMonth = Calendar.getInstance(timezone)
            repository.cachePrayerCalendar(
                location.latitude,
                location.longitude,
                method,
                currentMonth.get(Calendar.YEAR),
                currentMonth.get(Calendar.MONTH) + 1
            )
            val nextMonth = (currentMonth.clone() as Calendar).apply {
                add(Calendar.MONTH, 1)
            }
            repository.cachePrayerCalendar(
                location.latitude,
                location.longitude,
                method,
                nextMonth.get(Calendar.YEAR),
                nextMonth.get(Calendar.MONTH) + 1
            )
        }
    }

    private fun startCountdownTimer(items: List<PrayerItem>) {
        latestPrayerItems = items
        if (!appIsVisible) return
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val timezone = lastKnownLocation.timezone.takeIf(String::isNotBlank)
                ?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
            val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { timeZone = timezone }
            var scheduleItems = items
            var scheduleDate = (_uiState.value as? PrayerUiState.Success)
                ?.responseData?.gregorianDate?.date
            var lastDateLookup: String? = null

            while (true) {
                val today = Calendar.getInstance(timezone)
                val todayKey = dateFormat.format(Date())
                if (todayKey != scheduleDate && todayKey != lastDateLookup) {
                    lastDateLookup = todayKey
                    repository.getCachedPrayerTimesForDate(
                        lastKnownLocation.latitude,
                        lastKnownLocation.longitude,
                        currentMethod,
                        today,
                        lastKnownLocation
                    ).onSuccess { cached ->
                        scheduleItems = buildPrayerItems(cached.timings, cached.location.timezone)
                        latestPrayerItems = scheduleItems
                        scheduleDate = cached.gregorianDate.date
                        val isGpsActive = (_uiState.value as? PrayerUiState.Success)?.isGpsActive
                            ?: locationHelper.hasLocationPermission()
                        _uiState.value = PrayerUiState.Success(
                            responseData = cached,
                            prayerItems = scheduleItems,
                            method = currentMethod,
                            isGpsActive = isGpsActive
                        )
                    }.onFailure {
                        loadPrayerTimesWithGps(showLoadingIfEmpty = false)
                    }
                }

                val next = calculateNextPrayer(scheduleItems, timezone)
                _nextPrayer.value = next
                if (_nextPrayerType.value != next?.prayerType) {
                    _nextPrayerType.value = next?.prayerType
                }
                delay(1000L)
            }
        }
    }

    private fun buildPrayerItems(timings: PrayerTimings, timezoneId: String): List<PrayerItem> {
        val timeZone = timezoneId.takeIf(String::isNotBlank)
            ?.let(TimeZone::getTimeZone) ?: TimeZone.getDefault()
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault()).also { it.timeZone = timeZone }
        val baseCal = Calendar.getInstance(timeZone)
        val parsedCal = Calendar.getInstance(timeZone)

        fun parseTimeToMillis(timeStr: String): Long {
            return try {
                val parsed = timeFormat.parse(timeStr)
                if (parsed != null) {
                    parsedCal.time = parsed
                    baseCal.set(Calendar.HOUR_OF_DAY, parsedCal.get(Calendar.HOUR_OF_DAY))
                    baseCal.set(Calendar.MINUTE, parsedCal.get(Calendar.MINUTE))
                    baseCal.set(Calendar.SECOND, 0)
                    baseCal.set(Calendar.MILLISECOND, 0)
                    baseCal.timeInMillis
                } else System.currentTimeMillis()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }
        }

        return listOf(
            PrayerItem(PrayerType.FAJR, timings.fajr, parseTimeToMillis(timings.fajr)),
            PrayerItem(PrayerType.SUNRISE, timings.sunrise, parseTimeToMillis(timings.sunrise)),
            PrayerItem(PrayerType.DHUHR, timings.dhuhr, parseTimeToMillis(timings.dhuhr)),
            PrayerItem(PrayerType.ASR, timings.asr, parseTimeToMillis(timings.asr)),
            PrayerItem(PrayerType.MAGHRIB, timings.maghrib, parseTimeToMillis(timings.maghrib)),
            PrayerItem(PrayerType.ISHA, timings.isha, parseTimeToMillis(timings.isha))
        )
    }

    private fun calculateNextPrayer(items: List<PrayerItem>, timezone: TimeZone): NextPrayerInfo? {
        val now = System.currentTimeMillis()
        val nextItem = items.firstOrNull { it.timestampMs > now }

        return if (nextItem != null) {
            val remainingMs = nextItem.timestampMs - now
            val prevItem = items.lastOrNull { it.timestampMs <= now }
            val totalDurationMs = if (prevItem != null) (nextItem.timestampMs - prevItem.timestampMs) else 4 * 3600 * 1000L
            val elapsedMs = now - (prevItem?.timestampMs ?: (nextItem.timestampMs - totalDurationMs))
            val progress = (elapsedMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)

            NextPrayerInfo(
                prayerType = nextItem.type,
                timeFormatted = formatDuration(remainingMs),
                timeRemainingMs = remainingMs,
                progress = progress
            )
        } else {
            val firstItem = items.firstOrNull() ?: return null
            val tomorrowFajrMs = Calendar.getInstance(timezone).apply {
                timeInMillis = firstItem.timestampMs
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            val remainingMs = tomorrowFajrMs - now
            val lastItem = items.last()
            val totalDurationMs = tomorrowFajrMs - lastItem.timestampMs
            val elapsedMs = now - lastItem.timestampMs
            val progress = (elapsedMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)

            NextPrayerInfo(
                prayerType = PrayerType.FAJR,
                timeFormatted = formatDuration(remainingMs),
                timeRemainingMs = remainingMs,
                progress = progress
            )
        }
    }

    private fun formatDuration(millis: Long): String {
        val totalSecs = (millis / 1000).coerceAtLeast(0)
        val hours = totalSecs / 3600
        val mins = (totalSecs % 3600) / 60
        val secs = totalSecs % 60
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, mins, secs)
    }

    // --- Lightweight SharedPreferences caching for instant startup ---

    private fun todayKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun saveCachedMethod(method: CalculationMethod) {
        prefs.edit().putInt("key_method_id", method.id).apply()
    }

    private fun loadCachedMethod(): CalculationMethod {
        val savedId = prefs.getInt("key_method_id", CalculationMethod.MWL.id)
        return CalculationMethod.entries.firstOrNull { it.id == savedId } ?: CalculationMethod.MWL
    }

    private fun saveCachedLocation(location: LocationInfo) {
        val obj = JSONObject().apply {
            put("lat", location.latitude)
            put("lon", location.longitude)
            put("city", location.city)
            put("country", location.country)
            put("tz", location.timezone)
        }
        prefs.edit().putString("key_cached_location", obj.toString()).apply()
    }

    private fun loadCachedLocation(): LocationInfo {
        val raw = prefs.getString("key_cached_location", null) ?: return DEFAULT_LOCATION
        return try {
            val obj = JSONObject(raw)
            LocationInfo(
                latitude = obj.getDouble("lat"),
                longitude = obj.getDouble("lon"),
                city = obj.optString("city", ""),
                country = obj.optString("country", ""),
                timezone = obj.optString("tz", "")
            )
        } catch (e: Exception) {
            DEFAULT_LOCATION
        }
    }

    private fun saveCachedPrayerData(data: PrayerResponseData) {
        val obj = JSONObject().apply {
            put("dateKey", todayKey())
            put("timings", JSONObject().apply {
                put("fajr", data.timings.fajr)
                put("sunrise", data.timings.sunrise)
                put("dhuhr", data.timings.dhuhr)
                put("asr", data.timings.asr)
                put("sunset", data.timings.sunset)
                put("maghrib", data.timings.maghrib)
                put("isha", data.timings.isha)
                put("imsak", data.timings.imsak)
                put("midnight", data.timings.midnight)
            })
            put("hijri", JSONObject().apply {
                put("day", data.hijriDate.day)
                put("monthEn", data.hijriDate.monthEn)
                put("monthAr", data.hijriDate.monthAr)
                put("year", data.hijriDate.year)
                put("designation", data.hijriDate.designation)
            })
            put("greg", JSONObject().apply {
                put("date", data.gregorianDate.date)
                put("format", data.gregorianDate.format)
                put("day", data.gregorianDate.day)
                put("monthEn", data.gregorianDate.monthEn)
                put("year", data.gregorianDate.year)
            })
            put("loc", JSONObject().apply {
                put("lat", data.location.latitude)
                put("lon", data.location.longitude)
                put("city", data.location.city)
                put("country", data.location.country)
                put("tz", data.location.timezone)
            })
        }
        prefs.edit().putString("key_cached_prayers", obj.toString()).apply()
    }

    private fun loadCachedPrayerData(): PrayerResponseData? {
        val raw = prefs.getString("key_cached_prayers", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val t = obj.getJSONObject("timings")
            val h = obj.getJSONObject("hijri")
            val g = obj.getJSONObject("greg")
            val l = obj.getJSONObject("loc")
            PrayerResponseData(
                timings = PrayerTimings(
                    fajr = t.getString("fajr"),
                    sunrise = t.getString("sunrise"),
                    dhuhr = t.getString("dhuhr"),
                    asr = t.getString("asr"),
                    sunset = t.getString("sunset"),
                    maghrib = t.getString("maghrib"),
                    isha = t.getString("isha"),
                    imsak = t.getString("imsak"),
                    midnight = t.getString("midnight")
                ),
                hijriDate = HijriDate(
                    day = h.getString("day"),
                    monthEn = h.getString("monthEn"),
                    monthAr = h.optString("monthAr", ""),
                    year = h.getString("year"),
                    designation = h.optString("designation", "AH")
                ),
                gregorianDate = GregorianDate(
                    date = g.getString("date"),
                    format = g.optString("format", "DD-MM-YYYY"),
                    day = g.getString("day"),
                    monthEn = g.getString("monthEn"),
                    year = g.getString("year")
                ),
                location = LocationInfo(
                    latitude = l.getDouble("lat"),
                    longitude = l.getDouble("lon"),
                    city = l.optString("city", ""),
                    country = l.optString("country", ""),
                    timezone = l.optString("tz", "")
                )
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun saveCachedAyah(language: AppLanguage, ayah: AyahOfTheDay) {
        val obj = JSONObject().apply {
            put("dateKey", todayKey())
            put("number", ayah.number)
            put("arabicText", ayah.arabicText)
            put("translation", ayah.translation)
            put("surahNumber", ayah.surahNumber)
            put("surahNameArabic", ayah.surahNameArabic)
            put("surahNameEnglish", ayah.surahNameEnglish)
            put("ayahNumberInSurah", ayah.ayahNumberInSurah)
        }
        prefs.edit().putString("key_cached_ayah_${language.code}", obj.toString()).apply()
    }

    private fun loadCachedAyah(language: AppLanguage): AyahOfTheDay? {
        val raw = prefs.getString("key_cached_ayah_${language.code}", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            if (obj.optString("dateKey") != todayKey()) return null
            AyahOfTheDay(
                number = obj.getInt("number"),
                arabicText = obj.getString("arabicText"),
                translation = obj.getString("translation"),
                surahNumber = obj.getInt("surahNumber"),
                surahNameArabic = obj.getString("surahNameArabic"),
                surahNameEnglish = obj.getString("surahNameEnglish"),
                ayahNumberInSurah = obj.getInt("ayahNumberInSurah")
            )
        } catch (e: Exception) {
            null
        }
    }

    private companion object {
        val DEFAULT_LOCATION = LocationInfo(41.0082, 28.9784, "Istanbul", "Turkey")
    }
}
