package com.fjb.ghostpace.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fjb.ghostpace.data.model.GhostEvolutionCalculator
import com.fjb.ghostpace.data.model.Workout
import com.fjb.ghostpace.data.repository.WorkoutRepository
import com.fjb.ghostpace.social.SocialShareHelper
import com.fjb.ghostpace.ui.components.MetricCard
import com.fjb.ghostpace.ui.theme.DarkBackground
import com.fjb.ghostpace.ui.theme.DarkBorder
import com.fjb.ghostpace.ui.theme.DarkSurface
import com.fjb.ghostpace.ui.theme.DarkSurfaceVariant
import com.fjb.ghostpace.ui.theme.NeonCyan
import com.fjb.ghostpace.ui.theme.NeonGreen
import com.fjb.ghostpace.ui.theme.NeonMagenta
import com.fjb.ghostpace.ui.theme.NeonYellow
import com.fjb.ghostpace.ui.theme.TextPrimary
import com.fjb.ghostpace.ui.theme.TextSecondary
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun SummaryScreen(
    context: Context = LocalContext.current,
    workout: Workout,
    repository: WorkoutRepository,
    onDone: () -> Unit
) {
    var routeTitle by remember { mutableStateOf(workout.title) }
    var isFavorite by remember { mutableStateOf(workout.isFavorite) }
    val points = workout.points.map { LatLng(it.latitude, it.longitude) }

    val allWorkouts = repository.workouts.value
    val streakInfo = remember { GhostEvolutionCalculator.calculate(allWorkouts) }

    val initialPos = points.firstOrNull() ?: LatLng(19.4326, -99.1332)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialPos, 15f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // Top Congratulations Header
        Text(
            text = if (workout.ghostBeat) "¡VICTORIA ÉPICA!" else "¡CARRERA COMPLETADA!",
            color = if (workout.ghostBeat) NeonGreen else NeonCyan,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
        Text(
            text = if (workout.ghostBeat) "Has superado la marca de tu fantasma en esta ruta" else "Gran esfuerzo manteniendo el ritmo",
            color = TextSecondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Route Map Preview Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(20.dp))
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    scrollGesturesEnabled = false,
                    zoomGesturesEnabled = false,
                    tiltGesturesEnabled = false,
                    rotationGesturesEnabled = false
                )
            ) {
                if (points.size >= 2) {
                    Polyline(
                        points = points,
                        color = NeonCyan,
                        width = 12f
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Editable Route Name & Favorite Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = routeTitle,
                onValueChange = {
                    routeTitle = it
                    repository.updateTitle(workout.id, it)
                },
                label = { Text("Nombre de la ruta") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = DarkBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = NeonCyan
                ),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Favorite Button
            IconButton(
                onClick = {
                    isFavorite = !isFavorite
                    repository.toggleFavorite(workout.id)
                },
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DarkSurfaceVariant)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Favorita",
                    tint = if (isFavorite) NeonYellow else TextSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Metrics Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "Distancia",
                value = String.format("%.2f", workout.distanceKm),
                unit = "KM",
                accentColor = NeonCyan
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "Ritmo Medio",
                value = workout.formattedPace,
                unit = "/KM",
                accentColor = NeonGreen
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "Tiempo",
                value = workout.formattedDuration,
                accentColor = NeonMagenta
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "Calorías",
                value = "${workout.calories}",
                unit = "KCAL",
                accentColor = NeonYellow
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SOCIAL SHARE VIRAL BUTTON
        Button(
            onClick = {
                val updatedWorkout = workout.copy(title = routeTitle, isFavorite = isFavorite)
                SocialShareHelper.shareWorkout(context, updatedWorkout, streakInfo)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
            shape = RoundedCornerShape(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "COMPARTIR EN REDES SOCIALES",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 0.5.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Done / Back to Home Button
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(26.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = NeonCyan
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "LISTO, VOLVER AL MENÚ",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}
