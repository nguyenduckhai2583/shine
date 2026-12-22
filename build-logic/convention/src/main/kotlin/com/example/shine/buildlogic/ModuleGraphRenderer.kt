package com.example.shine.buildlogic

private enum class EdgeStyle(val arrow: String, val priority: Int) {
    API("==>", 3),
    IMPLEMENTATION("-->", 2),
    TEST("-.->", 1),
}

/**
 * Renders the module dependency graph as a layered Mermaid `flowchart TB` diagram:
 * - Groups modules into subgraphs (`App`, `Feature (:impl)`, `Feature (:api)`, `Core`).
 * - Uses arrow styles to distinguish dependency types: `==>` (`api`), `-->` (`implementation`), `-.->` (test).
 * - By default excludes `:app` and unit-test-only dependencies; pass [rootModule] to render a single subgraph.
 */
fun renderMermaidModuleGraph(
    modules: List<ModuleSnapshot>,
    rootModule: String? = null,
    includeApp: Boolean = false,
    includeTests: Boolean = false,
): String {
    val edgesBySource = modules
        .filter { includeApp || it.path != ":app" || it.path == rootModule }
        .associate { module ->
            val bestByTarget = linkedMapOf<String, EdgeStyle>()
            for (dep in module.projectDependencies) {
                if (!includeTests && dep.isUnitTestOnly) continue
                if (dep.targetPath == module.path) continue
                if (!includeApp && dep.targetPath == ":app") continue

                val style = when {
                    dep.isUnitTestOnly -> EdgeStyle.TEST
                    dep.configuration.endsWith("api", ignoreCase = true) -> EdgeStyle.API
                    else -> EdgeStyle.IMPLEMENTATION
                }
                val existing = bestByTarget[dep.targetPath]
                if (existing == null || style.priority > existing.priority) {
                    bestByTarget[dep.targetPath] = style
                }
            }
            module.path to bestByTarget.entries.sortedBy { it.key }.map { it.key to it.value }
        }

    val selectedSources = if (rootModule != null) {
        val visited = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(rootModule)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (visited.add(current)) {
                edgesBySource[current].orEmpty().forEach { (target, _) -> queue.addLast(target) }
            }
        }
        visited.toList().sorted()
    } else {
        edgesBySource.keys.sorted()
    }

    val edges = selectedSources.flatMap { source ->
        edgesBySource[source].orEmpty().map { (target, style) -> Triple(source, target, style) }
    }
    val nodes = (selectedSources + edges.map { it.second }).distinct().sorted()

    val appNodes = nodes.filter { it == ":app" }
    val featureImplNodes = nodes.filter { it.startsWith(":feature:") && it.endsWith(":impl") }
    val featureApiNodes = nodes.filter { it.startsWith(":feature:") && it.endsWith(":api") }
    val coreNodes = nodes.filter { it.startsWith(":core:") }
    val otherNodes = nodes - (appNodes + featureImplNodes + featureApiNodes + coreNodes).toSet()

    return buildString {
        appendLine("flowchart TB")
        appendLine()

        appendSubgraph("App", "App", appNodes)
        appendSubgraph("FeatureImpl", "Feature (:impl)", featureImplNodes)
        appendSubgraph("FeatureApi", "Feature (:api)", featureApiNodes)
        appendSubgraph("Core", "Core (:core)", coreNodes)
        appendSubgraph("Other", "Other", otherNodes)

        for ((from, to, style) in edges) {
            appendLine("    ${from.toMermaidId()} ${style.arrow} ${to.toMermaidId()}")
        }
    }.trimEnd()
}

private fun StringBuilder.appendSubgraph(
    id: String,
    title: String,
    nodes: List<String>,
) {
    if (nodes.isEmpty()) return
    appendLine("    subgraph $id[\"$title\"]")
    for (node in nodes) {
        appendLine("        ${node.toMermaidId()}[\"${node.shortLabel()}\"]")
    }
    appendLine("    end")
    appendLine()
}

private fun String.shortLabel(): String = when {
    startsWith(":feature:") -> removePrefix(":feature:")
    startsWith(":core:") -> removePrefix(":core:")
    else -> this
}

private fun String.toMermaidId(): String =
    trimStart(':').replace(Regex("[^a-zA-Z0-9_]"), "_")
