package com.example.azantimeultrainstinct

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.azantimeultrainstinct.data.model.AppStrings
import com.example.azantimeultrainstinct.ui.PrayerTimeViewModel
import com.example.azantimeultrainstinct.ui.screens.HomeScreen
import com.example.azantimeultrainstinct.ui.screens.MiniQuranAudioBar
import com.example.azantimeultrainstinct.ui.screens.MoreScreen
import com.example.azantimeultrainstinct.ui.screens.QiblaScreen
import com.example.azantimeultrainstinct.ui.screens.SettingsScreen
import com.example.azantimeultrainstinct.ui.screens.TasbihScreen
import com.example.azantimeultrainstinct.ui.theme.AzanTimeUltraInstinctTheme

class MainActivity : ComponentActivity() {

    private val prayerViewModel: PrayerTimeViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        prayerViewModel.onAppForegrounded()
    }

    override fun onStop() {
        prayerViewModel.onAppBackgrounded()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AzanTimeUltraInstinctTheme {
                AzanTimeApp(viewModel = prayerViewModel)
            }
        }
    }
}

enum class AppDestinations(
    val icon: ImageVector,
) {
    PRAYERS(Icons.Default.AccessTime),
    QIBLA(Icons.Default.Explore),
    TASBIH(Icons.Default.TouchApp),
    MORE(Icons.AutoMirrored.Filled.MenuBook);

    fun label(language: com.example.azantimeultrainstinct.data.model.AppLanguage): String {
        val strings = AppStrings.get(language)
        return when (this) {
            PRAYERS -> strings.navPrayers
            QIBLA -> strings.navQibla
            TASBIH -> strings.navTasbih
            MORE -> strings.navMore
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzanTimeApp(viewModel: PrayerTimeViewModel) {
    val appLanguage by viewModel.appLanguage.collectAsState()
    val strings = AppStrings.get(appLanguage)
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.PRAYERS) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var activeReaderSurahId by rememberSaveable { mutableStateOf<Int?>(null) }
    var requestedSurahId by rememberSaveable { mutableStateOf<Int?>(null) }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach { destination ->
                val localizedLabel = destination.label(appLanguage)
                item(
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = localizedLabel
                        )
                    },
                    label = { Text(localizedLabel) },
                    selected = !showSettings && destination == currentDestination,
                    onClick = {
                        showSettings = false
                        currentDestination = destination
                    }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (showSettings) strings.navSettings else currentDestination.label(appLanguage),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        if (showSettings) {
                            IconButton(onClick = { showSettings = false }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = currentDestination.label(appLanguage)
                                )
                            }
                        }
                    },
                    actions = {
                        if (!showSettings) {
                            IconButton(
                                onClick = { showSettings = true },
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = strings.navSettings,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors()
                )
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (showSettings) {
                        SettingsScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                    } else {
                        when (currentDestination) {
                            AppDestinations.PRAYERS -> HomeScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                            AppDestinations.QIBLA -> QiblaScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                            AppDestinations.TASBIH -> TasbihScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                            AppDestinations.MORE -> MoreScreen(
                                viewModel = viewModel,
                                requestedSurahId = requestedSurahId,
                                onConsumeRequestedSurah = { requestedSurahId = null },
                                onActiveReaderChanged = { activeReaderSurahId = it },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                GlobalMiniAudioPlayerSection(
                    viewModel = viewModel,
                    showSettings = showSettings,
                    currentDestination = currentDestination,
                    activeReaderSurahId = activeReaderSurahId,
                    onOpenSurah = { surahId ->
                        showSettings = false
                        currentDestination = AppDestinations.MORE
                        requestedSurahId = surahId
                    }
                )
            }
        }
    }
}

@Composable
private fun GlobalMiniAudioPlayerSection(
    viewModel: PrayerTimeViewModel,
    showSettings: Boolean,
    currentDestination: AppDestinations,
    activeReaderSurahId: Int?,
    onOpenSurah: (Int?) -> Unit
) {
    val audioState by viewModel.quranAudioState.collectAsState()
    val showMiniPlayer = audioState.isActive &&
        (showSettings || currentDestination != AppDestinations.MORE || activeReaderSurahId != audioState.surahId)
    if (showMiniPlayer) {
        MiniQuranAudioBar(
            audioState = audioState,
            onOpenSurah = { onOpenSurah(audioState.surahId) },
            onTogglePlayPause = { viewModel.toggleAudioPlayPause() },
            onClose = { viewModel.stopAudio() }
        )
    }
}
