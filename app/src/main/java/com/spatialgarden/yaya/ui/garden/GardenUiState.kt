package com.spatialgarden.yaya.ui.garden

import com.spatialgarden.yaya.domain.model.GardenRecord
import com.spatialgarden.yaya.domain.model.GardenRound
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.PlantModule

enum class SceneStatus { Loading, Ready, Failed }

data class GardenUiState(
    val round: GardenRound,
    val record: GardenRecord = GardenRecord(),
    val scene: SceneStatus = SceneStatus.Loading,
    val sceneAttempt: Int = 0,
)

sealed interface GardenEvent {
    data object Start : GardenEvent
    data object Pause : GardenEvent
    data object Resume : GardenEvent
    data object Tick : GardenEvent
    data object ToggleVine : GardenEvent
    data object RetryScene : GardenEvent
    data class ChooseLane(val lane: Lane) : GardenEvent
    data class Equip(val module: PlantModule) : GardenEvent
    data class SceneLoaded(val attempt: Int) : GardenEvent
    data class FailedScene(val attempt: Int) : GardenEvent
}
