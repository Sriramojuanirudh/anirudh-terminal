package com.anirudh.terminal

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPreviewDocumentTest {
    @Test
    fun injectsRestrictiveContentSecurityPolicyIntoExistingHead() {
        val source = "<html><head><title>Demo</title></head><body><canvas></canvas></body></html>"
        val result = MotionPreviewDocument.prepare(source)
        assertTrue(result.contains("Content-Security-Policy"))
        assertTrue(result.contains("connect-src 'none'"))
        assertTrue(result.indexOf("Content-Security-Policy") < result.indexOf("<title>"))
    }

    @Test
    fun wrapsHtmlFragmentsWithOfflinePolicy() {
        val result = MotionPreviewDocument.prepare("<svg><circle cx='10' cy='10' r='5'/></svg>")
        assertTrue(result.startsWith("<!doctype html>"))
        assertTrue(result.contains("<body><svg>"))
        assertTrue(result.contains("frame-src 'none'"))
    }

    @Test
    fun rejectsOversizedSourceBeforePreview() {
        val source = "x".repeat(128 * 1024 + 1)
        assertThrows(IOException::class.java) { MotionPreviewDocument.prepare(source) }
    }
    @Test
    fun registrySelectsHtmlAndSvgRenderersByFileExtension() {
        assertEquals("html-canvas", MotionRendererRegistry.resolve("scene.html")?.id)
        assertEquals("html-canvas", MotionRendererRegistry.resolve("scene.htm")?.id)
        assertEquals("svg", MotionRendererRegistry.resolve("diagram.svg")?.id)
        assertEquals(null, MotionRendererRegistry.resolve("script.py"))
    }

    @Test
    fun svgRendererWrapsGraphicInRestrictedPreviewDocument() {
        val rendered = MotionRendererRegistry.render(
            "diagram.svg",
            "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 20 20'><circle cx='10' cy='10' r='8'/></svg>"
        )
        assertTrue(rendered.contains("Content-Security-Policy"))
        assertTrue(rendered.contains("<svg"))
        assertTrue(rendered.contains("connect-src 'none'"))
    }

    @Test
    fun svgRendererRejectsNonSvgSource() {
        assertThrows(IOException::class.java) {
            MotionRendererRegistry.render("diagram.svg", "<html><body>not svg</body></html>")
        }
    }

    @Test
    fun registryRejectsUnsupportedFileTypes() {
        assertThrows(IOException::class.java) {
            MotionRendererRegistry.render("model.py", "print('not a visual renderer yet')")
        }
    }

}
