package com.anirudh.terminal

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.IOException

private val MotionGold = Color(0xFFD8B56D)
private val MotionPanel = Color(0xFF151B26)
private val MotionMuted = Color(0xFFA5ADBA)

private const val MOTION_FILE_LIMIT_BYTES = 128 * 1024

internal object MotionPreviewDocument {
    private const val CSP =
        "default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; " +
            "img-src data: blob:; font-src data:; media-src data: blob:; " +
            "connect-src 'none'; frame-src 'none'; object-src 'none'; " +
            "base-uri 'none'; form-action 'none'; worker-src 'none'"

    fun prepare(source: String): String {
        val byteCount = source.toByteArray(Charsets.UTF_8).size
        if (byteCount > MOTION_FILE_LIMIT_BYTES) {
            throw IOException("Motion preview code is limited to 128 KiB.")
        }
        val meta = "<meta http-equiv=\"Content-Security-Policy\" content=\"$CSP\">"
        val head = Regex("(?is)<head(?:\\s[^>]*)?>").find(source)
        val html = Regex("(?is)<html(?:\\s[^>]*)?>").find(source)
        return when {
            head != null -> source.replaceRange(head.range, head.value + meta)
            html != null -> source.replaceRange(html.range, html.value + "<head>$meta</head>")
            else -> "<!doctype html><html><head><meta charset=\"utf-8\">$meta</head><body>$source</body></html>"
        }
    }
}

private val starterMotionCode = """
<!doctype html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Motion Playground</title>
<style>
  * { box-sizing: border-box; }
  html, body { margin: 0; width: 100%; height: 100%; overflow: hidden; background: #080d18; color: #fff; font-family: system-ui, sans-serif; }
  .stage { height: 100%; display: grid; place-items: center; padding: 18px; }
  canvas { width: 100%; max-width: 620px; aspect-ratio: 16 / 10; border: 1px solid #263958; border-radius: 18px; background: radial-gradient(circle at 50% 45%, #142b4b, #080d18 72%); }
  .hint { position: fixed; bottom: 14px; left: 0; right: 0; text-align: center; color: #a5adba; font-size: 12px; }
</style>
</head>
<body>
<div class="stage"><canvas id="scene" width="900" height="560"></canvas></div>
<div class="hint">Edit the HTML, CSS or JavaScript, then run the preview.</div>
<script>
const canvas = document.getElementById("scene");
const ctx = canvas.getContext("2d");
let t = 0;
function frame() {
  t += 0.016;
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const cx = canvas.width / 2;
  const cy = canvas.height / 2;
  for (let i = 0; i < 7; i++) {
    const a = t * (0.55 + i * 0.08) + i * 0.9;
    const x = cx + Math.cos(a) * (90 + i * 29);
    const y = cy + Math.sin(a * 1.3) * (35 + i * 13);
    const r = 12 + i * 2;
    ctx.beginPath();
    ctx.arc(x, y, r, 0, Math.PI * 2);
    ctx.fillStyle = "hsla(" + (190 + i * 18) + ", 90%, 68%, .82)";
    ctx.shadowBlur = 24;
    ctx.shadowColor = ctx.fillStyle;
    ctx.fill();
  }
  ctx.shadowBlur = 0;
  ctx.fillStyle = "#ffffff";
  ctx.font = "600 32px system-ui";
  ctx.textAlign = "center";
  ctx.fillText("MOTION OUTPUT", cx, cy + 5);
  requestAnimationFrame(frame);
}
frame();
</script>
</body>
</html>
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun MotionOutputStudio(
    projectName: String,
    filePath: String,
    store: ProjectWorkspaceStore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var source by remember(projectName, filePath) { mutableStateOf(starterMotionCode) }
    var previewSource by remember(projectName, filePath) { mutableStateOf(starterMotionCode) }
    var status by remember(projectName, filePath) { mutableStateOf("Loading project preview…") }
    var loading by remember(projectName, filePath) { mutableStateOf(true) }

    LaunchedEffect(projectName, filePath) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val rootEntries = store.listEntries(projectName)
                if (rootEntries.any { it.relativePath == filePath }) {
                    store.readText(projectName, filePath)
                } else {
                    store.createFile(projectName, filePath)
                    store.writeText(projectName, filePath, starterMotionCode)
                    starterMotionCode
                }
            }
        }
        loaded.onSuccess {
            source = it
            val rendered = runCatching { MotionRendererRegistry.render(filePath, it) }
            rendered.onSuccess { previewSource = it }
                .onFailure { status = it.message ?: "No renderer is available for this file." }
            if (rendered.isSuccess) {
                status = "Loaded $filePath • ${MotionRendererRegistry.resolve(filePath)?.displayName} • local preview only"
            }
        }.onFailure {
            status = it.message ?: "Could not load the motion file."
        }
        loading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF090B10),
            shape = RoundedCornerShape(0.dp)
        ) {
            Column(
                Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("MOTION OUTPUT STUDIO", color = MotionGold, fontSize = 12.sp, letterSpacing = 1.2.sp)
                        Text("$projectName / $filePath", color = MotionMuted, fontSize = 10.sp)
                    }
                    OutlinedButton(onClick = onDismiss) { Text("CLOSE") }
                }
                Text(
                    "RENDERER: ${MotionRendererRegistry.resolve(filePath)?.displayName ?: "Unsupported file type"} • Offline preview",
                    color = Color.White,
                    fontSize = 10.sp
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    label = { Text("Animation / visual code") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    supportingText = { Text("Maximum 128 KiB. Inline code only; external network and file access are blocked.") }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            runCatching { MotionRendererRegistry.render(filePath, source) }
                                .onSuccess {
                                    previewSource = it
                                    status = "Preview updated with ${MotionRendererRegistry.resolve(filePath)?.displayName ?: "renderer"}."
                                }
                                .onFailure { status = it.message ?: "Preview could not be prepared." }
                    }, modifier = Modifier.weight(1f)
                    ) { Text("RUN PREVIEW") }
                    OutlinedButton(
                        onClick = {
                            val content = source
                            scope.launch {
                                status = "Saving motion code…"
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val exists = store.listEntries(projectName).any { it.relativePath == filePath }
                                        if (exists) store.writeText(projectName, filePath, content)
                                        else {
                                            store.createFile(projectName, filePath)
                                            store.writeText(projectName, filePath, content)
                                        }
                                    }
                                }
                                result.onSuccess { status = "Saved to project: $filePath" }
                                    .onFailure { status = it.message ?: "Could not save motion code." }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("SAVE CODE") }
                }
                Text("VISUAL OUTPUT", color = MotionGold, fontSize = 10.sp, letterSpacing = 1.1.sp)
                Card(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MotionPanel),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext ->
                            WebView(viewContext).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.blockNetworkLoads = true
                                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = true

                                    override fun shouldInterceptRequest(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): WebResourceResponse? {
                                        val uri = request?.url ?: return blockedResponse()
                                        val localPreview = uri.scheme == "https" && uri.host == "motion.local"
                                        val inlineAsset = uri.scheme == "data" || uri.scheme == "blob"
                                        return if (localPreview || inlineAsset) null else blockedResponse()
                                    }

                                    private fun blockedResponse() = WebResourceResponse(
                                        "text/plain",
                                        "UTF-8",
                                        403,
                                        "Blocked by offline preview policy",
                                        mapOf("Cache-Control" to "no-store"),
                                        ByteArrayInputStream(ByteArray(0))
                                    )
                                }
                            }
                        },
                        update = { webView ->
                            val html = previewSource.ifBlank { "<html><body>Preview unavailable.</body></html>" }
                            if (webView.tag != html) {
                                webView.tag = html
                                webView.loadDataWithBaseURL(
                                    "https://motion.local/",
                                    html,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            }
                        },
                        onRelease = { webView ->
                            webView.stopLoading()
                            webView.loadUrl("about:blank")
                            webView.destroy()
                        }
                    )
                }
                Text(
                    if (loading) "Loading…" else status,
                    color = MotionMuted,
                    fontSize = 10.sp
                )
            }
        }
    }
}
