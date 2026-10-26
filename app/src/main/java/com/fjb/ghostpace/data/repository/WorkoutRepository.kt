package com.fjb.ghostpace.data.repository

import android.content.Context
import com.fjb.ghostpace.data.model.PersonalRecords
import com.fjb.ghostpace.data.model.Workout
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class WorkoutRepository(private val context: Context) {

    private val gson = Gson()
    private val workoutsFile = File(context.filesDir, "workouts.json")

    private val _workouts = MutableStateFlow<List<Workout>>(emptyList())
    val workouts: StateFlow<List<Workout>> = _workouts.asStateFlow()

    private val _personalRecords = MutableStateFlow(PersonalRecords())
    val personalRecords: StateFlow<PersonalRecords> = _personalRecords.asStateFlow()

    init {
        loadWorkouts()
    }

    @Synchronized
    private fun loadWorkouts() {
        if (!workoutsFile.exists()) {
            _workouts.value = emptyList()
            _personalRecords.value = PersonalRecords()
            return
        }

        try {
            val json = workoutsFile.readText()
            val type = object : TypeToken<List<Workout>>() {}.type
            val list: List<Workout> = gson.fromJson(json, type) ?: emptyList()
            _workouts.value = list.sortedByDescending { it.timestamp }
            recalculateRecords(_workouts.value)
        } catch (e: Exception) {
            e.printStackTrace()
            _workouts.value = emptyList()
        }
    }

    @Synchronized
    private fun saveWorkoutsToFile(list: List<Workout>) {
        try {
            val json = gson.toJson(list)
            workoutsFile.writeText(json)
            _workouts.value = list.sortedByDescending { it.timestamp }
            recalculateRecords(_workouts.value)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun saveWorkout(workout: Workout) {
        val current = _workouts.value.toMutableList()
        val index = current.indexOfFirst { it.id == workout.id }
        if (index >= 0) {
            current[index] = workout
        } else {
            current.add(0, workout)
        }
        saveWorkoutsToFile(current)
    }

    fun toggleFavorite(workoutId: String) {
        val current = _workouts.value.map {
            if (it.id == workoutId) it.copy(isFavorite = !it.isFavorite) else it
        }
        saveWorkoutsToFile(current)
    }

    fun updateTitle(workoutId: String, newTitle: String) {
        val current = _workouts.value.map {
            if (it.id == workoutId) it.copy(title = newTitle) else it
        }
        saveWorkoutsToFile(current)
    }

    fun deleteWorkout(workoutId: String) {
        val current = _workouts.value.filter { it.id != workoutId }
        saveWorkoutsToFile(current)
    }

    fun getWorkoutById(id: String): Workout? {
        return _workouts.value.firstOrNull { it.id == id }
    }

    fun getFavorites(): List<Workout> {
        return _workouts.value.filter { it.isFavorite }
    }

    private fun recalculateRecords(list: List<Workout>) {
        if (list.isEmpty()) {
            _personalRecords.value = PersonalRecords()
            return
        }

        var fastest1k = Long.MAX_VALUE
        var fastest5k = Long.MAX_VALUE
        var maxDistance = 0f
        var totalKm = 0f
        var totalCalories = 0
        var ghostsDefeated = 0

        for (w in list) {
            totalKm += (w.distanceMeters / 1000f)
            totalCalories += w.calories
            if (w.ghostBeat) ghostsDefeated++
            if (w.distanceMeters > maxDistance) {
                maxDistance = w.distanceMeters
            }

            if (w.distanceMeters >= 1000f && w.avgPaceSecondsPerKm in 1..fastest1k) {
                fastest1k = w.avgPaceSecondsPerKm
            }
            if (w.distanceMeters >= 5000f && w.avgPaceSecondsPerKm in 1..fastest5k) {
                fastest5k = w.avgPaceSecondsPerKm
            }
        }

        _personalRecords.value = PersonalRecords(
            fastest1kPaceSeconds = if (fastest1k == Long.MAX_VALUE) 0L else fastest1k,
            fastest5kPaceSeconds = if (fastest5k == Long.MAX_VALUE) 0L else fastest5k,
            longestRunDistanceMeters = maxDistance,
            totalRunsCount = list.size,
            totalKilometers = totalKm,
            totalCalories = totalCalories,
            ghostsDefeated = ghostsDefeated
        )
    }
}
