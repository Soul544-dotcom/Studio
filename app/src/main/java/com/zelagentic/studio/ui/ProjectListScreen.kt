package com.zelagentic.studio.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.viewmodel.MainViewModel

@Composable
fun ProjectListScreen(viewModel: MainViewModel, onOpenProject: () -> Unit) {
    val projects by viewModel.projects.collectAsState()
    var showCreate by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZelColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            "ZEL AGENTIC STUDIO",
            color = ZelColors.Emerald,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            modifier = Modifier.padding(top = 24.dp)
        )
        Text(
            "Projects",
            color = ZelColors.TextPrimary,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (projects.isEmpty()) {
                Text(
                    "No projects yet. Create one to start wiring agents together.",
                    color = ZelColors.TextMuted,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(projects, key = { it.id }) { project ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.openProject(project)
                                onOpenProject()
                            },
                        borderColor = if (project.nodes.any { it.isSenior }) ZelColors.Emerald.copy(alpha = 0.5f) else ZelColors.Border
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.name, color = ZelColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${project.nodes.size} nodes · ${project.connections.size} wires",
                                    color = ZelColors.TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(onClick = { viewModel.deleteProject(project.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ZelColors.Danger)
                            }
                        }
                    }
                }
            }
        }

        GlowButton(
            text = "+ NEW PROJECT",
            onClick = { showCreate = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        )
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = ZelColors.Surface,
            title = { Text("New Project", color = ZelColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                PremiumTextField(name, { name = it }, "Project name", Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.createProject(name.trim())
                        showCreate = false
                        onOpenProject()
                    }
                ) { Text("Create", color = ZelColors.Emerald, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel", color = ZelColors.TextMuted) }
            }
        )
    }
}
