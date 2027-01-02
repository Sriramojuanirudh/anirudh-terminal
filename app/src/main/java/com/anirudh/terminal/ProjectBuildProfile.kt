package com.anirudh.terminal

/**
 * A conservative project classification. Detection is read-only: it never installs
 * dependencies, executes project scripts, or assumes a runtime is available.
 */
internal data class ProjectBuildProfile(
    val id: String,
    val title: String,
    val detectedFiles: List<String>,
    val suggestedNextSteps: List<String>,
    val executionAvailable: Boolean = false
)

internal object ProjectBuildDetector {
    fun detect(paths: Collection<String>): ProjectBuildProfile {
        val normalized = paths.map { it.replace('\\', '/').trimStart('/').lowercase() }.toSet()
        fun has(vararg names: String) = names.any { it in normalized }

        return when {
            has("app/build.gradle", "app/build.gradle.kts") &&
                has("settings.gradle", "settings.gradle.kts") ->
                ProjectBuildProfile(
                    id = "android-gradle",
                    title = "Android / Gradle project",
                    detectedFiles = listOfNotNull(
                        "settings.gradle.kts".takeIf { it in normalized }
                            ?: "settings.gradle".takeIf { it in normalized },
                        "app/build.gradle.kts".takeIf { it in normalized }
                            ?: "app/build.gradle".takeIf { it in normalized },
                        "gradlew".takeIf { it in normalized }
                    ),
                    suggestedNextSteps = listOf(
                        "Inspect Gradle plugins and Android SDK requirements.",
                        "Add or verify the Gradle wrapper before attempting a build.",
                        "Run unit tests before producing an APK."
                    )
                )

            has("build.gradle", "build.gradle.kts", "settings.gradle", "settings.gradle.kts") ->
                ProjectBuildProfile(
                    id = "gradle-jvm",
                    title = "Gradle / JVM project",
                    detectedFiles = normalized.filter {
                        it == "build.gradle" || it == "build.gradle.kts" ||
                            it == "settings.gradle" || it == "settings.gradle.kts"
                    }.sorted(),
                    suggestedNextSteps = listOf(
                        "Inspect the Gradle plugins and JVM toolchain version.",
                        "Verify the Gradle wrapper and dependency repositories.",
                        "Run the project's test task before packaging."
                    )
                )

            has("package.json") ->
                ProjectBuildProfile(
                    id = "node",
                    title = "Node.js project",
                    detectedFiles = listOfNotNull(
                        "package.json".takeIf { it in normalized },
                        "package-lock.json".takeIf { it in normalized },
                        "pnpm-lock.yaml".takeIf { it in normalized },
                        "yarn.lock".takeIf { it in normalized }
                    ),
                    suggestedNextSteps = listOf(
                        "Inspect package.json scripts and the required Node.js version.",
                        "Prefer the lockfile's package manager for reproducible installs.",
                        "Review scripts before running them."
                    )
                )

            has("pyproject.toml", "requirements.txt", "main.py", "app.py") ->
                ProjectBuildProfile(
                    id = "python",
                    title = "Python project",
                    detectedFiles = listOfNotNull(
                        "pyproject.toml".takeIf { it in normalized },
                        "requirements.txt".takeIf { it in normalized },
                        "main.py".takeIf { it in normalized },
                        "app.py".takeIf { it in normalized }
                    ),
                    suggestedNextSteps = listOf(
                        "Inspect pyproject.toml or requirements.txt for dependencies.",
                        "Choose an isolated virtual environment for this project.",
                        "Run tests before starting the application."
                    )
                )

            has("index.html") ->
                ProjectBuildProfile(
                    id = "static-web",
                    title = "Static web project",
                    detectedFiles = listOf("index.html"),
                    suggestedNextSteps = listOf(
                        "Inspect linked CSS and JavaScript assets.",
                        "Check that local asset paths stay inside the project.",
                        "Use the offline preview renderer for supported HTML, CSS and JavaScript."
                    )
                )

            else ->
                ProjectBuildProfile(
                    id = "unknown",
                    title = "Project type not detected",
                    detectedFiles = emptyList(),
                    suggestedNextSteps = listOf(
                        "Add a recognised project manifest or entry file.",
                        "Keep source files inside the project workspace."
                    )
                )
        }
    }
}
