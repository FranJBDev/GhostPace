package com.fjb.ghostpace.data.export

import com.fjb.ghostpace.data.model.Workout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object GpxExporter {

    fun toGpx(workout: Workout): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val start = workout.timestamp
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<gpx version=\"1.1\" creator=\"GhostPace\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
        sb.append("  <trk>\n")
        sb.append("    <name>${escape(workout.title)}</name>\n")
        sb.append("    <trkseg>\n")
        for (p in workout.points) {
            val time = iso.format(Date(start + p.timeOffsetMillis))
            sb.append("      <trkpt lat=\"${p.latitude}\" lon=\"${p.longitude}\">")
            if (p.altitude != 0.0) sb.append("<ele>${p.altitude}</ele>")
            sb.append("<time>$time</time></trkpt>\n")
        }
        sb.append("    </trkseg>\n  </trk>\n</gpx>\n")
        return sb.toString()
    }

    private fun escape(s: String) = s
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}