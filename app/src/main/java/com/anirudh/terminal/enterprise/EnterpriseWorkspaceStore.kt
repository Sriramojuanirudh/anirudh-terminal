package com.anirudh.terminal.enterprise

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** App-private local prototype storage. Not encrypted tenant storage or production authorization. */
class EnterpriseWorkspaceStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "enterprise_studio_demo_workspaces", Context.MODE_PRIVATE
    )

    fun list(): List<EnterpriseWorkspace> {
        val raw = preferences.getString(KEY_WORKSPACES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val industry = EnterpriseIndustry.entries.firstOrNull { it.name == item.optString("industry") }
                        ?: EnterpriseIndustry.OTHER
                    val requirements = buildList {
                        val values = item.optJSONArray("requirements") ?: JSONArray()
                        for (position in 0 until values.length()) {
                            EnterpriseCapability.entries.firstOrNull { it.name == values.optString(position) }?.let(::add)
                        }
                    }
                    add(EnterpriseWorkspace(
                        id = item.optString("id"), name = item.optString("name"), industry = industry,
                        description = item.optString("description"), requirements = requirements,
                        createdAtEpochMillis = item.optLong("createdAt"),
                        isSampleData = item.optBoolean("isSampleData", false)
                    ))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun create(draft: EnterpriseWorkspaceDraft, nowEpochMillis: Long = System.currentTimeMillis()): EnterpriseWorkspace {
        val error = EnterpriseWorkspaceValidator.validate(draft)
        require(error == null) { error ?: "Invalid workspace." }
        val workspace = EnterpriseWorkspace(
            id = UUID.randomUUID().toString(), name = draft.name.trim(), industry = draft.industry,
            description = draft.description.trim(), requirements = draft.requirements.sortedBy { it.ordinal },
            createdAtEpochMillis = nowEpochMillis
        )
        persist(list().toMutableList().apply { add(0, workspace) })
        return workspace
    }

    fun delete(id: String): Boolean {
        val existing = list()
        if (existing.none { it.id == id }) return false
        return persist(existing.filterNot { it.id == id })
    }

    private fun persist(workspaces: List<EnterpriseWorkspace>): Boolean {
        val array = JSONArray()
        workspaces.forEach { item ->
            val requirements = JSONArray().apply { item.requirements.forEach { put(it.name) } }
            array.put(JSONObject()
                .put("id", item.id).put("name", item.name).put("industry", item.industry.name)
                .put("description", item.description).put("requirements", requirements)
                .put("createdAt", item.createdAtEpochMillis).put("isSampleData", item.isSampleData))
        }
        return preferences.edit().putString(KEY_WORKSPACES, array.toString()).commit()
    }

    private companion object { const val KEY_WORKSPACES = "items" }
}
