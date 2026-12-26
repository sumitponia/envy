package io.github.allopensource.envy.tests

import io.github.allopensource.envy.Envied
import io.github.allopensource.envy.EnviedDefault
import io.github.allopensource.envy.EnviedName

@Envied
class PrimitiveConfig(
    val string: String,
    val int: Int,
    val long: Long,
    val double: Double,
    val float: Float,
    val boolean: Boolean,
    val byte: Byte,
    val char: Char,
    val short: Short,
    val nullString: String?,
    val nullInt: Int?,
    val nullLong: Long?,
    val nullDouble: Double?,
    val nullFloat: Float?,
    val nullBoolean: Boolean?,
    val nullByte: Byte?,
    val nullChar: Char?,
    val nullShort: Short?,
    val blankChar: Char,
    val blankString: String,
)

@Envied
class PrimitiveConfigForEmptyChar(
    val emptyChar: Char,
)

@Envied
class EmptyConfig

class NotEnviedConfig

@Envied
class TwoConstructorConfig(
    val int: Int,
) {
    constructor(int: Int, string: String) : this(int)
}

@Envied
class PrimitiveConfigWithDefaultValuesAndEnvVariables(
    @EnviedDefault("I am a default string")
    val string: String,
    @EnviedDefault("2")
    val int: Int,
    @EnviedDefault("2")
    val long: Long,
    @EnviedDefault("2.0")
    val double: Double,
    @EnviedDefault("2.0")
    val float: Float,
    @EnviedDefault("false")
    val boolean: Boolean,
    @EnviedDefault("-128")
    val byte: Byte,
    @EnviedDefault("z")
    val char: Char,
    @EnviedDefault("2")
    val short: Short,
    @EnviedDefault("2 ")
    val shortWithSpace: Short,
    @EnviedDefault(" ")
    val charWithSpace: Char,
    @EnviedDefault("   I am a default string     ")
    val stringWithSpace: String,
    @EnviedDefault("1")
    val intWithSpace: Int,
)


@Envied
class PrimitiveConfigWithDefaultValues(
    @EnviedDefault("I am a default string")
    val sstring: String,
    @EnviedDefault("2")
    val iint: Int,
    @EnviedDefault("2")
    val llong: Long,
    @EnviedDefault("2.0")
    val ddouble: Double,
    @EnviedDefault("2.0")
    val ffloat: Float,
    @EnviedDefault("false")
    val bboolean: Boolean,
    @EnviedDefault("-128")
    val bbyte: Byte,
    @EnviedDefault("z")
    val cchar: Char,
    @EnviedDefault("2")
    val sshort: Short,
)

@Envied
class PrimitiveConfigWithIncorrectEnvValue(
    val incorrectInt: Int
)

@Envied
class MissingDefaultAndEnvVariables(
    val iint: Int
)

@Envied
class ConfigWithMultipleInvalidProperties(
    val incorrectInt: Int,
    @EnviedDefault("1")
    val validInt: Int,
    val alsoIncorrect: Int,
)

@Envied
class ConfigWithCustomNames(
    @EnviedName("CUSTOM_STRING")
    val string: String,

    @EnviedName("CUSTOM_INT")
    val int: Int,
)

@Envied
class ConfigWithEnums(
    val stringOneEnum: Enum,
    val stringTwoEnum: Enum,
) {
    enum class Enum {
        STRING_ONE,
        STRING_TWO
    }
}

@Envied
class ConfigWithNamedEnum(
    @EnviedName("STRING_ENUM")
    val stringEnum: Enum,
) {
    enum class Enum {
        STRING,
    }
}

@Envied
class ConfigWithDefaultEnum(
    @EnviedDefault("STRING")
    val stringEnumDefault: Enum,
) {
    enum class Enum {
        STRING,
    }
}

@Envied
class ConfigWithIncorrectDefaultEnum(
    @EnviedDefault("INT")
    val stringEnumDefault: Enum,
) {
    enum class Enum {
        STRING,
    }
}

@Envied
class ConfigWithUnmappedEnum(
    val stringEnumUnmapped: Enum,
) {
    enum class Enum {
        STRING,
    }
}

@Envied
class ConfigWithNullableEnum(
    val stringEnumNull: Enum?,
) {
    enum class Enum {
        STRING,
    }
}

@Envied
class ConfigWithListOfEnums(
    val listOfEnums: List<Enum>,
    @EnviedDefault("STRING_ONE,STRING_TWO")
    val listOfEnumsWithDefaults: List<Enum>,
    @EnviedDefault(" STRING_ONE , STRING_TWO ")
    val listOfEnumsWithPaddedDefaults: List<Enum>,
    val listOfEnumsWithSpace: List<Enum>,
    val listOfEnumsMissing: List<Enum>?,
    val listOfNullableEnumsWithMissingValues: List<Enum?>,
    val listOfNullableEnumsWithOnlyComma: List<Enum?>,
    val listOfNullableEnumsWithOnlyCommas: List<Enum?>,
    val listOfNullableEnumsWithMixedValues: List<Enum?>,
)
enum class Enum {
    STRING_ONE, STRING_TWO
}

@Envied
class ConfigWithListOfStrings(
    val listOfStrings: List<String>,
    @EnviedDefault("STRING_ONE,STRING_TWO")
    val listOfStringsWithDefaults: List<String>,
    @EnviedDefault(" STRING_ONE , STRING_TWO ")
    val listOfStringsWithPaddedDefaults: List<String>,
    val listOfStringsWithSpace: List<String>,
    val listOfStringsMissing: List<String>?,
    val listOfStringsWithMissingValues: List<String>,
    val listOfStringsWithOnlyComma: List<String>,
    val listOfStringsWithOnlyCommas: List<String>,
    val listOfStringsWithMixedValues: List<String>,
    val listOfNullableStringsWithMissingValues: List<String?>,
    val listOfNullableStringsWithOnlyComma: List<String?>,
    val listOfNullableStringsWithOnlyCommas: List<String?>,
    val listOfNullableStringsWithMixedValues: List<String?>,
    @EnviedDefault("")
    val listOfStringsWithDefaultMissingValues: List<String>,
    @EnviedDefault(",")
    val listOfStringsWithDefaultOnlyComma: List<String>,
    @EnviedDefault(",,")
    val listOfStringsWithDefaultOnlyCommas: List<String>,
    @EnviedDefault("")
    val listOfNullableStringsWithDefaultMissingValues: List<String?>,
    @EnviedDefault(",")
    val listOfNullableStringsWithDefaultOnlyComma: List<String?>,
    @EnviedDefault(",,")
    val listOfNullableStringsWithDefaultOnlyCommas: List<String?>,
    @EnviedDefault("STRING_ONE,, STRING_TWO, ")
    val listOfNullableStringsWithMixedDefaultValues: List<String?>,
    val listOfStringsWithIncorrectTypeA: List<String>,
    val listOfStringsWithIncorrectTypeB: List<String>
)

@Envied
class ConfigWithListOfChars(
    @EnviedName("CUSTOM_LIST_OF_CHARS")
    val listOfChars: List<Char>,
    @EnviedDefault(" ,B")
    val listOfCharsWithDefaults: List<Char>,
    val listOfCharsMissing: List<Char>?,
    val listOfCharsWithMixedValues: List<Char>,
    val listOfNullableCharsWithMissingValues: List<Char?>,
    val listOfNullableCharsWithOnlyComma: List<Char?>,
    val listOfNullableCharsWithOnlyCommas: List<Char?>,
    val listOfNullableCharsWithMixedValues: List<Char?>,
    @EnviedDefault("")
    val listOfNullableCharsWithDefaultMissingValues: List<Char?>,
    @EnviedDefault(",")
    val listOfNullableCharsWithDefaultOnlyComma: List<Char?>,
    @EnviedDefault(",,")
    val listOfNullableCharsWithDefaultOnlyCommas: List<Char?>,
    @EnviedDefault("a,,b, ")
    val listOfNullableCharsWithMixedDefaultValues: List<Char?>,
    val listOfCharsWithIncorrectTypeA: List<Char>,
)

@Envied
class ConfigWithListOfBooleans(
    val listOfBooleans: List<Boolean>,
    @EnviedDefault("true,false")
    val listOfBooleanWithDefaults: List<Boolean>,
    @EnviedDefault(" true , false ")
    val listOfBooleansWithPaddedDefaults: List<Boolean>,
    val listOfBooleansWithSpace: List<Boolean>,
    val listOfBooleansMissing: List<Boolean>?,
    val listOfNullableBooleansWithMissingValues: List<Boolean?>,
    val listOfNullableBooleansWithOnlyComma: List<Boolean?>,
    val listOfNullableBooleansWithOnlyCommas: List<Boolean?>,
    val listOfNullableBooleansWithMixedValues: List<Boolean?>,
    @EnviedDefault("")
    val listOfNullableBooleansWithDefaultMissingValues: List<Boolean?>,
    @EnviedDefault(",")
    val listOfNullableBooleansWithDefaultOnlyComma: List<Boolean?>,
    @EnviedDefault(",,")
    val listOfNullableBooleansWithDefaultOnlyCommas: List<Boolean?>,
    @EnviedDefault("true,, false,   false")
    val listOfNullableBooleansWithMixedDefaultValues: List<Boolean?>,
)

@Envied
class ConfigWithListOfInts(
    val listOfInts: List<Int>,
    @EnviedDefault("1,2")
    val listOfIntsWithDefaults: List<Int>,
    @EnviedDefault(" 1 , 2 ")
    val listOfIntsWithPaddedDefaults: List<Int>,
    val listOfIntsWithSpace: List<Int>,
    val listOfIntsMissing: List<Int>?,
    val listOfNullableIntsWithMissingValues: List<Int?>,
    val listOfNullableIntsWithOnlyComma: List<Int?>,
    val listOfNullableIntsWithOnlyCommas: List<Int?>,
    val listOfNullableIntsWithMixedValues: List<Int?>,
    @EnviedDefault("")
    val listOfNullableIntsWithDefaultMissingValues: List<Int?>,
    @EnviedDefault(",")
    val listOfNullableIntsWithDefaultOnlyComma: List<Int?>,
    @EnviedDefault(",,")
    val listOfNullableIntsWithDefaultOnlyCommas: List<Int?>,
    @EnviedDefault("1,, 2,    ")
    val listOfNullableIntsWithMixedDefaultValues: List<Int?>,
)

@Envied
class ConfigWithListOfLongs(
    val listOfLongs: List<Long>,
    @EnviedDefault("1,2")
    val listOfLongsWithDefaults: List<Long>,
    @EnviedDefault(" 1 , 2 ")
    val listOfLongsWithPaddedDefaults: List<Long>,
    val listOfLongsWithSpace: List<Long>,
    val listOfLongsMissing: List<Long>?,
    val listOfNullableLongsWithMissingValues: List<Long?>,
    val listOfNullableLongsWithOnlyComma: List<Long?>,
    val listOfNullableLongsWithOnlyCommas: List<Long?>,
    val listOfNullableLongsWithMixedValues: List<Long?>,
    @EnviedDefault("")
    val listOfNullableLongsWithDefaultMissingValues: List<Long?>,
    @EnviedDefault(",")
    val listOfNullableLongsWithDefaultOnlyComma: List<Long?>,
    @EnviedDefault(",,")
    val listOfNullableLongsWithDefaultOnlyCommas: List<Long?>,
    @EnviedDefault("1,, 2")
    val listOfNullableLongsWithMixedDefaultValues: List<Long?>,
)

@Envied
class ConfigWithListOfDoubles(
    val listOfDoubles: List<Double>,
    @EnviedDefault("1,2")
    val listOfDoublesWithDefaults: List<Double>,
    @EnviedDefault(" 1 , 2 ")
    val listOfDoublesWithPaddedDefaults: List<Double>,
    val listOfDoublesWithSpace: List<Double>,
    val listOfDoublesMissing: List<Double>?,
    val listOfNullableDoublesWithMissingValues: List<Double?>,
    val listOfNullableDoublesWithOnlyComma: List<Double?>,
    val listOfNullableDoublesWithOnlyCommas: List<Double?>,
    val listOfNullableDoublesWithMixedValues: List<Double?>,
    @EnviedDefault("")
    val listOfNullableDoublesWithDefaultMissingValues: List<Double?>,
    @EnviedDefault(",")
    val listOfNullableDoublesWithDefaultOnlyComma: List<Double?>,
    @EnviedDefault(",,")
    val listOfNullableDoublesWithDefaultOnlyCommas: List<Double?>,
    @EnviedDefault("1,, 2")
    val listOfNullableDoublesWithMixedDefaultValues: List<Double?>,
)

@Envied
class ConfigWithListOfFloats(
    val listOfFloats: List<Float>,
    @EnviedDefault("1,2")
    val listOfFloatsWithDefaults: List<Float>,
    @EnviedDefault(" 1 , 2 ")
    val listOfFloatsWithPaddedDefaults: List<Float>,
    val listOfFloatsWithSpace: List<Float>,
    val listOfFloatsMissing: List<Float>?,
    val listOfNullableFloatsWithMissingValues: List<Float?>,
    val listOfNullableFloatsWithOnlyComma: List<Float?>,
    val listOfNullableFloatsWithOnlyCommas: List<Float?>,
    val listOfNullableFloatsWithMixedValues: List<Float?>,
    @EnviedDefault("")
    val listOfNullableFloatsWithDefaultMissingValues: List<Float?>,
    @EnviedDefault(",")
    val listOfNullableFloatsWithDefaultOnlyComma: List<Float?>,
    @EnviedDefault(",,")
    val listOfNullableFloatsWithDefaultOnlyCommas: List<Float?>,
    @EnviedDefault("1,, 2")
    val listOfNullableFloatsWithMixedDefaultValues: List<Float?>,
)

@Envied
class ConfigWithListOfShorts(
    val listOfShorts: List<Short>,
    @EnviedDefault("1,2")
    val listOfShortsWithDefaults: List<Short>,
    @EnviedDefault(" 1 , 2 ")
    val listOfShortsWithPaddedDefaults: List<Short>,
    val listOfShortsWithSpace: List<Short>,
    val listOfShortsMissing: List<Short>?,
    val listOfNullableShortsWithMissingValues: List<Short?>,
    val listOfNullableShortsWithOnlyComma: List<Short?>,
    val listOfNullableShortsWithOnlyCommas: List<Short?>,
    val listOfNullableShortsWithMixedValues: List<Short?>,
    @EnviedDefault("")
    val listOfNullableShortsWithDefaultMissingValues: List<Short?>,
    @EnviedDefault(",")
    val listOfNullableShortsWithDefaultOnlyComma: List<Short?>,
    @EnviedDefault(",,")
    val listOfNullableShortsWithDefaultOnlyCommas: List<Short?>,
    @EnviedDefault("1,, 2")
    val listOfNullableShortsWithMixedDefaultValues: List<Short?>,
)

@Envied
class ConfigWithListOfBytes(
    val listOfBytes: List<Byte>,
    @EnviedDefault("1,2")
    val listOfBytesWithDefaults: List<Byte>,
    @EnviedDefault(" 1 , 2 ")
    val listOfBytesWithPaddedDefaults: List<Byte>,
    val listOfBytesWithSpace: List<Byte>,
    val listOfBytesMissing: List<Byte>?,
    val listOfNullableBytesWithMissingValues: List<Byte?>,
    val listOfNullableBytesWithOnlyComma: List<Byte?>,
    val listOfNullableBytesWithOnlyCommas: List<Byte?>,
    val listOfNullableBytesWithMixedValues: List<Byte?>,
    @EnviedDefault("")
    val listOfNullableBytesWithDefaultMissingValues: List<Byte?>,
    @EnviedDefault(",")
    val listOfNullableBytesWithDefaultOnlyComma: List<Byte?>,
    @EnviedDefault(",,")
    val listOfNullableBytesWithDefaultOnlyCommas: List<Byte?>,
    @EnviedDefault("1,, 2")
    val listOfNullableBytesWithMixedDefaultValues: List<Byte?>,
)

@Envied
class ConfigFromApplicationYaml(
    val yamlOnlyString: String,
    val yamlOverriddenByEnv: String,
    @EnviedDefault("from-default")
    val yamlBeatsDefault: String,
    @EnviedDefault("from-default")
    val defaultWhenMissingFromYaml: String,
    @EnviedDefault("from-default")
    val yamlNullKey: String,
    val yamlNullableMissing: String?,
    val yamlInt: Int,
    val yamlQuoted: String,
    val yamlEmpty: String,
)

@Envied
class ConfigFromNamedYaml(
    val namedYamlString: String,
    val namedYamlOverriddenByEnv: String,
    @EnviedDefault("from-default")
    val namedYamlMissing: String,
)

@Envied
class ConfigFromMissingNamedYaml(
    @EnviedDefault("from-default")
    val yamlOnlyString: String,
)

@Envied
class YamlFileScenario(
    val scenarioValue: String?,
    @EnviedDefault("from-default")
    val scenarioDefaulted: String,
    val scenarioInt: Int?,
    val scenarioFlag: Boolean?,
    val scenarioEnum: YamlLevel?,
    val scenarioList: List<String>?,
)

enum class YamlLevel {
    LOW,
    HIGH,
}

@Envied
class YamlRequiredScenario(
    val scenarioValue: String,
)

@Envied
class ConfigWithInvalidListOfInts(
    val listOfIntsWithMissingValues: List<Int>,
// All of the below cases are invalid for all data types except strings. Thus, for brevity not writing test cases.
    /* val listOfIntsWithOnlyComma: List<Int>,
      val listOfIntsWithOnlyCommas: List<Int>,
      val listOfIntsWithMixedValues: List<Int>,
      @EnviedDefault("")
      val listOfIntsWithDefaultMissingValues: List<Int>,
      @EnviedDefault(",")
      val listOfIntsWithDefaultOnlyComma: List<Int>,
      @EnviedDefault(",,")
      val listOfIntsWithDefaultOnlyCommas: List<Int>,
      val listOfIntsWithIncorrectTypeA: List<Int>,
      val listOfIntsWithIncorrectTypeB: List<Int>
     */
)