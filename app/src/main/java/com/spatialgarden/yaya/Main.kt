package com.spatialgarden.yaya

import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.Form
import com.pico.spatial.ui.foundation.dsl.Placement
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.WorldScale
import com.pico.spatial.ui.foundation.dsl.WindowContainer
import com.pico.spatial.ui.foundation.dsl.WindowContainerSize
import com.pico.spatial.ui.platform.resize.CaptionBarType
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import com.spatialgarden.yaya.ui.garden.GardenScreen
import com.spatialgarden.yaya.ui.support.HelpWindow

internal const val HELP_WINDOW = "help"
internal const val WINDOW_TAG = "session"

fun mainApp(scope: SpatialAppScope) = with(scope) {
    DefaultWindowContainer {
        PicoTheme {
            GardenScreen(Modifier.windowConstraints(width = 1000.dp, height = 880.dp, depth = 640.dp))
        }
    }
    WindowContainer(
        id = HELP_WINDOW,
        form = Form.Planar,
        defaultSize = WindowContainerSize(width = 580.dp, height = 880.dp),
        resizeType = ContainerResizeType.ContentSize,
        worldScale = WorldScale.Fixed,
        defaultCaptionBarType = CaptionBarType.Default,
        placement = {
            containers.firstOrNull { it.id == "Default" }
                ?.let { Placement.right(it, 24.dp) } ?: Placement.none()
        },
    ) {
        PicoTheme {
            HelpWindow(Modifier.windowConstraints(width = 580.dp, height = 880.dp))
        }
    }
}
