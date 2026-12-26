package io.github.allopensource.envy.tests

import io.github.allopensource.envy.Envy
import io.github.allopensource.envy.EnvyLoader
import io.github.allopensource.envy.EnvyLoaderException
import io.github.allopensource.envy.EnvyValues
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.assertThrows
import java.io.File
import java.util.ServiceLoader
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@TestInstance(TestInstance.Lifecycle.PER_METHOD)
class IntegrationTests {

    @Test
    fun `YAML file from ENVY_FILE is parsed into flattened values`() {
        val resolved = EnvyValues.from(
            "service.host" to "fallback",
            "message" to "fallback",
            "ports" to "fallback",
            "unsetValue" to "fallback",
        ).fromEnv()

        assertTrue { resolved["service.host"] == "api.internal" }
        assertTrue { resolved["message"] == "hello: # world" }
        assertTrue { resolved["ports"] == "8080,8443" }
        assertTrue { resolved["unsetValue"] == "fallback" }
    }

    @Test
    fun `YAML file from ENVY_FILE loads generated configuration`() {
        val config = Envy.load<YamlFileScenario>()

        assertTrue { config.scenarioValue == "loaded-from-env-file" }
        assertTrue { config.scenarioDefaulted == "from-default" }
        assertTrue { config.scenarioInt == 42 }
        assertTrue { config.scenarioFlag == true }
        assertTrue { config.scenarioEnum == YamlLevel.HIGH }
        assertTrue { config.scenarioList == listOf("one", "two") }
        assertTrue { config.scenarioCommaList == listOf("hello", "second") }
        assertTrue { config.scenarioNullableList == listOf("three", "four") }
    }

    @Test
    fun `Classpath application yaml is loaded`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["testYaml.application"] == "loaded-from-application-yaml" }
        assertTrue { values["yamlFixtures.applicationYaml"] == "loaded-from-application-yaml" }
    }

    @Test
    fun `Classpath application yml is loaded`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["testYaml.applicationYml"] == "loaded-from-application-yml" }
        assertTrue { values["yamlFixtures.applicationYml"] == "loaded-from-application-yml" }
    }

    @Test
    fun `Classpath envy yaml is loaded`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["testYaml.envy"] == "loaded-from-envy-yaml" }
        assertTrue { values["yamlFixtures.envyYaml"] == "loaded-from-envy-yaml" }
    }

    @Test
    fun `Classpath envy yml is loaded`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["testYaml.envyYml"] == "loaded-from-envy-yml" }
        assertTrue { values["yamlFixtures.envyYml"] == "loaded-from-envy-yml" }
    }

    @Test
    fun `YAML file selected by system property is loaded`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["yamlFixtures.systemPropertyFile"] == "loaded-from-envy-file-property" }
    }

    @Test
    fun `Higher priority classpath YAML files override lower priority files`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["yamlFixtures.classpathPrecedence"] == "envy-yaml" }
    }

    @Test
    fun `ENVY_FILE YAML overrides classpath YAML files`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["yamlFixtures.envFilePrecedence"] == "envy-file" }
    }

    @Test
    fun `System property YAML overrides ENVY_FILE and classpath YAML files`() {
        val values = EnvyValues.from().fromEnv()

        assertTrue { values["yamlFixtures.systemPropertyPrecedence"] == "system-property-file" }
    }

    @Test
    fun `Environment variables override values from YAML files`() {
        val config = Envy.load<ConfigFromNamedYaml>()

        assertTrue { config.namedYamlString == "from-env-file" }
        assertTrue { config.namedYamlOverriddenByEnv == "from-env" }
        assertTrue { config.namedYamlMissing == "from-default" }
    }

    @Test
    fun `Distinct envied files are generated for distinct Configuration classes`() {

        val buildDir = File(System.getProperty("buildDir"))

        val generatedFiles = buildDir.resolve(
            "generated/ksp/main/kotlin/io/github/allopensource/envy"

        ).listFiles()?.count()
        assertNotNull(generatedFiles, "Distinct envy files should be generated")
        assertTrue(generatedFiles == 30, "Distinct envy file should be generated for each envy annotated class")

    }

    @Test
    fun `Envied file is not empty`() {
        val buildDir = File(System.getProperty("buildDir"))
        val generated = buildDir.resolve("generated/ksp/main/kotlin/io/github/allopensource/envy/EnvyLoaderForPrimitiveConfig.kt")
        val content = generated.readText()
        assertTrue(content.isNotBlank(), "Envied file should be not empty")
    }

    @Test
    fun `Envied file is generated for empty constructor`() {
        val buildDir = File(System.getProperty("buildDir"))
        val generated = buildDir.resolve("generated/ksp/main/kotlin/io/github/allopensource/envy/EnvyLoaderForEmptyConfig.kt")
        val content = generated.readText()
        assertTrue(content.isNotBlank(), "Envied file should be not empty")
    }

    @Test
    fun `KSP writes loader service descriptor to generated resources path`() {
        val buildDir = File(System.getProperty("buildDir"))
        val descriptor = buildDir.resolve(
            "generated/ksp/main/resources/META-INF/services/io.github.allopensource.envy.EnvyLoader"
        )

        assertTrue(descriptor.isFile)
        assertTrue(descriptor.readLines().contains("io.github.allopensource.envy.EnvyLoaderForPrimitiveConfig"))
    }

    @Test
    fun `runtime discovers generated loaders from the service descriptor`() {
        val loaders = ServiceLoader.load(EnvyLoader::class.java)

        assertTrue(loaders.any { it.type == PrimitiveConfig::class })
    }

    @Test
    fun `Envied values are available in Runtime`() {

        val primitiveConfig = Envy.load<PrimitiveConfig>()

        assertTrue(primitiveConfig.string == "I am a string.")
        assertTrue(primitiveConfig.int == 1)
        assertTrue(primitiveConfig.long == 1L)
        assertTrue(primitiveConfig.double == 1.0)
        assertTrue(primitiveConfig.float == 1.0F)
        assertTrue(primitiveConfig.boolean)
        assertTrue(primitiveConfig.byte == Byte.MAX_VALUE)
        assertTrue(primitiveConfig.char == 'a')
        assertTrue(primitiveConfig.short == 1.toShort())
        assertTrue(primitiveConfig.nullString == "I am not a null string.")
        assertTrue(primitiveConfig.blankChar == ' ')
        assertTrue(primitiveConfig.blankString == "")
        assertNull(primitiveConfig.nullInt)
        assertNull(primitiveConfig.nullLong)
        assertNull(primitiveConfig.nullDouble)
        assertNull(primitiveConfig.nullFloat)
        assertNull(primitiveConfig.nullBoolean)
        assertNull(primitiveConfig.nullByte)
        assertNull(primitiveConfig.nullChar)
        assertNull(primitiveConfig.nullShort)
    }

    @Test
    fun `Empty char throws runtime exception`() {
        assertThrows<EnvyLoaderException> {
            Envy.load<PrimitiveConfigForEmptyChar>()
        }
    }

    @Test
    fun `EnvyLoaderException for missing loaders`() {
        assertThrows<EnvyLoaderException> { Envy.load<NotEnviedConfig>() }
    }

    @Test
    fun `Envied values are available in Runtime for primary constructor`() {
        val twoConstructorConfig =  Envy.load<TwoConstructorConfig>()
        val int = twoConstructorConfig.int
        assertTrue(int == 1)
    }

    @Test
    fun `Only ony config class instance is created by EnvyLoaders`() {
        val primitiveConfigFirst = Envy.load<PrimitiveConfig>()
        val primitiveConfigSecond = Envy.load<PrimitiveConfig>()
        assertTrue(primitiveConfigFirst == primitiveConfigSecond)
    }

    @Test
    fun `environment variables overrides default values` () {
        val primitiveConfig = Envy.load<PrimitiveConfigWithDefaultValuesAndEnvVariables>()
        assertTrue(primitiveConfig.string == "I am a string.")
        assertTrue(primitiveConfig.stringWithSpace == "   I am a default string     ")
        assertTrue(primitiveConfig.int == 1)
        assertTrue(primitiveConfig.intWithSpace == 1)
        assertTrue(primitiveConfig.long == 1L)
        assertTrue(primitiveConfig.double == 1.0)
        assertTrue(primitiveConfig.float == 1.0F)
        assertTrue(primitiveConfig.boolean)
        assertTrue(primitiveConfig.byte == Byte.MAX_VALUE)
        assertTrue(primitiveConfig.char == 'a')
        assertTrue(primitiveConfig.charWithSpace == ' ')
        assertTrue(primitiveConfig.short == 1.toShort())
        assertTrue(primitiveConfig.shortWithSpace == 2.toShort())
    }

    @Test
    fun `default values` () {
        val primitiveConfig = Envy.load<PrimitiveConfigWithDefaultValues>()
        assertTrue(primitiveConfig.sstring == "I am a default string")
        assertTrue(primitiveConfig.iint == 2)
        assertTrue(primitiveConfig.llong == 2L)
        assertTrue(primitiveConfig.ddouble == 2.0)
        assertTrue(primitiveConfig.ffloat == 2.0F)
        assertTrue(primitiveConfig.sshort == 2.toShort())
        assertFalse (primitiveConfig.bboolean)
        assertTrue(primitiveConfig.bbyte == Byte.MIN_VALUE)
        assertTrue(primitiveConfig.cchar == 'z')
    }

    @Test
    fun `EnvyLoaderException for missing default and env variables`() {
        assertThrows<EnvyLoaderException> {
            Envy.load<MissingDefaultAndEnvVariables>()
        }
    }

    @Test
    fun `EnvyLoaderException for incorrect env values`() {
        assertThrows<EnvyLoaderException> {
            Envy.load<PrimitiveConfigWithIncorrectEnvValue>()
        }
    }

    @Test
    fun `custom environment variable names are resolved via EnviedName`() {
        val config = Envy.load<ConfigWithCustomNames>()
        assertTrue(config.string == "Custom string.")
        assertTrue(config.int == 100)
    }

    @Test
    fun `enums are automatically resolved`() {
        val config = Envy.load<ConfigWithEnums>()
        assertTrue { config.stringOneEnum == ConfigWithEnums.Enum.STRING_ONE }
        assertTrue { config.stringTwoEnum == ConfigWithEnums.Enum.STRING_TWO }
    }

    @Test
    fun `generated loaders read stringOneEnum through EnvyValues`() {
        val buildDir = File(System.getProperty("buildDir"))
        val generated = buildDir.resolve(
            "generated/ksp/main/kotlin/io/github/allopensource/envy/EnvyLoaderForConfigWithEnums.kt"
        )
        val content = generated.readText()
        assertTrue(content.contains("override fun load()"))
        assertTrue(content.contains("""const val STRING_ONE_ENUM = "stringOneEnum""""))
        assertTrue(content.contains("defaults.fromEnv()"))
        assertTrue(content.contains("resolved[STRING_ONE_ENUM]"))
        assertFalse(content.contains("System.getenv"))
        assertTrue(System.getenv("stringOneEnum") == "STRING_ONE")
        assertNull(System.getenv("envyValueThatIsNotSet"))
    }

    @Test
    fun `named enums are correctly resolved`() {
        val config = Envy.load<ConfigWithNamedEnum>()
        assertTrue { config.stringEnum == ConfigWithNamedEnum.Enum.STRING }
    }

    @Test
    fun `enums with default values correctly resolved`() {
        val config = Envy.load<ConfigWithDefaultEnum>()
        assertTrue { config.stringEnumDefault == ConfigWithDefaultEnum.Enum.STRING }
    }

    @Test
    fun `EnvyLoaderException for enums with incorrect default values`() {
        assertThrows<EnvyLoaderException> { Envy.load<ConfigWithIncorrectDefaultEnum>() }
    }

    @Test
    fun `EnvyLoaderException for unmapped enums `() {
        assertThrows<EnvyLoaderException> {
            Envy.load<ConfigWithUnmappedEnum>()
        }
    }

    @Test
    fun `nullable enums are resolved without exception`() {
        val config = Envy.load<ConfigWithNullableEnum>()
        assertNull(config.stringEnumNull)
    }

    @Test
    fun `comma separated enum values are resolved as list of enums`() {
        val config = Envy.load<ConfigWithListOfEnums>()
        assertTrue { config.listOfEnums == listOf(Enum.STRING_ONE, Enum.STRING_TWO) }
        assertTrue { config.listOfEnumsWithDefaults == listOf(Enum.STRING_ONE, Enum.STRING_TWO) }
        assertTrue { config.listOfEnumsWithPaddedDefaults == listOf(Enum.STRING_ONE, Enum.STRING_TWO) }
        assertTrue { config.listOfEnumsWithSpace == listOf(Enum.STRING_ONE, Enum.STRING_TWO) }
        assertNull (config.listOfEnumsMissing)
        assertTrue { config.listOfNullableEnumsWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableEnumsWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableEnumsWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableEnumsWithMixedValues == listOf(Enum.STRING_ONE, null, Enum.STRING_TWO ,null) }

    }

    @Test
    fun `comma separated string values are resolved as list of strings`() {
        val config = Envy.load<ConfigWithListOfStrings>()
        assertTrue { config.listOfStrings == listOf("STRING_ONE", "STRING_TWO") }
        assertTrue { config.listOfStringsWithDefaults == listOf("STRING_ONE", "STRING_TWO") }
        assertTrue { config.listOfStringsWithPaddedDefaults == listOf(" STRING_ONE ", " STRING_TWO ") }
        assertTrue { config.listOfStringsWithSpace == listOf("STRING_ONE", " STRING_TWO") }
        assertNull (config.listOfStringsMissing)
        assertTrue { config.listOfStringsWithMissingValues == listOf("") }
        assertTrue { config.listOfStringsWithOnlyComma == listOf("", "") }
        assertTrue { config.listOfStringsWithOnlyCommas == listOf("", "", "") }
        assertTrue { config.listOfStringsWithMixedValues == listOf("STRING_ONE", "", " STRING_TWO", " ") }
        assertTrue { config.listOfNullableStringsWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableStringsWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableStringsWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableStringsWithMixedValues == listOf("STRING_ONE", null, " STRING_TWO", "    ") }
        assertTrue { config.listOfStringsWithDefaultMissingValues == listOf("") }
        assertTrue { config.listOfStringsWithDefaultOnlyComma == listOf("", "") }
        assertTrue { config.listOfStringsWithDefaultOnlyCommas == listOf("", "", "") }
        assertTrue { config.listOfNullableStringsWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableStringsWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableStringsWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableStringsWithMixedDefaultValues == listOf("STRING_ONE", null, " STRING_TWO", " ") }
        assertTrue { config.listOfStringsWithIncorrectTypeA == listOf("1") }
        assertTrue { config.listOfStringsWithIncorrectTypeB == listOf("1.0") }
    }

    @Test
    fun `comma separated char values are resolved as list of characters`() {
        val config = Envy.load<ConfigWithListOfChars>()
        assertTrue { config.listOfChars == listOf('a', 'b') }
        assertTrue { config.listOfCharsWithDefaults == listOf(' ', 'B') }
        assertNull (config.listOfCharsMissing)
        assertTrue { config.listOfCharsWithMixedValues == listOf('a', 'b', ' ') }
        assertTrue { config.listOfNullableCharsWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableCharsWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableCharsWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableCharsWithMixedValues == listOf('a', null, 'b', ' ') }
        assertTrue { config.listOfNullableCharsWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableCharsWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableCharsWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableCharsWithMixedDefaultValues == listOf('a', null, 'b', ' ') }
        assertTrue { config.listOfCharsWithIncorrectTypeA == listOf('1') }
    }

    @Test
    fun `comma separated int values are resolved as list of ints`() {
        val config = Envy.load<ConfigWithListOfInts>()
        assertTrue { config.listOfInts == listOf(1,2) }
        assertTrue { config.listOfIntsWithDefaults == listOf(1,2) }
        assertTrue { config.listOfIntsWithPaddedDefaults == listOf(1,2) }
        assertTrue { config.listOfIntsWithSpace == listOf(1,2) }
        assertNull (config.listOfIntsMissing)
        /*assertThrows<EnvyLoaderException> { config.listOfIntsWithMissingValues }
        assertThrows<EnvyLoaderException> { config.listOfIntsWithOnlyComma }
        assertThrows<EnvyLoaderException> { config.listOfIntsWithOnlyCommas }
        assertThrows<EnvyLoaderException> { config.listOfIntsWithMixedValues }
        */

        assertTrue { config.listOfNullableIntsWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableIntsWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableIntsWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableIntsWithMixedValues == listOf(10, null, 20, null) }
        /*assertTrue { config.listOfIntsWithDefaultMissingValues == listOf("") }
        assertTrue { config.listOfIntsWithDefaultOnlyComma == listOf("", "") }
        assertTrue { config.listOfIntsWithDefaultOnlyCommas == listOf("", "", "") }

        */
        assertTrue { config.listOfNullableIntsWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableIntsWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableIntsWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableIntsWithMixedDefaultValues == listOf(1, null, 2, null) }
        //assertTrue { config.listOfIntsWithIncorrectTypeA == listOf("1") }
        //assertTrue { config.listOfIntsWithIncorrectTypeB == listOf("1.0") }
    }

    @Test
    fun `comma separated long values are resolved as list of longs`() {
        val config = Envy.load<ConfigWithListOfLongs>()
        assertTrue { config.listOfLongs == listOf(1L, 2L) }
        assertTrue { config.listOfLongsWithDefaults == listOf(1L, 2L) }
        assertTrue { config.listOfLongsWithPaddedDefaults == listOf(1L, 2L) }
        assertTrue { config.listOfLongsWithSpace == listOf(1L, 2L) }
        assertNull(config.listOfLongsMissing)
        assertTrue { config.listOfNullableLongsWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableLongsWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableLongsWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableLongsWithMixedValues == listOf(10L, null, 20L) }
        assertTrue { config.listOfNullableLongsWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableLongsWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableLongsWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableLongsWithMixedDefaultValues == listOf(1L, null, 2L) }
    }

    @Test
    fun `comma separated double values are resolved as list of doubles`() {
        val config = Envy.load<ConfigWithListOfDoubles>()
        assertTrue { config.listOfDoubles == listOf(1.0, 2.0) }
        assertTrue { config.listOfDoublesWithDefaults == listOf(1.0, 2.0) }
        assertTrue { config.listOfDoublesWithPaddedDefaults == listOf(1.0, 2.0) }
        assertTrue { config.listOfDoublesWithSpace == listOf(1.0, 2.0) }
        assertNull(config.listOfDoublesMissing)
        assertTrue { config.listOfNullableDoublesWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableDoublesWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableDoublesWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableDoublesWithMixedValues == listOf(10.0, null, 20.0) }
        assertTrue { config.listOfNullableDoublesWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableDoublesWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableDoublesWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableDoublesWithMixedDefaultValues == listOf(1.0, null, 2.0) }
    }

    @Test
    fun `comma separated float values are resolved as list of floats`() {
        val config = Envy.load<ConfigWithListOfFloats>()
        assertTrue { config.listOfFloats == listOf(1.0F, 2.0F) }
        assertTrue { config.listOfFloatsWithDefaults == listOf(1.0F, 2.0F) }
        assertTrue { config.listOfFloatsWithPaddedDefaults == listOf(1.0F, 2.0F) }
        assertTrue { config.listOfFloatsWithSpace == listOf(1.0F, 2.0F) }
        assertNull(config.listOfFloatsMissing)
        assertTrue { config.listOfNullableFloatsWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableFloatsWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableFloatsWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableFloatsWithMixedValues == listOf(10.0F, null, 20.0F) }
        assertTrue { config.listOfNullableFloatsWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableFloatsWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableFloatsWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableFloatsWithMixedDefaultValues == listOf(1.0F, null, 2.0F) }
    }

    @Test
    fun `comma separated short values are resolved as list of shorts`() {
        val config = Envy.load<ConfigWithListOfShorts>()
        assertTrue { config.listOfShorts == listOf(1.toShort(), 2.toShort()) }
        assertTrue { config.listOfShortsWithDefaults == listOf(1.toShort(), 2.toShort()) }
        assertTrue { config.listOfShortsWithPaddedDefaults == listOf(1.toShort(), 2.toShort()) }
        assertTrue { config.listOfShortsWithSpace == listOf(1.toShort(), 2.toShort()) }
        assertNull(config.listOfShortsMissing)
        assertTrue { config.listOfNullableShortsWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableShortsWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableShortsWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableShortsWithMixedValues == listOf(10.toShort(), null, 20.toShort()) }
        assertTrue { config.listOfNullableShortsWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableShortsWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableShortsWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableShortsWithMixedDefaultValues == listOf(1.toShort(), null, 2.toShort()) }
    }

    @Test
    fun `comma separated byte values are resolved as list of bytes`() {
        val config = Envy.load<ConfigWithListOfBytes>()
        assertTrue { config.listOfBytes == listOf(1.toByte(), 2.toByte()) }
        assertTrue { config.listOfBytesWithDefaults == listOf(1.toByte(), 2.toByte()) }
        assertTrue { config.listOfBytesWithPaddedDefaults == listOf(1.toByte(), 2.toByte()) }
        assertTrue { config.listOfBytesWithSpace == listOf(1.toByte(), 2.toByte()) }
        assertNull(config.listOfBytesMissing)
        assertTrue { config.listOfNullableBytesWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableBytesWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableBytesWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableBytesWithMixedValues == listOf(10.toByte(), null, 20.toByte()) }
        assertTrue { config.listOfNullableBytesWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableBytesWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableBytesWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableBytesWithMixedDefaultValues == listOf(1.toByte(), null, 2.toByte()) }
    }

    @Test
    fun `comma separated boolean values are resolved as list of booleans`() {
        val config = Envy.load<ConfigWithListOfBooleans>()
        assertTrue { config.listOfBooleans == listOf(true, false) }
        assertTrue { config.listOfBooleanWithDefaults == listOf(true, false) }
        assertTrue { config.listOfBooleansWithPaddedDefaults == listOf(true, false) }
        assertTrue { config.listOfBooleansWithSpace == listOf(true, false) }
        assertNull(config.listOfBooleansMissing)
        assertTrue { config.listOfNullableBooleansWithMissingValues == listOf(null) }
        assertTrue { config.listOfNullableBooleansWithOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableBooleansWithOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableBooleansWithMixedValues == listOf(true, null, false) }
        assertTrue { config.listOfNullableBooleansWithDefaultMissingValues == listOf(null) }
        assertTrue { config.listOfNullableBooleansWithDefaultOnlyComma == listOf(null, null) }
        assertTrue { config.listOfNullableBooleansWithDefaultOnlyCommas == listOf(null, null, null) }
        assertTrue { config.listOfNullableBooleansWithMixedDefaultValues == listOf(true, null, false, false) }
    }

    @Test
    fun `invalid values for list of ints`() {
        assertThrows<EnvyLoaderException> {
             Envy.load<ConfigWithInvalidListOfInts>()
        }
    }
}
