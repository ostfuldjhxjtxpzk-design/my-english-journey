package com.mahmoud.englishjourney.data

/**
 * The learning path: stages, the units inside them, and which lesson nodes are open.
 *
 * Rules, all from his brief and his later correction:
 * - The next node opens by finishing the node before it. Never by a calendar date.
 * - A finished node stays open, so anything can be redone for review.
 * - A new stage opens when every lesson bundled in the previous stage is finished.
 * - Nothing caps the path at 45: whatever packs are bundled become nodes, in order.
 */
data class StageInfo(
    val index: Int,
    val titleAr: String,
    val fromDay: Int,
    val toDay: Int
)

data class PathNode(
    val day: Int,
    val titleAr: String,
    val stage: Int,
    val unitIndex: Int,
    val completed: Boolean,
    val unlocked: Boolean
) {
    val state: NodeState
        get() = when {
            completed -> NodeState.DONE
            unlocked -> NodeState.OPEN
            else -> NodeState.LOCKED
        }
}

enum class NodeState { DONE, OPEN, LOCKED }

data class PathUnit(val index: Int, val titleAr: String, val nodes: List<PathNode>)

data class PathStage(val info: StageInfo, val units: List<PathUnit>) {
    val nodes: List<PathNode> get() = units.flatMap { it.nodes }
    val doneCount: Int get() = nodes.count { it.completed }
    val totalCount: Int get() = nodes.size
    val isComplete: Boolean get() = totalCount > 0 && doneCount == totalCount
    val isOpen: Boolean get() = nodes.any { it.unlocked || it.completed }
}

object PathBuilder {

    /** Lessons per unit. Kept small so a unit is a week of short sessions, not a wall. */
    const val LESSONS_PER_UNIT = 5

    val STAGE_TITLES: List<String> = listOf(
        "أساسيات اللغة",
        "بناء الجملة",
        "الحياة اليومية",
        "توسيع المحادثة",
        "مواقف الحياة الحقيقية",
        "التحدث بثقة"
    )

    /**
     * Canonical stage boundaries. Days 1-45 are the six stages he specified; anything past
     * 45 continues in further stages of the same length instead of ending the path.
     */
    fun stageForDay(day: Int): StageInfo {
        if (day <= 0) return StageInfo(1, STAGE_TITLES.first(), 1, 7)
        val fixed = listOf(1 to 7, 8 to 14, 15 to 21, 22 to 28, 29 to 35, 36 to 45)
        fixed.forEachIndexed { i, (from, to) ->
            if (day in from..to) {
                return StageInfo(i + 1, STAGE_TITLES[i], from, to)
            }
        }
        // Past the written course: keep going in stages of 15 days.
        val extra = (day - 46) / 15
        val from = 46 + extra * 15
        return StageInfo(7 + extra, "مرحلة متقدمة ${7 + extra}", from, from + 14)
    }

    fun build(lessons: List<DayLesson>, completedDays: Set<Int>): List<PathStage> {
        val ordered = lessons.sortedBy { it.day }
        val nodes = mutableListOf<PathNode>()
        var previousDone = true
        var unitCounter = 0
        var lastStage = -1
        var unitIndexInStage = 0

        for ((i, lesson) in ordered.withIndex()) {
            val info = stageForDay(lesson.day)
            if (info.index != lastStage) {
                lastStage = info.index
                unitIndexInStage = 0
            }
            if (i % LESSONS_PER_UNIT == 0) unitCounter++
            val unitIndex = unitIndexInStage / LESSONS_PER_UNIT
            unitIndexInStage++

            val done = completedDays.contains(lesson.day)
            val unlocked = done || previousDone
            nodes += PathNode(
                day = lesson.day,
                titleAr = lesson.titleAr,
                stage = info.index,
                unitIndex = unitIndex,
                completed = done,
                unlocked = unlocked
            )
            previousDone = done
        }

        // Group by stage, then by unit inside the stage, keeping order.
        return nodes.groupBy { it.stage }.toSortedMap().map { (stageIndex, stageNodes) ->
            val info = stageForDay(stageNodes.first().day)
            val units = stageNodes.groupBy { it.unitIndex }.toSortedMap().map { (u, unitNodes) ->
                PathUnit(
                    index = u,
                    titleAr = "وحدة ${u + 1} · " + unitNodes.first().titleAr,
                    nodes = unitNodes
                )
            }
            PathStage(info, units)
        }
    }

    /** The node the learner should do now: the first open, unfinished one. */
    fun nextNode(stages: List<PathStage>): PathNode? =
        stages.flatMap { it.nodes }.firstOrNull { it.state == NodeState.OPEN && !it.completed }

    fun totalDone(stages: List<PathStage>): Int = stages.sumOf { it.doneCount }

    fun totalNodes(stages: List<PathStage>): Int = stages.sumOf { it.totalCount }

    /** True when every bundled lesson is finished: the path continues, it does not end. */
    fun allBundledDone(stages: List<PathStage>): Boolean {
        val all = stages.flatMap { it.nodes }
        return all.isNotEmpty() && all.all { it.completed }
    }
}
