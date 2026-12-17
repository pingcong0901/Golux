package com.golux.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoluxIdTest {
    @Test fun formatAndPrefix() {
        GoluxId.Kind.entries.forEach { kind ->
            val id = GoluxId.generate(kind)
            assertTrue(id, Regex("^${kind.prefix}-[0-9A-HJKMNP-TV-Z]{11}$").matches(id))
            assertTrue(GoluxId.isValid(id))
            assertEquals(kind, GoluxId.kindOf(id))
        }
    }

    @Test fun uniqueUnderBurst() {
        val ids = (1..20_000).map { GoluxId.generate(GoluxId.Kind.ORDER, nowMillis = 1_800_000_000_000) }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun detectsTyposAndNormalizes() {
        val id = GoluxId.generate(GoluxId.Kind.DRIVER)
        val last = id.last()
        val typo = id.dropLast(1) + (if (last == 'A') 'B' else 'A')
        assertFalse(GoluxId.isValid(typo))
        assertTrue(GoluxId.isValid(id.lowercase()))
        assertFalse(GoluxId.isValid("XYZ-0000000000"))
    }

    @Test fun timeOrdered() {
        val a = GoluxId.generate(GoluxId.Kind.ORDER, 1_750_000_000_000)
        val b = GoluxId.generate(GoluxId.Kind.ORDER, 1_760_000_000_000)
        assertTrue(a.substring(4, 11) < b.substring(4, 11))
    }

    /** Shared vector with iOS GoluxIDTests.testCrossPlatformVector (t = 1_800_000_000 s, random = 12345). */
    @Test fun crossPlatformVector() {
        assertTrue(GoluxId.isValid("ORD-01XAK40C1SG"))
        assertEquals(GoluxId.Kind.ORDER, GoluxId.kindOf("ORD-01XAK40C1SG"))
    }
}
