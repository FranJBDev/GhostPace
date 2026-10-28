package com.fjb.ghostpace.ui.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

object GoogleMapProvider : MapProvider {
    override val name = "GoogleMaps"

    @Composable
    override fun MapView(
        state: MapState,
        modifier: Modifier,
        onRecenterRequested: (() -> Unit)?
    ) {
        val cameraState = rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(
                state.cameraTarget?.toLatLng() ?: LatLng(19.4326, -99.1332),
                state.cameraZoom
            )
        }

        LaunchedEffect(state.cameraTarget) {
            state.cameraTarget?.let {
                cameraState.animate(CameraUpdateFactory.newLatLng(it.toLatLng()))
            }
        }

        LaunchedEffect(state.recenterRequest) {
            if (state.recenterRequest > 0) {
                val target = state.recenterTarget ?: state.cameraTarget
                target?.let {
                    cameraState.animate(CameraUpdateFactory.newLatLngZoom(it.toLatLng(), state.cameraZoom))
                }
            }
        }

        val ghostPoints = remember(state.ghostRoute) {
            state.ghostRoute?.points?.map { it.toLatLng() } ?: emptyList()
        }
        val runnerPoints = remember(state.runnerRoute) {
            state.runnerRoute?.points?.map { it.toLatLng() } ?: emptyList()
        }

        GoogleMap(
            modifier = modifier.fillMaxSize(),
            cameraPositionState = cameraState,
            properties = MapProperties(isMyLocationEnabled = state.showMyLocation),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false,
                compassEnabled = true
            ),
            contentPadding = PaddingValues(top = 210.dp, bottom = 200.dp)
        ) {
            state.ghostRoute?.let { route ->
                if (ghostPoints.size >= 2) {
                    Polyline(
                        points = ghostPoints,
                        color = Color(route.color).copy(alpha = 0.65f),
                        width = route.width
                    )
                }
            }
            state.runnerRoute?.let { route ->
                if (runnerPoints.size >= 2) {
                    Polyline(points = runnerPoints, color = Color(route.color), width = route.width)
                }
            }
            state.start?.let {
                Marker(state = MarkerState(position = it.toLatLng()), title = "Inicio de carrera")
            }
        }
    }

    private fun MapPoint.toLatLng() = LatLng(latitude, longitude)
}