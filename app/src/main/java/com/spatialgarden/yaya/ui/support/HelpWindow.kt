package com.spatialgarden.yaya.ui.support

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.spatialgarden.yaya.data.repository.AssetGardenRepository
import com.spatialgarden.yaya.domain.model.BugKind
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.PlantModule

/**
 * 只读「苗圃手册」支持窗口：规则说明、植物模块与虫种图鉴。
 * 不接主窗 ViewModel、不起第二游戏时钟；内容全部来自离线 garden.json 配置。
 */
@Composable
fun HelpWindow(modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val config = remember(assets) { AssetGardenRepository(assets).load() }
    val navigator = LocalSpatialNavigator.current
    val ink = config.uiColor("ink")
    val muted = config.uiColor("divider")

    PicoTheme {
        Column(
            modifier
                .padding(28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("苗圃手册", color = ink, style = PicoTheme.typography.headlineLarge)
            Text(
                config.copy.message("ready"),
                color = muted,
                style = PicoTheme.typography.titleMedium,
            )

            Section("发车路线", ink) {
                Bullet("三条小路分别是左路、中路、右路；点立体发车牌或底部路线按钮换道，换道有短冷却。", ink)
                Bullet("坦克只守当前车道，对准路上的敌虫自动开火。", ink)
            }

            Section("植物模块", ink) {
                val seed = config.rules.modules.getValue(PlantModule.Seed)
                val mint = config.rules.modules.getValue(PlantModule.Mint)
                Bullet(
                    "${config.copy.label(PlantModule.Seed.key)}：每发 ${seed.damage} 点伤害、射速 ${seed.interval}  tick，适合快速赶走跳跳虫。",
                    ink,
                )
                Bullet(
                    "${config.copy.label(PlantModule.Mint.key)}：每发 ${mint.damage} 点伤害、射速 ${mint.interval}  tick，命中后减速 ${mint.slow}  tick，适合拖住背壳虫。",
                    ink,
                )
            }

            Section("藤蔓与水滴", ink) {
                Bullet(
                    "栽藤蔓耗 ${config.rules.vineCost} 滴水，拖慢一条路上经过的敌虫，持续 ${config.rules.vineDuration}  tick；每条路同时一株。",
                    ink,
                )
                Bullet("水滴随时间自然恢复，上限 ${config.rules.waterCap} 滴；留着水滴给最吃紧的侧路。", ink)
            }

            Section("虫种图鉴", ink) {
                config.rules.enemies.forEach { (kind, rule) ->
                    Bullet(
                        "${kind.displayName}：生命 ${rule.life} · 速度 ${rule.speed}。${kind.description}",
                        ink,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { navigator.closeWindowContainer() },
                size = ButtonDefaults.Max,
                colors = ButtonDefaults.buttonColors(
                    containerColor = config.uiColor("active"), contentColor = ink,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("关闭手册") }
        }
    }
}

@Composable
private fun Section(title: String, ink: Color, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = ink, style = PicoTheme.typography.labelLarge)
        content()
    }
}

@Composable
private fun Bullet(text: String, ink: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("·", color = ink, style = PicoTheme.typography.titleMedium)
        Text(text, color = ink, style = PicoTheme.typography.titleMedium)
    }
}

private val BugKind.displayName: String
    get() = when (this) {
        BugKind.Jumper -> "跳跳虫"
        BugKind.Shell -> "背壳虫"
    }

private val BugKind.description: String
    get() = when (this) {
        BugKind.Jumper -> "蜜橙圆壳，行动轻快。"
        BugKind.Shell -> "紫色双层厚壳，皮厚耐打。"
    }

private fun GardenConfig.uiColor(token: String): Color = Color(palette.getValue(token))
