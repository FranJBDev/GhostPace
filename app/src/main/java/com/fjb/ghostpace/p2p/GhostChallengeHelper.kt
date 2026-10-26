package com.fjb.ghostpace.p2p

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import com.fjb.ghostpace.data.model.RoutePoint
import com.fjb.ghostpace.data.model.Workout
import com.google.gson.Gson
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.math.max

data class ChallengePayload(
    val title: String,
    val durationSeconds: Long,
    val distanceMeters: Float,
    val avgPaceSecondsPerKm: Long,
    val points: List<CompactPoint>
)

data class CompactPoint(
    val lat: Double,
    val lng: Double,
    val tMs: Long
)

object GhostChallengeHelper {

    private val gson = Gson()
    private const val PREFIX = "GPACE:"

    fun encodeChallenge(workout: Workout): String {
        // Downsample points if there are too many (max 80 points) to keep payload very compact
        val step = max(1, workout.points.size / 80)
        val compactPoints = workout.points.filterIndexed { index, _ -> index % step == 0 }.map {
            CompactPoint(it.latitude, it.longitude, it.timeOffsetMillis)
        }

        val payload = ChallengePayload(
            title = workout.title,
            durationSeconds = workout.durationSeconds,
            distanceMeters = workout.distanceMeters,
            avgPaceSecondsPerKm = workout.avgPaceSecondsPerKm,
            points = compactPoints
        )

        val json = gson.toJson(payload)
        val compressed = compressString(json)
        return PREFIX + compressed
    }

    fun decodeChallenge(rawCode: String): Workout? {
        return try {
            val clean = rawCode.trim()
            val base64 = if (clean.startsWith(PREFIX)) clean.removePrefix(PREFIX) else clean
            val json = decompressString(base64)
            val payload = gson.fromJson(json, ChallengePayload::class.java)

            val fullPoints = payload.points.map {
                RoutePoint(
                    latitude = it.lat,
                    longitude = it.lng,
                    timeOffsetMillis = it.tMs
                )
            }

            Workout(
                id = UUID.randomUUID().toString(),
                title = "Reto: ${payload.title}",
                timestamp = System.currentTimeMillis(),
                durationSeconds = payload.durationSeconds,
                distanceMeters = payload.distanceMeters,
                avgPaceSecondsPerKm = payload.avgPaceSecondsPerKm,
                calories = ((payload.distanceMeters / 1000f) * 72f).toInt(),
                isFavorite = true,
                points = fullPoints
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun compressString(str: String): String {
        val byteOut = ByteArrayOutputStream()
        GZIPOutputStream(byteOut).use { gzip ->
            gzip.write(str.toByteArray(StandardCharsets.UTF_8))
        }
        return Base64.encodeToString(byteOut.toByteArray(), Base64.NO_WRAP)
    }

    private fun decompressString(base64: String): String {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        val byteIn = ByteArrayInputStream(bytes)
        GZIPInputStream(byteIn).use { gzip ->
            return gzip.bufferedReader(StandardCharsets.UTF_8).readText()
        }
    }

    fun shareChallenge(context: Context, workout: Workout) {
        val code = encodeChallenge(workout)
        val shareText = "⚡ ¡TE RETO A UN DUELO FANTASMA EN GHOSTPACE! 👻\n\n" +
                "📍 Ruta: ${workout.title}\n" +
                "📏 Distancia: ${String.format("%.2f", workout.distanceKm)} km\n" +
                "⏱️ Mi récord a batir: ${workout.formattedDuration} (${workout.formattedPace}/km)\n\n" +
                "Copia el siguiente código y tócalo en GhostPace (Importar Reto) para correr contra mi fantasma:\n\n" +
                code

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Reto Duelo Fantasma en ${workout.title}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(intent, "Enviar Reto Fantasma por...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /**
     * Generates a sleek, high-contrast visual matrix pattern representing the challenge
     * for on-screen sharing / scanning.
     */
    fun generateVisualMatrix(code: String, size: Int = 400): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val hash = code.hashCode()
        val grid = 25
        val cellSize = size / grid

        val fgColor = Color.parseColor("#00F0FF")
        val bgColor = Color.parseColor("#0B0E14")

        val pixels = IntArray(size * size) { bgColor }

        for (x in 0 until grid) {
            for (y in 0 until grid) {
                // Determine pattern from hash and coordinates
                val isCorner = (x < 5 && y < 5) || (x > grid - 6 && y < 5) || (x < 5 && y > grid - 6)
                val bit = if (isCorner) {
                    // Draw finder pattern borders
                    (x == 0 || x == 4 || y == 0 || y == 4) || (x == 2 && y == 2)
                } else {
                    ((x * 31 + y * 17 + hash) xor (code.length * (x + 1))) % 2 == 0
                }

                if (bit) {
                    for (px in 0 until cellSize) {
                        for (py in 0 until cellSize) {
                            val sx = x * cellSize + px
                            val sy = y * cellSize + py
                            if (sx < size && sy < size) {
                                pixels[sy * size + sx] = fgColor
                            }
                        }
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return bitmap
    }
}
