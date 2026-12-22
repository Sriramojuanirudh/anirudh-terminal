package com.anirudh.terminal.enterprise

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EnterpriseWorkspaceStoreTest {
    private lateinit var context: Context

    @Before
    fun clearDemoWorkspaceStore() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("enterprise_studio_demo_workspaces", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun draft(
        name: String = "Fictional Demo",
        industry: EnterpriseIndustry = EnterpriseIndustry.RETAIL
    ) = EnterpriseWorkspaceDraft(
        name = name,
        industry = industry,
        description = "Fictional test workspace",
        requirements = setOf(EnterpriseCapability.INVENTORY, EnterpriseCapability.ANALYTICS)
    )

    @Test
    fun createdWorkspacePersistsAcrossStoreInstances() = runBlocking {
        val created = EnterpriseWorkspaceStore(context).create(draft(), nowEpochMillis = 1234L)
        val loaded = EnterpriseWorkspaceStore(context).list().single()

        assertEquals(created.id, loaded.id)
        assertEquals("Fictional Demo", loaded.name)
        assertEquals(1234L, loaded.createdAtEpochMillis)
        assertEquals(2, loaded.requirements.size)
    }

    @Test
    fun updateChangesConfigurationButPreservesIdentityAndCreationTime() = runBlocking {
        val store = EnterpriseWorkspaceStore(context)
        val created = store.create(draft(), nowEpochMillis = 9876L)

        val updated = store.update(
            created.id,
            draft(name = "Updated Demo", industry = EnterpriseIndustry.MANUFACTURING)
        )

        assertNotNull(updated)
        assertEquals(created.id, updated?.id)
        assertEquals(9876L, updated?.createdAtEpochMillis)
        assertEquals("Updated Demo", updated?.name)
        assertEquals(EnterpriseIndustry.MANUFACTURING, updated?.industry)
    }

    @Test
    fun deleteRemovesOnlyTheSelectedWorkspace() = runBlocking {
        val store = EnterpriseWorkspaceStore(context)
        val first = store.create(draft("First Demo"))
        val second = store.create(draft("Second Demo"))

        assertFalse(store.delete("missing-id"))
        assertEquals(true, store.delete(first.id))
        assertEquals(listOf(second.id), store.list().map { it.id })
    }

    @Test
    fun rejectsDuplicateWorkspaceNamesIgnoringCase() = runBlocking {
        val store = EnterpriseWorkspaceStore(context)
        store.create(draft("Northstar Demo"))

        val result = runCatching { store.create(draft("northstar demo")) }

        assertFalse(result.isSuccess)
        assertEquals(1, store.list().size)
    }

    @Test
    fun updateReturnsNullForUnknownWorkspace() = runBlocking {
        val result = EnterpriseWorkspaceStore(context).update("missing-id", draft())
        assertNull(result)
    }

    @Test
    fun enforcesLocalDemoWorkspaceLimit() = runBlocking {
        val store = EnterpriseWorkspaceStore(context)
        repeat(20) { index -> store.create(draft(name = "Demo Workspace $index")) }

        val result = runCatching { store.create(draft(name = "Twenty First Demo")) }

        assertFalse(result.isSuccess)
        assertEquals(20, store.list().size)
    }
}
