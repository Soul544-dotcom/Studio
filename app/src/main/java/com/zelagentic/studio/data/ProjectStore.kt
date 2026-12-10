package com.zelagentic.studio.data

import android.content.Context
import com.google.gson.Gson
import java.io.File

/**
 * File-backed project persistence. Methods are synchronous per the ViewModel CONTRACT
 * (project JSON files are tiny, so the main-thread cost is negligible).
 */
class ProjectStore(private val context: Context) {
    private val gson = Gson()
    private val rootDir = File(context.filesDir, "projects")

    private fun ensureDir() {
        if (!rootDir.exists()) {
            rootDir.mkdirs()
        }
    }

    fun loadProjects(): List<Project> {
        return try {
            ensureDir()
            val files = rootDir.listFiles()?.filter { it.isFile && it.extension == "json" } ?: emptyList()
            files.mapNotNull { file ->
                try {
                    gson.fromJson(file.readText(), Project::class.java)
                } catch (e: Exception) {
                    ZelLogger.error("ProjectStore", "loadProjects", "Failed to read ${file.name}", e)
                    null
                }
            }.sortedBy { it.name.lowercase() }
        } catch (e: Exception) {
            ZelLogger.error("ProjectStore", "loadProjects", "Failed to list projects", e)
            emptyList()
        }
    }

    fun saveProject(project: Project) {
        try {
            ensureDir()
            File(rootDir, "${project.id}.json").writeText(gson.toJson(project))
        } catch (e: Exception) {
            ZelLogger.error("ProjectStore", "saveProject", "Failed to save project ${project.id}", e)
        }
    }

    fun deleteProject(id: String) {
        try {
            ensureDir()
            val file = File(rootDir, "$id.json")
            if (file.exists() && !file.delete()) {
                ZelLogger.warn("ProjectStore", "deleteProject", "Could not delete ${file.name}")
            }
        } catch (e: Exception) {
            ZelLogger.error("ProjectStore", "deleteProject", "Failed to delete project $id", e)
        }
    }
}
