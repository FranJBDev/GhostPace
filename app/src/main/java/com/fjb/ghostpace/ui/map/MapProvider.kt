package com.fjb.ghostpace.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

interface MapProvider {
    val name: String

    @Composable
    fun MapView(state: MapState, modifier: Modifier)
}