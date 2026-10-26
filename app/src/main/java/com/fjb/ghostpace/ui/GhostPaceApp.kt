package com.fjb.ghostpace.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fjb.ghostpace.audio.MusicPlayerManager
import com.fjb.ghostpace.data.model.Workout
import com.fjb.ghostpace.data.repository.WorkoutRepository
import com.fjb.ghostpace.ui.screens.FavoritesScreen
import com.fjb.ghostpace.ui.screens.MusicBeatsScreen
import com.fjb.ghostpace.ui.screens.RecordsScreen
import com.fjb.ghostpace.ui.screens.RunScreen
import com.fjb.ghostpace.ui.screens.SummaryScreen
import com.fjb.ghostpace.ui.theme.DarkBackground
import com.fjb.ghostpace.ui.theme.DarkSurface
import com.fjb.ghostpace.ui.theme.NeonCyan
import com.fjb.ghostpace.ui.theme.TextPrimary
import com.fjb.ghostpace.ui.theme.TextSecondary

sealed class NavTab(val title: String, val icon: ImageVector) {
    object Run : NavTab("Carrera", Icons.AutoMirrored.Filled.DirectionsRun)
    object Favorites : NavTab("Favoritas", Icons.Default.Star)
    object Beats : NavTab("Beats", Icons.Default.GraphicEq)
    object Records : NavTab("Récords", Icons.Default.EmojiEvents)
}

@Composable
fun GhostPaceApp(
    repository: WorkoutRepository,
    musicManager: MusicPlayerManager
) {
    val tabs = remember {
        listOf(NavTab.Run, NavTab.Favorites, NavTab.Beats, NavTab.Records)
    }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var currentSummaryWorkout by remember { mutableStateOf<Workout?>(null) }

    Scaffold(
        bottomBar = {
            if (currentSummaryWorkout == null) {
                NavigationBar(
                    containerColor = DarkSurface,
                    tonalElevation = 8.dp
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = selectedTabIndex == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTabIndex = index },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.title
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 11.sp
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DarkBackground,
                                selectedTextColor = NeonCyan,
                                indicatorColor = NeonCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(innerPadding)
        ) {
            val summary = currentSummaryWorkout
            if (summary != null) {
                SummaryScreen(
                    workout = summary,
                    repository = repository,
                    onDone = {
                        currentSummaryWorkout = null
                        selectedTabIndex = 0
                    }
                )
            } else {
                when (selectedTabIndex) {
                    0 -> RunScreen(
                        repository = repository,
                        musicManager = musicManager,
                        onWorkoutFinished = { finishedWorkout ->
                            currentSummaryWorkout = finishedWorkout
                        },
                        onOpenAudioStudio = {
                            selectedTabIndex = 2
                        }
                    )
                    1 -> FavoritesScreen(
                        repository = repository,
                        onStartGhostDuel = {
                            selectedTabIndex = 0
                        }
                    )
                    2 -> MusicBeatsScreen(
                        musicManager = musicManager
                    )
                    3 -> RecordsScreen(
                        repository = repository
                    )
                }
            }
        }
    }
}
