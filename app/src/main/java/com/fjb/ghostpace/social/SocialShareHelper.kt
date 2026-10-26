package com.fjb.ghostpace.social

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.fjb.ghostpace.data.model.GhostStreakInfo
import com.fjb.ghostpace.data.model.RoutePoint
import com.fjb.ghostpace.data.model.Workout
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object SocialShareHelper {

    fun generateShareBitmap(workout: Workout, streakInfo: GhostStreakInfo? = null): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val rankColorHex = streakInfo?.rank?.accentHex ?: "#00F0FF"

        // 1. Background Gradient (Dark Cyberpunk)
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#0B0E14"),
                Color.parseColor("#161B22"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle glowing accent ambient circles in corners with dynamic rank color
        val glowPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#15${rankColorHex.removePrefix("#")}")
        }
        canvas.drawCircle(200f, 200f, 350f, glowPaint)
        glowPaint.color = Color.parseColor("#15FF0055")
        canvas.drawCircle((width - 150).toFloat(), 600f, 400f, glowPaint)

        // 2. Header: GhostPace Logo & Tagline
        val brandPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(rankColorHex)
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("GHOSTPACE", 80f, 120f, brandPaint)

        val streakText = if (streakInfo != null && streakInfo.currentStreakWeeks > 0) {
            " 🔥 RACHA: ${streakInfo.currentStreakWeeks} SEMANAS • ${streakInfo.rank.title.uppercase()}"
        } else {
            "DUELO CONTRA EL FANTASMA & CADENCIA"
        }

        val subBrandPaint = Paint().apply {
            isAntiAlias = true
            color = if (streakInfo != null) Color.parseColor(rankColorHex) else Color.parseColor("#8B949E")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(streakText, 80f, 165f, subBrandPaint)

        // Workout Title and Date
        val titlePaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(workout.title, 80f, 250f, titlePaint)

        val dateFormat = SimpleDateFormat("dd MMMM yyyy - HH:mm", Locale.getDefault())
        val dateText = dateFormat.format(Date(workout.timestamp))
        val datePaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#00FF88")
            textSize = 26f
        }
        canvas.drawText(dateText, 80f, 290f, datePaint)

        // 3. Map Route Visualizer (Center Area)
        drawRoutePath(canvas, workout.points, 80f, 340f, 920f, 480f)

        // 4. Achievement Badge
        val badgeText = if (workout.ghostBeat) {
            "🏆 FANTASMA DERROTADO (- RECORD SUPERADO)"
        } else if (workout.isFavorite) {
            "⭐ RUTA FAVORITA DESTACADA"
        } else {
            "🔥 ENTRENAMIENTO COMPLETADO"
        }

        val badgeBgPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#21262D")
        }
        val badgeRect = RectF(80f, 850f, 1000f, 920f)
        canvas.drawRoundRect(badgeRect, 35f, 35f, badgeBgPaint)

        val badgeBorderPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = if (workout.ghostBeat) Color.parseColor("#00FF88") else Color.parseColor("#00F0FF")
        }
        canvas.drawRoundRect(badgeRect, 35f, 35f, badgeBorderPaint)

        val badgeTextPaint = Paint().apply {
            isAntiAlias = true
            color = if (workout.ghostBeat) Color.parseColor("#00FF88") else Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(badgeText, badgeRect.centerX(), badgeRect.centerY() + 10f, badgeTextPaint)

        // 5. Big Stats Grid (4 Cards: Distancia, Ritmo, Tiempo, Calorías)
        val cardWidth = 435f
        val cardHeight = 140f

        drawMetricCard(canvas, 80f, 960f, cardWidth, cardHeight, "DISTANCIA", String.format("%.2f", workout.distanceKm), "KM", "#00F0FF")
        drawMetricCard(canvas, 565f, 960f, cardWidth, cardHeight, "RITMO MEDIO", workout.formattedPace, "/KM", "#00FF88")
        drawMetricCard(canvas, 80f, 1125f, cardWidth, cardHeight, "TIEMPO TOTAL", workout.formattedDuration, "", "#FF0055")
        drawMetricCard(canvas, 565f, 1125f, cardWidth, cardHeight, "CALORÍAS", "${workout.calories}", "KCAL", "#FFB703")

        // 6. Footer Call-To-Action
        val footerPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#8B949E")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Descarga GhostPace en Google Play • Supera tus límites", (width / 2).toFloat(), 1310f, footerPaint)

        return bitmap
    }

    private fun drawRoutePath(
        canvas: Canvas,
        points: List<RoutePoint>,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        val rect = RectF(x, y, x + width, y + height)

        // Card background for route
        val bgPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#0F141C")
        }
        canvas.drawRoundRect(rect, 30f, 30f, bgPaint)

        val borderPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#1F2836")
        }
        canvas.drawRoundRect(rect, 30f, 30f, borderPaint)

        if (points.size < 2) {
            val emptyPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor("#8B949E")
                textSize = 28f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Trazado GPS no disponible", rect.centerX(), rect.centerY(), emptyPaint)
            return
        }

        var minLat = Double.MAX_VALUE
        var maxLat = Double.MIN_VALUE
        var minLng = Double.MAX_VALUE
        var maxLng = Double.MIN_VALUE

        for (p in points) {
            minLat = min(minLat, p.latitude)
            maxLat = max(maxLat, p.latitude)
            minLng = min(minLng, p.longitude)
            maxLng = max(maxLng, p.longitude)
        }

        val padding = 45f
        val mapW = width - (padding * 2)
        val mapH = height - (padding * 2)

        val latSpan = max(maxLat - minLat, 0.0001)
        val lngSpan = max(maxLng - minLng, 0.0001)

        val path = Path()
        for (i in points.indices) {
            val p = points[i]
            // Project lat/lng to normalized card coordinates
            val px = x + padding + ((p.longitude - minLng) / lngSpan * mapW).toFloat()
            // Invert latitude because higher latitude is North (up)
            val py = y + padding + ((maxLat - p.latitude) / latSpan * mapH).toFloat()

            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }

        // Draw glowing wide background line
        val glowRoutePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 14f
            color = Color.parseColor("#4400F0FF")
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(path, glowRoutePaint)

        // Draw sharp bright neon route
        val routePaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.parseColor("#00F0FF")
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(path, routePaint)

        // Start marker (green dot)
        val first = points.first()
        val startX = x + padding + ((first.longitude - minLng) / lngSpan * mapW).toFloat()
        val startY = y + padding + ((maxLat - first.latitude) / latSpan * mapH).toFloat()
        val startPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#00FF88")
        }
        canvas.drawCircle(startX, startY, 10f, startPaint)

        // Finish marker (magenta dot)
        val last = points.last()
        val endX = x + padding + ((last.longitude - minLng) / lngSpan * mapW).toFloat()
        val endY = y + padding + ((maxLat - last.latitude) / latSpan * mapH).toFloat()
        val endPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#FF0055")
        }
        canvas.drawCircle(endX, endY, 10f, endPaint)
    }

    private fun drawMetricCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        value: String,
        unit: String,
        accentColorHex: String
    ) {
        val rect = RectF(x, y, x + w, y + h)

        val bgPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#161B22")
        }
        canvas.drawRoundRect(rect, 24f, 24f, bgPaint)

        val borderPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#262E3B")
        }
        canvas.drawRoundRect(rect, 24f, 24f, borderPaint)

        // Accent indicator bar on left
        val accentPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(accentColorHex)
        }
        val barRect = RectF(x, y + 20f, x + 8f, y + h - 20f)
        canvas.drawRoundRect(barRect, 4f, 4f, accentPaint)

        // Label
        val labelPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor("#8B949E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label, x + 28f, y + 42f, labelPaint)

        // Value
        val valPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(value, x + 28f, y + 105f, valPaint)

        if (unit.isNotEmpty()) {
            val unitPaint = Paint().apply {
                isAntiAlias = true
                color = Color.parseColor(accentColorHex)
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val valWidth = valPaint.measureText(value)
            canvas.drawText(" $unit", x + 28f + valWidth, y + 105f, unitPaint)
        }
    }

    fun shareWorkout(context: Context, workout: Workout, streakInfo: GhostStreakInfo? = null) {
        try {
            val bitmap = generateShareBitmap(workout, streakInfo)

            val shareDir = File(context.cacheDir, "share")
            if (!shareDir.exists()) shareDir.mkdirs()

            val file = File(shareDir, "ghostpace_workout_${workout.id}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val rankTag = if (streakInfo != null) "\n🔥 Rango: ${streakInfo.rank.title} (Racha: ${streakInfo.currentStreakWeeks} semanas)" else ""
            val shareText = "¡Acabo de completar mi carrera en GhostPace! 🏃⚡\n" +
                    "Distancia: ${String.format("%.2f", workout.distanceKm)} km\n" +
                    "Ritmo: ${workout.formattedPace} /km\n" +
                    "Tiempo: ${workout.formattedDuration}\n" +
                    (if (workout.ghostBeat) "🏆 ¡Derroté a mi Fantasma!\n" else "") +
                    rankTag + "\n" +
                    "#GhostPace #Running #CyberRunner"

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(sendIntent, "Compartir mi carrera en...")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
