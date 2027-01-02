package com.anirudh.terminal

import java.io.IOException

/**
 * A renderer converts a project source file into a self-contained HTML document
 * that the isolated preview surface can display.
 */
internal interface MotionOutputRenderer {
    val id: String
    val displayName: String
    fun supports(filePath: String): Boolean
    @Throws(IOException::class)
    fun render(source: String): String
}

internal object HtmlCanvasMotionRenderer : MotionOutputRenderer {
    override val id = "html-canvas"
    override val displayName = "HTML / CSS / JavaScript / Canvas"
    override fun supports(filePath: String): Boolean {
        val extension = filePath.substringAfterLast('.', "").lowercase()
        return extension == "html" || extension == "htm"
    }

    override fun render(source: String): String = MotionPreviewDocument.prepare(source)
}

internal object SvgMotionRenderer : MotionOutputRenderer {
    override val id = "svg"
    override val displayName = "SVG graphics"
    override fun supports(filePath: String): Boolean =
        filePath.substringAfterLast('.', "").equals("svg", ignoreCase = true)

    override fun render(source: String): String {
        val trimmed = source.trim()
        if (!trimmed.startsWith("<svg", ignoreCase = true) &&
            !trimmed.startsWith("<?xml", ignoreCase = true)
        ) {
            throw IOException("SVG renderer expects an SVG document.")
        }
        val document = if (trimmed.startsWith("<?xml", ignoreCase = true)) {
            trimmed.substringAfter("?>", trimmed).trimStart()
        } else {
            trimmed
        }
        if (!document.contains("<svg", ignoreCase = true)) {
            throw IOException("The SVG root element is missing.")
        }
        return MotionPreviewDocument.prepare(
            "<!doctype html><html><head><meta charset=\"utf-8\">" +
                "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">" +
                "<style>html,body{margin:0;width:100%;height:100%;background:#080d18;" +
                "display:grid;place-items:center}svg{max-width:100%;max-height:100%;}</style>" +
                "</head><body>$document</body></html>"
        )
    }
}

internal object MotionRendererRegistry {
    private val renderers: List<MotionOutputRenderer> = listOf(
        HtmlCanvasMotionRenderer,
        SvgMotionRenderer
    )

    fun available(): List<MotionOutputRenderer> = renderers

    fun resolve(filePath: String): MotionOutputRenderer? =
        renderers.firstOrNull { it.supports(filePath) }

    @Throws(IOException::class)
    fun render(filePath: String, source: String): String {
        val renderer = resolve(filePath)
            ?: throw IOException("No visual renderer is available for this file type yet.")
        return renderer.render(source)
    }
}
