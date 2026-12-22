package com.example.azantimeultrainstinct.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.azantimeultrainstinct.data.model.AppStrings
import com.example.azantimeultrainstinct.location.LocationHelper
import com.example.azantimeultrainstinct.ui.PrayerUiState
import com.example.azantimeultrainstinct.ui.PrayerTimeViewModel
import com.example.azantimeultrainstinct.ui.components.AyahCard
import com.example.azantimeultrainstinct.ui.components.LocationHeaderCard
import com.example.azantimeultrainstinct.ui.components.LocationPermissionBanner
import com.example.azantimeultrainstinct.ui.components.NextAzanCard
import com.example.azantimeultrainstinct.ui.components.PrayerTimeCard

@Composable
fun HomeScreen(
    viewModel: PrayerTimeViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val locationHelper = remember { LocationHelper(context) }
    var hasPermission by remember { mutableStateOf(locationHelper.hasLocationPermission()) }

    val appLanguage by viewModel.appLanguage.collectAsState()
    val strings = AppStrings.get(appLanguage)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermission = granted
        if (granted) {
            viewModel.loadPrayerTimesWithGps()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val uiState by viewModel.uiState.collectAsState()
    val nextPrayerType by viewModel.nextPrayerType.collectAsState()
    val ayahState by viewModel.ayahState.collectAsState()

    Box(modifier = modifier.fillMaxSize()) {
        when (val state = uiState) {
            is PrayerUiState.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.detectingLocation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is PrayerUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.unableToLoad,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.loadPrayerTimesWithGps() }) {
                        Text(strings.retryGps)
                    }
                }
            }
            is PrayerUiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!hasPermission) {
                        item {
                            LocationPermissionBanner(
                                onRequestPermission = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                appLanguage = appLanguage
                            )
                        }
                    }

                    item {
                        LocationHeaderCard(
                            responseData = state.responseData,
                            isGpsActive = state.isGpsActive && hasPermission,
                            onRefreshGps = { viewModel.loadPrayerTimesWithGps() },
                            appLanguage = appLanguage
                        )
                    }

                    item(key = "next_azan") {
                        NextAzanSection(
                            viewModel = viewModel,
                            appLanguage = appLanguage
                        )
                    }

                    item(key = "suhoor_iftar") {
                        com.example.azantimeultrainstinct.ui.components.SuhoorIftarCard(
                            timings = state.responseData.timings,
                            appLanguage = appLanguage
                        )
                    }

                    item(key = "ayah") {
                        AyahCard(
                            ayah = ayahState,
                            onRefresh = { viewModel.fetchAyah(randomize = true) },
                            appLanguage = appLanguage
                        )
                    }

                    item(key = "prayers_header") {
                        Text(
                            text = strings.todaysPrayers,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                        )
                    }

                    items(
                        items = state.prayerItems,
                        key = { it.type }
                    ) { item ->
                        PrayerTimeCard(
                            item = item,
                            isNext = nextPrayerType == item.type,
                            appLanguage = appLanguage
                        )
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NextAzanSection(
    viewModel: PrayerTimeViewModel,
    appLanguage: com.example.azantimeultrainstinct.data.model.AppLanguage
) {
    val nextPrayer by viewModel.nextPrayer.collectAsState()
    NextAzanCard(
        nextPrayer = nextPrayer,
        appLanguage = appLanguage
    )
}
