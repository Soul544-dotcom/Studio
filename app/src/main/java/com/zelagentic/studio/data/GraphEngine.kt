package com.zelagentic.studio.data

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

object GraphEngine {
    private val client = OkHttpClient()
    private val gson = Gson()
    private val jsonMedia = "application/json".toMediaType()

    // Executes the pipeline starting from the Senior Agent
    suspend fun executePipeline(
        project: Project,
        userPrompt: String,
        onNodeUpdate: (String, String) -> Unit // nodeId, status (THINKING, DONE, ERROR)
    ): String = withContext(Dispatchers.IO) {
        val senior = project.nodes.firstOrNull { it.isSenior }
        if (senior == null) {
            val ex = IllegalStateException("No Senior Agent node found. Mark one agent as Senior in its config.")
            ZelLogger.error("GraphEngine", "executePipeline", ex.message ?: "No senior agent", ex)
            throw ex
        }

        // Simulated delegation: nodes wired to/from the senior are marked as working.
        val delegates = project.connections
            .filter { it.fromNodeId == senior.id || it.toNodeId == senior.id }
            .map { if (it.fromNodeId == senior.id) it.toNodeId else it.fromNodeId }
            .distinct()

        onNodeUpdate(senior.id, "THINKING")
        delegates.forEach { onNodeUpdate(it, "THINKING") }
        ZelLogger.info("GraphEngine", "executePipeline", "Senior '${senior.title}' started with ${delegates.size} delegate(s)")

        try {
            val systemContent = buildString {
                append(senior.systemPrompt)
                if (isNotEmpty()) append("\n\n")
                append(describeGraph(project))
            }

            val messages = JsonArray()
            messages.add(JsonObject().apply {
                addProperty("role", "system")
                addProperty("content", systemContent)
            })
            messages.add(JsonObject().apply {
                addProperty("role", "user")
                addProperty("content", userPrompt)
            })
            val bodyJson = JsonObject().apply {
                addProperty("model", senior.model)
                add("messages", messages)
            }

            val url = senior.baseUrl.trimEnd('/') + "/chat/completions"
            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer ${senior.apiKey}")
                .addHeader("Content-Type", "application/json")
                .post(gson.toJson(bodyJson).toRequestBody(jsonMedia))
                .build()

            val content = client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code}: ${raw.take(300)}")
                }
                val root = gson.fromJson(raw, JsonObject::class.java)
                root.getAsJsonArray("choices")
                    .get(0).asJsonObject
                    .getAsJsonObject("message")
                    .get("content").asString
            }

            delegates.forEach { onNodeUpdate(it, "DONE") }
            onNodeUpdate(senior.id, "DONE")
            content
        } catch (e: Exception) {
            ZelLogger.error("GraphEngine", "executePipeline", "Pipeline failed: ${e.message}", e)
            delegates.forEach { onNodeUpdate(it, "ERROR") }
            onNodeUpdate(senior.id, "ERROR")
            throw e
        }
    }

    private fun describeGraph(project: Project): String {
        val byId = project.nodes.associateBy { it.id }
        return buildString {
            append("You are the Senior Agent of the multi-agent graph \"${project.name}\".\n")
            append("Nodes:\n")
            project.nodes.forEach { n ->
                val role = if (n.isSenior) "SENIOR" else n.nodeType
                append("- [$role] ${n.title} (model: ${n.model})\n")
            }
            append("Connections:\n")
            if (project.connections.isEmpty()) {
                append("- (none)\n")
            }
            project.connections.forEach { c ->
                val a = byId[c.fromNodeId]?.title ?: c.fromNodeId
                val b = byId[c.toNodeId]?.title ?: c.toNodeId
                append("- $a -> $b\n")
            }
            append("Analyze the graph structure, delegate mentally to the connected agents, and return one synthesized answer.")
        }
    }
}
