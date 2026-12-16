package io.github.allopensource.envy

import org.snakeyaml.engine.v2.api.LoadSettings
import org.snakeyaml.engine.v2.api.lowlevel.Compose
import org.snakeyaml.engine.v2.common.ScalarStyle
import org.snakeyaml.engine.v2.exceptions.YamlEngineException
import org.snakeyaml.engine.v2.nodes.AnchorNode
import org.snakeyaml.engine.v2.nodes.MappingNode
import org.snakeyaml.engine.v2.nodes.Node
import org.snakeyaml.engine.v2.nodes.ScalarNode
import org.snakeyaml.engine.v2.nodes.Tag

/**
 * Flat values from a classpath YAML resource.
 *
 * A null [file] selects `application.yaml`, then `application.yml`. Those default
 * resources are optional. Any other [file] is that classpath resource and no other.
 * A missing explicit resource throws [EnvyLoaderException]. SnakeYAML Engine parses the
 * file as YAML 1.2. The document must be one flat mapping of scalars. Values are
 * kept as literal text so generated loaders parse them the same way they parse
 * environment variables. Null scalars are treated as absent. Nested documents,
 * collections, and multiline scalars are rejected.
 */
internal fun classpathYamlValues(file: String? = null): Map<String, String> {
    val name = file?.trim()?.removePrefix("/")?.takeIf { it.isNotEmpty() }
    if (name == null) {
        val loaded = readFile(listOf("application.yaml", "application.yml")) ?: return emptyMap()
        return parseFlatYaml(loaded.name, loaded.text)
    }
    val loaded = readFile(listOf(name))
        ?: throw EnvyLoaderException("Classpath resource \"$name\" was not found")
    return parseFlatYaml(loaded.name, loaded.text)
}

private fun readFile(names: List<String>): YamlResource? {
    val loaders = listOfNotNull(
        Thread.currentThread().contextClassLoader,
        EnvyValues::class.java.classLoader,
    ).distinct()
    for (name in names) {
        for (loader in loaders) {
            val text = loader.getResourceAsStream(name)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?.removePrefix("\uFEFF")
            if (text != null) {
                return YamlResource(name, text)
            }
        }
    }
    return null
}

private data class YamlResource(val name: String, val text: String)

private fun parseFlatYaml(fileName: String, text: String): Map<String, String> {
    val settings = LoadSettings.builder()
        .setLabel(fileName)
        .setAllowDuplicateKeys(false)
        .build()
    val documents = try {
        Compose(settings).composeAllFromString(text).toList()
    } catch (exception: YamlEngineException) {
        throw EnvyLoaderException("Invalid $fileName: ${exception.message}", exception)
    }
    val root = when (documents.size) {
        0 -> return emptyMap()
        1 -> documents.first()
        else -> throw EnvyLoaderException("Invalid $fileName: multiple documents are not supported")
    }
    val mapping = root as? MappingNode
        ?: throw EnvyLoaderException("Invalid $fileName: expected a flat mapping of scalars")
    val values = linkedMapOf<String, String>()
    val seen = mutableSetOf<String>()
    for (entry in mapping.value) {
        val keyNode = unwrap(entry.keyNode) as? ScalarNode
            ?: throw EnvyLoaderException("Invalid $fileName: mapping keys must be scalars")
        if (keyNode.value.isEmpty()) {
            throw EnvyLoaderException("Invalid $fileName at line ${lineOf(keyNode)}: expected a key")
        }
        if (!seen.add(keyNode.value)) {
            throw EnvyLoaderException(
                "Invalid $fileName at line ${lineOf(keyNode)}: duplicate key \"${keyNode.value}\"",
            )
        }
        when (val valueNode = unwrap(entry.valueNode)) {
            is ScalarNode -> {
                val scalar = scalarValue(fileName, valueNode) ?: continue
                values[keyNode.value] = scalar
            }
            else -> throw EnvyLoaderException(
                "Invalid $fileName at line ${lineOf(valueNode)}: only scalar values are supported",
            )
        }
    }
    return values
}

private fun unwrap(node: Node): Node {
    var current = node
    while (current is AnchorNode) {
        current = current.realNode
    }
    return current
}

private fun scalarValue(fileName: String, node: ScalarNode): String? {
    if (node.scalarStyle == ScalarStyle.LITERAL || node.scalarStyle == ScalarStyle.FOLDED) {
        throw EnvyLoaderException(
            "Invalid $fileName at line ${lineOf(node)}: multiline scalars are not supported",
        )
    }
    if (node.tag == Tag.NULL || (node.isPlain && (node.value.isEmpty() || node.value == "~"))) {
        return null
    }
    return node.value
}

private fun lineOf(node: Node): Int = (node.startMark.orElse(null)?.line ?: 0) + 1
