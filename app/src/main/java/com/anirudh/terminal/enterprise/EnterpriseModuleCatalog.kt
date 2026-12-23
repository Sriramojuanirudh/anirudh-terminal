package com.anirudh.terminal.enterprise

enum class EnterpriseModuleId {
    INVENTORY, BILLING, SUPPLIERS, PRODUCTION, QUALITY, ASSETS, PROJECTS, TEAM, ANALYTICS, APPROVALS
}

data class EnterpriseModuleDefinition(
    val id: EnterpriseModuleId,
    val title: String,
    val summary: String,
    val capability: EnterpriseCapability
)

/**
 * Reviewed, declarative module registry. It describes available modules only;
 * it never loads or executes tenant-supplied code.
 */
object EnterpriseModuleCatalog {
    val all: List<EnterpriseModuleDefinition> = listOf(
        EnterpriseModuleDefinition(EnterpriseModuleId.INVENTORY, "Inventory", "Track products, stock levels and low-stock alerts.", EnterpriseCapability.INVENTORY),
        EnterpriseModuleDefinition(EnterpriseModuleId.BILLING, "Billing and orders", "Organize demo order records and billing status.", EnterpriseCapability.BILLING),
        EnterpriseModuleDefinition(EnterpriseModuleId.SUPPLIERS, "Suppliers", "Keep a structured supplier and procurement register.", EnterpriseCapability.SUPPLIERS),
        EnterpriseModuleDefinition(EnterpriseModuleId.PRODUCTION, "Production", "Outline production stages and work orders.", EnterpriseCapability.PRODUCTION),
        EnterpriseModuleDefinition(EnterpriseModuleId.QUALITY, "Quality checks", "Define inspection checkpoints and outcomes.", EnterpriseCapability.QUALITY),
        EnterpriseModuleDefinition(EnterpriseModuleId.ASSETS, "Assets", "Maintain equipment and asset registers.", EnterpriseCapability.ASSETS),
        EnterpriseModuleDefinition(EnterpriseModuleId.PROJECTS, "Projects", "Organize project stages, owners and delivery status.", EnterpriseCapability.PROJECTS),
        EnterpriseModuleDefinition(EnterpriseModuleId.TEAM, "Team", "Structure departments and team responsibilities.", EnterpriseCapability.TEAM),
        EnterpriseModuleDefinition(EnterpriseModuleId.ANALYTICS, "Analytics", "Prepare summary dashboards from workspace records.", EnterpriseCapability.ANALYTICS),
        EnterpriseModuleDefinition(EnterpriseModuleId.APPROVALS, "Approvals", "Describe review and approval checkpoints.", EnterpriseCapability.APPROVALS)
    )

    fun forWorkspace(workspace: EnterpriseWorkspace): List<EnterpriseModuleDefinition> =
        all.filter { it.capability in workspace.requirements }
}
