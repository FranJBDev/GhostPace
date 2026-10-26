package com.fjb.ghostpace.data.model

import com.google.android.gms.maps.model.LatLng

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val altitude: Double = 0.0,
    val timeOffsetMillis: Long = 0L,
    val distanceAccumMeters: Float = 0f,
    val speedMps: Float = 0f
) {
    fun toLatLng(): LatLng = LatLng(latitude, longitude)
}
