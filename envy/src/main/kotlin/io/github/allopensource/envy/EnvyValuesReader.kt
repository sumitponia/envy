package io.github.allopensource.envy

import java.io.File
import java.io.StringReader
import java.util.IdentityHashMap
import io.github.allopensource.envy.EnvyValues.EnvyValue
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import org.yaml.snakeyaml.error.MarkedYAMLException

/**
 * Order of resolution (top overrides bottom):
 * 1. Environment variables
 * 2. File loaded with -Denvy.file
 * 3. File loaded with ENVY_FILE
 * 4. File loaded from classpath envy.yaml
 * 5. File loaded from classpath envy.yml
 * 6. File loaded from classpath application.yaml
 * 7. File loaded from classpath application.yml
 * 8. Default values
 */

internal fun read(values: List<EnvyValue>): List<EnvyValue> = readInternal(values).map {
    EnvyValue(it.key, it.value)
}

private fun readInternal(values: List<EnvyValue>): Map<String, String?> = readDefaultValues(values) +
                    readClasspathYaml("application.yml") +
                    readClasspathYaml("application.yaml") +
                    readClasspathYaml("envy.yml") +
                    readClasspathYaml("envy.yaml") +
                    readEnvironmentYaml() +
                    readSystemPropertyYaml() +
                    readEnvironmentVariables()

private fun readDefaultValues(values: List<EnvyValue>): Map<String, String?> =
    values.associate { it.key to it.value }

private fun readEnvironmentVariables(): Map<String, String> =
    System.getenv()

private fun readClasspathYaml(name: String): Map<String, String> =
    readYaml(name)

private fun readEnvironmentYaml(): Map<String, String> =
    System.getenv("ENVY_FILE")?.let { readYaml(it) }?:emptyMap()

private fun readSystemPropertyYaml(): Map<String, String> =
    System.getProperty("envy.file")?.let { readYaml(it) }?:emptyMap()

private fun readYaml(path: String): Map<String, String> =
    readResource(path)?.let { parseFlatYaml(it) } ?: emptyMap()

private fun readResource(path: String): YamlResource? {
    val file = File(path)
    if (file.isFile) {
        return YamlResource(file.canonicalFile.path, file.readText().removePrefix("\uFEFF"))
    }

    val name = path.trim().removePrefix("/")
    val text = listOfNotNull(
        Thread.currentThread().contextClassLoader,
        EnvyValues::class.java.classLoader,
    ).distinct().firstNotNullOfOrNull { loader ->
        loader.getResourceAsStream(name)
            ?.bufferedReader()
            ?.use { it.readText() }
            ?.removePrefix("\uFEFF")
    } ?: return null
    return YamlResource(name, text)
}

private data class YamlResource(val name: String, val text: String)

/**
 * Parses YAML resources into Envy's flat map of scalar text.
 */
private fun parseFlatYaml(yamlResource: YamlResource): Map<String, String> {
    try {
        val yaml = Yaml(SafeConstructor(LoaderOptions()))
        val flattened = linkedMapOf<String, String?>()
        yaml.loadAll(StringReader(yamlResource.text)).forEach { document ->
            flattenYaml(document, "", flattened, IdentityHashMap())
        }
        return flattened.filterValues { it != null }.mapValues { it.value!! }
    } catch (exception: Exception) {
        val mark = (exception as? MarkedYAMLException)?.problemMark
        val line = mark?.line?.plus(1)?.let { " at line $it" }.orEmpty()
        throw EnvyLoaderException(
            "Invalid YAML in '${yamlResource.name}'$line: ${exception.message}",
            exception,
        )
    }
}

private fun flattenYaml(
    value: Any?,
    prefix: String,
    flattened: MutableMap<String, String?>,
    ancestors: IdentityHashMap<Any, Boolean>,
) {
    when (value) {
        is Map<*, *> -> {
            if (ancestors.put(value, true) != null) return
            try {
                value.forEach { (key, nestedValue) ->
                    flattenYaml(nestedValue, joinPath(prefix, key.toString()), flattened, ancestors)
                }
            } finally {
                ancestors.remove(value)
            }
        }
        is List<*> -> if (prefix.isNotEmpty()) {
            flattened[prefix] = value.joinToString(",") { it?.toString() ?: "" }
        }
        else -> if (prefix.isNotEmpty()) flattened[prefix] = value?.toString()
    }
}

private fun joinPath(prefix: String, key: String): String =
    if (prefix.isEmpty()) key else "$prefix.$key"
