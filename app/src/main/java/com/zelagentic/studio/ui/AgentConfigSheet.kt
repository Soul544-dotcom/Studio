package com.zelagentic.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.viewmodel.MainViewModel

private data class ProviderPreset(val label: String, val baseUrl: String, val model: String)

private val Presets = listOf(
    ProviderPreset("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
    ProviderPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
    ProviderPreset("OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentConfigSheet(node: AgentNode, viewModel: MainViewModel) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(node.id) { mutableStateOf(node.title) }
    var baseUrl by remember(node.id) { mutableStateOf(node.baseUrl) }
    var apiKey by remember(node.id) { mutableStateOf(node.apiKey) }
    var model by remember(node.id) { mutableStateOf(node.model) }
    var systemPrompt by remember(node.id) { mutableStateOf(node.systemPrompt) }
    var isSenior by remember(node.id) { mutableStateOf(node.isSenior) }

    ModalBottomSheet(
        onDismissRequest = { viewModel.selectedNode.value = null },
        sheetState = sheetState,
        containerColor = ZelColors.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Configure ${node.nodeType}",
                color = ZelColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            SectionLabel("Identity")
            PremiumTextField(title, { title = it }, "Title", Modifier.fillMaxWidth())

            SectionLabel("Provider preset")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Presets.forEach { preset ->
                    ZelChip(
                        text = preset.label,
                        selected = baseUrl == preset.baseUrl,
                        onClick = {
                            baseUrl = preset.baseUrl
                            model = preset.model
                        },
                        accent = ZelColors.Purple
                    )
                }
            }

            SectionLabel("LLM connection")
            PremiumTextField(baseUrl, { baseUrl = it }, "Base URL", Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            PremiumTextField(apiKey, { apiKey = it }, "API Key", Modifier.fillMaxWidth(), isPassword = true)
            Spacer(Modifier.height(8.dp))
            PremiumTextField(model, { model = it }, "Model", Modifier.fillMaxWidth())

            SectionLabel("System prompt")
            PremiumTextField(
                value = systemPrompt,
                onValueChange = { systemPrompt = it },
                label = "System prompt",
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                minLines = 4
            )

            if (node.nodeType == "AGENT") {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Senior Agent", color = ZelColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text("Entry point that orchestrates the graph", color = ZelColors.TextMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = isSenior,
                        onCheckedChange = { isSenior = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ZelColors.Emerald,
                            checkedTrackColor = ZelColors.Emerald.copy(alpha = 0.35f)
                        )
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlowButton(
                    text = "DELETE",
                    onClick = { viewModel.deleteNode(node.id) },
                    modifier = Modifier.weight(1f),
                    accent = ZelColors.Danger
                )
                GlowButton(
                    text = "SAVE",
                    onClick = {
                        viewModel.saveNodeConfig(
                            node.copy(
                                title = title.trim().ifBlank { node.title },
                                baseUrl = baseUrl.trim(),
                                apiKey = apiKey.trim(),
                                model = model.trim(),
                                systemPrompt = systemPrompt,
                                isSenior = node.nodeType == "AGENT" && isSenior
                            )
                        )
                    },
                    modifier = Modifier.weight(2f)
                )
            }
        }
    }
}
