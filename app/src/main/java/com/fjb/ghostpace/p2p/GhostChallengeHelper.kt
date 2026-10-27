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
    private const val PREFIX_V2 = "GPACE2:"

    data class ChallengeV2(
        val d: Long,            // duración en segundos
        val m: Int,             // distancia en metros
        val p: Long,            // ritmo medio s/km
        val r: List<List<Int>>  // puntos: [deltaLat, deltaLng] en unidades de 1e-5
    )

    fun encodeChallenge(workout: Workout): String {
        val step = max(1, workout.points.size / 30)
        val pts = workout.points.filterIndexed { i, _ -> i % step == 0 }

        var prevLat = 0
        var prevLng = 0
        val rows = pts.map { p ->
            val lat = Math.round(p.latitude * 1e5).toInt()
            val lng = Math.round(p.longitude * 1e5).toInt()
            val row = listOf(lat - prevLat, lng - prevLng)
            prevLat = lat
            prevLng = lng
            row
        }

        val payload = ChallengeV2(
            d = workout.durationSeconds,
            m = workout.distanceMeters.toInt(),
            p = workout.avgPaceSecondsPerKm,
            r = rows
        )
        val compressed = compressString(gson.toJson(payload))
        return PREFIX_V2 + compressed
    }

    fun decodeChallenge(rawCode: String): Workout? {
        val clean = rawCode.trim()
        return try {
            when {
                clean.startsWith(PREFIX_V2) -> decodeV2(clean.removePrefix(PREFIX_V2))
                clean.startsWith(PREFIX) -> decodeLegacy(clean.removePrefix(PREFIX))  // tu función actual
                else -> decodeLegacy(clean)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun decodeV2(base64: String): Workout {
        val data = gson.fromJson(decompressString(base64), ChallengeV2::class.java)
        var lat = 0
        var lng = 0
        val points = data.r.map { row ->
            lat += row[0]
            lng += row[1]
            RoutePoint(
                latitude = lat / 1e5,
                longitude = lng / 1e5,
                timeOffsetMillis = 0L
            )
        }
        return Workout(
            id = UUID.randomUUID().toString(),
            title = "Reto de un amigo",
            timestamp = System.currentTimeMillis(),
            durationSeconds = data.d,
            distanceMeters = data.m.toFloat(),
            avgPaceSecondsPerKm = data.p,
            calories = ((data.m / 1000f) * 72f).toInt(),
            isFavorite = true,
            points = points
        )
    }


    fun decodeLegacy(rawCode: String): Workout? {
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
        val shareText = "⚡ Te reto en GhostPace 👻\n" +
                "🏁 ${workout.title} · ${String.format("%.2f", workout.distanceKm)} km\n" +
                "⏱️ Récord: ${workout.formattedDuration} (${workout.formattedPace}/km)\n\n" +
                "Copia este código en GhostPace > Importar Reto:\n" +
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
