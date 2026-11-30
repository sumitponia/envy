package io.github.allopensource.envy

/**
 * Raw configuration values used by generated loaders.
 *
 * Generated code calls [read] for every property. The current implementation
 * reads the process environment. Further sources can be added inside [read]
 * without changing those call sites.
 */
object EnvyValues {
    fun read(name: String): String? = System.getenv(name)
}
