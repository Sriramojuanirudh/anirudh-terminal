package com.anirudh.terminal.enterprise

/** Preview-only workspace examples. Never treat these as production company data. */
data class EnterpriseWorkspacePreview(
    val id: String,
    val name: String,
    val industry: String,
    val description: String,
    val enabledModuleCount: Int,
    val isSampleData: Boolean = true
)

object EnterpriseStudioPreviewCatalog {
    val workspaces = listOf(
        EnterpriseWorkspacePreview("sample-retail", "Northstar Retail", "Retail",
            "Illustrative inventory, suppliers and sales operations.", 3),
        EnterpriseWorkspacePreview("sample-manufacturing", "ForgeWorks Manufacturing", "Manufacturing",
            "Illustrative production, quality and equipment workflows.", 3),
        EnterpriseWorkspacePreview("sample-technology", "Orbit Digital", "Technology",
            "Illustrative projects, team operations and delivery tracking.", 3)
    )
}
