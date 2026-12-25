package com.anirudh.terminal.enterprise

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EnterpriseModuleConfigurationStoreTest {
    private lateinit var context: Context

    @Before fun clearModuleConfigurations() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("enterprise_studio_demo_module_config", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    private fun workspace(
        id: String,
        requirements: List<EnterpriseCapability> = listOf(
            EnterpriseCapability.INVENTORY, EnterpriseCapability.ANALYTICS
        )
    ) = EnterpriseWorkspace(
        id = id, name = "Fictional Demo", industry = EnterpriseIndustry.RETAIL,
        description = "Test data only", requirements = requirements, createdAtEpochMillis = 1L
    )

    @Test fun defaultsToAllModulesSelectedByWorkspaceRequirements() = runBlocking {
        val demo = workspace("default-demo")
        assertEquals(
            setOf(EnterpriseModuleId.INVENTORY, EnterpriseModuleId.ANALYTICS),
            EnterpriseModuleConfigurationStore(context).load(demo)
        )
    }

    @Test fun configurationPersistsAcrossStoreInstances() = runBlocking {
        val demo = workspace("persistent-demo")
        val expected = setOf(EnterpriseModuleId.ANALYTICS)
        EnterpriseModuleConfigurationStore(context).save(demo, expected)
        assertEquals(expected, EnterpriseModuleConfigurationStore(context).load(demo))
    }

    @Test fun configurationsAreIsolatedByWorkspaceId() = runBlocking {
        val store = EnterpriseModuleConfigurationStore(context)
        val first = workspace("first")
        val second = workspace("second")
        val firstSelection = setOf(EnterpriseModuleId.INVENTORY)
        val secondSelection = setOf(EnterpriseModuleId.ANALYTICS)
        val secondDefault = setOf(EnterpriseModuleId.INVENTORY, EnterpriseModuleId.ANALYTICS)

        store.save(first, firstSelection)
        assertEquals(firstSelection, store.load(first))
        assertEquals(secondDefault, store.load(second))

        store.save(second, secondSelection)
        assertEquals(firstSelection, store.load(first))
        assertEquals(secondSelection, store.load(second))
    }

    @Test fun rejectsModulesOutsideWorkspaceRequirements() = runBlocking {
        val demo = workspace("limited", listOf(EnterpriseCapability.INVENTORY))
        val result = runCatching {
            EnterpriseModuleConfigurationStore(context).save(demo, setOf(EnterpriseModuleId.ANALYTICS))
        }
        assertFalse(result.isSuccess)
    }
}
