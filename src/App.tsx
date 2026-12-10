const FILES = [
  "settings.gradle.kts",
  "build.gradle.kts",
  "gradle.properties",
  "app/build.gradle.kts",
  "app/src/main/AndroidManifest.xml",
  "app/src/main/res/drawable/ic_launcher.xml",
  "…/studio/data/ZelLogger.kt",
  "…/studio/data/Models.kt",
  "…/studio/data/ProjectStore.kt",
  "…/studio/data/GraphEngine.kt",
  "…/studio/data/GitHubExporter.kt",
  "…/studio/viewmodel/MainViewModel.kt",
  "…/studio/ui/Theme.kt",
  "…/studio/ui/Components.kt",
  "…/studio/ui/ProjectListScreen.kt",
  "…/studio/ui/CanvasScreen.kt",
  "…/studio/ui/AgentConfigSheet.kt",
  "…/studio/ui/CommandCenterScreen.kt",
  "…/studio/ui/WebViewScreen.kt",
  "…/studio/MainActivity.kt",
  ".github/workflows/build-apk.yml",
];

export default function App() {
  return (
    <main className="min-h-screen bg-[#0A0E1A] text-slate-200 px-6 py-12">
      <div className="mx-auto max-w-2xl">
        <p className="text-xs font-bold tracking-[0.3em] text-[#00E5A0]">ZEL AGENTIC STUDIO</p>
        <h1 className="mt-2 text-4xl font-extrabold text-white">Native Android project generated</h1>
        <p className="mt-3 text-slate-400">
          Kotlin + Jetpack Compose 3D node-graph agent builder. Build the APK with{" "}
          <code className="rounded bg-white/10 px-1.5 py-0.5 text-[#00E5A0]">gradle assembleDebug</code> or
          via the included GitHub Action.
        </p>

        <div className="mt-8 rounded-2xl border border-white/10 bg-white/5 p-5 shadow-2xl shadow-[#7C4DFF]/10">
          <h2 className="mb-3 text-xs font-bold uppercase tracking-widest text-[#7C4DFF]">File tree</h2>
          <ul className="space-y-1 font-mono text-sm">
            {FILES.map((f) => (
              <li key={f} className="text-slate-300">
                <span className="text-[#00E5A0]">▸</span> {f}
              </li>
            ))}
          </ul>
        </div>
      </div>
    </main>
  );
}
