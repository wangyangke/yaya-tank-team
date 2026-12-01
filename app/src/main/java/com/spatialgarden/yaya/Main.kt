package com.spatialgarden.yaya

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.spatialgarden.yaya.ui.garden.GardenScreen

fun mainApp(scope: SpatialAppScope) = with(scope) {
    DefaultWindowContainer {
        PicoTheme {
            GardenScreen(Modifier.windowConstraints(width = 1000.dp, height = 880.dp, depth = 640.dp))
        }
    }
}
