package com.fjb.ghostpace.data.model

data class PersonalRecords(
    val fastest1kPaceSeconds: Long = 0L,
    val fastest5kPaceSeconds: Long = 0L,
    val fastest10kPaceSeconds: Long = 0L,
    val fastest21kPaceSeconds: Long = 0L,
    val fastest42kPaceSeconds: Long = 0L,
    val longestRunDistanceMeters: Float = 0f,
    val totalRunsCount: Int = 0,
    val totalKilometers: Float = 0f,
    val totalCalories: Int = 0,
    val ghostsDefeated: Int = 0
) {
    fun formatPace(paceSec: Long): String {
        if (paceSec <= 0) return "--:--"
        val m = paceSec / 60
        val s = paceSec % 60
        return String.format("%d:%02d min/km", m, s)
    }
}
