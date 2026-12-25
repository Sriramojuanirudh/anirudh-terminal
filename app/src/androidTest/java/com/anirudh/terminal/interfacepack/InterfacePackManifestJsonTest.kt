package com.anirudh.terminal.interfacepack

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InterfacePackManifestJsonTest {
    private val valid = """{
      "packId":"studio.midnight",
      "version":"1.0.0",
      "minimumAppVersionCode":2,
      "displayName":"Midnight Studio",
      "sceneFile":"scene/main.glb",
      "assetSha256":{"scene/main.glb":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"}
    }"""

    @Test fun decodesValidManifest() {
        val manifest = InterfacePackManifestJson.decode(valid.toByteArray())
        assertEquals("studio.midnight", manifest.packId)
        assertEquals("scene/main.glb", manifest.sceneFile)
        assertEquals(1, manifest.assetSha256.size)
    }

    @Test fun rejectsDuplicateAndUnknownFields() {
        val duplicate = valid.replace(
            """"version":"1.0.0",""",
            """"version":"1.0.0","version":"2.0.0","""
        )
        assertThrows(IllegalArgumentException::class.java) {
            InterfacePackManifestJson.decode(duplicate.toByteArray())
        }
        val unknown = valid.replace(
            """"packId":"studio.midnight",""",
            """"packId":"studio.midnight","script":"bad","""
        )
        assertThrows(IllegalArgumentException::class.java) {
            InterfacePackManifestJson.decode(unknown.toByteArray())
        }
    }
}
