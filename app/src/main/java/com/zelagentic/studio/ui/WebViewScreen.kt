package com.zelagentic.studio.ui

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.gson.Gson
import com.zelagentic.studio.data.GraphEngine
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.data.ZelLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Bridges window.AndroidAgent.execute(prompt) in the page to the GraphEngine. */
class AgentBridge(
    private val project: Project,
    private val webView: WebView,
    private val scope: CoroutineScope
) {
    private val gson = Gson()

    @JavascriptInterface
    fun execute(prompt: String) {
        scope.launch {
            val payload = try {
                GraphEngine.executePipeline(project, prompt) { _, _ -> }
            } catch (e: Exception) {
                ZelLogger.error("AgentBridge", "execute", "Bridge execution failed: ${e.message}", e)
                "Error: ${e.message}"
            }
            // Gson produces a safely escaped JS string literal.
            val js = "window.onAgentResult && window.onAgentResult(" + gson.toJson(payload) + ");"
            webView.post { webView.evaluateJavascript(js, null) }
        }
    }
}

private val DefaultDashboardHtml = """
<!doctype html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>
  body { margin:0; padding:20px; font-family:sans-serif; background:#0A0E1A; color:#E8EEFF; }
  h2 { color:#00E5A0; margin-top:0; }
  textarea { width:100%; box-sizing:border-box; height:110px; background:#121A30; color:#E8EEFF;
             border:1px solid #7C4DFF; border-radius:12px; padding:12px; font-size:15px; }
  button { margin-top:12px; width:100%; padding:14px; border:0; border-radius:12px;
           background:#00E5A0; color:#00110A; font-weight:bold; font-size:15px; }
  pre { white-space:pre-wrap; background:#060914; border:1px solid #1d2745; border-radius:12px;
        padding:12px; min-height:80px; }
</style>
</head>
<body>
  <h2>Zel Agent Dashboard</h2>
  <textarea id="p" placeholder="Ask the Senior Agent..."></textarea>
  <button onclick="run()">Execute</button>
  <pre id="out">Waiting for a prompt...</pre>
<script>
  function run() {
    document.getElementById('out').textContent = 'Thinking...';
    window.AndroidAgent.execute(document.getElementById('p').value);
  }
  window.onAgentResult = function (text) {
    document.getElementById('out').textContent = text;
  };
</script>
</body>
</html>
""".trimIndent()

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewScreen(project: Project, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val html = project.indexHtml.ifBlank { DefaultDashboardHtml }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ZelColors.Surface)
                    .border(1.dp, ZelColors.Border, CircleShape)
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = ZelColors.TextPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = project.name,
                color = ZelColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 0.dp),
            factory = { ctx ->
                val wv = WebView(ctx)
                wv.settings.javaScriptEnabled = true
                wv.settings.domStorageEnabled = true
                wv.settings.allowFileAccess = false
                wv.setBackgroundColor(0xFF0A0E1A.toInt())
                wv.webViewClient = WebViewClient()
                wv.addJavascriptInterface(AgentBridge(project, wv, scope), "AndroidAgent")
                wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                wv
            },
            onRelease = { it.destroy() }
        )
    }
}
