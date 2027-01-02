package com.anirudh.terminal

import android.content.Context
import android.util.Xml
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

/**
 * Strict, bounded reader for Android SharedPreferences XML files.
 * It parses the complete document before changing any preference values.
 */
internal object SharedPreferencesRestoreCodec {
    private const val MAX_XML_BYTES = 2 * 1024 * 1024
    private const val MAX_ENTRIES = 10_000
    private const val MAX_SET_ITEMS = 10_000
    private val PROFILE_SUFFIX = Regex("[A-Za-z0-9_-]{1,64}")

    fun isRestorablePreferenceName(name: String): Boolean =
        name == "terminal_preferences" ||
            name == "terminal_learning" ||
            hasProfileSuffix(name, "terminal_learning_") ||
            hasProfileSuffix(name, "terminal_practice_") ||
            hasProfileSuffix(name, "terminal_assessment_") ||
            hasProfileSuffix(name, "terminal_achievements_")

    fun decode(input: InputStream): Map<String, Any> {
        val bytes = readBounded(input)
        val parser = Xml.newPullParser()
        val values = linkedMapOf<String, Any>()

        try {
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
            parser.nextTag()
            parser.require(XmlPullParser.START_TAG, null, "map")

            var entryCount = 0
            while (parser.nextTag() == XmlPullParser.START_TAG) {
                entryCount++
                if (entryCount > MAX_ENTRIES) throw IOException("SharedPreferences XML contains too many entries.")
                val key = parser.getAttributeValue(null, "name")
                    ?: throw IOException("SharedPreferences entry is missing its name.")
                if (key.isBlank() || values.containsKey(key)) {
                    throw IOException("SharedPreferences XML contains a blank or duplicate key.")
                }
                values[key] = readValue(parser)
            }

            parser.require(XmlPullParser.END_TAG, null, "map")
            var event = parser.next()
            while (event == XmlPullParser.TEXT && parser.isWhitespace) {
                event = parser.next()
            }
            if (event != XmlPullParser.END_DOCUMENT) {
                throw IOException("SharedPreferences XML contains trailing content.")
            }
        } catch (error: IOException) {
            throw error
        } catch (error: XmlPullParserException) {
            throw IOException("SharedPreferences XML is malformed.", error)
        } catch (error: Exception) {
            throw IOException("SharedPreferences XML is malformed.", error)
        }
        return values
    }

    fun apply(context: Context, preferenceName: String, input: InputStream) {
        if (!isRestorablePreferenceName(preferenceName)) {
            throw IOException("This preference file is not part of the supported restore scope.")
        }
        val values = input.use(::decode)
        val editor = context.applicationContext
            .getSharedPreferences(preferenceName, Context.MODE_PRIVATE)
            .edit()
            .clear()

        values.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    editor.putStringSet(key, value as Set<String>)
                }
                else -> throw IOException("Unsupported SharedPreferences value type.")
            }
        }
        if (!editor.commit()) throw IOException("Could not commit restored preferences.")
    }

    private fun readValue(parser: XmlPullParser): Any = when (parser.name) {
        "string" -> parser.nextText()
        "boolean" -> readAttributeValue(parser, "boolean") { raw ->
            raw.toBooleanStrictOrNull() ?: throw IOException("Invalid boolean preference value.")
        }
        "int" -> readAttributeValue(parser, "int") { raw ->
            raw.toIntOrNull() ?: throw IOException("Invalid integer preference value.")
        }
        "long" -> readAttributeValue(parser, "long") { raw ->
            raw.toLongOrNull() ?: throw IOException("Invalid long preference value.")
        }
        "float" -> readAttributeValue(parser, "float") { raw ->
            val value = raw.toFloatOrNull()
                ?: throw IOException("Invalid float preference value.")
            if (!value.isFinite()) throw IOException("Non-finite float preference values are not supported.")
            value
        }
        "set" -> readStringSet(parser)
        else -> throw IOException("Unsupported SharedPreferences XML element: \${parser.name}")
    }

    private fun <T : Any> readAttributeValue(
        parser: XmlPullParser,
        elementName: String,
        convert: (String) -> T
    ): T {
        val raw = parser.getAttributeValue(null, "value")
            ?: throw IOException("SharedPreferences $elementName entry is missing its value.")
        val result = convert(raw)
        if (parser.nextTag() != XmlPullParser.END_TAG || parser.name != elementName) {
            throw IOException("SharedPreferences $elementName entry is not empty.")
        }
        return result
    }

    private fun readStringSet(parser: XmlPullParser): Set<String> {
        val values = linkedSetOf<String>()
        var itemCount = 0
        while (parser.nextTag() == XmlPullParser.START_TAG) {
            itemCount++
            if (itemCount > MAX_SET_ITEMS) throw IOException("SharedPreferences string set contains too many items.")
            if (parser.name != "string") {
                throw IOException("SharedPreferences string sets may contain only string values.")
            }
            values += parser.nextText()
        }
        if (parser.name != "set" || parser.eventType != XmlPullParser.END_TAG) {
            throw IOException("SharedPreferences string set is malformed.")
        }
        return values
    }

    private fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            if (output.size() > MAX_XML_BYTES - count) {
                throw IOException("SharedPreferences XML exceeds the size limit.")
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun hasProfileSuffix(name: String, prefix: String): Boolean =
        name.startsWith(prefix) && PROFILE_SUFFIX.matches(name.removePrefix(prefix))
}
