package com.spatialgarden.yaya.ui.garden

import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.RoundPhase
import com.spatialgarden.yaya.domain.usecase.GardenRulesUseCase
import com.spatialgarden.yaya.sampleConfig
import com.spatialgarden.yaya.sampleRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenViewModelTest {
    private val rules = sampleRules()
    private val viewModel = GardenViewModel(sampleConfig(rules), GardenRulesUseCase(rules))
    private val current get() = viewModel.state.value

    @Test
    fun startWaitsForScene() {
        viewModel.onEvent(GardenEvent.Start)
        assertEquals(RoundPhase.Ready, current.round.phase)
        viewModel.onEvent(GardenEvent.SceneLoaded(0))
        viewModel.onEvent(GardenEvent.Start)
        assertEquals(RoundPhase.Defending, current.round.phase)
    }

    @Test
    fun pauseFreezesResourcesAndRequiresExplicitResume() {
        startRound()
        viewModel.onEvent(GardenEvent.ToggleVine)
        viewModel.onEvent(GardenEvent.ChooseLane(Lane.Right))
        repeat(11) { viewModel.onEvent(GardenEvent.Tick) }
        viewModel.onEvent(GardenEvent.Pause)
        val paused = current.round
        repeat(200) { viewModel.onEvent(GardenEvent.Tick) }
        assertEquals(paused, current.round)
        viewModel.onEvent(GardenEvent.Resume)
        viewModel.onEvent(GardenEvent.Tick)
        assertEquals(12, current.round.time)
        assertEquals(0, current.round.water)
    }

    @Test
    fun retryIgnoresOldSceneCallbacksAndKeepsPausedRound() {
        startRound()
        viewModel.onEvent(GardenEvent.Tick)
        viewModel.onEvent(GardenEvent.FailedScene(0))
        viewModel.onEvent(GardenEvent.Resume)
        assertEquals(RoundPhase.Paused, current.round.phase)

        viewModel.onEvent(GardenEvent.RetryScene)
        viewModel.onEvent(GardenEvent.SceneLoaded(0))
        assertEquals(SceneStatus.Loading, current.scene)
        viewModel.onEvent(GardenEvent.SceneLoaded(1))
        assertEquals(SceneStatus.Ready, current.scene)
        assertEquals(RoundPhase.Paused, current.round.phase)
        assertEquals(1, current.round.time)
    }

    @Test
    fun replayResetsEntireRound() {
        startRound()
        repeat(500) { viewModel.onEvent(GardenEvent.Tick) }
        assertEquals(RoundPhase.Lost, current.round.phase)
        viewModel.onEvent(GardenEvent.Start)
        assertEquals(RoundPhase.Defending, current.round.phase)
        assertEquals(0, current.round.time)
        assertEquals(rules.startingSprouts, current.round.sprouts)
        assertEquals(Lane.Center, current.round.lane)
    }

    @Test
    fun winningRoundRecordsWinAndBestSprouts() {
        startRound()
        repeat(900) {
            val nearest = current.round.bugs.maxByOrNull { it.progress }
            if (nearest != null && current.round.time >= current.round.switchReadyAt) {
                viewModel.onEvent(GardenEvent.ChooseLane(nearest.lane))
            }
            viewModel.onEvent(GardenEvent.Tick)
        }
        assertEquals(RoundPhase.Won, current.round.phase)
        assertEquals(1, current.record.wins)
        assertEquals(rules.startingSprouts, current.record.bestSprouts)
        assertEquals(rules.waves.size, current.record.bestWave)
    }

    @Test
    fun replayKeepsRecordAndTerminalTicksDoNotDoubleCount() {
        startRound()
        repeat(500) { viewModel.onEvent(GardenEvent.Tick) }
        assertEquals(RoundPhase.Lost, current.round.phase)
        val afterLost = current.record
        assertTrue(afterLost.bestWave >= 1)

        repeat(50) { viewModel.onEvent(GardenEvent.Tick) }
        assertEquals(afterLost, current.record)

        viewModel.onEvent(GardenEvent.Start)
        assertEquals(RoundPhase.Defending, current.round.phase)
        assertEquals(afterLost, current.record)
    }

    private fun startRound() {
        viewModel.onEvent(GardenEvent.SceneLoaded(0))
        viewModel.onEvent(GardenEvent.Start)
    }
}
