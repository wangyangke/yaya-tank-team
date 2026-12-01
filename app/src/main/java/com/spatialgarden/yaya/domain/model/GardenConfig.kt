package com.spatialgarden.yaya.domain.model

enum class Lane(val key: String) {
    Left("left"), Center("center"), Right("right")
}

enum class PlantModule(val key: String) {
    Seed("seed"), Mint("mint")
}

enum class BugKind(val key: String) {
    Jumper("jumper"), Shell("shell")
}

data class ModuleRule(val damage: Int, val interval: Int, val slow: Int)
data class EnemyRule(val life: Int, val speed: Int)
data class Arrival(val tick: Int, val lane: Lane, val kind: BugKind)

data class GardenRules(
    val tickMs: Long,
    val startingSprouts: Int,
    val startingWater: Int,
    val waterCap: Int,
    val waterEvery: Int,
    val switchCooldown: Int,
    val vineCost: Int,
    val vineDuration: Int,
    val vineFrom: Int,
    val vineTo: Int,
    val vineSlowPercent: Int,
    val mintSlowPercent: Int,
    val goal: Int,
    val waveGap: Int,
    val shotVisibleTicks: Int,
    val modules: Map<PlantModule, ModuleRule>,
    val enemies: Map<BugKind, EnemyRule>,
    val waves: List<List<Arrival>>,
)

data class GardenProfile(
    val width: Float,
    val length: Float,
    val pitchDegrees: Float,
    val laneXs: List<Float>,
    val portalZ: Float,
    val goalZ: Float,
    val driveZ: Float,
    val signZ: Float,
    val greenhouseZ: Float,
) {
    fun laneX(lane: Lane): Float = laneXs[lane.ordinal]
}

data class GardenCopy(val labels: Map<String, String>, val messages: Map<String, String>) {
    fun label(key: String): String = labels.getValue(key)

    fun message(key: String, vararg values: Pair<String, Any>): String =
        values.fold(messages.getValue(key)) { text, (name, value) ->
            text.replace("{$name}", value.toString())
        }
}

data class GardenConfig(
    val rules: GardenRules,
    val profile: GardenProfile,
    val copy: GardenCopy,
    val palette: Map<String, Int>,
)
