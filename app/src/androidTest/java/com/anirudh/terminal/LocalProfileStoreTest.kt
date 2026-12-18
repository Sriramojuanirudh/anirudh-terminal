package com.anirudh.terminal

import android.content.Context
import java.security.KeyStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalProfileStoreTest {
    @Test
    fun encryptsAndReloadsProfileAndSuggestsLocalUniqueName() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = context.getSharedPreferences("anirudh_local_profiles", Context.MODE_PRIVATE)
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.deleteEntry("anirudh_terminal_profile_v1")
        preferences.edit().clear().commit()

        try {
            val firstStore = LocalProfileStore(context)
            val created = firstStore.createProfile("AnirudhDev")
            assertTrue("First profile should be created", created is ProfileCreationResult.Created)

            val profile = (created as ProfileCreationResult.Created).profile
            assertEquals("anirudhdev", profile.username)
            assertEquals(profile.id, firstStore.activeProfile()?.id)

            val reloaded = LocalProfileStore(context).activeProfile()
            assertNotNull("Encrypted profile should survive a store instance restart", reloaded)
            assertEquals(profile.username, reloaded?.username)

            val duplicate = firstStore.createProfile("ANIRUDHDEV")
            assertTrue("Duplicate username should be rejected locally", duplicate is ProfileCreationResult.NameTaken)
            assertEquals("anirudhdev_2", (duplicate as ProfileCreationResult.NameTaken).suggestedUsername)
        } finally {
            preferences.edit().clear().commit()
            KeyStore.getInstance("AndroidKeyStore").apply {
                load(null)
                deleteEntry("anirudh_terminal_profile_v1")
            }
        }
    }
}
