package com.zelagentic.studio.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zelagentic.studio.data.AgentNode
import com.zelagentic.studio.data.Connection
import com.zelagentic.studio.data.GitHubExporter
import com.zelagentic.studio.data.GraphEngine
import com.zelagentic.studio.data.Project
import com.zelagentic.studio.data.ProjectStore
import com.zelagentic.studio.data.ZelLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProjectStore(app)

    val projects = MutableStateFlow<List<Project>>(emptyList())
    val activeProject = MutableStateFlow<Project?>(null)
    val selectedNode = MutableStateFlow<AgentNode?>(null)

    // UI State
    val isExecuting = MutableStateFlow(false)
    val executionResult = MutableStateFlow<String?>(null)
    val nodeStatuses = MutableStateFlow<Map<String, String>>(emptyMap()) // nodeId -> status
    val isDeploying = MutableStateFlow(false)
    val deployResult = MutableStateFlow<Boolean?>(null)

    init { loadProjects() }

    fun loadProjects() { projects.value = store.loadProjects() }

    fun createProject(name: String) {
        val newProj = Project(java.util.UUID.randomUUID().toString(), name, emptyList(), emptyList())
        store.saveProject(newProj)
        loadProjects()
        nodeStatuses.value = emptyMap()
        activeProject.value = newProj
    }

    fun openProject(project: Project) {
        nodeStatuses.value = emptyMap()
        activeProject.value = project
    }

    fun deleteProject(id: String) {
        store.deleteProject(id)
        if (activeProject.value?.id == id) activeProject.value = null
        loadProjects()
    }

    fun addNode(node: AgentNode) {
        val proj = activeProject.value ?: return
        val updated = proj.copy(nodes = proj.nodes + node)
        store.saveProject(updated)
        activeProject.value = updated
    }

    fun deleteNode(nodeId: String) {
        val proj = activeProject.value ?: return
        val updated = proj.copy(
            nodes = proj.nodes.filter { it.id != nodeId },
            connections = proj.connections.filter { it.fromNodeId != nodeId && it.toNodeId != nodeId }
        )
        store.saveProject(updated)
        activeProject.value = updated
        selectedNode.value = null
    }

    fun updateNodePosition(nodeId: String, dx: Float, dy: Float) {
        val proj = activeProject.value ?: return
        val updatedNodes = proj.nodes.map {
            if (it.id == nodeId) it.copy(x = it.x + dx, y = it.y + dy) else it
        }
        activeProject.value = proj.copy(nodes = updatedNodes)
    }

    /** Persists the in-memory active project (called when a drag gesture ends). */
    fun persistActive() {
        val proj = activeProject.value ?: return
        store.saveProject(proj)
    }

    fun saveNodeConfig(node: AgentNode) {
        val proj = activeProject.value ?: return
        val updatedNodes = proj.nodes.map {
            when {
                it.id == node.id -> node
                node.isSenior && it.isSenior -> it.copy(isSenior = false) // only one Senior Agent
                else -> it
            }
        }
        val updated = proj.copy(nodes = updatedNodes)
        store.saveProject(updated)
        activeProject.value = updated
        selectedNode.value = null
    }

    fun addConnection(fromId: String, toId: String) {
        val proj = activeProject.value ?: return
        val updated = proj.copy(connections = proj.connections + Connection(fromId, toId))
        store.saveProject(updated)
        activeProject.value = updated
    }

    fun executeGraph(prompt: String) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            isExecuting.value = true
            executionResult.value = null
            nodeStatuses.value = emptyMap()
            try {
                val result = GraphEngine.executePipeline(proj, prompt) { nodeId, status ->
                    nodeStatuses.value = nodeStatuses.value + (nodeId to status)
                }
                executionResult.value = result
            } catch (e: Exception) {
                ZelLogger.error("MainViewModel", "executeGraph", "Execution failed: ${e.message}", e)
                executionResult.value = "Error: ${e.message}"
            } finally {
                isExecuting.value = false
            }
        }
    }

    fun deployToGitHub(pat: String, repoName: String) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            isDeploying.value = true
            deployResult.value = GitHubExporter.exportProject(pat, repoName, proj)
            isDeploying.value = false
        }
    }
}
