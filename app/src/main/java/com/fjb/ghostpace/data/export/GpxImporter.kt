package com.fjb.ghostpace.data.export

import com.fjb.ghostpace.data.model.RoutePoint
import com.fjb.ghostpace.data.model.Workout
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

object GpxImporter {

    fun fromGpx(input: InputStream): Workout? {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(input, "UTF-8")

        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        var name = "Carrera importada"
        val points = mutableListOf<RoutePoint>()
        var firstTime: Long? = null
        var lat = 0.0
        var lon = 0.0
        var ele = 0.0
        var time: Long? = null
        var currentTag = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "trkpt") {
                        lat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull() ?: 0.0
                        lon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull() ?: 0.0
                        ele = 0.0
                        time = null
                    }
                }
                XmlPullParser.TEXT -> {
                    when (currentTag) {
                        "name" -> if (points.isEmpty()) name = parser.text.trim()
                        "ele" -> ele = parser.text.toDoubleOrNull() ?: 0.0
                        "time" -> time = runCatching { iso.parse(parser.text.trim())?.time }.getOrNull()
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "trkpt") {
                        val t = time ?: System.currentTimeMillis()
                        if (firstTime == null) firstTime = t
                        points.add(
                            RoutePoint(
                                latitude = lat,
                                longitude = lon,
                                altitude = ele,
                                timeOffsetMillis = t - (firstTime ?: t),
                                distanceAccumMeters = 0f,
                                speedMps = 0f
                            )
                        )
                    }
                }
            }
            event = parser.next()
        }

        if (points.size < 2) return null

        // Recalcula distancia acumulada con Location.distanceBetween si está disponible,
        // aquí usamos la fórmula de Haversine para no depender de Android.
        var total = 0.0
        val withDistance = points.mapIndexed { i, p ->
            if (i > 0) total += haversine(points[i - 1], p)
            p.copy(distanceAccumMeters = total.toFloat())
        }

        val durationSec = (withDistance.last().timeOffsetMillis / 1000L)
        val distance = total.toFloat()
        val avgPace = if (distance > 50f) (durationSec / (distance / 1000.0)).toLong() else 0L

        return Workout(
            id = UUID.randomUUID().toString(),
            title = name,
            timestamp = firstTime ?: System.currentTimeMillis(),
            durationSeconds = durationSec,
            distanceMeters = distance,
            avgPaceSecondsPerKm = avgPace,
            calories = ((distance / 1000f) * 72f).toInt(),
            isFavorite = false,
            points = withDistance
        )
    }

    private fun haversine(a: RoutePoint, b: RoutePoint): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = Math.sin(dLat / 2).let { it * it } +
                Math.cos(Math.toRadians(a.latitude)) * Math.cos(Math.toRadians(b.latitude)) *
                Math.sin(dLon / 2).let { it * it }
        return 2 * r * Math.asin(Math.sqrt(h))
    }
}