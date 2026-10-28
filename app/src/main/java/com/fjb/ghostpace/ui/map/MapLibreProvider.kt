package com.fjb.ghostpace.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.maps.MapView as MapLibreMapView
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

object MapLibreProvider : MapProvider {
    override val name = "MapLibre"

    private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

    @Composable
    override fun MapView(
        state: MapState,
        modifier: Modifier
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current

        val mapView = remember {
            MapLibre.getInstance(context)
            MapLibreMapView(context).apply { onCreate(null) }
        }

        var map by remember { mutableStateOf<MapLibreMap?>(null) }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                try {
                    map?.locationComponent?.isLocationComponentEnabled = false
                } catch (_: SecurityException) {}
                mapView.onDestroy()
            }
        }

        var styleLoaded by remember { mutableStateOf(false) }

        AndroidView(
            modifier = modifier,
            factory = { mapView }
        ) {
            if (!styleLoaded) {
                mapView.getMapAsync { m ->
                    map = m
                    m.setStyle(Style.Builder().fromUri(STYLE_URL)) { style ->
                        styleLoaded = true
                        enableLocation(context, m, style, state.showMyLocation)
                    }
                }
            }
        }

        LaunchedEffect(map, state.runnerRoute, state.ghostRoute, state.start) {
            val m = map ?: return@LaunchedEffect
            m.getStyle { style ->
                drawRoute(style, "runner", state.runnerRoute, AndroidColor.parseColor("#00F0FF"))
                drawRoute(
                    style,
                    "ghost",
                    state.ghostRoute,
                    state.ghostRoute?.color?.toInt() ?: AndroidColor.WHITE
                )
            }
        }

        LaunchedEffect(map, state.cameraTarget) {
            val m = map ?: return@LaunchedEffect
            state.cameraTarget?.let {
                m.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(it.latitude, it.longitude),
                        state.cameraZoom.toDouble()
                    )
                )
            }
        }

        LaunchedEffect(state.recenterRequest) {
            if (state.recenterRequest > 0) {
                val target = state.recenterTarget ?: state.cameraTarget
                val m = map ?: return@LaunchedEffect
                target?.let {
                    m.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(it.latitude, it.longitude),
                            state.cameraZoom.toDouble()
                        )
                    )
                }
            }
        }

    }

    @SuppressLint("MissingPermission")
    private fun enableLocation(
        context: Context,
        map: MapLibreMap,
        style: Style,
        hasPermission: Boolean
    ) {
        if (!hasPermission) return
        if (map.style !== style) return
        try {
            val options = LocationComponentActivationOptions
                .builder(context, style)
                .useDefaultLocationEngine(true)
                .build()
            map.locationComponent.apply {
                activateLocationComponent(options)
                isLocationComponentEnabled = true
                cameraMode = CameraMode.NONE
                renderMode = RenderMode.COMPASS
            }
        } catch (_: SecurityException) {
        }
    }

    private fun drawRoute(style: Style, id: String, route: MapRoute?, colorInt: Int) {
        val sourceId = "$id-source"
        val layerId = "$id-layer"

        val points = route?.points?.map { Point.fromLngLat(it.longitude, it.latitude) }
        val geoJson = if (points != null && points.size >= 2) {
            FeatureCollection.fromFeature(Feature.fromGeometry(LineString.fromLngLats(points)))
        } else {
            FeatureCollection.fromFeatures(emptyArray())
        }

        val source = style.getSourceAs<GeoJsonSource>(sourceId)
        if (source == null) {
            style.addSource(GeoJsonSource(sourceId, geoJson))
            style.addLayer(
                LineLayer(layerId, sourceId).withProperties(
                    PropertyFactory.lineColor(colorInt),
                    PropertyFactory.lineWidth(route?.width ?: 12f),
                    PropertyFactory.lineCap("round"),
                    PropertyFactory.lineJoin("round")
                )
            )
        } else {
            source.setGeoJson(geoJson)
        }
    }

}