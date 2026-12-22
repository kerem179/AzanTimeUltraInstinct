package com.example.azantimeultrainstinct.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.azantimeultrainstinct.data.api.AyahRepository
import com.example.azantimeultrainstinct.data.api.PrayerResponseData
import com.example.azantimeultrainstinct.data.api.PrayerTimeRepository
import com.example.azantimeultrainstinct.data.model.AyahOfTheDay
import com.example.azantimeultrainstinct.data.model.CalculationMethod
import com.example.azantimeultrainstinct.data.model.LocationInfo
import com.example.azantimeultrainstinct.data.model.NextPrayerInfo
import com.example.azantimeultrainstinct.data.model.PrayerItem
import com.example.azantimeultrainstinct.data.model.PrayerTimings
import com.example.azantimeultrainstinct.data.model.PrayerType
import com.example.azantimeultrainstinct.location.LocationHelper
import com.example.azantimeultrainstinct.sensors.QiblaCompassManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface PrayerUiState {
    object Loading : PrayerUiState
    data class Success(
        val responseData: PrayerResponseData,
        val prayerItems: List<PrayerItem>,
        val nextPrayer: NextPrayerInfo?,
        val method: CalculationMethod,
        val isGpsActive: Boolean
    ) : PrayerUiState
    data class Error(val message: String) : PrayerUiState
}

class PrayerTimeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PrayerTimeRepository(application)
    private val ayahRepository = AyahRepository()
    private val locationHelper = LocationHelper(application)
    private val qiblaManager = QiblaCompassManager(application)

    private val prefs = application.getSharedPreferences("azan_prefs", android.content.Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow<PrayerUiState>(PrayerUiState.Loading)
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    private val _ayahState = MutableStateFlow<AyahOfTheDay?>(null)
    val ayahState: StateFlow<AyahOfTheDay?> = _ayahState.asStateFlow()

    private val _azimuth = MutableStateFlow(0f)
    val azimuth: StateFlow<Float> = _azimuth.asStateFlow()

    private val _qiblaBearing = MutableStateFlow(0f)
    val qiblaBearing: StateFlow<Float> = _qiblaBearing.asStateFlow()

    private var lastKnownLocation: LocationInfo = LocationInfo(41.0082, 28.9784, "Istanbul", "Turkey") // Default fallback

    private val _userLocation = MutableStateFlow<LocationInfo>(lastKnownLocation)
    val userLocation: StateFlow<LocationInfo> = _userLocation.asStateFlow()

    private val _appLanguage = MutableStateFlow(loadLanguage())
    val appLanguage: StateFlow<com.example.azantimeultrainstinct.data.model.AppLanguage> = _appLanguage.asStateFlow()

    private val _isAutoMethod = MutableStateFlow(prefs.getBoolean("key_auto_method", true))
    val isAutoMethod: StateFlow<Boolean> = _isAutoMethod.asStateFlow()

    private val _freeTasbihCount = MutableStateFlow(prefs.getInt("key_free_tasbih_count", 0))
    val freeTasbihCount: StateFlow<Int> = _freeTasbihCount.asStateFlow()

    private var currentMethod = CalculationMethod.MWL
    private var timerJob: Job? = null

    init {
        startCompass()
        loadPrayerTimesWithGps()
        fetchAyah()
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

    fun setAppLanguage(language: com.example.azantimeultrainstinct.data.model.AppLanguage) {
        prefs.edit().putString("key_language", language.name).apply()
        _appLanguage.value = language
        fetchAyah()
    }

    private fun loadLanguage(): com.example.azantimeultrainstinct.data.model.AppLanguage {
        val saved = prefs.getString("key_language", com.example.azantimeultrainstinct.data.model.AppLanguage.ENGLISH.name)
        return try {
            com.example.azantimeultrainstinct.data.model.AppLanguage.valueOf(saved ?: com.example.azantimeultrainstinct.data.model.AppLanguage.ENGLISH.name)
        } catch (e: Exception) {
            com.example.azantimeultrainstinct.data.model.AppLanguage.ENGLISH
        }
    }

    fun fetchAyah(randomize: Boolean = false) {
        viewModelScope.launch {
            ayahRepository.getAyahOfTheDay(_appLanguage.value, randomize).onSuccess { ayah ->
                _ayahState.value = ayah
            }
        }
    }

    fun setAutoCalculationMethod(isAuto: Boolean) {
        prefs.edit().putBoolean("key_auto_method", isAuto).apply()
        _isAutoMethod.value = isAuto
        loadPrayerTimes(lastKnownLocation.latitude, lastKnownLocation.longitude, isGps = true)
    }

    fun setCalculationMethod(method: CalculationMethod) {
        prefs.edit().putBoolean("key_auto_method", false).apply()
        _isAutoMethod.value = false
        currentMethod = method
        loadPrayerTimes(lastKnownLocation.latitude, lastKnownLocation.longitude, isGps = true)
    }

    fun loadPrayerTimesWithGps() {
        viewModelScope.launch {
            _uiState.value = PrayerUiState.Loading
            val location = locationHelper.getCurrentLocation()
            if (location != null) {
                lastKnownLocation = LocationInfo(location.latitude, location.longitude)
                _userLocation.value = lastKnownLocation
                loadPrayerTimes(location.latitude, location.longitude, isGps = true)
            } else {
                // Use default location if GPS not ready
                loadPrayerTimes(lastKnownLocation.latitude, lastKnownLocation.longitude, isGps = false)
            }
        }
    }

    fun loadPrayerTimesByCoordinates(lat: Double, lon: Double) {
        lastKnownLocation = LocationInfo(lat, lon)
        _userLocation.value = lastKnownLocation
        loadPrayerTimes(lat, lon, isGps = false)
    }

    private fun loadPrayerTimes(latitude: Double, longitude: Double, isGps: Boolean) {
        viewModelScope.launch {
            val bearing = QiblaCompassManager.calculateQiblaBearing(latitude, longitude)
            _qiblaBearing.value = bearing

            repository.getPrayerTimes(latitude, longitude, currentMethod)
                .onSuccess { initialData ->
                    lastKnownLocation = initialData.location
                    _userLocation.value = initialData.location

                    val effectiveMethod = if (_isAutoMethod.value) {
                        CalculationMethod.autoDetectForCountry(initialData.location.country, initialData.location.timezone)
                    } else {
                        currentMethod
                    }

                    if (_isAutoMethod.value && effectiveMethod != currentMethod) {
                        currentMethod = effectiveMethod
                        repository.getPrayerTimes(latitude, longitude, effectiveMethod)
                            .onSuccess { autoData ->
                                val items = buildPrayerItems(autoData.timings)
                                startCountdownTimer(autoData, items, isGps)
                            }
                            .onFailure {
                                val items = buildPrayerItems(initialData.timings)
                                startCountdownTimer(initialData, items, isGps)
                            }
                    } else {
                        val items = buildPrayerItems(initialData.timings)
                        startCountdownTimer(initialData, items, isGps)
                    }
                }
                .onFailure { error ->
                    _uiState.value = PrayerUiState.Error(error.localizedMessage ?: "Failed to load prayer times")
                }
        }
    }

    private fun startCompass() {
        viewModelScope.launch {
            qiblaManager.getAzimuthFlow().collectLatest { heading ->
                _azimuth.value = heading
            }
        }
    }

    private fun startCountdownTimer(responseData: PrayerResponseData, items: List<PrayerItem>, isGps: Boolean) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val nextPrayerInfo = calculateNextPrayer(items)
                _uiState.value = PrayerUiState.Success(
                    responseData = responseData,
                    prayerItems = items,
                    nextPrayer = nextPrayerInfo,
                    method = currentMethod,
                    isGpsActive = isGps
                )
                delay(1000)
            }
        }
    }

    private fun buildPrayerItems(timings: PrayerTimings): List<PrayerItem> {
        val todayCalendar = Calendar.getInstance()
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        fun parseTimeToMillis(timeStr: String): Long {
            return try {
                val parsed = timeFormat.parse(timeStr)
                if (parsed != null) {
                    val cal = Calendar.getInstance()
                    val pCal = Calendar.getInstance().apply { time = parsed }
                    cal.set(Calendar.HOUR_OF_DAY, pCal.get(Calendar.HOUR_OF_DAY))
                    cal.set(Calendar.MINUTE, pCal.get(Calendar.MINUTE))
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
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

    private fun calculateNextPrayer(items: List<PrayerItem>): NextPrayerInfo? {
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
            // After Isha, next prayer is Fajr tomorrow
            val firstItem = items.firstOrNull() ?: return null
            val tomorrowFajrMs = firstItem.timestampMs + 24 * 3600 * 1000L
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
}
