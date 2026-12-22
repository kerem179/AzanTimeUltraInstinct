package com.example.azantimeultrainstinct

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.example.azantimeultrainstinct.data.model.AppStrings
import com.example.azantimeultrainstinct.ui.PrayerTimeViewModel
import com.example.azantimeultrainstinct.ui.screens.HomeScreen
import com.example.azantimeultrainstinct.ui.screens.QiblaScreen
import com.example.azantimeultrainstinct.ui.screens.SettingsScreen
import com.example.azantimeultrainstinct.ui.screens.TasbihScreen
import com.example.azantimeultrainstinct.ui.theme.AzanTimeUltraInstinctTheme

class MainActivity : ComponentActivity() {

    private val prayerViewModel: PrayerTimeViewModel by viewModels()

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
    SETTINGS(Icons.Default.Settings);

    fun label(language: com.example.azantimeultrainstinct.data.model.AppLanguage): String {
        val strings = AppStrings.get(language)
        return when (this) {
            PRAYERS -> strings.navPrayers
            QIBLA -> strings.navQibla
            TASBIH -> strings.navTasbih
            SETTINGS -> strings.navSettings
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzanTimeApp(viewModel: PrayerTimeViewModel) {
    val appLanguage by viewModel.appLanguage.collectAsState()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.PRAYERS) }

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
                    selected = destination == currentDestination,
                    onClick = { currentDestination = destination }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = currentDestination.label(appLanguage),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors()
                )
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            val modifier = Modifier.padding(innerPadding)
            when (currentDestination) {
                AppDestinations.PRAYERS -> HomeScreen(viewModel = viewModel, modifier = modifier)
                AppDestinations.QIBLA -> QiblaScreen(viewModel = viewModel, modifier = modifier)
                AppDestinations.TASBIH -> TasbihScreen(viewModel = viewModel, modifier = modifier)
                AppDestinations.SETTINGS -> SettingsScreen(viewModel = viewModel, modifier = modifier)
            }
        }
    }
}
