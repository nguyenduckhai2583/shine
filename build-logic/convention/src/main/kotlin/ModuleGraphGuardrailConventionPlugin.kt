import com.example.shine.buildlogic.ExternalDependency
import com.example.shine.buildlogic.ModuleDependency
import com.example.shine.buildlogic.ModuleSnapshot
import com.example.shine.buildlogic.isUnitTestOnlyConfiguration
import com.example.shine.buildlogic.renderMermaidModuleGraph
import com.example.shine.buildlogic.validateModuleGraph
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

abstract class CheckModuleGraphTask : DefaultTask() {

    @get:Input
    abstract val modules: ListProperty<ModuleSnapshot>

    @TaskAction
    fun check() {
        val snapshotList = modules.get()
        val violations = validateModuleGraph(snapshotList)
        if (violations.isNotEmpty()) {
            val report = violations.joinToString(separator = "\n") { "  - $it" }
            throw GradleException(
                "Module graph guardrail failed with ${violations.size} violation(s):\n$report",
            )
        }
        logger.lifecycle("Module graph guardrail passed (${snapshotList.size} modules checked).")
    }
}

abstract class PrintModuleGraphTask : DefaultTask() {

    @get:Input
    abstract val modules: ListProperty<ModuleSnapshot>

    @get:Input
    @get:Optional
    abstract val rootModule: Property<String>

    @get:Input
    abstract val includeApp: Property<Boolean>

    @get:Input
    abstract val includeTests: Property<Boolean>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun printGraph() {
        val selectedRoot = rootModule.orNull?.takeIf { it.isNotBlank() }
        val diagram = renderMermaidModuleGraph(
            modules = modules.get(),
            rootModule = selectedRoot,
            includeApp = includeApp.get(),
            includeTests = includeTests.get(),
        )
        val out = outputFile.get().asFile
        out.parentFile.mkdirs()
        val title = if (selectedRoot != null) "Module Dependency Graph ($selectedRoot)" else "Module Dependency Graph"
        out.writeText("# $title\n\n```mermaid\n$diagram\n```\n")
        logger.lifecycle("Module graph written to: ${out.toURI()}")
    }
}

@Suppress("unused")
class ModuleGraphGuardrailConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        val checkTask = target.tasks.register("checkModuleGraph", CheckModuleGraphTask::class.java) {
            group = "verification"
            description = "Verifies Shine multi-module architecture dependency rules."
        }
        val projectDir = target.layout.projectDirectory
        val printTask = target.tasks.register("printModuleGraph", PrintModuleGraphTask::class.java) {
            group = "help"
            description = "Writes the module dependency graph in Mermaid format to a Markdown file (-Pmodule=..., -PincludeApp=true, -PincludeTests=true, -Poutput=...)."
            rootModule.set(target.providers.gradleProperty("module"))
            includeApp.set(
                target.providers.gradleProperty("includeApp").map { it.toBoolean() }.orElse(false),
            )
            includeTests.set(
                target.providers.gradleProperty("includeTests").map { it.toBoolean() }.orElse(false),
            )
            outputFile.set(
                target.providers.gradleProperty("output")
                    .map { projectDir.file(it) }
                    .orElse(target.layout.buildDirectory.file("reports/module-graph/module-graph.md")),
            )
        }

        target.gradle.projectsEvaluated {
            val androidPlugins = listOf(
                "com.android.application",
                "com.android.library",
                "com.android.test",
            )
            val snapshots = target.subprojects
                .filter { it.buildFile.exists() }
                .map { sub ->
                    val projectDeps = mutableListOf<ModuleDependency>()
                    val externalDeps = mutableListOf<ExternalDependency>()

                    sub.configurations.forEach { config ->
                        val unitTestOnly = isUnitTestOnlyConfiguration(config.name)
                        config.dependencies.forEach { dep ->
                            when (dep) {
                                is ProjectDependency -> projectDeps += ModuleDependency(
                                    configuration = config.name,
                                    targetPath = dep.path,
                                    isUnitTestOnly = unitTestOnly,
                                )

                                is ExternalModuleDependency -> externalDeps += ExternalDependency(
                                    configuration = config.name,
                                    group = dep.group,
                                    name = dep.name,
                                    isUnitTestOnly = unitTestOnly,
                                )
                            }
                        }
                    }

                    ModuleSnapshot(
                        path = sub.path,
                        androidPluginIds = androidPlugins.filter { sub.pluginManager.hasPlugin(it) },
                        projectDependencies = projectDeps,
                        externalDependencies = externalDeps,
                    )
                }

            checkTask.configure {
                modules.set(snapshots)
            }
            printTask.configure {
                modules.set(snapshots)
            }
        }
    }
}
