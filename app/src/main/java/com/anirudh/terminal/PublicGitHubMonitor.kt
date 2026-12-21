package com.anirudh.terminal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class PublicGitHubSnapshot(
    val openPullRequests: Int,
    val workflowName: String,
    val workflowStatus: String,
    val workflowConclusion: String?,
    val updatedAt: String?
)

/**
 * Reads public repository metadata only. No token, profile data, project data or
 * learning records are sent. Network access starts only after an explicit UI tap.
 */
object PublicGitHubMonitor {
    private const val API_ROOT = "https://api.github.com/repos/Sriramojuanirudh/anirudh-terminal"

    suspend fun fetch(): PublicGitHubSnapshot = withContext(Dispatchers.IO) {
        val pulls = request("$API_ROOT/pulls?state=open&per_page=100")
        val runs = request("$API_ROOT/actions/runs?per_page=1")
        val workflow = runs.optJSONArray("workflow_runs")?.optJSONObject(0)

        PublicGitHubSnapshot(
            openPullRequests = pulls.length(),
            workflowName = workflow?.optString("name")?.takeIf { it.isNotBlank() } ?: "No workflow found",
            workflowStatus = workflow?.optString("status")?.takeIf { it.isNotBlank() } ?: "unknown",
            workflowConclusion = workflow?.optString("conclusion")?.takeIf { it.isNotBlank() && it != "null" },
            updatedAt = workflow?.optString("updated_at")?.takeIf { it.isNotBlank() && it != "null" }
        )
    }

    private fun request(url: String): JSONObjectOrArray {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "Anirudh-Terminal-Android")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("GitHub returned HTTP $code. Public API rate limits or connectivity may apply.")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return if (body.trimStart().startsWith("[")) {
                JSONObjectOrArray(arrayLength = org.json.JSONArray(body).length())
            } else {
                val json = JSONObject(body)
                val runs = json.optJSONArray("workflow_runs")
                JSONObjectOrArray(json = json, workflowRuns = runs)
            }
        } finally {
            connection.disconnect()
        }
    }

    private data class JSONObjectOrArray(
        val arrayLength: Int = 0,
        val json: JSONObject = JSONObject(),
        val workflowRuns: org.json.JSONArray? = null
    ) {
        fun length(): Int = arrayLength
        fun optJSONArray(name: String): org.json.JSONArray? =
            if (name == "workflow_runs") workflowRuns ?: json.optJSONArray(name) else json.optJSONArray(name)
    }
}
