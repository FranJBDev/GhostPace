package com.fjb.ghostpace.data.model

import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class GhostRank(
    val title: String,
    val subtitle: String,
    val accentHex: String,
    val color: Color,
    val minWorkoutsRequired: Int
) {
    CYAN_SPECTER(
        title = "Espectro Cian",
        subtitle = "Rango Inicial",
        accentHex = "#00F0FF",
        color = Color(0xFF00F0FF),
        minWorkoutsRequired = 0
    ),
    EMERALD_GHOST(
        title = "Fantasma Esmeralda",
        subtitle = "Racha de Constancia",
        accentHex = "#00FF88",
        color = Color(0xFF00FF88),
        minWorkoutsRequired = 3
    ),
    PHOENIX_PULSE(
        title = "Fénix Púrpura",
        subtitle = "Corredor Frecuente",
        accentHex = "#B026FF",
        color = Color(0xFFB026FF),
        minWorkoutsRequired = 8
    ),
    COSMIC_GOLD(
        title = "Fantasma Cósmico Dorado",
        subtitle = "Leyenda del Asfalto",
        accentHex = "#FFD700",
        color = Color(0xFFFFD700),
        minWorkoutsRequired = 15
    )
}

data class GhostStreakInfo(
    val rank: GhostRank,
    val currentStreakWeeks: Int,
    val totalRuns: Int,
    val nextRankRunsRemaining: Int
)

object GhostEvolutionCalculator {

    fun calculate(workouts: List<Workout>): GhostStreakInfo {
        val total = workouts.size
        val rank = when {
            total >= GhostRank.COSMIC_GOLD.minWorkoutsRequired -> GhostRank.COSMIC_GOLD
            total >= GhostRank.PHOENIX_PULSE.minWorkoutsRequired -> GhostRank.PHOENIX_PULSE
            total >= GhostRank.EMERALD_GHOST.minWorkoutsRequired -> GhostRank.EMERALD_GHOST
            else -> GhostRank.CYAN_SPECTER
        }

        val remaining = when (rank) {
            GhostRank.CYAN_SPECTER -> (GhostRank.EMERALD_GHOST.minWorkoutsRequired - total).coerceAtLeast(0)
            GhostRank.EMERALD_GHOST -> (GhostRank.PHOENIX_PULSE.minWorkoutsRequired - total).coerceAtLeast(0)
            GhostRank.PHOENIX_PULSE -> (GhostRank.COSMIC_GOLD.minWorkoutsRequired - total).coerceAtLeast(0)
            GhostRank.COSMIC_GOLD -> 0
        }

        // Calculate consecutive weeks with at least 1 workout
        val streakWeeks = calculateConsecutiveWeeks(workouts)

        return GhostStreakInfo(
            rank = rank,
            currentStreakWeeks = streakWeeks,
            totalRuns = total,
            nextRankRunsRemaining = remaining
        )
    }

    private fun calculateConsecutiveWeeks(workouts: List<Workout>): Int {
        if (workouts.isEmpty()) return 0
        val sorted = workouts.map { it.timestamp }.sortedDescending()

        val cal = Calendar.getInstance()
        var currentYear = cal.get(Calendar.YEAR)
        var currentWeek = cal.get(Calendar.WEEK_OF_YEAR)

        var streak = 0
        val weeksVisited = mutableSetOf<String>()

        for (time in sorted) {
            cal.timeInMillis = time
            val wYear = cal.get(Calendar.YEAR)
            val wWeek = cal.get(Calendar.WEEK_OF_YEAR)
            val key = "$wYear-$wWeek"

            if (weeksVisited.contains(key)) continue
            weeksVisited.add(key)

            // Check if it's the current week or the immediate previous week
            if (streak == 0) {
                if ((wYear == currentYear && (wWeek == currentWeek || wWeek == currentWeek - 1))) {
                    streak++
                    currentYear = wYear
                    currentWeek = wWeek
                } else {
                    break
                }
            } else {
                val expectedPrevWeek = if (currentWeek == 1) 52 else currentWeek - 1
                val expectedYear = if (currentWeek == 1) currentYear - 1 else currentYear
                if (wYear == expectedYear && wWeek == expectedPrevWeek) {
                    streak++
                    currentYear = wYear
                    currentWeek = wWeek
                } else {
                    break
                }
            }
        }
        return streak.coerceAtLeast(if (workouts.isNotEmpty()) 1 else 0)
    }
}
