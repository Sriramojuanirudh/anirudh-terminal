package com.anirudh.terminal.enterprise

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Local demo configuration only. This is not tenant authorization or encrypted production storage. */
class EnterpriseModuleConfigurationStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "enterprise_studio_demo_module_config", Context.MODE_PRIVATE
    )
    private val mutex = Mutex()

    suspend fun load(workspace: EnterpriseWorkspace): Set<EnterpriseModuleId> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val available = EnterpriseModuleCatalog.forWorkspace(workspace).map { it.id }.toSet()
            val raw = preferences.getString(workspace.id, null) ?: return@withContext available
            try {
                val stored = JSONArray(raw)
                buildSet {
                    for (index in 0 until stored.length()) {
                        val name = stored.getString(index)
                        val id = EnterpriseModuleId.entries.firstOrNull { it.name == name }
                            ?: throw IllegalStateException("Saved module configuration contains an unknown module.")
                        require(id in available) { "Saved configuration references a module not selected for this workspace." }
                        add(id)
                    }
                }
            } catch (error: Exception) {
                throw IllegalStateException(
                    "Could not read this workspace's module configuration. Saved data was left untouched.", error
                )
            }
        }
    }

    suspend fun save(
        workspace: EnterpriseWorkspace,
        enabledModules: Set<EnterpriseModuleId>
    ): Set<EnterpriseModuleId> = mutex.withLock {
        withContext(Dispatchers.IO) {
            require(workspace.id.isNotBlank()) { "A valid workspace is required." }
            val available = EnterpriseModuleCatalog.forWorkspace(workspace).map { it.id }.toSet()
            require(enabledModules.all { it in available }) {
                "A module is not available for this workspace's selected requirements."
            }
            val json = JSONArray().apply {
                enabledModules.sortedBy { it.ordinal }.forEach { put(it.name) }
            }
            check(preferences.edit().putString(workspace.id, json.toString()).commit()) {
                "Could not save the module configuration on this device."
            }
            enabledModules.toSet()
        }
    }
}
