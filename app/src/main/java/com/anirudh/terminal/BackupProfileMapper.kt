package com.anirudh.terminal

import java.io.IOException

internal object BackupProfileMapper {
    private val profilePrefixes = listOf(
        "terminal_learning_",
        "terminal_assessment_",
        "terminal_achievements_",
        "terminal_practice_"
    )

    fun collectProfileIds(preferenceNames: Set<String>): Set<String> =
        preferenceNames.mapNotNull { name ->
            profilePrefixes.firstOrNull { name.startsWith(it) }
                ?.let { prefix -> name.removePrefix(prefix).takeIf(String::isNotBlank) }
        }.toSet()

    fun createIdMapping(
        backupProfileIds: Set<String>,
        localProfileIds: Set<String>,
        activeProfileId: String?
    ): Map<String, String> {
        if (backupProfileIds.isEmpty()) return emptyMap()
        if (backupProfileIds.all { it in localProfileIds }) {
            return backupProfileIds.associateWith { it }
        }
        if (backupProfileIds.size == 1 && activeProfileId != null && activeProfileId in localProfileIds) {
            return mapOf(backupProfileIds.single() to activeProfileId)
        }
        throw IOException(
            "This multi-profile backup does not match the profiles on this installation. " +
                "Existing app data was not changed."
        )
    }

    fun remapPreferenceName(name: String, idMapping: Map<String, String>): String {
        val prefix = profilePrefixes.firstOrNull { name.startsWith(it) } ?: return name
        val oldId = name.removePrefix(prefix)
        val newId = idMapping[oldId]
            ?: throw IOException("A profile-scoped backup preference has no matching local profile.")
        return prefix + newId
    }
}
