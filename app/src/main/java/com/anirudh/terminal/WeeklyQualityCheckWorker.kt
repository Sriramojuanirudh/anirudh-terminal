package com.anirudh.terminal

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Reads only public GitHub Actions metadata. It never sends learner data or profile identifiers.
 * WorkManager runs this check periodically; Android may defer it under battery/background limits.
 */
internal class WeeklyQualityCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val androidCi = latestRun("android-ci.yml")
            val shellCi = latestRun("android-shell-validation.yml")
            val summary = listOf(
                "Android build and unit tests: ${androidCi.conclusionLabel()}",
                "Android emulator shell tests: ${shellCi.conclusionLabel()}"
            ).joinToString("\n")
            val newestRunId = maxOf(androidCi.id, shellCi.id)
            val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val previousRunId = prefs.getLong(KEY_LAST_RUN_ID, 0L)

            if (newestRunId > previousRunId) {
                val saved = prefs.edit().putLong(KEY_LAST_RUN_ID, newestRunId).commit()
                if (!saved) return@withContext Result.retry()
                TerminalNotifications.show(
                    applicationContext,
                    TerminalNotifications.CHANNEL_UPDATES,
                    NOTIFICATION_ID,
                    "ANIRUDH TERMINAL weekly quality report",
                    summary
                )
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun latestRun(workflowFile: String): WorkflowResult {
        val endpoint = "https://api.github.com/repos/Sriramojuanirudh/anirudh-terminal/actions/workflows/$workflowFile/runs?per_page=1"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "ANIRUDH-TERMINAL-Weekly-QA")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("GitHub API returned HTTP $status")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val runs = JSONObject(body).getJSONArray("workflow_runs")
            if (runs.length() == 0) return WorkflowResult(0L, "No completed run found")
            val run = runs.getJSONObject(0)
            val runStatus = run.optString("status", "unknown")
            val conclusion = run.optString("conclusion", "")
            val label = if (runStatus == "completed") {
                when (conclusion) {
                    "success" -> "PASSED"
                    "failure" -> "FAILED"
                    "cancelled" -> "CANCELLED"
                    else -> conclusion.uppercase().ifBlank { "UNKNOWN" }
                }
            } else {
                "IN PROGRESS"
            }
            return WorkflowResult(run.optLong("id", 0L), label)
        } finally {
            connection.disconnect()
        }
    }

    private data class WorkflowResult(val id: Long, val conclusionLabel: String)
    private fun WorkflowResult.conclusionLabel() = conclusionLabel

    companion object {
        const val UNIQUE_WORK_NAME = "anirudh_terminal_weekly_quality_check"
        private const val PREFS = "terminal_quality_monitor"
        private const val KEY_LAST_RUN_ID = "last_notified_run_id"
        private const val NOTIFICATION_ID = 81060
    }
}
