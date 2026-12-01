package com.spatialgarden.yaya.ui.garden.components

import android.util.Log
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.spatialgarden.yaya.domain.model.BugKind
import com.spatialgarden.yaya.domain.model.GardenConfig
import com.spatialgarden.yaya.domain.model.GardenRound
import com.spatialgarden.yaya.domain.model.Lane
import com.spatialgarden.yaya.domain.model.PlantModule
import com.spatialgarden.yaya.domain.usecase.GardenRulesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

internal class GardenScene(
    private val content: SpatialViewContent,
    private val config: GardenConfig,
) : AutoCloseable {
    private val profile = config.profile
    private val rules = config.rules
    private val resources = SceneResources()
    private val laneColors = listOf("sage", "gold", "aqua")
    private val hitLanes = mutableMapOf<Long, Lane>()
    private val signs = mutableMapOf<Lane, Entity>()
    private val vines = mutableMapOf<Lane, Entity>()
    private val bugs = mutableMapOf<BugKind, List<BugVisual>>()
    private val seedlings = mutableListOf<Entity>()
    private lateinit var boxMesh: MeshResource
    private lateinit var sphereMesh: MeshResource
    private lateinit var palette: Map<String, PhysicallyBasedMaterial>
    private lateinit var root: Entity
    private lateinit var tank: Entity
    private lateinit var mintModule: Entity
    private lateinit var seedModule: Entity
    private lateinit var pulseSeed: Entity
    private lateinit var pulseMint: Entity
    private var fitScale = 1f
    private var previousRound: GardenRound? = null

    suspend fun build() {
        withContext(Dispatchers.IO) {
            boxMesh = resources.own(MeshResource.createBox(Vector3(1f, 1f, 1f), .065f))
            sphereMesh = resources.own(MeshResource.createSphere(.5f))
            palette = config.palette.mapValues { (_, rgb) ->
                resources.own(PhysicallyBasedMaterial.create()).apply {
                    setBaseColor(Color4((rgb shr 16 and 255) / 255f, (rgb shr 8 and 255) / 255f, (rgb and 255) / 255f, 1f))
                    setMetallic(.01f)
                    setRoughness(.66f)
                }
            }
        }
        resources.ensureOpen()
        root = group(at = Vector3(0f, -.012f, -.022f))
        root.pose().setEulerAngles(EulerAngles(profile.pitchDegrees, 0f, 0f))
        buildTray()
        buildGreenhouse()
        buildTank()
        for (kind in BugKind.entries) {
            val maximum = rules.waves.maxOf { wave -> wave.count { it.kind == kind } }
            bugs[kind] = List(maximum) { buildBug(kind) }
        }
        pulseSeed = oval(root, 0f, 0f, 0f, .016f, .016f, .016f, "active").apply { enabled = false }
        pulseMint = oval(root, 0f, 0f, 0f, .018f, .018f, .018f, "mintBlue").apply { enabled = false }
        val light = group()
        light.pose().setEulerAngles(EulerAngles(30f, -30f, 0f))
        light.components.set(DirectionalLightComponent(Color4(1f, .98f, .91f, 1f), 1500f))
        content.addEntity(light)
        content.addEntity(root)
        fit()
    }

    fun laneFor(entity: Entity): Lane? = hitLanes[entity.id]

    fun fit() {
        val backCorner = content.convertPosition(Vector3.ZERO, ViewCoordinateSpace.Local, content.localSpatialCoordinateSpace)
        if (abs(backCorner.x) < .001f || abs(backCorner.y) < .001f || abs(backCorner.z) < .001f) return
        // These padded bounds include the pitch, sign height, front lip and rear entrance.
        val scale = minOf(1f, abs(backCorner.x) / .375f, abs(backCorner.y) / .205f, abs(backCorner.z) / .311f)
        if (abs(scale - fitScale) < .002f) return
        fitScale = scale
        root.pose().setScaleVector(Vector3(scale, scale, scale))
        Log.i(TAG, "Board scale=$scale, view corner=$backCorner")
    }

    fun sync(round: GardenRound) {
        if (round == previousRound) return
        previousRound = round
        val travel = round.tankPosition.toFloat() / (2 * GardenRulesUseCase.LANE_UNITS)
        val x = profile.laneXs.first() + (profile.laneXs.last() - profile.laneXs.first()) * travel
        tank.pose().setPosition(Vector3(x, .008f, profile.driveZ))
        val mint = round.module == PlantModule.Mint
        mintModule.enabled = mint
        seedModule.enabled = !mint
        seedlings.forEachIndexed { index, seed -> seed.enabled = index < round.sprouts }
        Lane.entries.forEach { lane ->
            signs.getValue(lane).enabled = lane == round.lane || round.planting
            vines.getValue(lane).enabled = round.hasVine(lane)
        }
        BugKind.entries.forEach { kind ->
            val active = round.bugs.filter { it.kind == kind }
            bugs.getValue(kind).forEachIndexed { index, visual ->
                val bug = active.getOrNull(index)
                visual.body.enabled = bug != null
                if (bug != null) {
                    val bob = if (kind == BugKind.Jumper) (abs(sin(round.time * .48f + bug.id)) * .010f) else 0f
                    visual.body.pose().setPosition(Vector3(profile.laneX(bug.lane), bob, progressZ(bug.progress)))
                    visual.slowMarker.enabled = round.isSlowed(bug, rules)
                    val fraction = bug.health.toFloat() / rules.enemies.getValue(kind).life
                    visual.health.pose().setScaleVector(Vector3(.036f * fraction, .003f, .006f))
                }
            }
        }

        val shot = round.shot
        pulseMint.enabled = shot?.module == PlantModule.Mint
        pulseSeed.enabled = shot?.module == PlantModule.Seed
        if (shot != null) {
            val progress = 1f - (shot.visibleUntil - round.time).toFloat() / rules.shotVisibleTicks
            val start = profile.driveZ - .054f
            val end = progressZ(shot.progress)
            val arc = sin(PI * progress).toFloat() * .031f
            val entity = if (shot.module == PlantModule.Mint) pulseMint else pulseSeed
            entity.pose().setPosition(Vector3(profile.laneX(shot.lane), .073f + arc, start + (end - start) * progress))
        }
    }

    private fun buildTray() {
        block(root, 0f, -.044f, .012f, profile.width, .043f, profile.length + .073f, "terracotta")
        block(root, 0f, -.016f, .008f, profile.width + .016f, .021f, profile.length + .091f, "rim")
        block(root, 0f, -.004f, .003f, profile.width - .01f, .011f, profile.length + .058f, "board")
        block(root, 0f, .004f, profile.driveZ, profile.width * .93f, .007f, .088f, "rim")

        val physics = resources.own(PhysicsMaterialResource())
        val hitBox = resources.own(ShapeResource.createBox(Vector3(.098f, .056f, .034f)))
        Lane.entries.forEach { lane ->
            val x = profile.laneX(lane)
            val paint = laneColors[lane.ordinal]
            block(root, x, .006f, -.058f, .166f, .009f, profile.length * .66f, paint)
            for (index in 0..4) {
                block(root, x, .011f, .065f - index * .051f, .161f, .0016f, .0026f, "board")
            }
            entrance(x, paint)
            createSign(lane, x, paint, physics, hitBox)
            val vine = group(root, Vector3(x, .010f, progressZ((rules.vineTo + rules.vineFrom) / 2)))
            block(vine, 0f, .007f, 0f, .076f, .014f, .04f, "terracotta")
            sprout(vine, 0f, .013f, 0f, .053f)
            sprout(vine, -.024f, .013f, .006f, .038f)
            sprout(vine, .024f, .013f, .006f, .039f)
            vines[lane] = vine.apply { enabled = false }
        }

        for (x in listOf(-.324f, -.107f, .107f, .324f)) {
            for (z in listOf(-.15f, -.066f, .009f, .135f)) {
                oval(root, x, .012f, z, .024f, .017f, .024f, "divider")
                oval(root, x + .004f, .022f, z - .003f, .015f, .018f, .015f, "leaf")
            }
        }
    }

    private fun entrance(x: Float, paint: String) {
        val portal = group(root, Vector3(x, .010f, profile.portalZ))
        block(portal, 0f, .007f, 0f, .119f, .014f, .062f, "terracotta")
        block(portal, 0f, .043f, -.009f, .105f, .056f, .042f, paint)
        block(portal, 0f, .035f, .019f, .067f, .038f, .014f, "track")
        block(portal, 0f, .073f, -.002f, .109f, .012f, .055f, "cream")
        oval(portal, 0f, .085f, 0f, .020f, .020f, .020f, paint)
    }

    private fun createSign(lane: Lane, x: Float, paint: String, physics: PhysicsMaterialResource, shape: ShapeResource) {
        val z = profile.signZ
        block(root, x, .006f, z, .083f, .012f, .044f, "terracotta")
        block(root, x, .042f, z, .011f, .065f, .011f, "track")
        val sign = group(root, Vector3(x, .086f, z))
        block(sign, 0f, 0f, 0f, .085f, .045f, .019f, "cream")
        block(sign, 0f, 0f, .011f, .074f, .034f, .006f, paint)
        signs[lane] = block(sign, 0f, 0f, .014f, .074f, .034f, .005f, "active")
        block(sign, -.0075f, .001f, .018f, .019f, .004f, .003f, "ink", roll = 37f)
        block(sign, .0075f, .001f, .018f, .019f, .004f, .003f, "ink", roll = -37f)
        sign.components.set(InteractableComponent())
        sign.components.set(CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physics))
        hitLanes[sign.id] = lane
    }

    private fun buildGreenhouse() {
        val frame = group(root, Vector3(0f, 0f, profile.greenhouseZ))
        block(frame, 0f, .006f, 0f, .132f, .012f, .059f, "terracotta")
        block(frame, 0f, .026f, 0f, .116f, .029f, .048f, "glass")
        for (x in listOf(-.047f, -.016f, .016f, .047f)) {
            block(frame, x, .029f, .024f, .006f, .031f, .006f, "greenhouse")
        }
        block(frame, 0f, .045f, 0f, .128f, .008f, .055f, "cream")
        block(frame, 0f, .052f, -.006f, .112f, .009f, .043f, "greenhouse")
        repeat(rules.startingSprouts) { index ->
            val x = (index - (rules.startingSprouts - 1) / 2f) * .028f
            oval(frame, x, .064f, 0f, .016f, .013f, .016f, "track")
            seedlings += oval(frame, x, .0655f, 0f, .016f, .013f, .016f, "leaf")
        }
    }

    private fun buildTank() {
        tank = group(root)
        for (side in listOf(-1f, 1f)) {
            block(tank, side * .037f, .020f, 0f, .026f, .027f, .088f, "track")
            for (z in listOf(-.024f, .001f, .025f)) {
                oval(tank, side * .050f, .021f, z, .008f, .018f, .018f, "rim")
                oval(tank, side * .053f, .021f, z, .005f, .008f, .008f, "track")
            }
            oval(tank, side * .023f, .036f, .043f, .012f, .012f, .012f, "active")
        }
        block(tank, 0f, .039f, 0f, .078f, .024f, .080f, "tank")
        block(tank, 0f, .053f, 0f, .060f, .008f, .060f, "tankTop")
        oval(tank, 0f, .059f, .006f, .057f, .029f, .051f, "cream")
        seedModule = plantHead("tankTop", "leaf")
        mintModule = plantHead("mintBlue", "mintBlue").apply { enabled = false }
    }

    private fun plantHead(color: String, leaf: String): Entity = group(tank).also { head ->
        oval(head, 0f, .069f, 0f, .037f, .030f, .037f, color)
        block(head, 0f, .069f, -.041f, .018f, .017f, .064f, color)
        block(head, 0f, .068f, -.071f, .026f, .020f, .015f, "cream")
        sprout(head, 0f, .081f, .012f, .037f, leaf)
    }

    private fun sprout(parent: Entity, x: Float, y: Float, z: Float, height: Float, color: String = "leaf") {
        block(parent, x, y + height * .44f, z, .004f, height * .88f, .004f, "leafDark")
        oval(parent, x - height * .22f, y + height * .72f, z, height * .76f, height * .36f, height * .35f, color, -27f)
        oval(parent, x + height * .22f, y + height * .90f, z - .003f, height * .82f, height * .37f, height * .35f, color, 34f)
    }

    private fun buildBug(kind: BugKind): BugVisual {
        val shell = kind == BugKind.Shell
        val body = group(root)
        val diameter = if (shell) .061f else .048f
        oval(body, 0f, .025f, 0f, diameter, diameter * .77f, diameter, if (shell) "shell" else "jumper")
        if (shell) {
            oval(body, 0f, .043f, -.006f, .050f, .027f, .05f, "shellDark")
            for (x in listOf(-.014f, .014f)) oval(body, x, .054f, -.006f, .010f, .010f, .010f, "rim")
        }
        for (x in listOf(-.010f, .010f)) {
            oval(body, x, .030f, .020f, .017f, .015f, .014f, "white")
            oval(body, x, .029f, .026f, .008f, .008f, .007f, "ink")
        }
        val marker = oval(body, 0f, .073f, 0f, .014f, .016f, .014f, "mintBlue")
        block(body, 0f, .061f, .001f, .038f, .004f, .007f, "track")
        val health = block(body, 0f, .063f, .002f, .036f, .003f, .006f, "cream")
        body.enabled = false
        return BugVisual(body, marker, health)
    }

    private fun progressZ(progress: Int): Float =
        profile.portalZ + (profile.goalZ - profile.portalZ) * progress / rules.goal

    private fun group(parent: Entity? = null, at: Vector3 = Vector3.ZERO): Entity =
        add(Entity(), parent, at, Vector3(1f, 1f, 1f), 0f)

    private fun block(parent: Entity, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: String, roll: Float = 0f) =
        add(ModelEntity(boxMesh, palette.getValue(color)), parent, Vector3(x, y, z), Vector3(w, h, d), roll)

    private fun oval(parent: Entity, x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: String, roll: Float = 0f) =
        add(ModelEntity(sphereMesh, palette.getValue(color)), parent, Vector3(x, y, z), Vector3(w, h, d), roll)

    private fun add(entity: Entity, parent: Entity?, at: Vector3, size: Vector3, roll: Float): Entity {
        resources.ownEntity {
            if (entity.valid) {
                entity.removeFromParent()
                entity.destroy()
            }
        }
        if (entity.components.get<TransformComponent>() == null) entity.components.set(TransformComponent())
        entity.pose().apply {
            setPosition(at)
            setScaleVector(size)
            if (roll != 0f) setEulerAngles(EulerAngles(0f, 0f, roll))
        }
        if (parent != null) check(parent.addChild(entity)) { "Cannot attach garden model" }
        return entity
    }

    private fun Entity.pose(): TransformComponent = checkNotNull(components.get<TransformComponent>())

    override fun close() = resources.close()

    private data class BugVisual(val body: Entity, val slowMarker: Entity, val health: Entity)

    companion object {
        const val TAG = "YayaGarden"
    }
}
