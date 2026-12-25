// Copyright (c) 2026 IoTone, Inc.
// SPDX-License-Identifier: MIT
package com.iotj.meshmore.xr.spatial

import android.content.Context
import android.util.Log
import androidx.xr.runtime.Session
import androidx.xr.runtime.math.Pose
import androidx.xr.runtime.math.Quaternion
import androidx.xr.runtime.math.Vector3
import androidx.xr.scenecore.Entity
import androidx.xr.scenecore.MeshEntity
import androidx.xr.scenecore.Space
import androidx.xr.scenecore.scene
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * THE MAKER'S MARK — the IoTone Japan spatial splash, standing in the room.
 *
 * The brand film (`iotoneai.site/docs/branding/instagram/spatial`, V3 Lattice,
 * enhanced) is a render of an object: the IoTone glyph inside a lattice cube,
 * which turns once and gives way to a wireframe Fukuoka folding up off its own
 * street grid. Here it is that object instead of a film of it. The cube's
 * proportions are `iotone3d.py`'s v3_cube and the city's plan is
 * `fukuoka-popup.html`, so it can be checked against the film.
 *
 * It stands BELOW the boot surface, which starts at eye level and goes up.
 *
 * BORN FINISHED, like a [Hero]: the cube is complete and facing the wearer from
 * the moment it exists. [run] is its own coroutine rather than part of the frame
 * loop, because the loop does not start until the scene is built and by then
 * this should be over.
 *
 * It never extends the wait. When the boot surface comes down, so does this.
 *
 * NOT THEMED. These are the company's colours, not the skin's.
 */
class MakersMark(private val session: Session, private val context: Context) {

    private val entities = mutableListOf<Entity>()
    private var cube: MeshEntity? = null
    private var city: MeshEntity? = null
    private val tag = mutableListOf<Entity>()
    private var at = Vector3(0f, 0f, 0f)
    private var live = false

    suspend fun build(at: Vector3) {
        clear()
        this.at = at
        live = true
        val root = session.scene.activitySpace

        // One part of each lockup carries the rest: this SDK has no contentless
        // group entity, and one parent means one pose per frame.
        val c = part(Lattice.cage(), STEEL, 0.55f, root, at)
        cube = c
        part(Lattice.grid(), STEEL, 0.30f, c)
        part(Lattice.glyph(), CYAN, 0.75f, c)
        part(Lattice.nodes(), CYAN, 1f, c)

        val base = Vector3(at.x, at.y - Lattice.HALF, at.z)
        val g = part(City.streets(), CYAN, 0.22f, root, base)
        city = g
        part(City.wire(City.Ink.CYAN), CYAN, 0.85f, g)
        part(City.wire(City.Ink.MAGENTA), MAGENTA, 0.95f, g)
        part(City.wire(City.Ink.GREEN), GREEN, 0.85f, g)
        g.setEnabled(false)

        val line = Vector3(at.x, base.y - TAG_DROP, at.z + City.SIZE * 0.5f)
        tag += part(tagWords(), WHITE, 0.95f, root, line)
        tag += part(tagHeart(), MAGENTA, 1f, root, line)
        // Real type, because the stroke font has no kana. Not translated: it is
        // the second half of the lockup, in both languages of the app.
        TextRun.create(session, context, KANA, CAP * 0.9f, PALE, "makers-kana")?.also {
            it.entity.parent = root
            it.entity.setPose(
                Pose(Vector3(line.x, line.y - CAP * 1.4f, line.z)), Space.ACTIVITY,
            )
            entities += it.entity
            tag += it.entity
        }
        tag.forEach { it.setEnabled(false) }
        Log.i(TAG, "[maker] built: ${entities.size} entities")
    }

    /** Play once, then keep the city turning slowly until [clear]. */
    suspend fun run() {
        var last = android.os.SystemClock.uptimeMillis()
        var t = 0f
        var cityUp = false
        var tagUp = false
        while (live) {
            val now = android.os.SystemClock.uptimeMillis()
            // Clamped, so a stall while the scene builds pauses the
            // choreography instead of skipping part of it.
            t += ((now - last) / 1000f).coerceIn(0f, 0.1f)
            last = now
            val f = frame(t, Reveal.reduced)
            cube?.let {
                if (f.cube > 0f) {
                    it.setPose(
                        Pose(at, Quaternion.fromEulerAngles(f.pitch, f.yaw, 0f)), Space.ACTIVITY,
                    )
                    it.setScale(f.cube)
                } else if (it.isEnabled()) {
                    it.setEnabled(false)
                }
            }
            city?.let {
                if (f.rise > 0f) {
                    it.setScale(Vector3(1f, f.rise, 1f))
                    it.setPose(
                        Pose(
                            Vector3(at.x, at.y - Lattice.HALF, at.z),
                            Quaternion.fromEulerAngles(0f, f.cityYaw, 0f),
                        ),
                        Space.ACTIVITY,
                    )
                    if (!cityUp) {
                        cityUp = true
                        it.setEnabled(true)
                        Log.i(TAG, "[maker] city up at %.1fs".format(t))
                    }
                }
            }
            if (f.tag && !tagUp) {
                tagUp = true
                tag.forEach { it.setEnabled(true) }
                Log.i(TAG, "[maker] tagline up at %.1fs".format(t))
            }
            delay(33)
        }
    }

    fun clear() {
        live = false
        entities.forEach { runCatching { it.dispose() } }
        entities.forEach { runCatching { it.parent = null } }
        entities.clear(); tag.clear()
        cube = null; city = null
    }

    private suspend fun part(
        f: Prims.Facets, rgb: Int, alpha: Float, parent: Entity, at: Vector3? = null,
    ): MeshEntity = MeshEntity.create(
        session, Prims.build(session, f),
        listOf(Prims.material(session, rgb, alpha, themed = false)),
    ).also {
        it.parent = parent
        if (at != null) it.setPose(Pose(at), Space.ACTIVITY)
        else it.setPose(Pose(Vector3(0f, 0f, 0f)), Space.PARENT)
        entities += it
    }

    /** Where everything is at one moment. */
    class Frame(
        val yaw: Float, val pitch: Float, val cube: Float,
        val rise: Float, val cityYaw: Float, val tag: Boolean,
    )

    /** The glyph inside its lattice cube: `iotone3d.py`, v3_cube. */
    object Lattice {
        /** Half the cube's edge, in metres. Blender's cube is 1. */
        const val HALF = 0.15f

        private val I = listOf(35f to 25f, 35f to 60f, 35f to 95f)
        private val O = listOf(58f to 30f, 92f to 30f, 92f to 90f, 58f to 90f)
        private val GRID = listOf(30f, 50f, 70f, 90f)

        /** The logo's 120-unit SVG square to metres, y up. */
        private fun x(v: Float) = (v - 60f) / 50f * HALF
        private fun y(v: Float) = (60f - v) / 50f * HALF

        fun cage(): Prims.Facets = wireBox(-HALF, -HALF, -HALF, HALF, HALF, HALF, 0.0022f)

        /** On the back and the floor, as in the film. */
        fun grid(): Prims.Facets {
            val f = Prims.Facets()
            val h = HALF
            GRID.forEach { g ->
                val u = x(g)
                f.line(-h, u, -h, h, u, -h, 0.001f)
                f.line(u, -h, -h, u, h, -h, 0.001f)
                f.line(-h, -h, u, h, -h, u, 0.001f)
                f.line(u, -h, -h, u, -h, h, 0.001f)
            }
            return f
        }

        fun glyph(): Prims.Facets {
            val f = Prims.Facets()
            val w = 0.06f * HALF
            val d = 0.22f * HALF
            fun bar(a: Pair<Float, Float>, b: Pair<Float, Float>) {
                val dx = kotlin.math.abs(x(b.first) - x(a.first))
                val dy = kotlin.math.abs(y(b.second) - y(a.second))
                f.addTranslated(
                    Prims.bar(dx + w, dy + w, d),
                    (x(a.first) + x(b.first)) / 2f, (y(a.second) + y(b.second)) / 2f, 0f,
                )
            }
            bar(I.first(), I.last())
            O.indices.forEach { bar(O[it], O[(it + 1) % O.size]) }
            // The link between the I and the O, dashed.
            var s = 35f
            while (s < 58f) {
                val e = minOf(s + 4f, 58f)
                f.addTranslated(
                    Prims.bar((e - s) / 50f * HALF, 0.035f * HALF, 0.14f * HALF),
                    x((s + e) / 2f), y(60f), 0f,
                )
                s += 7f
            }
            return f
        }

        fun nodes(): Prims.Facets {
            val f = Prims.Facets()
            (I + O).forEach { (px, py) ->
                f.addTranslated(Prims.cyl(0.11f * HALF, 0.30f * HALF, 16), x(px), y(py), 0f)
            }
            return f
        }
    }

    /** Fukuoka, simplified and not to scale: `fukuoka-popup.html`. */
    object City {
        /** Edge of the street grid in metres. The page's plan is 560 units. */
        const val SIZE = 0.50f
        private const val PLAN = 560f
        private const val K = SIZE / PLAN
        private const val TUBE = 0.0013f
        private const val ROOF = 28

        enum class Ink { CYAN, MAGENTA, GREEN }

        /** One building: plan position, footprint, height, height off the ground. */
        class Block(
            val left: Float, val top: Float, val w: Float, val d: Float,
            val h: Float, val z: Float, val ink: Ink,
        )

        val BLOCKS = listOf(
            Block(392f, 150f, 18f, 18f, 300f, 0f, Ink.MAGENTA),   // Fukuoka Tower
            Block(112f, 118f, 22f, 22f, 140f, 0f, Ink.CYAN),      // Hakata Port Tower
            Block(352f, 340f, 132f, 104f, 30f, 0f, Ink.GREEN),    // PayPay Dome
            Block(232f, 246f, 70f, 56f, 196f, 0f, Ink.CYAN),      // ONE FUKUOKA BLDG
            Block(108f, 300f, 104f, 84f, 36f, 0f, Ink.GREEN),     // ACROS, three terraces
            Block(108f, 300f, 104f, 60f, 76f, 0f, Ink.GREEN),
            Block(108f, 300f, 104f, 36f, 116f, 0f, Ink.GREEN),
            Block(296f, 430f, 7f, 7f, 54f, 0f, Ink.MAGENTA),      // Kushida torii
            Block(338f, 430f, 7f, 7f, 54f, 0f, Ink.MAGENTA),
            Block(288f, 428f, 64f, 11f, 8f, 50f, Ink.MAGENTA),
            Block(52f, 214f, 40f, 40f, 92f, 0f, Ink.CYAN),
            Block(182f, 170f, 40f, 40f, 124f, 0f, Ink.CYAN),
            Block(312f, 140f, 46f, 40f, 156f, 0f, Ink.CYAN),
            Block(454f, 236f, 40f, 50f, 112f, 0f, Ink.CYAN),
            Block(470f, 120f, 40f, 40f, 82f, 0f, Ink.CYAN),
            Block(220f, 372f, 50f, 40f, 70f, 0f, Ink.CYAN),
            Block(60f, 420f, 44f, 44f, 58f, 0f, Ink.CYAN),
            Block(448f, 446f, 40f, 40f, 50f, 0f, Ink.CYAN),
            Block(270f, 56f, 50f, 40f, 104f, 0f, Ink.CYAN),
        )

        /** Plan to metres, centred. Down the page is toward the wearer. */
        private fun m(v: Float) = (v - PLAN / 2f) * K

        fun streets(): Prims.Facets {
            val f = Prims.Facets()
            val h = SIZE / 2f
            for (i in 0..7) {
                val u = -h + SIZE * i / 7f
                f.line(-h, 0f, u, h, 0f, u, 0.0009f)
                f.line(u, 0f, -h, u, 0f, h, 0.0009f)
            }
            return f
        }

        fun wire(ink: Ink): Prims.Facets {
            val f = Prims.Facets()
            BLOCKS.filter { it.ink == ink }.forEach { b ->
                f.addTranslated(
                    wireBox(
                        m(b.left), b.z * K, m(b.top),
                        m(b.left + b.w), (b.z + b.h) * K, m(b.top + b.d), TUBE,
                    ),
                    0f, 0f, 0f,
                )
            }
            when (ink) {
                // The tower's mast.
                Ink.MAGENTA -> f.line(m(401f), 300f * K, m(159f), m(401f), 360f * K, m(159f), TUBE)
                // The dome's roof, lying flat. Not Prims.oval, which stands up.
                Ink.GREEN -> repeat(ROOF) { i ->
                    val a = 2.0 * PI * i / ROOF
                    val b = 2.0 * PI * (i + 1) / ROOF
                    f.line(
                        m(418f + 66f * cos(a).toFloat()), 30f * K, m(392f + 52f * sin(a).toFloat()),
                        m(418f + 66f * cos(b).toFloat()), 30f * K, m(392f + 52f * sin(b).toFloat()),
                        TUBE,
                    )
                }
                Ink.CYAN -> Unit
            }
            return f
        }
    }

    companion object {
        private const val TAG = "MeshmoreXR"

        const val CYAN = 0x00F0FF
        const val MAGENTA = 0xFF2E88
        const val GREEN = 0x00FF9D
        const val WHITE = 0xF0F0F5
        /** Brighter than the film's steel: on additive optics dark is absent. */
        const val STEEL = 0x8FA3B8
        const val PALE = 0xFFDCEEF5.toInt()

        const val LEFT = "MADE WITH"
        const val RIGHT = "IN FUKUOKA"
        const val KANA = "福岡から、愛をこめて"
        const val CAP = 0.026f
        private const val TAG_DROP = 0.055f
        /** Room for the heart between the two halves of the line. */
        private const val HEART_W = CAP * 2.6f

        /** One turn of the cube, then edge-on and away, then the city. */
        const val TURN_S = 4.0f
        const val EXIT_S = 0.6f
        const val RISE_S = 1.3f
        const val TAG_S = TURN_S + EXIT_S + 1.0f
        private const val CITY_YAW = 34f

        private fun ease(v: Float): Float {
            val u = v.coerceIn(0f, 1f)
            return u * u * (3f - 2f * u)
        }

        /** The whole choreography, as a function of time. */
        fun frame(t: Float, still: Boolean): Frame {
            if (still) {
                val city = t >= TURN_S
                return Frame(
                    0f, 0f, if (city) 0f else 1f, if (city) 1f else 0f, CITY_YAW, city,
                )
            }
            val exit = ((t - TURN_S) / EXIT_S).coerceIn(0f, 1f)
            val rise = (t - TURN_S - EXIT_S) / RISE_S
            return Frame(
                yaw = 360f * (t / TURN_S).coerceIn(0f, 1f) + 90f * exit,
                // iotone3d.py's wobble, 0.35 rad.
                pitch = 20f * sin(2.0 * PI * (t / TURN_S).coerceIn(0f, 1f)).toFloat(),
                cube = if (exit >= 1f) 0f else 1f - 0.4f * exit,
                rise = if (rise <= 0f) 0f else ease(rise).coerceAtLeast(0.01f),
                cityYaw = CITY_YAW * ease(rise) + 4f * (t - TAG_S).coerceAtLeast(0f),
                tag = t >= TAG_S,
            )
        }

        private fun halfLine(): Float =
            (Glyphs.width(LEFT, CAP) + HEART_W + Glyphs.width(RIGHT, CAP)) / 2f

        fun tagWords(): Prims.Facets {
            val f = Prims.Facets()
            val h = halfLine()
            f.addTranslated(Glyphs.text(LEFT, CAP), -h + Glyphs.width(LEFT, CAP) / 2f, 0f, 0f)
            f.addTranslated(Glyphs.text(RIGHT, CAP), h - Glyphs.width(RIGHT, CAP) / 2f, 0f, 0f)
            return f
        }

        /** The film's heart, point for point, in the gap [tagWords] leaves. */
        fun tagHeart(): Prims.Facets {
            val p = listOf(
                12f to 6f, 8f to 2f, 4f to 2f, 1f to 5f, 1f to 9f, 12f to 20f,
                23f to 9f, 23f to 5f, 20f to 2f, 16f to 2f,
            )
            val s = CAP * 1.15f / 18f
            val cx = -halfLine() + Glyphs.width(LEFT, CAP) + HEART_W / 2f
            val f = Prims.Facets()
            p.indices.forEach { i ->
                val (ax, ay) = p[i]
                val (bx, by) = p[(i + 1) % p.size]
                f.line(
                    cx + (ax - 12f) * s, CAP / 2f + (11f - ay) * s, 0f,
                    cx + (bx - 12f) * s, CAP / 2f + (11f - by) * s, 0f, CAP * 0.055f,
                )
            }
            return f
        }

        private fun Prims.Facets.line(
            ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, r: Float,
        ) = addTranslated(Prims.spur(ax, ay, az, bx, by, bz, r), 0f, 0f, 0f)

        /** The twelve edges of a box. */
        private fun wireBox(
            x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, r: Float,
        ): Prims.Facets {
            val f = Prims.Facets()
            for (y in listOf(y0, y1)) {
                f.line(x0, y, z0, x1, y, z0, r); f.line(x0, y, z1, x1, y, z1, r)
                f.line(x0, y, z0, x0, y, z1, r); f.line(x1, y, z0, x1, y, z1, r)
            }
            for (x in listOf(x0, x1)) for (z in listOf(z0, z1)) f.line(x, y0, z, x, y1, z, r)
            return f
        }
    }
}
