package com.courtpulse.app.core

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BookingCodeGeneratorTest {

    /** Returns the given values in order from nextInt(from, until) and records the range asked for. */
    private class SequenceRandom(vararg values: Int) : Random() {
        private val queue = ArrayDeque(values.toList())
        var lastFrom: Int? = null
        var lastUntil: Int? = null

        override fun nextBits(bitCount: Int): Int = error("not used")

        override fun nextInt(from: Int, until: Int): Int {
            lastFrom = from
            lastUntil = until
            return queue.removeFirst()
        }
    }

    @Test
    fun padsSmallNumbersToSixDigits() = runTest {
        val code = BookingCodeGenerator(SequenceRandom(42)).generate { false }
        assertEquals("000042", code)
    }

    @Test
    fun requestsFullSixDigitRange() = runTest {
        val random = SequenceRandom(123456)
        BookingCodeGenerator(random).generate { false }
        assertEquals(0, random.lastFrom)
        assertEquals(1_000_000, random.lastUntil)
    }

    @Test
    fun skipsCodesThatAlreadyExist() = runTest {
        val taken = setOf("111111", "222222")
        val checked = mutableListOf<String>()
        val code = BookingCodeGenerator(SequenceRandom(111111, 222222, 333333)).generate {
            checked += it
            it in taken
        }
        assertEquals("333333", code)
        assertEquals(listOf("111111", "222222", "333333"), checked)
    }

    @Test
    fun defaultRandomAlwaysProducesSixDigits() = runTest {
        val generator = BookingCodeGenerator()
        val sixDigits = Regex("\\d{6}")
        repeat(500) {
            val code = generator.generate { false }
            assertTrue("bad code: $code", sixDigits.matches(code))
        }
    }

    @Test
    fun sameSeedGivesSameCode() = runTest {
        val a = BookingCodeGenerator(Random(7)).generate { false }
        val b = BookingCodeGenerator(Random(7)).generate { false }
        assertEquals(a, b)
    }
}
