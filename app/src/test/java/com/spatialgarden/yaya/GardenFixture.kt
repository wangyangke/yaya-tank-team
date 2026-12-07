package com.spatialgarden.yaya

import com.spatialgarden.yaya.domain.model.Arrival
import com.spatialgarden.yaya.domain.model.BugKind
import com.spatialgarden.yaya.domain.model.EnemyRule
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.GardenCopy
import com.spatialgarden.yaya.domain.model.GardenProfile
import com.spatialgarden.yaya.domain.model.GardenRules
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.ModuleRule
import com.spatialgarden.yaya.domain.model.PlantModule

internal fun sampleRules(): GardenRules = GardenRules(
    tickMs = 100,
    startingSprouts = 3,
    startingWater = 3,
    waterCap = 6,
    waterEvery = 55,
    switchCooldown = 12,
    vineCost = 3,
    vineDuration = 85,
    vineFrom = 620,
    vineTo = 865,
    vineSlowPercent = 44,
    mintSlowPercent = 48,
    goal = 1000,
    waveGap = 18,
    shotVisibleTicks = 5,
    modules = mapOf(PlantModule.Seed to ModuleRule(2, 7, 0), PlantModule.Mint to ModuleRule(1, 8, 14)),
    enemies = mapOf(BugKind.Jumper to EnemyRule(4, 15), BugKind.Shell to EnemyRule(8, 11)),
    waves = listOf(
        listOf(
            Arrival(12, Lane.Center, BugKind.Jumper), Arrival(31, Lane.Center, BugKind.Jumper),
            Arrival(53, Lane.Left, BugKind.Jumper), Arrival(78, Lane.Right, BugKind.Jumper),
        ),
        listOf(
            Arrival(8, Lane.Left, BugKind.Shell), Arrival(17, Lane.Right, BugKind.Jumper),
            Arrival(33, Lane.Center, BugKind.Jumper), Arrival(45, Lane.Right, BugKind.Shell),
            Arrival(63, Lane.Left, BugKind.Jumper), Arrival(79, Lane.Center, BugKind.Shell),
        ),
        listOf(
            Arrival(10, Lane.Center, BugKind.Shell), Arrival(22, Lane.Left, BugKind.Jumper),
            Arrival(38, Lane.Right, BugKind.Jumper), Arrival(50, Lane.Right, BugKind.Shell),
            Arrival(62, Lane.Center, BugKind.Jumper), Arrival(74, Lane.Left, BugKind.Shell),
            Arrival(88, Lane.Right, BugKind.Jumper),
        ),
        listOf(
            Arrival(12, Lane.Left, BugKind.Shell), Arrival(24, Lane.Center, BugKind.Jumper),
            Arrival(36, Lane.Right, BugKind.Shell), Arrival(48, Lane.Center, BugKind.Shell),
            Arrival(60, Lane.Left, BugKind.Jumper), Arrival(72, Lane.Right, BugKind.Jumper),
        ),
    ),
)

internal fun sampleConfig(rules: GardenRules): GardenConfig =
    GardenConfig(rules, GardenProfile(.70f, .43f, 24f, listOf(-.215f, 0f, .215f),
        -.176f, .151f, .081f, .182f, .229f), GardenCopy(emptyMap(), emptyMap()), emptyMap())
