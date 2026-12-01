package com.spatialgarden.yaya.ui.garden.components

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.GardenRound
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.RoundPhase
import kotlinx.coroutines.CancellationException

@Composable
internal fun GardenVolume(
    config: GardenConfig,
    round: GardenRound,
    modifier: Modifier = Modifier,
    onLane: (Lane) -> Unit,
    onLoaded: () -> Unit,
    onError: () -> Unit,
) {
    val context = LocalContext.current
    val latestRound by rememberUpdatedState(round)
    val chooseLane by rememberUpdatedState(onLane)
    val loaded by rememberUpdatedState(onLoaded)
    val failed by rememberUpdatedState(onError)
    val owner = remember { SceneOwner() }
    var scene by remember { mutableStateOf<GardenScene?>(null) }

    DisposableEffect(owner) {
        onDispose {
            owner.disposed = true
            scene = null
            owner.current?.close()
            owner.current = null
        }
    }

    SpatialView(
        modifier = modifier.pointerInput(scene) {
            val garden = scene ?: return@pointerInput
            detectSpatialTapGesture(context, TargetEntity.any { garden.laneFor(it) != null }) { tap ->
                if (latestRound.phase == RoundPhase.Defending) {
                    tap.targetEntity?.let(garden::laneFor)?.let(chooseLane)
                }
            }
        },
        initial = { content, _ ->
            owner.current?.close()
            scene = null
            val created = GardenScene(content, config)
            owner.current = created
            try {
                created.build()
                if (owner.disposed) throw CancellationException("Garden window disposed")
                created.sync(latestRound)
                scene = created
                Log.i(GardenScene.TAG, "Garden ready. Three lanes and pickup targets attached.")
                loaded()
            } catch (error: CancellationException) {
                created.close()
                throw error
            } catch (error: Exception) {
                created.close()
                Log.e(GardenScene.TAG, "Garden scene could not be created", error)
                failed()
            }
        },
        update = { _, _ ->
            scene?.apply {
                fit()
                sync(latestRound)
            }
        },
    )
}

private class SceneOwner(var current: GardenScene? = null, var disposed: Boolean = false)
