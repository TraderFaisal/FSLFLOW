package com.faisal.voiceflow

import org.junit.Assert.assertEquals
import org.junit.Test

class TextMergeTest {
    @Test fun appendsWhenCursorUnknown() = assertEquals("hi there" to 8, mergeText("hi", "there", -1, -1))
    @Test fun insertsAtCursor() = assertEquals("a b c" to 3, mergeText("a c", "b", 2, 2))
    @Test fun replacesSelection() = assertEquals("new" to 3, mergeText("old", "new", 0, 3))
}
