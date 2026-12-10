package com.zelagentic.studio.data

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

object GitHubExporter {
    private val client = OkHttpClient()
    private val gson = Gson()
    private val jsonMedia = "application/json".toMediaType()
    private const val API = "https://api.github.com"

    private val PY_BODY = """
def main():
    print("Project:", GRAPH["name"])
    by_id = {n["id"]: n for n in GRAPH["nodes"]}
    for n in GRAPH["nodes"]:
        role = "SENIOR" if n.get("isSenior") else n.get("nodeType")
        env_name = "ZEL_KEY_" + n["id"].replace("-", "_")
        has_key = "set" if os.environ.get(env_name) else "missing"
        print("[" + str(role) + "] " + n["title"])
        print("    model    : " + n["model"])
        print("    base_url : " + n["baseUrl"])
        print("    api key  : " + has_key + " (env " + env_name + ")")
    print("Connections:")
    for c in GRAPH["connections"]:
        a = by_id.get(c["fromNodeId"], {}).get("title", c["fromNodeId"])
        b = by_id.get(c["toNodeId"], {}).get("title", c["toNodeId"])
        print("    " + a + " -> " + b)


if __name__ == "__main__":
    main()
""".trimIndent()

    private const val REQUIREMENTS = "fastapi\nuvicorn\nrequests\n"

    private const val WORKFLOW = """name: Backend
on:
  push:
    branches: [ main ]
  workflow_dispatch:
jobs:
  run:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-python@v5
        with:
          python-version: '3.11'
      - run: pip install -r requirements.txt
      - run: python main.py
"""

    suspend fun exportProject(pat: String, repoName: String, project: Project): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val login = fetchLogin(pat)
                if (login == null) {
                    ZelLogger.error("GitHubExporter", "exportProject", "Could not resolve GitHub user (bad PAT?)")
                    return@withContext false
                }

                // Create repo (422 = already exists; continue and try to push files).
                val createBody = JsonObject().apply {
                    addProperty("name", repoName)
                    addProperty("private", true)
                }
                val createReq = authed(pat, "$API/user/repos")
                    .post(gson.toJson(createBody).toRequestBody(jsonMedia))
                    .build()
                client.newCall(createReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful && resp.code != 422) {
                        ZelLogger.error("GitHubExporter", "exportProject", "Create repo failed HTTP ${resp.code}: ${raw.take(300)}")
                        return@withContext false
                    }
                    if (resp.code == 422) {
                        ZelLogger.warn("GitHubExporter", "exportProject", "Repo '$repoName' already exists, continuing")
                    }
                }

                val files = linkedMapOf(
                    "main.py" to buildMainPy(project),
                    "requirements.txt" to REQUIREMENTS,
                    ".github/workflows/backend.yml" to WORKFLOW
                )

                for ((path, content) in files) {
                    if (!putFile(pat, login, repoName, path, content)) {
                        return@withContext false
                    }
                }
                ZelLogger.info("GitHubExporter", "exportProject", "Exported to $login/$repoName")
                true
            } catch (e: Exception) {
                ZelLogger.error("GitHubExporter", "exportProject", "Export failed: ${e.message}", e)
                false
            }
        }

    private fun authed(pat: String, url: String): Request.Builder =
        Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $pat")
            .addHeader("Accept", "application/vnd.github+json")
            .addHeader("X-GitHub-Api-Version", "2022-11-28")

    private fun fetchLogin(pat: String): String? {
        val req = authed(pat, "$API/user").get().build()
        return client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                ZelLogger.error("GitHubExporter", "fetchLogin", "HTTP ${resp.code}: ${raw.take(300)}")
                null
            } else {
                gson.fromJson(raw, JsonObject::class.java).get("login")?.asString
            }
        }
    }

    private fun putFile(pat: String, user: String, repo: String, path: String, content: String): Boolean {
        val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val body = JsonObject().apply {
            addProperty("message", "Add $path from Zel Agentic Studio")
            addProperty("content", encoded)
        }
        val req = authed(pat, "$API/repos/$user/$repo/contents/$path")
            .put(gson.toJson(body).toRequestBody(jsonMedia))
            .build()
        return client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                ZelLogger.error("GitHubExporter", "putFile", "PUT $path failed HTTP ${resp.code}: ${raw.take(300)}")
            }
            resp.isSuccessful
        }
    }

    private fun buildMainPy(project: Project): String {
        // API keys are never exported; the generated backend reads them from env vars.
        val safe = project.copy(nodes = project.nodes.map { it.copy(apiKey = "") })
        // A JSON string literal is also a valid Python string literal.
        val literal = gson.toJson(gson.toJson(safe))
        return "import json\nimport os\n\nGRAPH_JSON = " + literal + "\nGRAPH = json.loads(GRAPH_JSON)\n\n" + PY_BODY + "\n"
    }
}
