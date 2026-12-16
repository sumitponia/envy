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
    
import {fqClassName}
    
class {loaderName} : EnvyLoader<{enviedClassName}> {
    
    override val type = {enviedClassName}::class
          {loadFunction}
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
                        .replace("{loadFunction}", loadFunctionAsString)
                        .replace("{loaderName}", loaderName)
                        .replace("{enviedClassName}", enviedClassName)
                        .replace("{fqClassName}", enviedClassFQName)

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
        val props =  enviedClass.getAllProperties().joinToString(",\n                    ") { property ->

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
            val isNullable = property.type.resolve().isMarkedNullable
            val defaultValue = property.annotations
                .firstOrNull { it.shortName.asString() == "EnviedDefault" }
                ?.arguments
                ?.firstOrNull { it.name?.asString() == "defaultValue" }
                ?.value as? String

            val rhs = when (type) {
                "kotlin.String" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?: "$defaultValue""""
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!"""

                "kotlin.Int" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toInt() ?: ${defaultValue.trim().toInt()} """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toInt()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.trim().toInt()"""

                "kotlin.Long" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toLong() ?: ${defaultValue.trim().toLong()} """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toLong()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.trim().toLong()"""

                "kotlin.Boolean" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toBooleanStrict() ?: ${defaultValue.trim().toBooleanStrict()} """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toBooleanStrict()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.trim().toBooleanStrict()"""

                "kotlin.Double" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toDouble() ?: ${defaultValue.trim().toDouble()} """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toDouble()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.trim().toDouble()"""

                "kotlin.Float" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toFloat() ?: ${defaultValue.trim().toFloat()}F """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toFloat()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.trim().toFloat()"""

                "kotlin.Short" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toShort() ?: ${defaultValue.trim().toShort()} """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toShort()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.trim().toShort()"""

                "kotlin.Char" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.single() ?: '${defaultValue.single()}' """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.singleOrNull()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.single()"""

                "kotlin.Byte" ->
                    if(!defaultValue.isNullOrEmpty()) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toByte() ?: ${defaultValue.trim().toByte()} """
                    }
                    else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.trim()?.toByte()"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.trim().toByte()"""

                "kotlin.collections.List" -> {
                    val elementType = resolvedType.arguments.first().type?.resolve() ?: throw EnvyConfigurationException("Unable to determine element type for $resolvedType") // type of first argument -> type of all arguments, what happens if the list is null // check this test case
                    val envMap = mapEnvItem(elementType)
                    if (defaultValue!=null) {
                        val defaults = mapDefaultItems(elementType, defaultValue)
                        """EnvyValues.read("$envVarName", file)?.split(",")?.map { $envMap } ?: listOf($defaults)"""
                    } else if (isNullable) {
                        """EnvyValues.read("$envVarName", file)?.split(",")?.map { $envMap }"""
                    } else
                        """EnvyValues.read("$envVarName", file)!!.split(",").map { $envMap }"""
                }

                else -> {
                    if (isEnum) {
                        if(!defaultValue.isNullOrEmpty()) {
                            """$type.valueOf((EnvyValues.read("$envVarName", file) ?: "$defaultValue").trim())"""
                        }
                        else if (isNullable) {
                            """EnvyValues.read("$envVarName", file)?.takeIf { it.isNotBlank() }?.trim()?.let { $type.valueOf(it) }"""
                        } else
                            """$type.valueOf(EnvyValues.read("$envVarName", file)!!.trim())"""
                    }
                    else {
                        throw EnvyConfigurationException("Unsupported property type encountered while generating Loader : $type")
                    }
                }
            }

            "$name = $rhs"
        }

       return $$"""
    override fun load(file: String?): $$className {
        return runCatching {
            $$className(
                $$props
            )
        }.getOrElse { e ->
            throw EnvyLoaderException(
                "Unable to create ${type.simpleName}. $e",
                e
            )
        }
    }"""
    }

    private fun mapEnvItem(elementType: KSType): String {
        val typeName = elementType.declaration.qualifiedName?.asString()
        val isEnum = elementType.declaration.let {
            it is KSClassDeclaration && it.classKind == ClassKind.ENUM_CLASS
        }
        return when (typeName) {
            "kotlin.String" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotEmpty() }"
            } else {
                "it"
            }
            "kotlin.Int"  -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotBlank() }?.trim()?.toInt()"
            } else {
                "it.trim().toInt()"
            }
            "kotlin.Long" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotBlank() }?.trim()?.toLong()"
            } else {
                "it.trim().toLong()"
            }
            "kotlin.Boolean" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotBlank() }?.trim()?.toBooleanStrict()"
            } else {
                "it.trim().toBooleanStrict()"
            }
            "kotlin.Double" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotBlank() }?.trim()?.toDouble()"
            } else {
                "it.trim().toDouble()"
            }
            "kotlin.Float" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotBlank() }?.trim()?.toFloat()"
            } else {
                "it.trim().toFloat()"
            }
            "kotlin.Short" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotBlank() }?.trim()?.toShort()"
            } else {
                "it.trim().toShort()"
            }
            "kotlin.Char" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotEmpty() }?.single()"
            } else {
                "it.single()"
            }
            "kotlin.Byte" -> if (elementType.isMarkedNullable) {
                "it.takeIf { it.isNotBlank() }?.trim()?.toByte()"
            } else {
                "it.trim().toByte()"
            }
            else -> if (isEnum) {
                if (elementType.isMarkedNullable) {
                    "it -> it.takeIf { it.isNotBlank() }?.trim()?.let { $typeName.valueOf(it) }"
                } else {
                    "$typeName.valueOf(it.trim())"
                }
            } else {
                throw EnvyConfigurationException(
                    "Unsupported list element type encountered while generating Loader : $typeName"
                )
            }
        }
    }

    private fun mapDefaultItems(elementType: KSType, defaultValue: String): String {
        val typeName = elementType.declaration.qualifiedName?.asString()
        val isEnum = elementType.declaration.let {
            it is KSClassDeclaration && it.classKind == ClassKind.ENUM_CLASS
        }

        return defaultValue.split(",").joinToString(", ") { raw ->
            val item = raw.trim()
            when (typeName) {
                "kotlin.String" -> when {
                    elementType.isMarkedNullable && raw.isEmpty() -> "null"
                    else -> "\"$raw\""
                }
                "kotlin.Int" -> when {
                    elementType.isMarkedNullable && item.isEmpty() -> "null"
                    else -> item.toInt().toString()
                }
                "kotlin.Long" -> when {
                    elementType.isMarkedNullable && item.isEmpty() -> "null"
                    else -> item.toLong().toString()
                }
                "kotlin.Boolean"  -> when {
                    elementType.isMarkedNullable && item.isEmpty() -> "null"
                    else -> item.toBooleanStrict().toString()
                }
                "kotlin.Double" -> when {
                    elementType.isMarkedNullable && item.isEmpty() -> "null"
                    else -> item.toDouble().toString()
                }
                "kotlin.Float" -> when {
                    elementType.isMarkedNullable && item.isEmpty() -> "null"
                    else -> item.toFloat().toString()+"F"
                }
                "kotlin.Short" -> when {
                    elementType.isMarkedNullable && item.isEmpty() -> "null"
                    else -> item.toShort().toString()
                }
                "kotlin.Char"  -> when {
                    elementType.isMarkedNullable && raw.isEmpty() -> "null"
                    else -> "'"+"${raw.single()}"+"'"
                }
                "kotlin.Byte" -> when {
                    elementType.isMarkedNullable && item.isEmpty() -> "null"
                    else -> item.toByte().toString()
                }
                else -> if (isEnum) {
                    when {
                        elementType.isMarkedNullable && item.isEmpty() -> "null"
                        else -> "$typeName.$item"
                    }
                } else {
                    throw EnvyConfigurationException(
                        "Unsupported list element type encountered while generating Loader : $typeName"
                    )
                }
            }
        }
    }

}
