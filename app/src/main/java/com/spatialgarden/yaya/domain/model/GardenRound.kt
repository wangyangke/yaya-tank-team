package com.spatialgarden.yaya.domain.model

enum class RoundPhase { Ready, Defending, Paused, Won, Lost }

val RoundPhase.isTerminal: Boolean
    get() = this == RoundPhase.Won || this == RoundPhase.Lost

/**
 * 跨局战绩记录，纯内存态随 ViewModel 存活，不落盘。
 * bestSprouts 取全部已结算局的全局最大值（不限通关局），只增不减；bestWave 为 1-based 最远波次。
 */
data class GardenRecord(
    val wins: Int = 0,
    val bestSprouts: Int = 0,
    val bestWave: Int = 0,
) {
    val isEmpty: Boolean get() = wins == 0 && bestSprouts == 0 && bestWave == 0

    fun onWon(sprouts: Int, waves: Int): GardenRecord = copy(
        wins = wins + 1,
        bestSprouts = maxOf(bestSprouts, sprouts),
        bestWave = waves,
    )

    fun onLost(sprouts: Int, wave: Int): GardenRecord = copy(
        bestWave = maxOf(bestWave, wave),
        bestSprouts = maxOf(bestSprouts, sprouts),
    )
}

enum class GardenNotice(val key: String) {
    Instructions("running"), ChooseLane("chooseLane"), LowWater("lowWater"),
    VineExists("vineExists"), Planted("planted"), Switching("switching"),
    LaneChanged("laneChanged"), ModuleChanged("moduleChanged"), NextWave("nextWave"),
    SproutLost("sproutLost")
}

data class GardenBug(
    val id: Int,
    val lane: Lane,
    val kind: BugKind,
    val health: Int,
    val progress: Int = 0,
    val slowedUntil: Int = 0,
)

data class SeedShot(
    val lane: Lane,
    val progress: Int,
    val module: PlantModule,
    val visibleUntil: Int,
)

data class GardenRound(
    val phase: RoundPhase,
    val sprouts: Int,
    val water: Int,
    val time: Int = 0,
    val wave: Int = 0,
    val waveTick: Int = 0,
    val arrivalIndex: Int = 0,
    val nextWaveAt: Int? = null,
    val lane: Lane = Lane.Center,
    val tankPosition: Int = 1000,
    val switchReadyAt: Int = 0,
    val fireReadyAt: Int = 0,
    val module: PlantModule = PlantModule.Seed,
    val planting: Boolean = false,
    val vines: Map<Lane, Int> = emptyMap(),
    val bugs: List<GardenBug> = emptyList(),
    val shot: SeedShot? = null,
    val notice: GardenNotice = GardenNotice.Instructions,
    val noticeLane: Lane? = null,
) {
    fun hasVine(lane: Lane): Boolean = (vines[lane] ?: 0) > time

    fun isSlowed(bug: GardenBug, rules: GardenRules): Boolean =
        bug.slowedUntil > time || (hasVine(bug.lane) && bug.progress in rules.vineFrom..rules.vineTo)
}
