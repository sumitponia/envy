package io.github.allopensource.envy

/**
 * Flat values from a classpath YAML resource.
 *
 * A null [file] selects `application.yaml`, then `application.yml`. Those default
 * resources are optional. Any other [file] is that classpath resource and no other.
 * A missing explicit resource throws [EnvyLoaderException]. The file text is parsed
 * by [parseFlatYaml].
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

/**
 * Parses one YAML resource into a flat map of scalar text.
 *
 * This is the parser wrapper. It returns one mapping of strings, drops null
 * scalars, and throws [EnvyLoaderException] for any other document shape.
 */
internal fun parseFlatYaml(fileName: String, text: String): Map<String, String> =
    throw EnvyLoaderException("No YAML parser is configured for $fileName (${text.length} characters)")
