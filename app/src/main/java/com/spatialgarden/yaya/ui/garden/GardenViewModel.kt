package com.spatialgarden.yaya.ui.garden

import androidx.lifecycle.ViewModel
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.GardenRecord
import com.spatialgarden.yaya.domain.model.RoundPhase
import com.spatialgarden.yaya.domain.model.isTerminal
import com.spatialgarden.yaya.domain.port.RecordStore
import com.spatialgarden.yaya.domain.usecase.GardenRulesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GardenViewModel(
    val config: GardenConfig,
    private val rules: GardenRulesUseCase,
    private val recordStore: RecordStore? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(
        GardenUiState(rules.newRound(), record = recordStore?.load() ?: GardenRecord()),
    )
    val state: StateFlow<GardenUiState> = _state.asStateFlow()

    fun onEvent(event: GardenEvent) {
        _state.update { state ->
            val oldPhase = state.round.phase
            val oldRecord = state.record
            val next = when (event) {
                GardenEvent.Start -> if (state.scene == SceneStatus.Ready && state.round.phase in restartable) {
                    state.copy(round = rules.newRound(RoundPhase.Defending))
                } else state
                GardenEvent.Pause -> if (state.round.phase == RoundPhase.Defending) {
                    state.copy(round = state.round.copy(phase = RoundPhase.Paused))
                } else state
                GardenEvent.Resume -> if (state.scene == SceneStatus.Ready && state.round.phase == RoundPhase.Paused) {
                    state.copy(round = state.round.copy(phase = RoundPhase.Defending))
                } else state
                GardenEvent.Tick -> state.copy(round = rules.advance(state.round))
                is GardenEvent.ChooseLane -> state.copy(round = rules.chooseLane(state.round, event.lane))
                is GardenEvent.Equip -> state.copy(round = rules.equip(state.round, event.module))
                GardenEvent.ToggleVine -> state.copy(round = rules.toggleVine(state.round))
                GardenEvent.RetryScene -> if (state.scene == SceneStatus.Failed) {
                    state.copy(scene = SceneStatus.Loading, sceneAttempt = state.sceneAttempt + 1)
                } else state
                is GardenEvent.SceneLoaded -> if (event.attempt == state.sceneAttempt) {
                    state.copy(scene = SceneStatus.Ready)
                } else state
                is GardenEvent.FailedScene -> if (event.attempt == state.sceneAttempt) {
                    val stopped = if (state.round.phase == RoundPhase.Defending) {
                        state.round.copy(phase = RoundPhase.Paused)
                    } else state.round
                    state.copy(scene = SceneStatus.Failed, round = stopped)
                } else state
            }
            // 仅在非终态 → 终态的相位转换时落记录；终态后重复 Tick 不二次累计。
            val record = when {
                oldPhase.isTerminal -> oldRecord
                next.round.phase == RoundPhase.Won ->
                    oldRecord.onWon(next.round.sprouts, config.rules.waves.size)
                next.round.phase == RoundPhase.Lost ->
                    oldRecord.onLost(next.round.sprouts, next.round.wave + 1)
                else -> oldRecord
            }
            // 仅结算转换且 record 变更后写一次；空档启动不回写覆盖已有存档。
            if (record != oldRecord) recordStore?.save(record)
            next.copy(record = record)
        }
    }

    companion object {
        private val restartable = setOf(RoundPhase.Ready, RoundPhase.Won, RoundPhase.Lost)
    }
}
