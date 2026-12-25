package com.faisal.voiceflow

/** Inserts dictated text at the cursor (or replaces the selected range). */
fun mergeText(current: String, spoken: String, start: Int, end: Int): Pair<String, Int> {
    val valid = start in 0..current.length && end in 0..current.length
    val a = if (valid) minOf(start, end) else current.length
    val b = if (valid) maxOf(start, end) else current.length
    val before = current.substring(0, a)
    val after = current.substring(b)
    val leftSpace = before.isNotEmpty() && !before.last().isWhitespace() && spoken.isNotEmpty()
    val rightSpace = after.isNotEmpty() && !after.first().isWhitespace() && spoken.isNotEmpty()
    val inserted = buildString {
        append(before)
        if (leftSpace) append(' ')
        append(spoken)
        if (rightSpace) append(' ')
        append(after)
    }
    val cursor = before.length + (if (leftSpace) 1 else 0) + spoken.length
    return inserted to cursor
}
