package io.github.allopensource.envy

import java.util.ServiceLoader
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass

/**
 * Loads the configuration classes generated at compile time.
 *
 * [load] reads `-Denvy.file`, then `ENVY_FILE`, then `application.yaml`,
 * `application.yml`, `envy.yaml`, and `envy.yml`. A runtime name is read from
 * the filesystem when that path exists, otherwise from the classpath.
 * The same type returns the same instance.
 */

object Envy {

    private val loaders  = ServiceLoader
        .load(EnvyLoader::class.java)
        .associateBy { it.type }

    private val configCache = ConcurrentHashMap<KClass<*>, Any>()

    @PublishedApi
    internal fun <T : Any> load(type: KClass<T>): T {
        val loader = loaders[type]
            ?: throw EnvyLoaderException("No loader found for $type")

        @Suppress("UNCHECKED_CAST")
        return configCache.computeIfAbsent(type) {
            loader.load()
        } as T
    }

    inline fun <reified T : Any> load(): T =
        load(T::class)
}
