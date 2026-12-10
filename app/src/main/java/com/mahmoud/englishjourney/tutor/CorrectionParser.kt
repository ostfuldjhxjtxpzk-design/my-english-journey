package com.mahmoud.englishjourney.tutor

/** A correction the tutor emitted in the agreed block format. */
data class Correction(val wrong: String, val right: String, val whyAr: String)

object CorrectionParser {

    /** Pulls the first correction block out of a reply. Returns null when the tutor sent none. */
    fun parse(reply: String): Correction? {
        val start = reply.indexOf(TutorPrompts.CORRECTION_START)
        if (start < 0) return null
        val end = reply.indexOf(TutorPrompts.CORRECTION_END, start)
        val block = if (end < 0) {
            reply.substring(start + TutorPrompts.CORRECTION_START.length)
        } else {
            reply.substring(start + TutorPrompts.CORRECTION_START.length, end)
        }
        var wrong = ""
        var right = ""
        val why = StringBuilder()
        block.lines().forEach { raw ->
            val line = raw.trim()
            when {
                line.startsWith("wrong:", true) -> wrong = line.substringAfter(':').trim()
                line.startsWith("right:", true) -> right = line.substringAfter(':').trim()
                line.startsWith("why_ar:", true) -> why.append(line.substringAfter(':').trim())
                why.isNotEmpty() && line.isNotEmpty() -> why.append(' ').append(line)
            }
        }
        if (right.isBlank()) return null
        return Correction(wrong = wrong, right = right, whyAr = why.toString().trim())
    }

    /** The chat bubble text: the correction block is shown as a card, not as raw markers. */
    fun stripBlock(reply: String): String {
        val start = reply.indexOf(TutorPrompts.CORRECTION_START)
        if (start < 0) return reply.trim()
        val end = reply.indexOf(TutorPrompts.CORRECTION_END, start)
        val tail = if (end < 0) "" else reply.substring(end + TutorPrompts.CORRECTION_END.length)
        return (reply.substring(0, start) + tail).replace(Regex("\n{3,}"), "\n\n").trim()
    }
}
