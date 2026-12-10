package com.zelagentic.studio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.data.ZelLogger
import com.zelagentic.studio.ui.CanvasScreen
import com.zelagentic.studio.ui.CommandCenterScreen
import com.zelagentic.studio.ui.ProjectListScreen
import com.zelagentic.studio.ui.WebViewScreen
import com.zelagentic.studio.ui.ZelTheme
import com.zelagentic.studio.viewmodel.MainViewModel

private const val EXTRA_PROJECT_JSON = "project_json"

enum class Screen { PROJECTS, CANVAS, COMMAND }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        setContent {
            ZelTheme {
                ZelApp(viewModel)
            }
        }
    }
}

private fun launchDashboard(context: Context, project: Project?) {
    if (project == null) {
        ZelLogger.warn("MainActivity", "launchDashboard", "No active project to open")
        return
    }
    try {
        val intent = Intent(context, WebViewActivity::class.java)
            .putExtra(EXTRA_PROJECT_JSON, Gson().toJson(project))
        context.startActivity(intent)
    } catch (e: Exception) {
        ZelLogger.error("MainActivity", "launchDashboard", "Failed to open dashboard: ${e.message}", e)
    }
}

@Composable
fun ZelApp(viewModel: MainViewModel) {
    var screen by rememberSaveable { mutableStateOf(Screen.PROJECTS) }
    val context = LocalContext.current
    val project by viewModel.activeProject.collectAsState()

    // Fall back to the list if the active project vanished (e.g. process restore).
    val effective = if (project == null) Screen.PROJECTS else screen

    BackHandler(enabled = effective != Screen.PROJECTS) {
        screen = if (effective == Screen.COMMAND) Screen.CANVAS else Screen.PROJECTS
    }

    when (effective) {
        Screen.PROJECTS -> ProjectListScreen(
            viewModel = viewModel,
            onOpenProject = { screen = Screen.CANVAS }
        )
        Screen.CANVAS -> CanvasScreen(
            viewModel = viewModel,
            onBack = { screen = Screen.PROJECTS },
            onOpenCommandCenter = { screen = Screen.COMMAND },
            onOpenDashboard = { launchDashboard(context, project) }
        )
        Screen.COMMAND -> CommandCenterScreen(
            viewModel = viewModel,
            onBack = { screen = Screen.CANVAS },
            onOpenDashboard = { launchDashboard(context, project) }
        )
    }
}

/** Hosts the project's HTML dashboard in a WebView (declared in the manifest). */
class WebViewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val json = intent.getStringExtra(EXTRA_PROJECT_JSON)
        val project: Project? = try {
            Gson().fromJson(json, Project::class.java)
        } catch (e: Exception) {
            ZelLogger.error("WebViewActivity", "onCreate", "Failed to parse project extra: ${e.message}", e)
            null
        }
        if (project == null) {
            finish()
            return
        }
        setContent {
            ZelTheme {
                WebViewScreen(project = project, onBack = { finish() })
            }
        }
    }
}
