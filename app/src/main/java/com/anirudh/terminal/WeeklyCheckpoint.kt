package com.anirudh.terminal

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

internal object WeeklyCheckpointEngine {
    const val QUESTION_COUNT = 5

    fun selectModuleIds(
        completedModuleIds: Set<String>,
        availableModuleIds: List<String>,
        weekStartEpochDay: Long,
        limit: Int = QUESTION_COUNT
    ): List<String> {
        if (limit <= 0) return emptyList()
        val eligible = availableModuleIds
            .distinct()
            .filter { it in completedModuleIds }
            .sorted()
            .toMutableList()
        eligible.shuffle(Random(weekStartEpochDay))
        return eligible.take(limit)
    }
}

internal data class WeeklyCheckpointRecord(
    val weekStartEpochDay: Long,
    val score: Int,
    val completedAtMillis: Long
)

internal class WeeklyCheckpointStore(context: Context, profileId: String) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "terminal_learning_$profileId",
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun history(): List<WeeklyCheckpointRecord> {
        val raw = preferences.getString(KEY_HISTORY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            val records = buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val record = WeeklyCheckpointRecord(
                        weekStartEpochDay = item.getLong("weekStartEpochDay"),
                        score = item.getInt("score"),
                        completedAtMillis = item.getLong("completedAtMillis")
                    )
                    if (record.weekStartEpochDay < 0L ||
                        record.score !in 0..WeeklyCheckpointEngine.QUESTION_COUNT ||
                        record.completedAtMillis <= 0L
                    ) {
                        throw IllegalStateException("Invalid weekly checkpoint history record.")
                    }
                    add(record)
                }
            }
            if (records.map { it.weekStartEpochDay }.distinct().size != records.size) {
                throw IllegalStateException("Duplicate weekly checkpoint history records.")
            }
            records.sortedBy { it.weekStartEpochDay }
        } catch (error: Exception) {
            throw IllegalStateException(
                "Weekly checkpoint history is damaged. Existing learning progress was left untouched.",
                error
            )
        }
    }

    @Synchronized
    fun completeWeek(weekStartEpochDay: Long, score: Int): Boolean {
        if (weekStartEpochDay < 0L || score !in 0..WeeklyCheckpointEngine.QUESTION_COUNT) return false
        val existing = history()
        if (existing.any { it.weekStartEpochDay == weekStartEpochDay }) return true

        val updated = (existing + WeeklyCheckpointRecord(
            weekStartEpochDay = weekStartEpochDay,
            score = score,
            completedAtMillis = System.currentTimeMillis()
        )).sortedBy { it.weekStartEpochDay }.takeLast(MAX_HISTORY)
        val array = JSONArray()
        updated.forEach { record ->
            array.put(
                JSONObject()
                    .put("weekStartEpochDay", record.weekStartEpochDay)
                    .put("score", record.score)
                    .put("completedAtMillis", record.completedAtMillis)
            )
        }
        return preferences.edit().putString(KEY_HISTORY, array.toString()).commit()
    }

    private companion object {
        const val KEY_HISTORY = "weekly_checkpoint_history"
        const val MAX_HISTORY = 52
    }
}
