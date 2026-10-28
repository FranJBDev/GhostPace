package com.fjb.ghostpace.ui.map

data class MapPoint(val latitude: Double, val longitude: Double)

data class MapRoute(
    val points: List<MapPoint>,
    val color: Long,        // ARGB
    val width: Float
)

data class MapState(
    val runnerRoute: MapRoute? = null,
    val ghostRoute: MapRoute? = null,
    val start: MapPoint? = null,
    val cameraTarget: MapPoint? = null,
    val cameraZoom: Float = 15f,
    val showMyLocation: Boolean = false,
    val recenterRequest: Int = 0,
    val recenterTarget: MapPoint? = null
)