package com.zelagentic.studio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.LogEntry
import com.zelagentic.studio.data.ZelLogger
import com.zelagentic.studio.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ChatMessage(val fromUser: Boolean, val text: String)

@Composable
fun CommandCenterScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenDashboard: () -> Unit = {}
) {
    val project by viewModel.activeProject.collectAsState()
    val isExecuting by viewModel.isExecuting.collectAsState()
    val result by viewModel.executionResult.collectAsState()
    val statuses by viewModel.nodeStatuses.collectAsState()
    val isDeploying by viewModel.isDeploying.collectAsState()
    val deployResult by viewModel.deployResult.collectAsState()
    val logs by ZelLogger.entries.collectAsState()

    var prompt by remember { mutableStateOf("") }
    var showDeployDialog by remember { mutableStateOf(false) }
    var showLogs by remember { mutableStateOf(true) }

    val messages: SnapshotStateList<ChatMessage> = remember {
        listOfNotNull(result?.let { ChatMessage(false, it) }).toMutableStateList()
    }
    var lastShown by remember { mutableStateOf(result) }
    LaunchedEffect(result) {
        val r = result
        if (r == null) {
            lastShown = null
        } else if (r != lastShown) {
            messages.add(ChatMessage(false, r))
            lastShown = r
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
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
            Column(modifier = Modifier.weight(1f)) {
                Text("Command Center", color = ZelColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(project?.name ?: "No project", color = ZelColors.TextMuted, fontSize = 12.sp)
            }
        }

        // Action row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            GlowButton(
                text = "DEPLOY TO GITHUB",
                onClick = {
                    viewModel.deployResult.value = null
                    showDeployDialog = true
                },
                modifier = Modifier.weight(1f),
                accent = ZelColors.Purple
            )
            GlowButton(
                text = "OPEN DASHBOARD",
                onClick = onOpenDashboard,
                modifier = Modifier.weight(1f),
                accent = ZelColors.Purple
            )
        }

        // Node status chips
        val proj = project
        if (proj != null && statuses.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                proj.nodes.filter { statuses.containsKey(it.id) }.forEach { n ->
                    val s = statuses[n.id] ?: "IDLE"
                    val c = when (s) {
                        "THINKING" -> ZelColors.Amber
                        "DONE" -> ZelColors.Emerald
                        "ERROR" -> ZelColors.Danger
                        else -> ZelColors.TextMuted
                    }
                    ZelChip(text = "${n.title}: $s", selected = true, onClick = {}, accent = c)
                }
            }
        }

        if (isExecuting) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                color = ZelColors.Emerald,
                trackColor = ZelColors.Surface
            )
        }

        // Chat
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && !isExecuting) {
                item {
                    Text(
                        "Type a prompt and execute the graph. The Senior Agent will orchestrate the response.",
                        color = ZelColors.TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            items(messages) { msg -> MessageBubble(msg) }
        }

        // Logs
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Live logs (${logs.size})", modifier = Modifier.weight(1f))
            TextButton(onClick = { showLogs = !showLogs }) {
                Text(if (showLogs) "Hide" else "Show", color = ZelColors.TextMuted, fontSize = 12.sp)
            }
            TextButton(onClick = { ZelLogger.clear() }) {
                Text("Clear", color = ZelColors.TextMuted, fontSize = 12.sp)
            }
        }
        if (showLogs) {
            LogPanel(logs.takeLast(30))
        }

        // Input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PremiumTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = "Prompt",
                modifier = Modifier.weight(1f),
                singleLine = false
            )
            GlowButton(
                text = if (isExecuting) "RUNNING…" else "EXECUTE GRAPH",
                enabled = !isExecuting && prompt.isNotBlank(),
                onClick = {
                    val text = prompt.trim()
                    ZelLogger.info("CommandCenter", "execute", "Executing graph with prompt (${text.length} chars)")
                    messages.add(ChatMessage(true, text))
                    prompt = ""
                    viewModel.executeGraph(text)
                }
            )
        }
    }

    if (showDeployDialog) {
        DeployDialog(
            isDeploying = isDeploying,
            deployResult = deployResult,
            onDeploy = { pat, repo -> viewModel.deployToGitHub(pat, repo) },
            onDismiss = {
                showDeployDialog = false
                viewModel.deployResult.value = null
            }
        )
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val accent = if (msg.fromUser) ZelColors.Purple else ZelColors.Emerald
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(16.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column {
                Text(
                    if (msg.fromUser) "YOU" else "SENIOR AGENT",
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(msg.text, color = ZelColors.TextPrimary, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun LogPanel(entries: List<LogEntry>) {
    val fmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val state = rememberLazyListState()
    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) state.scrollToItem(entries.size - 1)
    }
    LazyColumn(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 130.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF060914))
            .border(1.dp, ZelColors.Border, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        if (entries.isEmpty()) {
            item { Text("No log entries yet.", color = ZelColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace) }
        }
        items(entries) { e ->
            val color = when (e.level) {
                "ERROR" -> ZelColors.Danger
                "WARN" -> ZelColors.Amber
                else -> ZelColors.Emerald
            }
            Text(
                text = "${fmt.format(Date(e.timestamp))} ${e.level} ${e.tag}.${e.method}: ${e.message}",
                color = color,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun DeployDialog(
    isDeploying: Boolean,
    deployResult: Boolean?,
    onDeploy: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var pat by remember { mutableStateOf("") }
    var repo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!isDeploying) onDismiss() },
        containerColor = ZelColors.Surface,
        title = { Text("Deploy to GitHub", color = ZelColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "Exports a private repo with main.py, requirements.txt and a workflow. API keys are never exported.",
                    color = ZelColors.TextMuted,
                    fontSize = 12.sp
                )
                Spacer(Modifier.padding(top = 8.dp))
                PremiumTextField(pat, { pat = it }, "Personal Access Token", Modifier.fillMaxWidth(), isPassword = true)
                Spacer(Modifier.padding(top = 8.dp))
                PremiumTextField(repo, { repo = it }, "Repository name", Modifier.fillMaxWidth())
                if (isDeploying) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        color = ZelColors.Emerald
                    )
                }
                when (deployResult) {
                    true -> Text("Deployed successfully ✓", color = ZelColors.Emerald, modifier = Modifier.padding(top = 12.dp))
                    false -> Text("Deploy failed — check the logs.", color = ZelColors.Danger, modifier = Modifier.padding(top = 12.dp))
                    null -> Unit
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isDeploying && pat.isNotBlank() && repo.isNotBlank(),
                onClick = { onDeploy(pat.trim(), repo.trim()) }
            ) {
                Text("Deploy", color = ZelColors.Emerald, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeploying) {
                Text("Close", color = ZelColors.TextMuted)
            }
        }
    )
}
