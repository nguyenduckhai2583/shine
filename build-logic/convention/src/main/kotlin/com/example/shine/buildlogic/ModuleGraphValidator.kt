package com.example.shine.buildlogic

import java.io.Serializable

class ModuleDependency(
    val configuration: String,
    val targetPath: String,
    val isUnitTestOnly: Boolean,
) : Serializable

class ExternalDependency(
    val configuration: String,
    val group: String,
    val name: String,
    val isUnitTestOnly: Boolean,
) : Serializable

class ModuleSnapshot(
    val path: String,
    val androidPluginIds: List<String>,
    val projectDependencies: List<ModuleDependency>,
    val externalDependencies: List<ExternalDependency>,
) : Serializable

private val ALLOWED_FEATURE_API_CORE_DEPS = setOf(
    ":core:model",
    ":core:navigation",
    ":core:common",
)

private val FORBIDDEN_PURE_JVM_GROUPS = listOf(
    "androidx.",
    "com.android.",
    "android.",
)

fun isUnitTestOnlyConfiguration(name: String): Boolean {
    val lower = name.lowercase()
    return lower.contains("test") && !lower.contains("testfixtures")
}

fun validateModuleGraph(modules: List<ModuleSnapshot>): List<String> =
    modules.flatMap { module ->
        buildList {
            if (module.path.isFeatureImplPath()) addAll(validateFeatureImpl(module))
            if (module.path.isFeatureApiPath()) addAll(validateFeatureApi(module))
            if (module.path.isCorePath()) addAll(validateCore(module))
            if (module.path == ":core:model") addAll(validateCoreModel(module))
        }
    }.distinct().sorted()

/** Rule 1: `:feature:*:impl` must not depend on another `:feature:*:impl` or `:app`. */
private fun validateFeatureImpl(module: ModuleSnapshot): List<String> = buildList {
    for (dep in module.projectDependencies) {
        if (dep.targetPath.isFeatureImplPath() && dep.targetPath != module.path) {
            add("${module.path} (${dep.configuration}) must not depend on another feature impl ${dep.targetPath}; depend on its :api module instead.")
        }
        if (dep.targetPath == ":app") {
            add("${module.path} (${dep.configuration}) must not depend on :app.")
        }
    }
}

/**
 * Rule 2: `:feature:*:api` must stay lightweight — no `:app`, no `:feature:*:impl`,
 * and only whitelisted `:core:*` deps (outside unit tests).
 */
private fun validateFeatureApi(module: ModuleSnapshot): List<String> = buildList {
    for (dep in module.projectDependencies) {
        if (dep.targetPath == ":app") {
            add("${module.path} (${dep.configuration}) must not depend on :app.")
        }
        if (dep.targetPath.isFeatureImplPath()) {
            add("${module.path} (${dep.configuration}) must not depend on feature impl ${dep.targetPath}.")
        }
        if (!dep.isUnitTestOnly && dep.targetPath.isCorePath() && dep.targetPath !in ALLOWED_FEATURE_API_CORE_DEPS) {
            add("${module.path} (${dep.configuration}) must not depend on core implementation module ${dep.targetPath} (allowed: $ALLOWED_FEATURE_API_CORE_DEPS).")
        }
    }
}

/** Rule 3: `:core:*` (including `:core:testing`) must never depend upward on `:feature:*` or `:app`. */
private fun validateCore(module: ModuleSnapshot): List<String> = buildList {
    for (dep in module.projectDependencies) {
        if (dep.targetPath.startsWith(":feature:") || dep.targetPath == ":app") {
            add("${module.path} (${dep.configuration}) must not depend on ${dep.targetPath}.")
        }
    }
}

/**
 * Rule 4: `:core:model` must remain pure JVM — no Android plugins, no other project deps,
 * and no Android libraries (outside unit tests).
 */
private fun validateCoreModel(module: ModuleSnapshot): List<String> = buildList {
    if (module.androidPluginIds.isNotEmpty()) {
        add(":core:model must remain a pure JVM module, but applies Android plugin(s): ${module.androidPluginIds}.")
    }
    for (dep in module.projectDependencies) {
        if (!dep.isUnitTestOnly && dep.targetPath != ":core:model") {
            add(":core:model (${dep.configuration}) must not depend on project ${dep.targetPath}.")
        }
    }
    for (ext in module.externalDependencies) {
        if (!ext.isUnitTestOnly && FORBIDDEN_PURE_JVM_GROUPS.any { ext.group.startsWith(it) }) {
            add(":core:model (${ext.configuration}) must not depend on Android library ${ext.group}:${ext.name}.")
        }
    }
}

private fun String.isFeatureImplPath(): Boolean = startsWith(":feature:") && endsWith(":impl")
private fun String.isFeatureApiPath(): Boolean = startsWith(":feature:") && endsWith(":api")
private fun String.isCorePath(): Boolean = startsWith(":core:")
