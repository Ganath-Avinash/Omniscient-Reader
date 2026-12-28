package com.omniscientreader.data.progress

enum class MilestoneKind { STREAK, WORDS }

/** A celebration the reader gets once: reaching [threshold] streak days or saved words. */
data class Milestone(val kind: MilestoneKind, val threshold: Int) {
    val id: String get() = "${kind.name.lowercase()}_$threshold"
    val title: String get() = when (kind) {
        MilestoneKind.STREAK -> "$threshold-day streak"
        MilestoneKind.WORDS -> "$threshold words saved"
    }
}

object Milestones {
    val streakDays = listOf(3, 7, 14, 30, 50, 100, 200, 365)
    val wordCounts = listOf(10, 25, 50, 100, 250, 500, 1000)

    val all: List<Milestone> =
        streakDays.map { Milestone(MilestoneKind.STREAK, it) } + wordCounts.map { Milestone(MilestoneKind.WORDS, it) }

    /**
     * The next milestone to celebrate: reached, and not celebrated yet. If several were reached at once (for example
     * after an update) the smallest comes first, so they play one after another instead of being lost.
     */
    fun next(streak: Int, words: Int, seen: Set<String>): Milestone? =
        all.filter { m -> m.id !in seen && when (m.kind) { MilestoneKind.STREAK -> streak >= m.threshold; MilestoneKind.WORDS -> words >= m.threshold } }
            .minWithOrNull(compareBy({ it.threshold }, { it.kind }))
}
