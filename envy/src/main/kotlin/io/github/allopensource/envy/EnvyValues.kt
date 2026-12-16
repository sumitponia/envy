package io.github.allopensource.envy

/**
 * Raw configuration values used by generated loaders.
 *
 * Generated code calls [read] for every property. An environment variable is
 * used when it is set. Otherwise [read] returns the same name from [file].
 * A null [file] reads classpath `application.yaml`, then `application.yml`.
 * Those default resources are optional. Any other [file] must be present.
 */
object EnvyValues {
    fun read(name: String, file: String? = null): String? =
        System.getenv(name) ?: classpathYamlValues(file)[name]
}
