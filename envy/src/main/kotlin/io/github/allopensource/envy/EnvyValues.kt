package io.github.allopensource.envy

class EnvyValues private constructor(
    private val values: List<EnvyValue>,
) : Iterable<EnvyValues.EnvyValue> {

    companion object {
        fun from(vararg values: Pair<String, String?>): EnvyValues =
            EnvyValues(values.map { EnvyValue(it.first, it.second) })
    }

    fun fromEnv(): EnvyValues = EnvyValues(read(values))

    override operator fun iterator(): Iterator<EnvyValue> = values.iterator()

    operator fun get(name: String): String? = values.firstOrNull { it.key == name }?.value

    class EnvyValue(
        val key: String,
        val value: String?,
    )

}
