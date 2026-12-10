package com.mahmoud.englishjourney.data

/** The blocks a session is made of, in the order the learning-science spec sets. */
enum class BlockKind { REVIEW, PRONUNCIATION, NEW_WORDS, PRODUCTION, OWN_WORDS, REWARD }

data class SessionBlock(
    val kind: BlockKind,
    val titleAr: String,
    val hintAr: String,
    val minutes: Int,
    val items: Int
)

/**
 * Composes one session. The rules are the spec's numbers, not preferences:
 * 12 minute cap, 8 new words at most, 20 review items at most, production before the summary,
 * and a second session the same day is review only and capped at 5 minutes.
 */
object SessionComposer {

    const val CAP_MINUTES = 12
    const val TOPUP_MINUTES = 5
    const val MAX_NEW_WORDS = 8
    const val MAX_REVIEW = 20
    const val PRODUCTION_SENTENCES = 3

    fun compose(
        dueCount: Int,
        newWordAllowance: Int,
        secondSessionToday: Boolean = false
    ): List<SessionBlock> {
        val due = dueCount.coerceIn(0, MAX_REVIEW)
        if (secondSessionToday) {
            return listOf(
                SessionBlock(BlockKind.REVIEW, "مراجعة سريعة", "جلسة تانية النهاردة: مراجعة بس", 4, due.coerceAtLeast(1)),
                SessionBlock(BlockKind.REWARD, "النتيجة", "خلصت المراجعة", 1, 0)
            )
        }
        val newWords = newWordAllowance.coerceIn(0, MAX_NEW_WORDS)
        val blocks = mutableListOf<SessionBlock>()
        blocks += SessionBlock(BlockKind.REVIEW, "مراجعة", "الكلمات اللي ميعادها النهاردة", 3, due)
        blocks += SessionBlock(BlockKind.PRONUNCIATION, "نطق", "اسمع وكرر: التطبيق بيقارن الكلام مش بيقيّم النطق", 2, 5)
        if (newWords > 0) {
            blocks += SessionBlock(BlockKind.NEW_WORDS, "كلمات جديدة في جمل", "كلمة جديدة جوّه جملة كاملة", 3, newWords)
        }
        blocks += SessionBlock(BlockKind.PRODUCTION, "قولها بنفسك", "جملة من غير ما تشوف الإنجليزي", 2, PRODUCTION_SENTENCES)
        blocks += SessionBlock(BlockKind.OWN_WORDS, "كلماتك", "سجّل كلمة انت عايزها", 1, 1)
        blocks += SessionBlock(BlockKind.REWARD, "النتيجة", "اللي عملته النهاردة", 1, 0)
        // Trim from the middle if the composed minutes overshoot the cap; production and reward stay.
        var total = blocks.sumOf { it.minutes }
        while (total > CAP_MINUTES) {
            val victim = blocks.firstOrNull { it.kind == BlockKind.PRONUNCIATION && it.minutes > 1 }
                ?: blocks.firstOrNull { it.kind == BlockKind.OWN_WORDS }
                ?: break
            val idx = blocks.indexOf(victim)
            blocks[idx] = if (victim.minutes > 1) victim.copy(minutes = victim.minutes - 1) else {
                blocks.removeAt(idx)
                continue
            }
            total = blocks.sumOf { it.minutes }
        }
        return blocks
    }

    fun totalMinutes(blocks: List<SessionBlock>): Int = blocks.sumOf { it.minutes }
}
