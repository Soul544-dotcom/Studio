package com.zelagentic.studio.data

data class AgentNode(
    val id: String,
    val title: String,
    val nodeType: String, // "AGENT", "TOOL", "INPUT"
    val x: Float,
    val y: Float,
    val baseUrl: String = "https://api.groq.com/openai/v1",
    val apiKey: String = "",
    val model: String = "llama-3.3-70b-versatile",
    val systemPrompt: String = "",
    val isSenior: Boolean = false
)

data class Connection(val fromNodeId: String, val toNodeId: String)

data class Project(
    val id: String,
    val name: String,
    val nodes: List<AgentNode>,
    val connections: List<Connection>,
    val indexHtml: String = ""
)
