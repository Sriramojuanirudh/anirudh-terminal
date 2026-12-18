package com.anirudh.terminal

import android.content.Context

internal data class LearningStageBadge(
    val id: String,
    val title: String,
    val description: String,
    val firstModule: Int,
    val lastModule: Int
) {
    val moduleIds: Set<String>
        get() = (firstModule..lastModule).map { it.toString().padStart(2, '0') }.toSet()
}

internal data class LearningStageProgress(
    val badge: LearningStageBadge,
    val completedModules: Int,
    val earnedAt: Long?
) {
    val totalModules: Int get() = badge.lastModule - badge.firstModule + 1
    val isEarned: Boolean get() = earnedAt != null
    val progressPercent: Int get() = completedModules * 100 / totalModules
}

/**
 * Awards each stage badge once, only after all five module assessments are passed.
 * Completion IDs and earned timestamps remain in the learner's app-private profile store.
 */
internal class AchievementBadgeStore(context: Context, profileId: String) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "terminal_achievements_$profileId", Context.MODE_PRIVATE
    )

    fun progress(completedModuleIds: Set<String>): List<LearningStageProgress> =
        STAGES.map { badge ->
            val earnedAt = prefs.getLong(key(badge.id), 0L).takeIf { it > 0L }
            LearningStageProgress(
                badge = badge,
                completedModules = badge.moduleIds.count { it in completedModuleIds },
                earnedAt = earnedAt
            )
        }

    fun courseProgress(completedModuleIds: Set<String>): LearningStageProgress {
        val badge = COURSE_COMPLETION
        val earnedAt = prefs.getLong(key(badge.id), 0L).takeIf { it > 0L }
        return LearningStageProgress(
            badge = badge,
            completedModules = badge.moduleIds.count { it in completedModuleIds },
            earnedAt = earnedAt
        )
    }

    /** Returns only badges newly earned by this call. */
    fun sync(completedModuleIds: Set<String>, now: Long = System.currentTimeMillis()): List<LearningStageBadge> {
        val allBadges = STAGES + COURSE_COMPLETION
        val earnedIds = allBadges.filter { prefs.getLong(key(it.id), 0L) > 0L }.map { it.id }.toSet()
        val newlyEarned = AchievementBadgeRules.newlyEarned(completedModuleIds, earnedIds)
        if (newlyEarned.isNotEmpty()) {
            val editor = prefs.edit()
            newlyEarned.forEach { editor.putLong(key(it.id), now) }
            check(editor.commit()) { "Could not save earned achievement badges." }
        }
        return newlyEarned
    }

    private fun key(id: String) = "earned_at_$id"

    companion object {
        val COURSE_COMPLETION = LearningStageBadge(
            "course_complete", "Terminal Master",
            "All 60 modules • Complete developer learning path", 1, 60
        )

        val STAGES = listOf(
            LearningStageBadge("stage_01", "Terminal Starter", "Modules 01–05 • Terminal foundations", 1, 5),
            LearningStageBadge("stage_02", "Shell Navigator", "Modules 06–10 • Shell workflows", 6, 10),
            LearningStageBadge("stage_03", "Safe Operator", "Modules 11–15 • Safe system operations", 11, 15),
            LearningStageBadge("stage_04", "Workflow Engineer", "Modules 16–20 • Reproducible work and Git", 16, 20),
            LearningStageBadge("stage_05", "Code Builder", "Modules 21–25 • Packages, scripting and debugging", 21, 25),
            LearningStageBadge("stage_06", "Systems Explorer", "Modules 26–30 • Networking, testing and CI", 26, 30),
            LearningStageBadge("stage_07", "Android Specialist", "Modules 31–35 • Android and programming foundations", 31, 35),
            LearningStageBadge("stage_08", "Developer", "Modules 36–40 • Data structures and application code", 36, 40),
            LearningStageBadge("stage_09", "Web Creator", "Modules 41–45 • Web and database foundations", 41, 45),
            LearningStageBadge("stage_10", "API Architect", "Modules 46–50 • Data integrity, APIs and security", 46, 50),
            LearningStageBadge("stage_11", "Software Engineer", "Modules 51–55 • Security and engineering practice", 51, 55),
            LearningStageBadge("stage_12", "Cloud & DevOps", "Modules 56–60 • Cloud, delivery and capstone", 56, 60)
        )
    }
}


/** Pure eligibility rules, shared by the store and unit tests. */
internal object AchievementBadgeRules {
    fun newlyEarned(
        completedModuleIds: Set<String>,
        alreadyEarnedBadgeIds: Set<String>
    ): List<LearningStageBadge> =
        (AchievementBadgeStore.STAGES + AchievementBadgeStore.COURSE_COMPLETION).filter { badge ->
            badge.id !in alreadyEarnedBadgeIds &&
                badge.moduleIds.all { it in completedModuleIds }
        }
}
