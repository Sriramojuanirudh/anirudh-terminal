package com.anirudh.terminal

import android.content.Context
import java.io.ByteArrayInputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedPreferencesRestoreCodecTest {
    @Test
    fun decodesSupportedSharedPreferencesTypes() {
        val xml = """
            <map>
                <string name="name">Anirudh</string>
                <boolean name="enabled" value="true" />
                <int name="count" value="7" />
                <long name="timestamp" value="123456789" />
                <float name="ratio" value="1.5" />
                <set name="tags"><string>alpha</string><string>beta</string></set>
            </map>
        """.trimIndent()

        val values = SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(xml.toByteArray()))

        assertEquals("Anirudh", values["name"])
        assertEquals(true, values["enabled"])
        assertEquals(7, values["count"])
        assertEquals(123456789L, values["timestamp"])
        assertEquals(1.5f, values["ratio"])
        assertEquals(setOf("alpha", "beta"), values["tags"])
    }

    @Test
    fun rejectsDuplicatePreferenceKeys() {
        val xml = """<map><string name="same">one</string><string name="same">two</string></map>"""
        assertThrows(IOException::class.java) {
            SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(xml.toByteArray()))
        }
    }

    @Test
    fun rejectsUnsupportedXmlElements() {
        val xml = """<map><unknown name="unsafe" value="1" /></map>"""
        assertThrows(IOException::class.java) {
            SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(xml.toByteArray()))
        }
    }

    @Test
    fun rejectsInvalidBooleanAndNonFiniteFloatValues() {
        val invalidBoolean = """<map><boolean name="enabled" value="yes" /></map>"""
        val invalidFloat = """<map><float name="ratio" value="NaN" /></map>"""
        assertThrows(IOException::class.java) {
            SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(invalidBoolean.toByteArray()))
        }
        assertThrows(IOException::class.java) {
            SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(invalidFloat.toByteArray()))
        }
    }

    @Test
    fun rejectsOversizedPreferenceXml() {
        val xml = "<map><string name=\"x\">" + "x".repeat(2 * 1024 * 1024) + "</string></map>"
        assertThrows(IOException::class.java) {
            SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(xml.toByteArray()))
        }
    }

    @Test
    fun rejectsTooManyPreferenceEntries() {
        val xml = buildString {
            append("<map>")
            repeat(10_001) { index ->
                append("<string name=\"key")
                append(index)
                append("\">v</string>")
            }
            append("</map>")
        }
        assertThrows(IOException::class.java) {
            SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(xml.toByteArray()))
        }
    }

    @Test
    fun rejectsTooManyStringSetItems() {
        val xml = buildString {
            append("<map><set name=\"values\">")
            repeat(10_001) { index ->
                append("<string>")
                append(index)
                append("</string>")
            }
            append("</set></map>")
        }
        assertThrows(IOException::class.java) {
            SharedPreferencesRestoreCodec.decode(ByteArrayInputStream(xml.toByteArray()))
        }
    }

    @Test
    fun onlyAllowsKnownAppPreferenceFiles() {
        assertTrue(SharedPreferencesRestoreCodec.isRestorablePreferenceName("terminal_preferences"))
        assertTrue(SharedPreferencesRestoreCodec.isRestorablePreferenceName("terminal_learning_profile-123"))
        assertTrue(SharedPreferencesRestoreCodec.isRestorablePreferenceName("terminal_assessment_profile_1"))
        assertFalse(SharedPreferencesRestoreCodec.isRestorablePreferenceName("anirudh_local_profiles"))
        assertFalse(SharedPreferencesRestoreCodec.isRestorablePreferenceName("terminal_quality_monitor"))
        assertFalse(SharedPreferencesRestoreCodec.isRestorablePreferenceName("terminal_learning_../outside"))
    }

    @Test
    fun applyReplacesOnlyTheSelectedPreferenceFile() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("terminal_preferences", Context.MODE_PRIVATE)
        preferences.edit().putString("old_key", "old").commit()
        val xml = """<map><int name="font_size" value="16" /></map>"""

        try {
            SharedPreferencesRestoreCodec.apply(
                context,
                "terminal_preferences",
                ByteArrayInputStream(xml.toByteArray())
            )
            assertNull(preferences.getString("old_key", null))
            assertEquals(16, preferences.getInt("font_size", 0))
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
