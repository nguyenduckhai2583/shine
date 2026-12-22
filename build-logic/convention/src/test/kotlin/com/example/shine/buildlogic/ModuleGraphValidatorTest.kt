package com.example.shine.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleGraphValidatorTest {

    @Test
    fun validGraph_returnsNoViolations() {
        val modules = listOf(
            snapshot(
                path = ":core:model",
                externalDeps = listOf(ext("implementation", "org.jetbrains.kotlinx", "kotlinx-serialization-json")),
            ),
            snapshot(
                path = ":core:testing",
                projectDeps = listOf(dep("api", ":core:model")),
            ),
            snapshot(
                path = ":feature:channel:api",
                projectDeps = listOf(
                    dep("api", ":core:navigation"),
                    dep("testImplementation", ":core:testing"),
                ),
            ),
            snapshot(
                path = ":feature:channel:impl",
                projectDeps = listOf(
                    dep("implementation", ":core:data"),
                    dep("implementation", ":feature:channel:api"),
                    dep("implementation", ":feature:home:api"),
                    dep("testImplementation", ":feature:shortcut:api"),
                ),
            ),
        )

        assertEquals(emptyList<String>(), validateModuleGraph(modules))
    }

    @Test
    fun featureImpl_dependingOnOtherFeatureImpl_isRejected() {
        val modules = listOf(
            snapshot(
                path = ":feature:home:impl",
                projectDeps = listOf(dep("implementation", ":feature:channel:impl")),
            ),
        )

        val violations = validateModuleGraph(modules)
        assertEquals(1, violations.size)
        assertTrue(violations.first().contains(":feature:channel:impl"))
    }

    @Test
    fun featureApi_dependingOnCoreDataOrFeatureImpl_isRejected() {
        val modules = listOf(
            snapshot(
                path = ":feature:dm:api",
                projectDeps = listOf(
                    dep("api", ":core:data"),
                    dep("implementation", ":feature:home:impl"),
                ),
            ),
        )

        val violations = validateModuleGraph(modules)
        assertEquals(2, violations.size)
    }

    @Test
    fun coreModule_dependingOnFeature_isRejected() {
        val modules = listOf(
            snapshot(
                path = ":core:testing",
                projectDeps = listOf(dep("api", ":feature:shortcut:api")),
            ),
        )

        val violations = validateModuleGraph(modules)
        assertEquals(1, violations.size)
        assertTrue(violations.first().contains(":feature:shortcut:api"))
    }

    @Test
    fun coreModel_withAndroidPluginOrAndroidxDep_isRejected() {
        val modules = listOf(
            snapshot(
                path = ":core:model",
                androidPlugins = listOf("com.android.library"),
                externalDeps = listOf(ext("implementation", "androidx.core", "core-ktx")),
            ),
        )

        val violations = validateModuleGraph(modules)
        assertEquals(2, violations.size)
    }

    @Test
    fun renderMermaidModuleGraph_excludesAppAndTestsByDefault() {
        val modules = listOf(
            snapshot(
                path = ":app",
                projectDeps = listOf(dep("implementation", ":feature:home:impl")),
            ),
            snapshot(
                path = ":feature:home:impl",
                projectDeps = listOf(
                    dep("implementation", ":core:data"),
                    dep("testImplementation", ":core:testing"),
                ),
            ),
            snapshot(
                path = ":core:data",
                projectDeps = listOf(dep("api", ":core:model")),
            ),
            snapshot(path = ":core:model"),
        )

        val diagram = renderMermaidModuleGraph(modules)
        assertTrue(diagram.contains("subgraph FeatureImpl"))
        assertTrue(diagram.contains("subgraph Core"))
        assertTrue(diagram.contains("feature_home_impl --> core_data"))
        assertTrue(diagram.contains("core_data ==> core_model"))
        assertTrue(!diagram.contains("app[\":app\"]"))
        assertTrue(!diagram.contains("core_testing"))
    }

    @Test
    fun renderMermaidModuleGraph_withRootModule_printsOnlyReachableSubgraph() {
        val modules = listOf(
            snapshot(
                path = ":feature:home:impl",
                projectDeps = listOf(dep("implementation", ":core:model")),
            ),
            snapshot(
                path = ":feature:alarm:impl",
                projectDeps = listOf(dep("implementation", ":core:alarm")),
            ),
            snapshot(path = ":core:model"),
            snapshot(path = ":core:alarm"),
        )

        val diagram = renderMermaidModuleGraph(modules, rootModule = ":feature:home:impl")
        assertTrue(diagram.contains("feature_home_impl --> core_model"))
        assertTrue(!diagram.contains("feature_alarm_impl"))
        assertTrue(!diagram.contains("core_alarm"))
    }

    private fun snapshot(
        path: String,
        androidPlugins: List<String> = emptyList(),
        projectDeps: List<ModuleDependency> = emptyList(),
        externalDeps: List<ExternalDependency> = emptyList(),
    ) = ModuleSnapshot(
        path = path,
        androidPluginIds = androidPlugins,
        projectDependencies = projectDeps,
        externalDependencies = externalDeps,
    )

    private fun dep(config: String, target: String) = ModuleDependency(
        configuration = config,
        targetPath = target,
        isUnitTestOnly = isUnitTestOnlyConfiguration(config),
    )

    private fun ext(config: String, group: String, name: String) = ExternalDependency(
        configuration = config,
        group = group,
        name = name,
        isUnitTestOnly = isUnitTestOnlyConfiguration(config),
    )
}
