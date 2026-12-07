package com.spatialgarden.yaya.ui.garden

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pico.spatial.ui.platform.LocalSpatialContainerStateManager
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.spatialgarden.yaya.HELP_WINDOW
import com.spatialgarden.yaya.WINDOW_TAG
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.RoundPhase
import com.spatialgarden.yaya.ui.garden.components.GardenCommands
import com.spatialgarden.yaya.ui.garden.components.GardenHeader
import com.spatialgarden.yaya.ui.garden.components.GardenVolume
import kotlinx.coroutines.delay

@Composable
fun GardenScreen(modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val factory = remember(assets) { GardenViewModelFactory(assets) }
    val viewModel: GardenViewModel = viewModel(factory = factory)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val active = state.scene == SceneStatus.Ready && state.round.phase == RoundPhase.Defending
    GardenWindowLifecycle(viewModel::onEvent)
    LaunchedEffect(active) {
        while (active) {
            delay(viewModel.config.rules.tickMs)
            viewModel.onEvent(GardenEvent.Tick)
        }
    }

    val navigator = LocalSpatialNavigator.current
    GardenContent(
        state, viewModel.config, viewModel::onEvent, modifier,
        onOpenHelp = { navigator.openWindowContainer(HELP_WINDOW, WINDOW_TAG) },
    )
}

@Composable
internal fun GardenContent(
    state: GardenUiState,
    config: GardenConfig,
    onEvent: (GardenEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenHelp: () -> Unit,
) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GardenHeader(
            state, config,
            onPause = { onEvent(GardenEvent.Pause) },
            onOpenHelp = onOpenHelp,
        )
        key(state.sceneAttempt) {
            GardenVolume(
                config = config,
                round = state.round,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onLane = { onEvent(GardenEvent.ChooseLane(it)) },
                onLoaded = { onEvent(GardenEvent.SceneLoaded(state.sceneAttempt)) },
                onError = { onEvent(GardenEvent.FailedScene(state.sceneAttempt)) },
            )
        }
        GardenCommands(state, config, onEvent)
    }
}

@Composable
private fun GardenWindowLifecycle(onEvent: (GardenEvent) -> Unit) {
    val owner = LocalLifecycleOwner.current
    val sighted by LocalSpatialContainerStateManager.current.isSighted
    LaunchedEffect(sighted) {
        if (!sighted) onEvent(GardenEvent.Pause)
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) onEvent(GardenEvent.Pause)
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            onEvent(GardenEvent.Pause)
        }
    }
}
