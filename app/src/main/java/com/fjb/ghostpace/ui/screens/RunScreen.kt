package com.fjb.ghostpace.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fjb.ghostpace.audio.MusicPlayerManager
import com.fjb.ghostpace.data.model.GhostEvolutionCalculator
import com.fjb.ghostpace.data.model.Workout
import com.fjb.ghostpace.data.repository.WorkoutRepository
import com.fjb.ghostpace.service.LiveTrackingData
import com.fjb.ghostpace.service.TrackingService
import com.fjb.ghostpace.ui.components.GhostBanner
import com.fjb.ghostpace.ui.components.MetricCard
import com.fjb.ghostpace.ui.components.MiniPlayerBar
import com.fjb.ghostpace.ui.components.RunHelpSheet
import com.fjb.ghostpace.ui.theme.DarkBackground
import com.fjb.ghostpace.ui.theme.DarkSurface
import com.fjb.ghostpace.ui.theme.NeonCyan
import com.fjb.ghostpace.ui.theme.NeonGreen
import com.fjb.ghostpace.ui.theme.NeonMagenta
import com.fjb.ghostpace.ui.theme.NeonYellow
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Info

@Composable
fun RunScreen(
    context: Context = LocalContext.current,
    repository: WorkoutRepository,
    musicManager: MusicPlayerManager,
    onWorkoutFinished: (Workout) -> Unit,
    onOpenAudioStudio: () -> Unit
) {
    val trackingData by TrackingService.trackingState.collectAsState()
    val isPlayingMusic by musicManager.isPlayingMusic.collectAsState()
    val currentSongTitle by musicManager.currentTitle.collectAsState()
    val isMetronomeEnabled by musicManager.isMetronomeEnabled.collectAsState()
    val cadenceBpm by musicManager.cadenceBpm.collectAsState()

    val allWorkouts by repository.workouts.collectAsState()
    val streakInfo = remember(allWorkouts) { GhostEvolutionCalculator.calculate(allWorkouts) }
    val isVoiceEnabled by TrackingService.isVoiceCoachEnabled.collectAsState()

    val locationManager = remember {
        context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
    }

    val getCachedLocation: () -> LatLng? = {
        try {
            val loc = locationManager?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                ?: locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                ?: locationManager?.getLastKnownLocation(android.location.LocationManager.PASSIVE_PROVIDER)
            loc?.let { LatLng(it.latitude, it.longitude) }
        } catch (_: SecurityException) {
            null
        }
    }

    val initialLatLng = remember {
        getCachedLocation() ?: LatLng(19.4326, -99.1332)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialLatLng, 15f)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    var showHelp by remember { mutableStateOf(false) }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    val coroutineScope = rememberCoroutineScope()

    val centerOnUserLocation: () -> Unit = {
        val cached = getCachedLocation()
        if (cached != null) {
            coroutineScope.launch {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(cached, 15f))
            }
        }
        if (hasLocationPermission) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        android.util.Log.i("GhostPaceGPS", "LastLocation: lat=${loc.latitude}, lng=${loc.longitude}")
                        coroutineScope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(loc.latitude, loc.longitude),
                                    15f
                                )
                            )
                        }
                    }
                }
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { loc ->
                    if (loc != null) {
                        android.util.Log.i("GhostPaceGPS", "CurrentLocation: lat=${loc.latitude}, lng=${loc.longitude}")
                        coroutineScope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(loc.latitude, loc.longitude),
                                    15f
                                )
                            )
                        }
                    }
                }
            } catch (_: SecurityException) {}
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                hasLocationPermission = granted
                if (granted) {
                    centerOnUserLocation()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Automatically zoom to the runner's real GPS position on load
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            centerOnUserLocation()
        }
    }

    val runnerPoints = trackingData.points.map { it.toLatLng() }
    val ghostPoints = trackingData.ghostTrack?.points?.map { it.toLatLng() } ?: emptyList()

    // Smoothly follow the runner's location when GPS moves
    LaunchedEffect(runnerPoints.size) {
        if (runnerPoints.isNotEmpty()) {
            val lastPoint = runnerPoints.last()
            cameraPositionState.animate(CameraUpdateFactory.newLatLng(lastPoint))
        }
    }


    Box(modifier = Modifier.fillMaxSize()) {



        // 1. Google Maps View
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = hasLocationPermission
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                compassEnabled = true
            ),
            contentPadding = PaddingValues(
                top = 210.dp,
                bottom = 200.dp
            )
        ) {
            // Draw Ghost Route with evolving rank color if active
            if (ghostPoints.size >= 2) {
                Polyline(
                    points = ghostPoints,
                    color = streakInfo.rank.color.copy(alpha = 0.65f),
                    width = 12f
                )
            }

            // Draw Runner Active Path in vibrant Cyan
            if (runnerPoints.size >= 2) {
                Polyline(
                    points = runnerPoints,
                    color = NeonCyan,
                    width = 14f
                )
            }

            // Start marker
            if (runnerPoints.isNotEmpty()) {
                Marker(
                    state = MarkerState(position = runnerPoints.first()),
                    title = "Inicio de carrera"
                )
            }
        }

        // 2. Top Stats Floating Dashboard
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top row: Ghost Duel Banner + Voice Coach Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    GhostBanner(
                        hasGhostTrack = trackingData.ghostTrack != null,
                        ghostDeltaMeters = trackingData.ghostDeltaMeters,
                        ghostTitle = trackingData.ghostTrack?.title,
                        ghostRank = streakInfo.rank
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { showHelp = true },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(DarkSurface)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Ayuda",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = {
                        TrackingService.isVoiceCoachEnabled.value = !isVoiceEnabled
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(DarkSurface)
                ) {
                    Icon(
                        imageVector = if (isVoiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Audio Coach",
                        tint = if (isVoiceEnabled) NeonCyan else Color.Gray,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Metrics Row 1: Distance & Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Distancia",
                    value = String.format("%.2f", trackingData.distanceKm),
                    unit = "KM",
                    accentColor = NeonCyan
                )
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Tiempo",
                    value = trackingData.formattedDuration,
                    accentColor = NeonMagenta
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Metrics Row 2: Pace & Calories
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Ritmo Medio",
                    value = trackingData.formattedAvgPace,
                    unit = "/KM",
                    accentColor = NeonGreen
                )
                MetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Calorías",
                    value = "${trackingData.calories}",
                    unit = "KCAL",
                    accentColor = NeonYellow
                )
            }
        }

        // 3. Bottom Controls & Mini Player
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter)
        ) {
            // Re-center Map on User GPS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = centerOnUserLocation,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(DarkSurface.copy(alpha = 0.92f))
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Centrar en mi ubicación",
                        tint = NeonCyan,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Mini Music & Cadence Controller Bar
            MiniPlayerBar(
                musicManager = musicManager,
                isPlayingMusic = isPlayingMusic,
                currentTitle = currentSongTitle,
                isMetronomeEnabled = isMetronomeEnabled,
                cadenceBpm = cadenceBpm,
                onOpenAudioStudio = onOpenAudioStudio,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Main Run Action Buttons (Start / Pause / Finish)
            if (!trackingData.isTracking) {
                // START RUN BUTTON
                Button(
                    onClick = {
                        val intent = Intent(context, TrackingService::class.java).apply {
                            action = TrackingService.ACTION_START
                        }
                        context.startService(intent)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                    shape = RoundedCornerShape(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = DarkBackground,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (TrackingService.activeGhostTrack != null) "INICIAR DUELO FANTASMA" else "INICIAR CARRERA",
                        color = DarkBackground,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }
            } else {
                // RUN IN PROGRESS CONTROLS (Pause/Resume + Finish)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Pause / Resume Button
                    Button(
                        onClick = {
                            val action = if (trackingData.isPaused) {
                                TrackingService.ACTION_RESUME
                            } else {
                                TrackingService.ACTION_PAUSE
                            }
                            context.startService(Intent(context, TrackingService::class.java).apply {
                                this.action = action
                            })
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (trackingData.isPaused) NeonGreen else DarkSurface
                        ),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(
                            imageVector = if (trackingData.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            tint = if (trackingData.isPaused) DarkBackground else NeonCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (trackingData.isPaused) "REANUDAR" else "PAUSAR",
                            color = if (trackingData.isPaused) DarkBackground else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Finish / Stop Button
                    Button(
                        onClick = {
                            if (isMetronomeEnabled) {
                                musicManager.toggleMetronome()
                            }

                            // Stop service
                            context.startService(Intent(context, TrackingService::class.java).apply {
                                action = TrackingService.ACTION_STOP
                            })

                            // Create finished workout
                            val workout = Workout(
                                title = trackingData.ghostTrack?.let { "Duelo en ${it.title}" } ?: "Carrera Neón",
                                timestamp = System.currentTimeMillis(),
                                durationSeconds = trackingData.elapsedSeconds,
                                distanceMeters = trackingData.distanceMeters,
                                avgPaceSecondsPerKm = trackingData.avgPaceSecPerKm,
                                calories = trackingData.calories,
                                isFavorite = false,
                                ghostTrackId = trackingData.ghostTrack?.id,
                                ghostBeat = trackingData.ghostBeat,
                                targetCadenceBpm = cadenceBpm,
                                points = trackingData.points
                            )
                            // Checa si la carrera tiene suficientes puntos, sino no guarda
                            if (trackingData.points.size < 2 || trackingData.distanceMeters < 10f) {
                                context.startService(Intent(context, TrackingService::class.java).apply {
                                    action = TrackingService.ACTION_STOP
                                })
                                return@Button
                            }

                            // Save to repository
                            repository.saveWorkout(workout)
                            onWorkoutFinished(workout)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TERMINAR",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showHelp) {
        RunHelpSheet(onDismiss = { showHelp = false })
    }
}
