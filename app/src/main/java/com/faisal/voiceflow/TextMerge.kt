package com.faisal.voiceflow

/** Inserts spoken text at the cursor (or over the selection). Returns new text and cursor. */
fun mergeText(current: String, spoken: String, start: Int, end: Int): Pair<String, Int> {
    val valid = start in 0..current.length && end in 0..current.length
    val a = if (valid) minOf(start, end) else current.length
    val b = if (valid) maxOf(start, end) else current.length
    val before = current.substring(0, a)
    val gap = if (before.isEmpty() || before.last().isWhitespace()) "" else " "
    val head = before + gap + spoken
    val tail = current.substring(b)
    val after = if (tail.isEmpty() || tail.first().isWhitespace()) "" else " "
    return head + after + tail to head.length
}
