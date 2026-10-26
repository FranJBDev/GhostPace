package com.fjb.ghostpace.data.model

import java.util.UUID

data class Workout(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Carrera Neón",
    val timestamp: Long = System.currentTimeMillis(),
    val durationSeconds: Long = 0L,
    val distanceMeters: Float = 0f,
    val avgPaceSecondsPerKm: Long = 0L,
    val calories: Int = 0,
    val isFavorite: Boolean = false,
    val ghostTrackId: String? = null,
    val ghostBeat: Boolean = false, // whether runner beat previous ghost
    val targetCadenceBpm: Int = 170,
    val points: List<RoutePoint> = emptyList()
) {
    val distanceKm: Float
        get() = distanceMeters / 1000f

    val formattedDuration: String
        get() {
            val hours = durationSeconds / 3600
            val minutes = (durationSeconds % 3600) / 60
            val secs = durationSeconds % 60
            return if (hours > 0) {
                String.format("%02d:%02d:%02d", hours, minutes, secs)
            } else {
                String.format("%02d:%02d", minutes, secs)
            }
        }

    val formattedPace: String
        get() {
            if (avgPaceSecondsPerKm <= 0 || avgPaceSecondsPerKm > 3600) return "--:--"
            val minutes = avgPaceSecondsPerKm / 60
            val seconds = avgPaceSecondsPerKm % 60
            return String.format("%d:%02d", minutes, seconds)
        }
}
