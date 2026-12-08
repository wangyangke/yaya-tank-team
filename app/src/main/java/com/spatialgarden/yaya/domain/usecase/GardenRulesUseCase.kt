package com.spatialgarden.yaya.domain.usecase

import com.spatialgarden.yaya.domain.model.GardenBug
import com.spatialgarden.yaya.domain.model.GardenNotice
import com.spatialgarden.yaya.domain.model.GardenRound
import com.spatialgarden.yaya.domain.model.GardenRules
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.PlantModule
import com.spatialgarden.yaya.domain.model.RoundPhase
import com.spatialgarden.yaya.domain.model.SeedShot

class GardenRulesUseCase(private val rules: GardenRules) {
    fun newRound(phase: RoundPhase = RoundPhase.Ready): GardenRound =
        GardenRound(phase, rules.startingSprouts, rules.startingWater)

    /** 当前波剩余虫数：未出 + 场上，只读派生。 */
    fun remaining(round: GardenRound): Int =
        rules.waves[round.wave].size - round.arrivalIndex + round.bugs.size

    fun chooseLane(round: GardenRound, lane: Lane): GardenRound {
        if (round.phase != RoundPhase.Defending) return round
        if (round.planting) return plantVine(round, lane)
        return when {
            round.lane == lane -> round
            round.time < round.switchReadyAt -> round.copy(notice = GardenNotice.Switching)
            else -> round.copy(
                lane = lane,
                switchReadyAt = round.time + rules.switchCooldown,
                notice = GardenNotice.LaneChanged,
                noticeLane = lane,
            )
        }
    }

    fun equip(round: GardenRound, module: PlantModule): GardenRound =
        if (round.phase == RoundPhase.Defending) {
            round.copy(module = module, planting = false, notice = GardenNotice.ModuleChanged)
        } else {
            round
        }

    fun toggleVine(round: GardenRound): GardenRound {
        if (round.phase != RoundPhase.Defending) return round
        return when {
            round.planting -> round.copy(planting = false, notice = GardenNotice.Instructions)
            round.water >= rules.vineCost -> round.copy(planting = true, notice = GardenNotice.ChooseLane)
            else -> round.copy(notice = GardenNotice.LowWater)
        }
    }

    private fun plantVine(round: GardenRound, lane: Lane): GardenRound = when {
        round.hasVine(lane) -> round.copy(notice = GardenNotice.VineExists)
        round.water < rules.vineCost -> round.copy(notice = GardenNotice.LowWater)
        else -> round.copy(
            vines = round.vines + (lane to (round.time + rules.vineDuration)),
            water = round.water - rules.vineCost,
            planting = false,
            notice = GardenNotice.Planted,
            noticeLane = lane,
        )
    }

    fun advance(round: GardenRound): GardenRound {
        if (round.phase != RoundPhase.Defending) return round
        val time = round.time + 1
        val water = if (time % rules.waterEvery == 0) (round.water + 1).coerceAtMost(rules.waterCap) else round.water
        val targetPosition = round.lane.ordinal * LANE_UNITS
        val tankPosition = round.tankPosition + (targetPosition - round.tankPosition).coerceIn(-DRIVE_SPEED, DRIVE_SPEED)
        val current = round.copy(time = time, water = water, tankPosition = tankPosition,
            shot = round.shot?.takeIf { it.visibleUntil > time })
        val nextWaveAt = current.nextWaveAt
        if (nextWaveAt != null) {
            return if (time >= nextWaveAt) {
                current.copy(wave = current.wave + 1, waveTick = 0, arrivalIndex = 0,
                    nextWaveAt = null, notice = GardenNotice.NextWave)
            } else current
        }

        val advanced = moveBugs(spawn(current.copy(waveTick = current.waveTick + 1)))
        if (advanced.sprouts == 0) return advanced.copy(phase = RoundPhase.Lost)
        val afterFire = fire(advanced, targetPosition)
        if (afterFire.arrivalIndex != rules.waves[afterFire.wave].size || afterFire.bugs.isNotEmpty()) {
            return afterFire
        }
        return if (afterFire.wave == rules.waves.lastIndex) {
            afterFire.copy(phase = RoundPhase.Won)
        } else {
            afterFire.copy(nextWaveAt = time + rules.waveGap)
        }
    }

    private fun spawn(round: GardenRound): GardenRound {
        val wave = rules.waves[round.wave]
        val due = wave.drop(round.arrivalIndex).takeWhile { it.tick <= round.waveTick }
        if (due.isEmpty()) return round
        val arrivals = due.mapIndexed { index, entry ->
            GardenBug(
                id = rules.waves.take(round.wave).sumOf { it.size } + round.arrivalIndex + index,
                lane = entry.lane,
                kind = entry.kind,
                health = rules.enemies.getValue(entry.kind).life,
            )
        }
        return round.copy(bugs = round.bugs + arrivals, arrivalIndex = round.arrivalIndex + due.size)
    }

    private fun moveBugs(round: GardenRound): GardenRound {
        val moved = round.bugs.map { bug ->
            val speed = rules.enemies.getValue(bug.kind).speed
            val speedPercent = when {
                round.hasVine(bug.lane) && bug.progress in rules.vineFrom..rules.vineTo -> rules.vineSlowPercent
                bug.slowedUntil > round.time -> rules.mintSlowPercent
                else -> 100
            }
            bug.copy(progress = bug.progress + (speed * speedPercent / 100).coerceAtLeast(1))
        }
        val approaching = moved.filter { it.progress < rules.goal }
        val lost = moved.size - approaching.size
        return round.copy(bugs = approaching, sprouts = (round.sprouts - lost).coerceAtLeast(0),
            notice = if (lost > 0) GardenNotice.SproutLost else round.notice)
    }

    private fun fire(round: GardenRound, targetPosition: Int): GardenRound {
        if (round.time < round.fireReadyAt || round.tankPosition != targetPosition) return round
        val bug = round.bugs.filter { it.lane == round.lane }.maxByOrNull { it.progress } ?: return round
        val module = rules.modules.getValue(round.module)
        val remainingHealth = bug.health - module.damage
        val updated = round.bugs.mapNotNull { current ->
            when {
                current.id != bug.id -> current
                remainingHealth <= 0 -> null
                else -> current.copy(health = remainingHealth,
                    slowedUntil = maxOf(current.slowedUntil, round.time + module.slow))
            }
        }
        return round.copy(bugs = updated, fireReadyAt = round.time + module.interval,
            shot = SeedShot(bug.lane, bug.progress, round.module, round.time + rules.shotVisibleTicks))
    }

    companion object {
        const val LANE_UNITS = 1000
        private const val DRIVE_SPEED = 340
    }
}
