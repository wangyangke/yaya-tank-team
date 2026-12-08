package com.spatialgarden.yaya.domain.usecase

import com.spatialgarden.yaya.domain.model.BugKind
import com.spatialgarden.yaya.domain.model.GardenBug
import com.spatialgarden.yaya.domain.model.GardenNotice
import com.spatialgarden.yaya.domain.model.GardenRound
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.PlantModule
import com.spatialgarden.yaya.domain.model.RoundPhase
import com.spatialgarden.yaya.sampleRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenRulesUseCaseTest {
    private val rules = sampleRules()
    private val engine = GardenRulesUseCase(rules)
    private val starting get() = engine.newRound(RoundPhase.Defending)

    @Test
    fun tankTravelsAndCannotChangeDirectionBeforeCooldown() {
        val left = engine.chooseLane(starting, Lane.Left)
        assertEquals(Lane.Left, left.lane)
        val travel = engine.advance(left)
        assertTrue(travel.tankPosition in 1..999)
        val rejected = engine.chooseLane(travel, Lane.Right)
        assertEquals(GardenNotice.Switching, rejected.notice)
        assertEquals(Lane.Left, rejected.lane)

        val arrived = advance(rejected, rules.switchCooldown - 1)
        assertEquals(0, arrived.tankPosition)
        assertEquals(Lane.Right, engine.chooseLane(arrived, Lane.Right).lane)
    }

    @Test
    fun vineUsesWaterAndCannotBeDuplicatedOnOneLane() {
        val rich = starting.copy(water = rules.waterCap)
        val placed = engine.chooseLane(engine.toggleVine(rich), Lane.Right)
        assertEquals(rules.waterCap - rules.vineCost, placed.water)
        assertTrue(placed.hasVine(Lane.Right))
        assertFalse(placed.planting)
        val duplicate = engine.chooseLane(engine.toggleVine(placed), Lane.Right)
        assertEquals(GardenNotice.VineExists, duplicate.notice)
        assertEquals(placed.water, duplicate.water)
        val expired = advance(placed, rules.vineDuration)
        assertFalse(expired.hasVine(Lane.Right))
        assertEquals(placed.water + 1, expired.water)
    }

    @Test
    fun vineAndMintSlowAnEnemy() {
        val bug = GardenBug(101, Lane.Left, BugKind.Shell, 8, progress = rules.vineFrom)
        val trap = engine.chooseLane(engine.toggleVine(starting), Lane.Left)
        val slow = engine.advance(trap.copy(bugs = listOf(bug))).bugs.single()
        assertTrue(slow.progress < bug.progress + rules.enemies.getValue(bug.kind).speed)

        val mint = engine.equip(starting, PlantModule.Mint)
        val hit = engine.advance(mint.copy(bugs = listOf(bug.copy(lane = Lane.Center)))).bugs.single()
        assertEquals(7, hit.health)
        assertTrue(hit.slowedUntil > 1)
    }

    @Test
    fun changingLanesWinsAllWavesWithAllSprouts() {
        var round = starting
        repeat(900) {
            val nearest = round.bugs.maxByOrNull { it.progress }
            if (nearest != null && round.time >= round.switchReadyAt) {
                round = engine.chooseLane(round, nearest.lane)
            }
            round = engine.advance(round)
        }
        assertEquals(RoundPhase.Won, round.phase)
        assertEquals(rules.waves.lastIndex, round.wave)
        assertEquals(rules.startingSprouts, round.sprouts)
    }

    @Test
    fun remainingCountsUnspawnedAndOnBoardBugs() {
        val fresh = starting
        assertEquals(rules.waves[0].size, engine.remaining(fresh))

        val advanced = advance(fresh, 12)
        assertTrue(engine.remaining(advanced) in 1..rules.waves[0].size)

        val cleared = fresh.copy(arrivalIndex = rules.waves[0].size, bugs = emptyList())
        assertEquals(0, engine.remaining(cleared))
    }

    @Test
    fun ignoringSideLanesLosesAndThenStopsTime() {
        val done = advance(starting, 500)
        assertEquals(RoundPhase.Lost, done.phase)
        assertEquals(0, done.sprouts)
        assertEquals(done, engine.advance(done))
    }

    private fun advance(start: GardenRound, ticks: Int): GardenRound =
        (1..ticks).fold(start) { round, _ -> engine.advance(round) }
}
