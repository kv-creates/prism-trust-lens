package com.prism.quicklens.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaVerdictTest {

    @Test
    fun aiSignalUsesHumanReadableBands() {
        assertEquals(MediaVerdict.Signal.LIKELY, MediaVerdict.classify(0.80f))
        assertEquals(MediaVerdict.Signal.MIXED, MediaVerdict.classify(0.50f))
        assertEquals(MediaVerdict.Signal.NOT_LIKELY, MediaVerdict.classify(0.10f))
        assertEquals(MediaVerdict.Signal.NOT_FOUND, MediaVerdict.classify(Float.NaN))
    }

    @Test
    fun aggregateUsesMedianAndIgnoresInvalidValues() {
        assertEquals(0.5f, MediaVerdict.aggregate(listOf(0.1f, 0.5f, 0.9f))!!)
        assertNull(MediaVerdict.aggregate(listOf(Float.NaN, Float.POSITIVE_INFINITY)))
    }

    @Test
    fun mixedSignalsDoNotTurnIntoAFalseCertainVerdict() {
        assertEquals(
            "We found a few unusual signs. Take another look before sharing.",
            MediaVerdict.overall(listOf(0.50f), emptyList())
        )
    }
}
