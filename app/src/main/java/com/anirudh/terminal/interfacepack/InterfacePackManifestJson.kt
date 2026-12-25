package com.anirudh.terminal.interfacepack

import android.util.JsonReader
import android.util.JsonToken
import java.io.InputStreamReader
import java.io.StringReader

/** Strict, duplicate-key rejecting decoder for the small version-1 package manifest. */
object InterfacePackManifestJson {
    fun decode(bytes: ByteArray): InterfacePackManifest {
        require(bytes.isNotEmpty() && bytes.size <= InterfacePackImporter.MAX_MANIFEST_BYTES) {
            "Manifest size is invalid."
        }
        val json = bytes.toString(Charsets.UTF_8)
        val reader = JsonReader(StringReader(json)).apply { isLenient = false }
        reader.use {
            require(it.peek() == JsonToken.BEGIN_OBJECT) { "Manifest must be a JSON object." }
            it.beginObject()
            val seen = mutableSetOf<String>()
            var packId: String? = null
            var version: String? = null
            var minimumVersion: Int? = null
            var displayName: String? = null
            var sceneFile: String? = null
            var hashes: Map<String, String>? = null
            while (it.hasNext()) {
                val name = it.nextName()
                require(seen.add(name)) { "Duplicate manifest field: $name" }
                when (name) {
                    "packId" -> packId = readString(it, name)
                    "version" -> version = readString(it, name)
                    "minimumAppVersionCode" -> {
                        require(it.peek() == JsonToken.NUMBER) { "minimumAppVersionCode must be an integer." }
                        minimumVersion = it.nextInt()
                    }
                    "displayName" -> displayName = readString(it, name)
                    "sceneFile" -> sceneFile = readString(it, name)
                    "assetSha256" -> {
                        require(it.peek() == JsonToken.BEGIN_OBJECT) { "assetSha256 must be an object." }
                        val values = linkedMapOf<String, String>()
                        it.beginObject()
                        while (it.hasNext()) {
                            val assetPath = it.nextName()
                            require(!values.containsKey(assetPath)) { "Duplicate asset checksum: $assetPath" }
                            values[assetPath] = readString(it, assetPath)
                        }
                        it.endObject()
                        hashes = values
                    }
                    else -> throw IllegalArgumentException("Unknown manifest field: $name")
                }
            }
            it.endObject()
            require(it.peek() == JsonToken.END_DOCUMENT) { "Manifest contains trailing data." }
            return InterfacePackManifest(
                packId = requireNotNull(packId) { "packId is required." },
                version = requireNotNull(version) { "version is required." },
                minimumAppVersionCode = requireNotNull(minimumVersion) { "minimumAppVersionCode is required." },
                sceneFile = requireNotNull(sceneFile) { "sceneFile is required." },
                displayName = requireNotNull(displayName) { "displayName is required." },
                assetSha256 = requireNotNull(hashes) { "assetSha256 is required." }
            )
        }
    }

    private fun readString(reader: JsonReader, field: String): String {
        require(reader.peek() == JsonToken.STRING) { "$field must be a string." }
        return reader.nextString()
    }
}
