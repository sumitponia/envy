package io.github.allopensource.envy

import java.util.ServiceLoader
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass

/**
 * Loads the configuration classes generated at compile time.
 *
 * [load] reads classpath `application.yaml`, then `application.yml`, when [file] is null.
 * A non-null [file] names a different classpath YAML resource. The same type and file return the same instance.
 */

object Envy {

    private val loaders  = ServiceLoader
        .load(EnvyLoader::class.java)
        .associateBy { it.type }

    private val configCache = ConcurrentHashMap<LoadedConfig, Any>()

    @PublishedApi
    internal fun <T : Any> load(type: KClass<T>, file: String? = null): T {
        val loader = loaders[type]
            ?: throw EnvyLoaderException("No loader found for $type")
        val resource = file?.trim()?.removePrefix("/")?.takeIf { it.isNotEmpty() }

        @Suppress("UNCHECKED_CAST")
        return configCache.computeIfAbsent(LoadedConfig(type, resource)) {
            loader.load(resource)
        } as T
    }

    inline fun <reified T : Any> load(file: String? = null): T =
        load(T::class, file)
}

private data class LoadedConfig(val type: KClass<*>, val file: String?)