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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.filled.FileDownload
import android.content.Intent
import androidx.core.content.FileProvider
import com.fjb.ghostpace.data.export.GpxExporter
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material3.TextButton
import com.fjb.ghostpace.data.export.GpxImporter


@Composable
fun RecordsScreen(
    context: Context = LocalContext.current,
    repository: WorkoutRepository
) {
    val records by repository.personalRecords.collectAsState()
    val workouts by repository.workouts.collectAsState()
    val streakInfo = remember(workouts) { GhostEvolutionCalculator.calculate(workouts) }


    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            context.contentResolver.openInputStream(it)?.use { stream ->
                GpxImporter.fromGpx(stream)?.let { workout -> repository.saveWorkout(workout) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = streakInfo.rank.color,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "RÉCORDS Y ESTADÍSTICAS",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Tus mejores marcas y carreras históricas",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // GHOST EVOLUTION & STREAK BANNER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(DarkSurface)
                .border(1.5.dp, streakInfo.rank.color.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RANGO DE EVOLUCIÓN FANTASMA",
                        color = streakInfo.rank.color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = streakInfo.rank.title,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (streakInfo.nextRankRunsRemaining > 0) {
                            "Faltan ${streakInfo.nextRankRunsRemaining} carreras para el siguiente rango"
                        } else "¡Rango Máximo Alcanzado!",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                // Streak Flame Box
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(DarkSurfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "🔥 ${streakInfo.currentStreakWeeks}",
                            color = streakInfo.rank.color,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "SEMANAS",
                            color = TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Records Grid (2x2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "Mejor 1K",
                value = if (records.fastest1kPaceSeconds > 0) records.formatPace(records.fastest1kPaceSeconds).replace(" min/km", "") else "--:--",
                unit = "/KM",
                accentColor = NeonCyan
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "Mejor 5K",
                value = if (records.fastest5kPaceSeconds > 0) records.formatPace(records.fastest5kPaceSeconds).replace(" min/km", "") else "--:--",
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
                label = "Mayor Distancia",
                value = String.format("%.2f", records.longestRunDistanceMeters / 1000f),
                unit = "KM",
                accentColor = NeonMagenta
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                label = "Fantasmas Vencidos",
                value = "${records.ghostsDefeated}",
                unit = "DUELOS",
                accentColor = NeonYellow
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // History Section
        Text(
            text = "HISTORIAL DE ENTRENAMIENTOS (${workouts.size})",
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        TextButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) {
            Icon(Icons.Default.FileUpload, contentDescription = "Importar GPX", tint = NeonCyan)
            Text("Importar GPX", color = TextSecondary)
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (workouts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 50.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No hay entrenamientos registrados aún.\n¡Sal a correr y vence a tu fantasma!",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(workouts, key = { it.id }) { item ->
                    WorkoutHistoryRow(
                        workout = item,
                        onShare = {
                            SocialShareHelper.shareWorkout(context, item, streakInfo)
                        },
                        onToggleFavorite = {
                            repository.toggleFavorite(item.id)
                        },
                        onDelete = {
                            repository.deleteWorkout(item.id)
                        },
                        onExportGpx = {
                            exportGpx(context, item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WorkoutHistoryRow(
    workout: Workout,
    onShare: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onExportGpx: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault())
    val dateStr = dateFormat.format(Date(workout.timestamp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurface)
            .border(1.dp, DarkBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workout.title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = dateStr,
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Share Button
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Compartir",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Favorite Toggle
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (workout.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Favorita",
                        tint = if (workout.isFavorite) NeonYellow else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Delete
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Eliminar",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Export GPX
                IconButton(
                    onClick = onExportGpx,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Exportar GPX",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stats in row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DarkSurfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${String.format("%.2f", workout.distanceKm)} KM",
                    color = NeonCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${workout.formattedPace} /KM",
                    color = NeonGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = workout.formattedDuration,
                    color = NeonMagenta,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${workout.calories} kcal",
                    color = NeonYellow,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

}

fun exportGpx(context: Context, workout: Workout) {
    val dir = File(context.cacheDir, "export").apply { mkdirs() }
    val file = File(dir, "ghostpace_${workout.id}.gpx")
    file.writeText(GpxExporter.toGpx(workout))
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/gpx+xml"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(intent, "Exportar carrera").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
