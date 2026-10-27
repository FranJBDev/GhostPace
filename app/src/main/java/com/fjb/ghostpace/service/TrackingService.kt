package com.fjb.ghostpace.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.fjb.ghostpace.MainActivity
import com.fjb.ghostpace.R
import com.fjb.ghostpace.audio.GhostAudioCoach
import com.fjb.ghostpace.data.model.RoutePoint
import com.fjb.ghostpace.data.model.Workout
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class LiveTrackingData(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Float = 0f,
    val currentSpeedMps: Float = 0f,
    val currentPaceSecPerKm: Long = 0L,
    val avgPaceSecPerKm: Long = 0L,
    val calories: Int = 0,
    val points: List<RoutePoint> = emptyList(),
    val ghostTrack: Workout? = null,
    val ghostDeltaMeters: Float = 0f, // positive: ahead, negative: behind
    val ghostBeat: Boolean = false
) {
    val distanceKm: Float get() = distanceMeters / 1000f

    val formattedDuration: String
        get() {
            val h = elapsedSeconds / 3600
            val m = (elapsedSeconds % 3600) / 60
            val s = elapsedSeconds % 60
            return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
        }

    val formattedCurrentPace: String
        get() {
            if (currentPaceSecPerKm <= 0 || currentPaceSecPerKm > 3600) return "--:--"
            val m = currentPaceSecPerKm / 60
            val s = currentPaceSecPerKm % 60
            return String.format("%d:%02d", m, s)
        }

    val formattedAvgPace: String
        get() {
            if (avgPaceSecPerKm <= 0 || avgPaceSecPerKm > 3600) return "--:--"
            val m = avgPaceSecPerKm / 60
            val s = avgPaceSecPerKm % 60
            return String.format("%d:%02d", m, s)
        }
}

class TrackingService : Service() {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_GHOST_TRACK_ID = "EXTRA_GHOST_TRACK_ID"

        private const val NOTIFICATION_ID = 4040
        private const val CHANNEL_ID = "ghostpace_tracking_channel"

        private val _trackingState = MutableStateFlow(LiveTrackingData())
        val trackingState: StateFlow<LiveTrackingData> = _trackingState.asStateFlow()

        val isVoiceCoachEnabled = MutableStateFlow(true)

        var activeGhostTrack: Workout? = null
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var notificationManager: NotificationManager
    private lateinit var audioCoach: GhostAudioCoach

    private var timerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    private val routePoints = mutableListOf<RoutePoint>()
    private var totalDistanceMeters = 0f
    private var lastLocation: Location? = null
    private var elapsedSeconds = 0L
    private var isPaused = false
    private var ghostFinishedAnnounced = false
    private var lastCheckDistance = 0f
    private var lastCheckElapsed = 0L
    private var lastWindowPace = 0f

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            if (isPaused) return
            for (location in result.locations) {
                updateLocation(location)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        audioCoach = GhostAudioCoach(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startTracking()
            }
            ACTION_PAUSE -> {
                pauseTracking()
            }
            ACTION_RESUME -> {
                resumeTracking()
            }
            ACTION_STOP -> {
                stopTracking()
            }
        }
        return START_STICKY
    }

    private fun startTracking() {
        ghostFinishedAnnounced = false
        lastCheckDistance = 0f
        lastCheckElapsed = 0L
        lastWindowPace = 0f

        routePoints.clear()
        totalDistanceMeters = 0f
        lastLocation = null
        elapsedSeconds = 0L
        isPaused = false

        audioCoach.reset()
        audioCoach.isEnabled = isVoiceCoachEnabled.value
        audioCoach.announceStart(activeGhostTrack != null, activeGhostTrack?.title)

        _trackingState.value = LiveTrackingData(
            isTracking = true,
            isPaused = false,
            ghostTrack = activeGhostTrack
        )

        val notification = buildNotification("Iniciando GPS...", "Preparando ruta")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        requestLocationUpdates()
        startTimer()
    }

    private fun pauseTracking() {
        isPaused = true
        _trackingState.value = _trackingState.value.copy(isPaused = true)
        updateNotification()
    }

    private fun resumeTracking() {
        isPaused = false
        _trackingState.value = _trackingState.value.copy(isPaused = false)
        updateNotification()
    }

    private fun stopTracking() {
        audioCoach.announceFinish(
            _trackingState.value.ghostBeat,
            _trackingState.value.distanceKm
        )

        timerJob?.cancel()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()

        _trackingState.value = _trackingState.value.copy(isTracking = false)
        activeGhostTrack = null
    }

    override fun onDestroy() {
        super.onDestroy()
        audioCoach.shutdown()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(1000)
                if (!isPaused) {
                    elapsedSeconds++
                    val currentKm = totalDistanceMeters / 1000f
                    val avgPace = if (currentKm > 0.05f) {
                        (elapsedSeconds / currentKm).toLong()
                    } else 0L

                    val calories = (currentKm * 72f).toInt()
                    val ghostDelta = calculateGhostDelta(elapsedSeconds, totalDistanceMeters)
                    val ghostBeat = (activeGhostTrack != null && ghostDelta > 0 &&
                            totalDistanceMeters >= (activeGhostTrack?.distanceMeters ?: Float.MAX_VALUE))

                    audioCoach.isEnabled = isVoiceCoachEnabled.value
                    audioCoach.checkAndAnnounceKm(totalDistanceMeters, avgPace, ghostDelta, activeGhostTrack != null)
                    audioCoach.checkOvertake(ghostDelta, activeGhostTrack != null)

                    // El fantasma terminó la ruta (solo una vez)
                    val ghost = activeGhostTrack
                    if (ghost != null && !ghostFinishedAnnounced &&
                        ghost.durationSeconds > 0 && elapsedSeconds >= ghost.durationSeconds) {
                        ghostFinishedAnnounced = true
                        audioCoach.announceGhostFinished(
                            ghostBeat = totalDistanceMeters >= ghost.distanceMeters
                        )
                    }

                    checkPaceTrend()

                    _trackingState.value = _trackingState.value.copy(
                        elapsedSeconds = elapsedSeconds,
                        avgPaceSecPerKm = avgPace,
                        calories = calories,
                        ghostDeltaMeters = ghostDelta,
                        ghostBeat = ghostBeat
                    )

                    if (elapsedSeconds % 3 == 0L) {
                        updateNotification()
                    }
                }
            }
        }
    }

    private fun checkPaceTrend() {
        if (elapsedSeconds - lastCheckElapsed < 60L) return
        val windowDist = totalDistanceMeters - lastCheckDistance
        val windowSec = (elapsedSeconds - lastCheckElapsed).toFloat()
        if (windowDist > 50f) {
            val windowPace = windowSec / (windowDist / 1000f) // segundos por km
            if (lastWindowPace > 0f) {
                // positivo = más lento, negativo = más rápido
                audioCoach.announcePaceTrend(windowPace - lastWindowPace)
            }
            lastWindowPace = windowPace
            lastCheckDistance = totalDistanceMeters
            lastCheckElapsed = elapsedSeconds
        }
    }

    private fun calculateGhostDelta(currentElapsed: Long, currentDist: Float): Float {
        val ghost = activeGhostTrack ?: return 0f
        if (ghost.points.isEmpty() || ghost.durationSeconds <= 0) return 0f

        // Calculate where the ghost was at second `currentElapsed`
        val ghostProgressRatio = (currentElapsed.toFloat() / ghost.durationSeconds).coerceIn(0f, 1f)
        val ghostExpectedDist = ghost.distanceMeters * ghostProgressRatio
        return currentDist - ghostExpectedDist
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2500)
            .setMinUpdateIntervalMillis(1500)
            .setMinUpdateDistanceMeters(2f)
            .build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateLocation(location: Location) {
        val currentLoc = lastLocation
        var segmentDistance = 0f

        if (currentLoc != null) {
            segmentDistance = currentLoc.distanceTo(location)
            // Filter abnormal GPS jumps (> 15 m/s or 54 km/h for running)
            if (segmentDistance < 0.5f || (location.hasSpeed() && location.speed > 15f)) {
                return
            }
            totalDistanceMeters += segmentDistance
        }
        lastLocation = location

        val speed = if (location.hasSpeed()) location.speed else {
            if (currentLoc != null) segmentDistance / 2.5f else 0f
        }

        val instantPace = if (speed > 0.5f) {
            (1000f / speed).toLong()
        } else 0L

        val point = RoutePoint(
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = location.altitude,
            timeOffsetMillis = elapsedSeconds * 1000L,
            distanceAccumMeters = totalDistanceMeters,
            speedMps = speed
        )

        routePoints.add(point)

        _trackingState.value = _trackingState.value.copy(
            distanceMeters = totalDistanceMeters,
            currentSpeedMps = speed,
            currentPaceSecPerKm = instantPace,
            points = routePoints.toList()
        )
    }

    private fun buildNotification(title: String, text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification() {
        val state = _trackingState.value
        val kmText = String.format("%.2f km", state.distanceKm)
        val paceText = "${state.formattedAvgPace} /km"
        val ghostInfo = if (state.ghostTrack != null) {
            val delta = state.ghostDeltaMeters.toInt()
            if (delta >= 0) " | Fantasma: +${delta}m 🏆" else " | Fantasma: ${delta}m ⚡"
        } else ""

        val text = "$kmText | Ritmo: $paceText$ghostInfo"
        val title = if (state.isPaused) "GhostPace (Pausado)" else "GhostPace en curso (${state.formattedDuration})"
        notificationManager.notify(NOTIFICATION_ID, buildNotification(title, text))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
