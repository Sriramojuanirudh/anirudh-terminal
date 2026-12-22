package com.anirudh.terminal.enterprise

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

/** App-private local prototype storage, not encrypted tenant storage or production authorization. */
class EnterpriseWorkspaceStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "enterprise_studio_demo_workspaces", Context.MODE_PRIVATE
    )
    private val mutex = Mutex()

    suspend fun list(): List<EnterpriseWorkspace> = mutex.withLock {
        withContext(Dispatchers.IO) { readUnsafe() }
    }

    suspend fun create(
        draft: EnterpriseWorkspaceDraft,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): EnterpriseWorkspace = mutex.withLock {
        withContext(Dispatchers.IO) {
            validateDraft(draft)
            val existing = readUnsafe()
            require(existing.size < MAX_WORKSPACES) {
                "This demo supports up to $MAX_WORKSPACES local workspaces."
            }
            require(existing.none { it.name.equals(draft.name.trim(), ignoreCase = true) }) {
                "A workspace with this name already exists."
            }
            val workspace = EnterpriseWorkspace(
                id = UUID.randomUUID().toString(), name = draft.name.trim(),
                industry = draft.industry, description = draft.description.trim(),
                requirements = draft.requirements.sortedBy { it.ordinal },
                createdAtEpochMillis = nowEpochMillis
            )
            persistUnsafe(existing.toMutableList().apply { add(0, workspace) })
            workspace
        }
    }

    suspend fun update(id: String, draft: EnterpriseWorkspaceDraft): EnterpriseWorkspace? = mutex.withLock {
        withContext(Dispatchers.IO) {
            validateDraft(draft)
            val existing = readUnsafe()
            val index = existing.indexOfFirst { it.id == id }
            if (index < 0) return@withContext null
            require(existing.none {
                it.id != id && it.name.equals(draft.name.trim(), ignoreCase = true)
            }) { "A workspace with this name already exists." }
            val previous = existing[index]
            val updated = previous.copy(
                name = draft.name.trim(), industry = draft.industry,
                description = draft.description.trim(),
                requirements = draft.requirements.sortedBy { it.ordinal }
            )
            persistUnsafe(existing.toMutableList().apply { set(index, updated) })
            updated
        }
    }

    suspend fun delete(id: String): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = readUnsafe()
            if (existing.none { it.id == id }) return@withContext false
            persistUnsafe(existing.filterNot { it.id == id })
            true
        }
    }

    private fun validateDraft(draft: EnterpriseWorkspaceDraft) {
        val error = EnterpriseWorkspaceValidator.validate(draft)
        require(error == null) { error ?: "Invalid workspace." }
    }

    private fun readUnsafe(): List<EnterpriseWorkspace> {
        val raw = preferences.getString(KEY_WORKSPACES, null) ?: return emptyList()
        return try {
            val array = if (raw.trimStart().startsWith("[")) {
                JSONArray(raw) // Backward-compatible read of the original prototype format.
            } else {
                val root = JSONObject(raw)
                val version = root.optInt("schemaVersion", 1)
                check(version <= SCHEMA_VERSION) { "Workspace data was created by a newer app version." }
                root.optJSONArray("workspaces")
                    ?: throw IllegalStateException("Workspace data is missing its workspace list.")
            }
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val industryName = item.getString("industry")
                    val industry = EnterpriseIndustry.entries.firstOrNull { it.name == industryName }
                        ?: throw IllegalStateException("Workspace contains an unknown industry.")
                    val requirementsArray = item.optJSONArray("requirements")
                        ?: throw IllegalStateException("Workspace requirements are missing.")
                    val requirements = buildList {
                        for (position in 0 until requirementsArray.length()) {
                            val capabilityName = requirementsArray.getString(position)
                            val capability = EnterpriseCapability.entries.firstOrNull { it.name == capabilityName }
                                ?: throw IllegalStateException("Workspace contains an unknown requirement.")
                            add(capability)
                        }
                    }
                    add(EnterpriseWorkspace(
                        id = item.getString("id"), name = item.getString("name"),
                        industry = industry, description = item.optString("description"),
                        requirements = requirements, createdAtEpochMillis = item.optLong("createdAt"),
                        isSampleData = item.optBoolean("isSampleData", false)
                    ))
                }
            }
        } catch (error: Exception) {
            throw IllegalStateException(
                "Could not read local demo workspaces. Your saved data was left untouched.", error
            )
        }
    }

    private fun persistUnsafe(workspaces: List<EnterpriseWorkspace>) {
        val array = JSONArray()
        workspaces.forEach { workspace ->
            val requirements = JSONArray().apply { workspace.requirements.forEach { put(it.name) } }
            array.put(JSONObject()
                .put("id", workspace.id).put("name", workspace.name)
                .put("industry", workspace.industry.name).put("description", workspace.description)
                .put("requirements", requirements).put("createdAt", workspace.createdAtEpochMillis)
                .put("isSampleData", workspace.isSampleData))
        }
        val envelope = JSONObject().put("schemaVersion", SCHEMA_VERSION).put("workspaces", array)
        preferences.edit().putString(KEY_WORKSPACES, envelope.toString()).apply()
    }

    private companion object {
        const val KEY_WORKSPACES = "items"
        const val SCHEMA_VERSION = 1
        const val MAX_WORKSPACES = 20
    }
}
