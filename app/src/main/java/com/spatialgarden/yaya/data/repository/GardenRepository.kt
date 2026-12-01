package com.spatialgarden.yaya.data.repository

import android.content.res.AssetManager
import com.spatialgarden.yaya.domain.model.Arrival
import com.spatialgarden.yaya.domain.model.BugKind
import com.spatialgarden.yaya.domain.model.EnemyRule
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.GardenCopy
import com.spatialgarden.yaya.domain.model.GardenPalette
import com.spatialgarden.yaya.domain.model.GardenProfile
import com.spatialgarden.yaya.domain.model.GardenRules
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.ModuleRule
import com.spatialgarden.yaya.domain.model.PlantModule
import org.json.JSONObject

interface GardenRepository {
    fun load(): GardenConfig
}

class AssetGardenRepository(assets: AssetManager) : GardenRepository {
    private val config by lazy {
        val source = assets.open("garden.json").bufferedReader().use { it.readText() }
        val document = JSONObject(source)
        val scene = document.getJSONObject("scene")
        val profile = with(scene) {
            val lanes = getJSONArray("laneXM")
            GardenProfile(
                getDouble("widthM").toFloat(), getDouble("lengthM").toFloat(),
                getDouble("pitchDeg").toFloat(),
                List(lanes.length()) { lanes.getDouble(it).toFloat() },
                getDouble("portalZM").toFloat(), getDouble("goalZM").toFloat(),
                getDouble("driveZM").toFloat(), getDouble("signZM").toFloat(),
                getDouble("greenhouseZM").toFloat(),
            )
        }
        val copy = GardenCopy(document.getJSONObject("labels").strings(), document.getJSONObject("messages").strings())
        GardenConfig(readRules(document.getJSONObject("rules")), profile, copy, GardenPalette.colors)
    }

    override fun load(): GardenConfig = config

    private fun readRules(json: JSONObject): GardenRules = with(json) {
        val modules = getJSONObject("modules")
        val enemies = getJSONObject("enemies")
        val waves = getJSONArray("waves")
        GardenRules(
            tickMs = getLong("tickMs"),
            startingSprouts = getInt("startingSprouts"),
            startingWater = getInt("startingWater"),
            waterCap = getInt("waterCap"),
            waterEvery = getInt("waterEvery"),
            switchCooldown = getInt("switchCooldown"),
            vineCost = getInt("vineCost"),
            vineDuration = getInt("vineDuration"),
            vineFrom = getInt("vineFrom"),
            vineTo = getInt("vineTo"),
            vineSlowPercent = getInt("vineSlowPercent"),
            mintSlowPercent = getInt("mintSlowPercent"),
            goal = getInt("goal"),
            waveGap = getInt("waveGap"),
            shotVisibleTicks = getInt("shotVisibleTicks"),
            modules = PlantModule.entries.associateWith { module ->
                with(modules.getJSONObject(module.key)) {
                    ModuleRule(getInt("damage"), getInt("interval"), getInt("slow"))
                }
            },
            enemies = BugKind.entries.associateWith { kind ->
                with(enemies.getJSONObject(kind.key)) {
                    EnemyRule(getInt("life"), getInt("speed"))
                }
            },
            waves = List(waves.length()) { waveIndex ->
                val wave = waves.getJSONArray(waveIndex)
                List(wave.length()) { spawnIndex ->
                    val event = wave.getJSONArray(spawnIndex)
                    Arrival(event.getInt(0), Lane.entries[event.getInt(1)],
                        BugKind.entries.single { it.key == event.getString(2) })
                }
            },
        )
    }

    private fun JSONObject.strings(): Map<String, String> = keys().asSequence().associateWith(::getString)
}
