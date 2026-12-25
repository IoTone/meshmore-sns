// Copyright (c) 2026 IoTone, Inc.
// SPDX-License-Identifier: MIT
package com.iotj.meshmore.xr.spatial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MakersMarkTest {

    private fun reach(f: Prims.Facets, axis: Int): Float =
        (0 until f.vertexCount).maxOf { abs(f.pos[it * 3 + axis]) }

    @Test fun theGlyphStaysInsideItsCube() {
        for (f in listOf(MakersMark.Lattice.glyph(), MakersMark.Lattice.nodes())) {
            for (axis in 0..2) assertTrue(reach(f, axis) < MakersMark.Lattice.HALF)
        }
    }

    @Test fun theCityStandsOnItsOwnStreets() {
        for (ink in MakersMark.City.Ink.entries) {
            val f = MakersMark.City.wire(ink)
            assertTrue("$ink draws nothing", f.vertexCount > 0)
            assertTrue(reach(f, 0) <= MakersMark.City.SIZE / 2f)
            assertTrue(reach(f, 2) <= MakersMark.City.SIZE / 2f)
        }
    }

    @Test fun theDomeRoofLiesFlat() {
        val f = MakersMark.City.wire(MakersMark.City.Ink.GREEN)
        val k = MakersMark.City.SIZE / 560f
        // Everything green over the dome's footprint, clear of ACROS.
        val top = (0 until f.vertexCount).filter { f.pos[it * 3] > 60f * k }
            .maxOf { f.pos[it * 3 + 1] }
        assertEquals(30f * k, top, 0.003f)
    }

    @Test fun theTaglineIsDrawableInTheStrokeFont() {
        (MakersMark.LEFT + MakersMark.RIGHT).filter { it != ' ' }.forEach {
            assertTrue("$it would draw as tofu", Glyphs.has(it))
        }
    }

    @Test fun startsAsTheCubeFacingTheWearerAndEndsAsTheCity() {
        val first = MakersMark.frame(0f, still = false)
        assertEquals(0f, first.yaw, 0f)
        assertEquals(1f, first.cube, 0f)
        assertEquals(0f, first.rise, 0f)
        assertFalse(first.tag)
        val last = MakersMark.frame(8f, still = false)
        assertEquals(0f, last.cube, 0f)
        assertEquals(1f, last.rise, 0f)
        assertTrue(last.tag)
    }

    @Test fun reduceMotionNeverTurnsAnything() {
        val yaws = (0..100).map { MakersMark.frame(it * 0.1f, still = true) }
        assertEquals(setOf(0f), yaws.map { it.yaw }.toSet())
        assertEquals(1, yaws.map { it.cityYaw }.toSet().size)
    }
}
