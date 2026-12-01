package com.spatialgarden.yaya.ui.garden

import androidx.lifecycle.ViewModel
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.RoundPhase
import com.spatialgarden.yaya.domain.usecase.GardenRulesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GardenViewModel(val config: GardenConfig, private val rules: GardenRulesUseCase) : ViewModel() {
    private val _state = MutableStateFlow(GardenUiState(rules.newRound()))
    val state: StateFlow<GardenUiState> = _state.asStateFlow()

    fun onEvent(event: GardenEvent) {
        _state.update { state ->
            val round = state.round
            when (event) {
                GardenEvent.Start -> if (state.scene == SceneStatus.Ready && round.phase in restartable) {
                    state.copy(round = rules.newRound(RoundPhase.Defending))
                } else state
                GardenEvent.Pause -> if (round.phase == RoundPhase.Defending) {
                    state.copy(round = round.copy(phase = RoundPhase.Paused))
                } else state
                GardenEvent.Resume -> if (state.scene == SceneStatus.Ready && round.phase == RoundPhase.Paused) {
                    state.copy(round = round.copy(phase = RoundPhase.Defending))
                } else state
                GardenEvent.Tick -> state.copy(round = rules.advance(round))
                is GardenEvent.ChooseLane -> state.copy(round = rules.chooseLane(round, event.lane))
                is GardenEvent.Equip -> state.copy(round = rules.equip(round, event.module))
                GardenEvent.ToggleVine -> state.copy(round = rules.toggleVine(round))
                GardenEvent.RetryScene -> if (state.scene == SceneStatus.Failed) {
                    state.copy(scene = SceneStatus.Loading, sceneAttempt = state.sceneAttempt + 1)
                } else state
                is GardenEvent.SceneLoaded -> if (event.attempt == state.sceneAttempt) {
                    state.copy(scene = SceneStatus.Ready)
                } else state
                is GardenEvent.FailedScene -> if (event.attempt == state.sceneAttempt) {
                    val stopped = if (round.phase == RoundPhase.Defending) round.copy(phase = RoundPhase.Paused) else round
                    state.copy(scene = SceneStatus.Failed, round = stopped)
                } else state
            }
        }
    }

    companion object {
        private val restartable = setOf(RoundPhase.Ready, RoundPhase.Won, RoundPhase.Lost)
    }
}
