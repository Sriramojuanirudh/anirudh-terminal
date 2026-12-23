package com.anirudh.terminal.enterprise

enum class EnterpriseIndustry(val label: String) {
    RETAIL("Retail"), MANUFACTURING("Manufacturing"), TECHNOLOGY("Technology"),
    SERVICES("Professional services"), EDUCATION("Education"), OTHER("Other")
}
enum class EnterpriseCapability(val label: String) {
    INVENTORY("Inventory and stock"), BILLING("Billing and orders"), SUPPLIERS("Suppliers and procurement"),
    PRODUCTION("Production planning"), QUALITY("Quality checks"), ASSETS("Equipment and assets"),
    PROJECTS("Projects and delivery"), TEAM("Team and departments"), ANALYTICS("Reports and analytics"),
    APPROVALS("Approval workflows")
}
data class EnterpriseWorkspace(
    val id: String, val name: String, val industry: EnterpriseIndustry, val description: String,
    val requirements: List<EnterpriseCapability>, val createdAtEpochMillis: Long,
    val isSampleData: Boolean = false
)
data class EnterpriseWorkspaceDraft(
    val name: String, val industry: EnterpriseIndustry, val description: String,
    val requirements: Set<EnterpriseCapability>
)
object EnterpriseWorkspaceValidator {
    fun validate(draft: EnterpriseWorkspaceDraft): String? {
        val normalizedName = draft.name.trim()
        val normalizedDescription = draft.description.trim()
        if (normalizedName.length !in 2..48) return "Company name must contain 2 to 48 characters."
        if (normalizedName.any(Char::isISOControl)) return "Company name contains unsupported characters."
        if (normalizedDescription.length > 240) return "Description must be 240 characters or fewer."
        if (draft.requirements.isEmpty()) return "Choose at least one business requirement."
        return null
    }
}
