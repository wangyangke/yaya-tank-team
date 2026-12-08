package com.spatialgarden.yaya.ui.garden.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.GardenRound
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.PlantModule
import com.spatialgarden.yaya.domain.model.RoundPhase
import com.spatialgarden.yaya.domain.model.isTerminal
import com.spatialgarden.yaya.ui.garden.GardenEvent
import com.spatialgarden.yaya.ui.garden.GardenUiState
import com.spatialgarden.yaya.ui.garden.SceneStatus

@Composable
internal fun GardenHeader(
    state: GardenUiState,
    config: GardenConfig,
    onPause: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    val copy = config.copy
    val round = state.round
    val ink = config.uiColor("ink")
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text(copy.label("title"), color = ink, style = PicoTheme.typography.headlineLarge)
        Spacer(Modifier.weight(1f))
        GardenStat(copy.label("wave"), round.wave + 1, config.rules.waves.size, ink)
        GardenStat(copy.label("sprouts"), round.sprouts, config.rules.startingSprouts, ink)
        GardenStat(copy.label("water"), round.water, config.rules.waterCap, ink)
        if (round.phase == RoundPhase.Defending || round.phase == RoundPhase.Paused) {
            GardenCountStat(copy.label("remaining"), remaining(round, config), ink)
        }
        GardenButton("手册", config, onClick = onOpenHelp)
        if (state.scene == SceneStatus.Ready && round.phase == RoundPhase.Defending) {
            GardenButton(copy.label("pause"), config, onClick = onPause)
        }
    }
}

@Composable
private fun GardenStat(label: String, current: Int, total: Int, ink: Color) {
    Text("$label $current/$total", color = ink, style = PicoTheme.typography.titleMedium)
}

@Composable
private fun GardenCountStat(label: String, count: Int, ink: Color) {
    Text("$label $count", color = ink, style = PicoTheme.typography.titleMedium)
}

private fun remaining(round: GardenRound, config: GardenConfig): Int =
    config.rules.waves[round.wave].size - round.arrivalIndex + round.bugs.size

@Composable
internal fun GardenCommands(state: GardenUiState, config: GardenConfig, onEvent: (GardenEvent) -> Unit) {
    val copy = config.copy
    val round = state.round
    Column(
        Modifier.fillMaxWidth().heightIn(min = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            notice(state, config), color = config.uiColor("ink"),
            style = PicoTheme.typography.titleLarge, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (state.scene == SceneStatus.Ready && round.phase.isTerminal && !state.record.isEmpty) {
            Text(
                copy.message(
                    "recordBest",
                    "wins" to state.record.wins,
                    "bestSprouts" to state.record.bestSprouts,
                    "bestWave" to state.record.bestWave,
                ),
                color = config.uiColor("divider"),
                style = PicoTheme.typography.titleMedium, textAlign = TextAlign.Center,
            )
        }
        when (state.scene) {
            SceneStatus.Loading -> Unit
            SceneStatus.Failed -> GardenButton(copy.label("retry"), config, large = true) { onEvent(GardenEvent.RetryScene) }
            SceneStatus.Ready -> when (round.phase) {
                RoundPhase.Ready -> GardenButton(copy.label("start"), config, large = true) { onEvent(GardenEvent.Start) }
                RoundPhase.Paused -> GardenButton(copy.label("resume"), config, large = true) { onEvent(GardenEvent.Resume) }
                RoundPhase.Won, RoundPhase.Lost -> GardenButton(copy.label("replay"), config, large = true) { onEvent(GardenEvent.Start) }
                RoundPhase.Defending -> GardenActions(round, config, onEvent)
            }
        }
    }
}

@Composable
private fun GardenActions(round: GardenRound, config: GardenConfig, onEvent: (GardenEvent) -> Unit) {
    val copy = config.copy
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GardenCaption(copy.label("lanes"), config)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lane.entries.forEach { lane ->
                    GardenButton(copy.label(lane.key), config, selected = lane == round.lane && !round.planting) {
                        onEvent(GardenEvent.ChooseLane(lane))
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GardenCaption(copy.label("modules"), config)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlantModule.entries.forEach { module ->
                    GardenButton(copy.label(module.key), config, selected = module == round.module && !round.planting) {
                        onEvent(GardenEvent.Equip(module))
                    }
                }
                val plantLabel = if (round.planting) copy.label("cancelPlant")
                    else "${copy.label("plant")} · ${config.rules.vineCost} ${copy.label("water")}"
                GardenButton(plantLabel, config, selected = round.planting) { onEvent(GardenEvent.ToggleVine) }
            }
        }
    }
}

@Composable
private fun GardenCaption(text: String, config: GardenConfig) =
    Text(text, color = config.uiColor("ink"), style = PicoTheme.typography.labelLarge)

@Composable
private fun GardenButton(
    label: String,
    config: GardenConfig,
    selected: Boolean? = null,
    large: Boolean = false,
    onClick: () -> Unit,
) {
    val emphasized = selected == true || large
    val colors = if (emphasized) {
        ButtonDefaults.buttonColors(containerColor = config.uiColor("active"), contentColor = config.uiColor("ink"))
    } else {
        ButtonDefaults.buttonColors()
    }
    Button(
        onClick = onClick,
        size = if (large) ButtonDefaults.Max else ButtonDefaults.Regular,
        colors = colors,
        modifier = if (selected == null) Modifier else Modifier.semantics { this.selected = selected },
    ) { Text(label) }
}

private fun notice(state: GardenUiState, config: GardenConfig): String {
    val round = state.round
    val copy = config.copy
    val key = when (state.scene) {
        SceneStatus.Loading -> "loading"
        SceneStatus.Failed -> "error"
        SceneStatus.Ready -> when (round.phase) {
            RoundPhase.Ready -> "ready"
            RoundPhase.Paused -> "paused"
            RoundPhase.Won -> "won"
            RoundPhase.Lost -> "lost"
            RoundPhase.Defending -> round.notice.key
        }
    }
    return copy.message(key, "sprouts" to round.sprouts, "waves" to config.rules.waves.size,
        "wave" to round.wave + 1, "module" to copy.label(round.module.key),
        "lane" to (round.noticeLane?.let { copy.label(it.key) } ?: ""))
}

private fun GardenConfig.uiColor(token: String): Color = Color(palette.getValue(token))
