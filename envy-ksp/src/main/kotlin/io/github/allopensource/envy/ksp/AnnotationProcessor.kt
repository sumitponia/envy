package io.github.allopensource.envy.ksp

import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.ClassKind
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSType

class AnnotationProcessor(
    val codeGenerator: CodeGenerator,
    val metaFileEntries: MutableSet<String> = mutableSetOf(),
    var serviceFileGenerated: Boolean = false) : SymbolProcessor {

    private val envyAnnotation = "io.github.allopensource.envy.Envied"

    private val loaderSourceTemplate =
"""package io.github.allopensource.envy
    
import [fqClassName]
    
class [loaderName] : EnvyLoader<[enviedClassName]> {
    
    override val type = [enviedClassName]::class
          [loadFunction]
   }
"""


    override fun process(resolver: Resolver): List<KSAnnotated> {

            val enviedClasses = resolver
                .getSymbolsWithAnnotation(envyAnnotation)
                .filterIsInstance<KSClassDeclaration>()

            for (enviedClass in enviedClasses) {
                runCatching {
                    val enviedClassName = enviedClass.simpleName.asString()
                    val enviedClassPackage = enviedClass.packageName.asString()
                    val enviedClassFQName =
                        enviedClass.qualifiedName?.asString() ?: "${enviedClassPackage}.${enviedClassName}"
                    val loaderName = "EnvyLoaderFor${enviedClassName}"

                    val loadFunctionAsString = generateLoadFunctionAsString(enviedClass)
                    val loaderSourceAsString = loaderSourceTemplate
                        .replace("[loadFunction]", loadFunctionAsString)
                        .replace("[loaderName]", loaderName)
                        .replace("[enviedClassName]", enviedClassName)
                        .replace("[fqClassName]", enviedClassFQName)

                    val envyLoaderSourceFile = codeGenerator.createNewFile(
                        dependencies = Dependencies(false),
                        packageName = "io.github.allopensource.envy",
                        fileName = loaderName
                    )

                    envyLoaderSourceFile.writer().use { writer ->
                        writer.write(loaderSourceAsString)
                    }

                    metaFileEntries.add("io.github.allopensource.envy.$loaderName")
                }.onFailure {
                    throw EnvyConfigurationException("Failed to generate envy loader for $enviedClass. $it", it)
                }
            }

        return emptyList()
    }

    override fun finish() {
        runCatching {

            if (!serviceFileGenerated) {
                val metaFile = codeGenerator.createNewFile(
                    dependencies = Dependencies.ALL_FILES,
                    packageName = "",
                    fileName = "META-INF/services/io.github.allopensource.envy.EnvyLoader", // fileName must match the FQCN of the Interface
                    extensionName = ""
                )

                metaFile.writer().use { writer ->
                    metaFileEntries.forEach {
                        writer.appendLine(it)
                    }
                }

            }
        }.onFailure {
            throw EnvyConfigurationException("Failed to generate envy service locator file in META-INF. $it", it)
        }.onSuccess {
            serviceFileGenerated = true
        }
    }

    fun generateLoadFunctionAsString(enviedClass: KSClassDeclaration) : String {

        val className = enviedClass.simpleName.asString()
        val properties = enviedClass.getAllProperties().map { property ->
            val name = property.simpleName.asString()
            val envVarName = property.annotations
                .firstOrNull { it.shortName.asString() == "EnviedName" }
                ?.arguments
                ?.firstOrNull { it.name?.asString() == "value" }
                ?.value as? String
                ?: name
            val declaration = property.type.resolve().declaration
            val isEnum = declaration is KSClassDeclaration && declaration.classKind == ClassKind.ENUM_CLASS
            val resolvedType = property.type.resolve()
            val type = resolvedType.declaration.qualifiedName?.asString()
            val possibleElementTypeForList = resolvedType.arguments.firstOrNull()?.type?.resolve()
            val possibleEnvMapForList = if(possibleElementTypeForList == null) null else mapListItems(possibleElementTypeForList)
            val isNullable = property.type.resolve().isMarkedNullable
            val defaultValue = property.annotations
                .firstOrNull { it.shortName.asString() == "EnviedDefault" }
                ?.arguments
                ?.firstOrNull { it.name?.asString() == "defaultValue" }
                ?.value as? String
            val hasDefault = if (type == "kotlin.collections.List") {
                defaultValue != null
            } else {
                !defaultValue.isNullOrEmpty()
            }

            val present = !isNullable || hasDefault
            val constant = constName(name)
            val raw = if (present) "resolved[$constant]!!" else "resolved[$constant]"

            val rhs = when (type) {
                "kotlin.String" -> raw
                "kotlin.Int" -> if (present) "$raw.trim().toInt()" else "$raw?.trim()?.toInt()"
                "kotlin.Long" -> if (present) "$raw.trim().toLong()" else "$raw?.trim()?.toLong()"
                "kotlin.Boolean" -> if (present) "$raw.trim().toBooleanStrict()" else "$raw?.trim()?.toBooleanStrict()"
                "kotlin.Double" -> if (present) "$raw.trim().toDouble()" else "$raw?.trim()?.toDouble()"
                "kotlin.Float" -> if (present) "$raw.trim().toFloat()" else "$raw?.trim()?.toFloat()"
                "kotlin.Short" -> if (present) "$raw.trim().toShort()" else "$raw?.trim()?.toShort()"
                "kotlin.Char" -> if (present) "$raw.single()" else "$raw?.singleOrNull()"
                "kotlin.Byte" -> if (present) "$raw.trim().toByte()" else "$raw?.trim()?.toByte()"
                "kotlin.collections.List" if possibleEnvMapForList != null && present -> """$raw.split(",").map { $possibleEnvMapForList }"""
                "kotlin.collections.List" if possibleEnvMapForList != null -> """$raw?.split(",")?.map { $possibleEnvMapForList }"""
                "kotlin.collections.List" -> throw EnvyConfigurationException("Unable to determine element type for $resolvedType")
                else if (isEnum && present) -> "$type.valueOf($raw.trim())"
                else if (isEnum) -> "$raw?.takeIf { it.isNotBlank() }?.trim()?.let { $type.valueOf(it) }"
                else -> throw EnvyConfigurationException("Unsupported property type encountered while generating Loader : $type")
            }
            GeneratedProperty(name, constant, envVarName, defaultValue, hasDefault, rhs)
        }.toList()

        val constants = properties.joinToString("\n        ") {
            "const val ${it.constant} = ${kotlinString(it.key)}"
        }
        val defaults = properties.joinToString(",\n") {
            val value = if (it.hasDefault) kotlinString(it.defaultValue!!) else "null"
            "        ${it.constant} to $value"
        }
        val props = properties.joinToString(",\n                ") { "${it.name} = ${it.rhs}" }

       return $$"""
    private companion object {
        [constants]
    }

    private val defaults = EnvyValues.from(
[defaults]
    )

    override fun load(): [className] {
        val resolved = defaults.fromEnv()
        return runCatching {
            [className](
                [props]
            )
        }.getOrElse { e ->
            throw EnvyLoaderException(
                "Unable to create ${type.simpleName}. $e",
                e
            )
        }
    }"""
            .replace("[constants]", constants)
            .replace("[defaults]", defaults)
            .replace("[className]", className)
            .replace("[props]", props)
    }

    private fun constName(name: String): String =
        name.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2")
            .replace(Regex("([A-Z]+)([A-Z][a-z])"), "$1_$2")
            .replace(Regex("([A-Za-z])([0-9])"), "$1_$2")
            .replace(Regex("([0-9])([A-Za-z])"), "$1_$2")
            .uppercase()

    private fun kotlinString(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '$' -> {
                    append('\\')
                    append('$')
                }
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun mapListItems(elementType: KSType): String {
        val typeName = elementType.declaration.qualifiedName?.asString()
        val nullable = elementType.isMarkedNullable
        val isEnum = elementType.declaration.let {
            it is KSClassDeclaration && it.classKind == ClassKind.ENUM_CLASS
        }
        val nonCharTypeParser = when (typeName) {
            "kotlin.Int" -> "toInt()"
            "kotlin.Long" -> "toLong()"
            "kotlin.Boolean" -> "toBooleanStrict()"
            "kotlin.Double" -> "toDouble()"
            "kotlin.Float" -> "toFloat()"
            "kotlin.Short" -> "toShort()"
            "kotlin.Byte" -> "toByte()"
            else -> null
        }
        if (nonCharTypeParser != null) {
            return if (nullable) "it.takeIf { it.isNotBlank() }?.trim()?.$nonCharTypeParser" else "it.trim().$nonCharTypeParser"
        }

        val charTypeParser = when (typeName) {
            "kotlin.String" -> if (nullable) "it.takeIf { it.isNotEmpty() }" else "it"
            "kotlin.Char" -> if (nullable) "it.takeIf { it.isNotEmpty() }?.single()" else "it.single()"
            else -> null
        }

        if(charTypeParser != null) {
            return charTypeParser
        }

        return when (isEnum) {
            true if nullable -> "it -> it.takeIf { it.isNotBlank() }?.trim()?.let { $typeName.valueOf(it) }"
            true -> "$typeName.valueOf(it.trim())"
            else ->  throw EnvyConfigurationException(
                "Unsupported list element type encountered while generating Loader : $typeName"
            )
        }
    }

}

private data class GeneratedProperty(
    val name: String,
    val constant: String,
    val key: String,
    val defaultValue: String?,
    val hasDefault: Boolean,
    val rhs: String,
)
