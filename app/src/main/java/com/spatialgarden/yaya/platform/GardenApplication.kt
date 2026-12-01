package com.spatialgarden.yaya.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope
import com.pico.spatial.ui.foundation.dsl.launch
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import com.spatialgarden.yaya.mainApp

class GardenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::entryPoint)
    }

    private fun entryPoint(scope: SpatialAppScope) = mainApp(scope)
}

class LaunchActivity : SpatialLaunchActivity()
