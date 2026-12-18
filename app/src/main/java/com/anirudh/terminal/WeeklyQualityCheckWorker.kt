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
            val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val previousAndroidRun = prefs.getLong(KEY_ANDROID_RUN_ID, 0L)
            val previousShellRun = prefs.getLong(KEY_SHELL_RUN_ID, 0L)
            val hasNewResult = androidCi.id > previousAndroidRun || shellCi.id > previousShellRun

            if (hasNewResult && TerminalNotifications.hasPermission(applicationContext)) {
                val saved = prefs.edit()
                    .putLong(KEY_ANDROID_RUN_ID, maxOf(previousAndroidRun, androidCi.id))
                    .putLong(KEY_SHELL_RUN_ID, maxOf(previousShellRun, shellCi.id))
                    .commit()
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
        val endpoint = "https://api.github.com/repos/Sriramojuanirudh/anirudh-terminal/actions/workflows/$workflowFile/runs?per_page=10"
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
            for (index in 0 until runs.length()) {
                val run = runs.getJSONObject(index)
                if (run.optString("status") != "completed") continue
                val label = when (run.optString("conclusion")) {
                    "success" -> "PASSED"
                    "failure" -> "FAILED"
                    "cancelled" -> "CANCELLED"
                    else -> run.optString("conclusion").uppercase().ifBlank { "UNKNOWN" }
                }
                return WorkflowResult(run.optLong("id", 0L), label)
            }
            return WorkflowResult(0L, "No completed run found")
        } finally {
            connection.disconnect()
        }
    }

    private data class WorkflowResult(val id: Long, val conclusionLabel: String)
    private fun WorkflowResult.conclusionLabel() = conclusionLabel

    companion object {
        const val UNIQUE_WORK_NAME = "anirudh_terminal_weekly_quality_check"
        private const val PREFS = "terminal_quality_monitor"
        private const val KEY_ANDROID_RUN_ID = "last_notified_android_run_id"
        private const val KEY_SHELL_RUN_ID = "last_notified_shell_run_id"
        private const val NOTIFICATION_ID = 81060
    }
}
