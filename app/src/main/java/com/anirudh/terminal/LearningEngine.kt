package com.anirudh.terminal

private const val MIN_MASTERY_ATTEMPTS = 5
private const val MASTERY_THRESHOLD = 80
private const val REMEDIATION_THRESHOLD = 60

/**
 * Pure, deterministic learning-domain logic. It has no Android or Compose dependencies,
 * so recommendation and mastery rules can be tested independently of the UI.
 */
internal data class LearningModuleSnapshot(
    val id: String,
    val title: String,
    val order: Int,
    val completed: Boolean,
    val attempts: Int,
    val correctAnswers: Int,
    val correctStreak: Int,
    val nextReviewAt: Long
) {
    init {
        require(id.isNotBlank()) { "Module id must not be blank." }
        require(attempts >= 0) { "Attempts cannot be negative." }
        require(correctAnswers in 0..attempts) { "Correct answers must be within attempt count." }
        require(correctStreak >= 0) { "Correct streak cannot be negative." }
    }

    /** Smoothed posterior mean with a neutral Beta(1,1) prior. */
    val masteryPercent: Int?
        get() = if (attempts == 0) null else ((correctAnswers + 1) * 100) / (attempts + 2)

    val masteryLabel: String
        get() {
            val mastery = masteryPercent
            return when {
                attempts < MIN_MASTERY_ATTEMPTS -> "BUILDING EVIDENCE"
                mastery != null && mastery >= MASTERY_THRESHOLD && correctStreak >= 2 -> "MASTERED"
                mastery != null && mastery < REMEDIATION_THRESHOLD -> "NEEDS PRACTICE"
                else -> "DEVELOPING"
            }
        }
}

internal enum class RecommendationKind {
    REVIEW_DUE,
    REMEDIATION,
    NEXT_MODULE,
    CONSOLIDATION
}

internal data class LearningRecommendation(
    val moduleId: String,
    val kind: RecommendationKind,
    val reason: String
)

/**
 * Selection order is explicit and stable:
 * 1. Due spaced reviews (oldest due first).
 * 2. Weak demonstrated areas with enough evidence.
 * 3. First incomplete module.
 * 4. Weakest module for consolidation after course completion.
 */
internal object LearningEngine {

    fun recommend(
        modules: List<LearningModuleSnapshot>,
        now: Long
    ): LearningRecommendation? {
        if (modules.isEmpty()) return null

        val due = modules.asSequence()
            .filter { it.attempts > 0 && it.nextReviewAt <= now }
            .sortedWith(compareBy<LearningModuleSnapshot> { it.nextReviewAt }.thenBy { it.order })
            .firstOrNull()
        if (due != null) {
            return LearningRecommendation(
                due.id,
                RecommendationKind.REVIEW_DUE,
                "A scheduled review is due. Revisit this module before moving on."
            )
        }

        // Remediation interrupts forward progress only while the learner still
        // has unfinished modules. Once the curriculum is complete, the final
        // consolidation phase handles weak areas instead.
        val hasIncompleteModules = modules.any { !it.completed }
        val weak = if (hasIncompleteModules) modules.asSequence()
            .filter {
                it.attempts >= MIN_MASTERY_ATTEMPTS &&
                    (it.masteryPercent ?: 100) < REMEDIATION_THRESHOLD
            }
            .sortedWith(compareBy<LearningModuleSnapshot> { it.masteryPercent ?: 100 }.thenBy { it.order })
            .firstOrNull() else null
        if (weak != null) {
            return LearningRecommendation(
                weak.id,
                RecommendationKind.REMEDIATION,
                "Recent answers show a weak area. Practise this module again."
            )
        }

        val next = modules.asSequence()
            .filterNot { it.completed }
            .minByOrNull { it.order }
        if (next != null) {
            return LearningRecommendation(
                next.id,
                RecommendationKind.NEXT_MODULE,
                "Continue with the next incomplete module in the learning path."
            )
        }

        val consolidate = modules.asSequence()
            .minWithOrNull(
                compareBy<LearningModuleSnapshot> { it.masteryPercent ?: 0 }
                    .thenBy { it.order }
            ) ?: return null
        return LearningRecommendation(
            consolidate.id,
            RecommendationKind.CONSOLIDATION,
            "All modules are complete. Revisit the area with the least assessment evidence."
        )
    }

}
