package com.fjb.ghostpace.ui.screens

import android.content.Context
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fjb.ghostpace.data.model.Workout
import com.fjb.ghostpace.data.repository.WorkoutRepository
import com.fjb.ghostpace.p2p.GhostChallengeHelper
import com.fjb.ghostpace.service.TrackingService
import com.fjb.ghostpace.social.SocialShareHelper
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

@Composable
fun FavoritesScreen(
    context: Context = LocalContext.current,
    repository: WorkoutRepository,
    onStartGhostDuel: (Workout) -> Unit
) {
    val allWorkouts by repository.workouts.collectAsState()
    val favoriteRoutes = allWorkouts.filter { it.isFavorite }

    var showImportDialog by remember { mutableStateOf(false) }
    var challengeInputCode by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    var routeToShareChallenge by remember { mutableStateOf<Workout?>(null) }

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
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = NeonYellow,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RUTAS FAVORITAS",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Compite contra tu marca o reta amigos",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            // Button to Import Challenge from Friend
            Button(
                onClick = {
                    challengeInputCode = ""
                    importError = null
                    showImportDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "IMPORTAR",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (favoriteRoutes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 60.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ElectricBolt,
                        contentDescription = null,
                        tint = NeonCyan.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Aún no tienes rutas favoritas guardadas",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Al terminar cualquier carrera en el mapa, toca la estrella ⭐ para guardarla como favorita y habilitar el Duelo Fantasma.",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 30.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(favoriteRoutes, key = { it.id }) { route ->
                    FavoriteRouteCard(
                        workout = route,
                        onChallengeGhost = {
                            TrackingService.activeGhostTrack = route
                            onStartGhostDuel(route)
                        },
                        onShareSocial = {
                            SocialShareHelper.shareWorkout(context, route)
                        },
                        onSendFriendChallenge = {
                            routeToShareChallenge = route
                        },
                        onRemoveFavorite = {
                            repository.toggleFavorite(route.id)
                        }
                    )
                }
            }
        }

        // DIALOG: IMPORT CHALLENGE CODE
        if (showImportDialog) {
            AlertDialog(
                onDismissRequest = { showImportDialog = false },
                containerColor = DarkSurface,
                title = {
                    Text(
                        text = "Importar Reto Fantasma",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "Pega aquí el código de reto recibido de un amigo (ej. GPACE:...):",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = challengeInputCode,
                            onValueChange = { challengeInputCode = it },
                            placeholder = { Text("GPACE:eJz...") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                        if (importError != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = importError ?: "",
                                color = NeonMagenta,
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val decoded = GhostChallengeHelper.decodeChallenge(challengeInputCode)
                            if (decoded != null) {
                                repository.saveWorkout(decoded)
                                showImportDialog = false
                            } else {
                                importError = "Código inválido. Asegúrate de copiar el texto completo."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Text("IMPORTAR", color = DarkBackground, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showImportDialog = false }) {
                        Text("CANCELAR", color = TextSecondary)
                    }
                }
            )
        }

        // DIALOG: SHARE CHALLENGE WITH QR & ACTION BUTTON
        val routeChallenge = routeToShareChallenge
        if (routeChallenge != null) {
            val challengeCode = remember(routeChallenge) { GhostChallengeHelper.encodeChallenge(routeChallenge) }
            val qrBitmap = remember(routeChallenge) { GhostChallengeHelper.generateVisualMatrix(challengeCode, 400) }

            AlertDialog(
                onDismissRequest = { routeToShareChallenge = null },
                containerColor = DarkSurface,
                title = {
                    Text(
                        text = "Retar a un Amigo",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Ruta: ${routeChallenge.title}\nRécord a vencer: ${routeChallenge.formattedDuration} (${routeChallenge.formattedPace}/km)",
                            color = NeonGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .size(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(2.dp, NeonCyan, RoundedCornerShape(12.dp))
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Matriz de reto",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Tu amigo puede escanear o copiar el enlace para competir directamente contra tu fantasma.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            GhostChallengeHelper.shareChallenge(context, routeChallenge)
                            routeToShareChallenge = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ENVIAR RETO", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { routeToShareChallenge = null }) {
                        Text("CERRAR", color = TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
fun FavoriteRouteCard(
    workout: Workout,
    onChallengeGhost: () -> Unit,
    onShareSocial: () -> Unit,
    onSendFriendChallenge: () -> Unit,
    onRemoveFavorite: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DarkSurface)
            .border(1.dp, DarkBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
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
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${String.format("%.2f", workout.distanceKm)} KM • Récord: ${workout.formattedDuration} (${workout.formattedPace}/km)",
                        color = NeonGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Share Challenge with Friend (P2P Duel)
                IconButton(
                    onClick = onSendFriendChallenge,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GroupAdd,
                        contentDescription = "Retar amigo",
                        tint = NeonMagenta,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Share Graphic Card on Social Media
                IconButton(
                    onClick = onShareSocial,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Compartir ruta",
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Remove Star Button
                IconButton(
                    onClick = onRemoveFavorite,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Quitar de favoritas",
                        tint = NeonYellow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action: Challenge Ghost on this track
            Button(
                onClick = onChallengeGhost,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ElectricBolt,
                    contentDescription = null,
                    tint = DarkBackground,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RETAR A MI FANTASMA EN ESTA RUTA",
                    color = DarkBackground,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
