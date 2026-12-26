<p align="center">
  <img src="assets/logo.png" alt="envy logo" width="512" />
  <img referrerpolicy="no-referrer-when-downgrade" src="https://static.scarf.sh/a.png?x-pxid=53940fa7-c3ea-4b34-b6ee-2a0fec01cdaf" />
</p>
<h1 align="center">Type-safe, reflection-free configuration for Kotlin, powered by KSP.</h1>

**Website:** [sumitponia.github.io/envy](https://sumitponia.github.io/envy)

<h2> 📣 Loading environment variables from yaml files coming soon!!</h2>

### Usage: Super simple and easy to use.

Assuming the following environment variables
```bash
export labelsWithGaps="prod,,staging"
export nullableFlags="true,,false"
export LOG_LEVEL_SLOTS="INFO,,ERROR"
```
and this `application.yaml` on the classpath
```yaml
# Nested mappings become dotted property names.
service:
  port: 8080
  retryDelaySeconds: 0.5
database:
  url: "jdbc:h2:mem:testdb" # Quoted string
tags:
  - web
  - "api service"
  - worker
maintenanceMode: false
greetMessage: null
emptyLabel: ""
```
This compact example uses Envy's supported YAML configuration format, including nested mappings, lists, scalar values, and null or empty values.

A configuration class annotated with Envy annotations can look like this:
```kotlin
@Envied
class AppConfig(
    @EnviedName("service.port")
    val port: Int,
    @EnviedName("database.url")
    val databaseUrl: String?,
    @EnviedName("service.retryDelaySeconds")
    val retryDelaySeconds: Double,
    val maintenanceMode: Boolean,
    @EnviedDefault("false")
    val debug: Boolean,
    val greetMessage: String?,
    val emptyLabel: String,
    val tags: List<String>,
    val labelsWithGaps: List<String?>,
    val nullableFlags: List<Boolean?>?,
    @EnviedName("LOG_LEVEL_SLOTS")
    val logLevelSlots: List<LogLevel?>?,
)

enum class LogLevel {
    TRACE,
    DEBUG,
    INFO,
    WARN,
    ERROR,
}
```
can simply be mapped as 
```kotlin
val config = Envy.load<AppConfig>()
```

to produce an object `config` with values populated as:
```
port: 8080
databaseUrl: jdbc:h2:mem:testdb
retryDelaySeconds: 0.5
maintenanceMode: false
debug: false
greetMessage: null
emptyLabel: ""
tags: ["web", "api service", "worker"]
logLevelSlots: ["INFO", null, "ERROR"]
labelsWithGaps: ["prod", null, "staging"]
nullableFlags: [true, null, false]
```

Envy layers YAML sources in this order, from highest to lowest priority: `-Denvy.file`, `ENVY_FILE`, classpath `envy.yaml`, `envy.yml`, `application.yaml`, then `application.yml`. A configured runtime name is read from the filesystem when that path exists, otherwise from the classpath. Missing sources contribute no values.

```bash
java -Denvy.file=/etc/myapp/prod.yaml -jar app.jar
ENVY_FILE=/config/prod.yaml java -jar app.jar
```

In Docker, mount the file and set the same name:

```dockerfile
ENV ENVY_FILE=/config/prod.yaml
CMD ["java", "-jar", "app.jar"]
```

### Dependencies

```kotlin
plugins {
    id("com.google.devtools.ksp") // to enable KSP
}

dependencies {
    implementation("io.github.allopensource:envy:0.4.0") // runtime component
    ksp("io.github.allopensource:envy-ksp:0.4.0")        // KSP processor
}
```

## Features

- KSP generates each property's type conversion, so loading does not use reflection to decide the type
- Supports Kotlin primitives, enums, nullable types, and `List<T>` properties for every scalar and enum type (comma-separated in environment/default text and YAML sequences in YAML, including `List<T?>` for nullable elements — see [Supported types](#supported-types))
- Can read each property from multiple sources.
- Supports default values with `@EnviedDefault`
- Custom names with `@EnviedName`, used both as the environment variable and as the YAML key
- YAML from `-Denvy.file`, `ENVY_FILE`, and the optional classpath files `envy.yaml`, `envy.yml`, `application.yaml`, and `application.yml`
- Singleton caching — repeated `load()` calls for the same type return the same instance

## Resolution order

For each property, envy resolves the value in this order:

1. **Environment variable** — when set (property name, or the name from `@EnviedName`)
2. **YAML sources** — in this order: `-Denvy.file`, `ENVY_FILE`, classpath `envy.yaml`, `envy.yml`, `application.yaml`, then `application.yml`. A runtime name is read from the filesystem when that path exists, otherwise from the classpath; missing sources contribute no values.
3. **`@EnviedDefault`** — fallback when the name is unset in both the environment and the file
4. **`null`** — for nullable properties with no other value

## Environment variables and `-D`

Java has two separate runtime maps:

- **Environment variables** — set on the process, for example `port=8080 java -jar app.jar`. Code reads them with `System.getenv("port")`.
- **System properties** — set with `-D` on the `java` command, for example `java -Dport=8080 -jar app.jar`. Code reads them with `System.getProperty("port")`.

Setting one does not set the other.

Envy uses them like this:

| Input | What envy reads | What it sets |
|---|---|---|
| `port=8080` | `System.getenv("port")` | the `port` field |
| `ENVY_FILE=/config/prod.yaml` | `System.getenv("ENVY_FILE")` | which YAML file to read |
| `-Denvy.file=/config/prod.yaml` | `System.getProperty("envy.file")` | which YAML file to read |
| `-Dport=8080` | unused | nothing |

Field values come from environment variables, YAML, and `@EnviedDefault`. `-D` is only used for `-Denvy.file`.

See [YAML configuration](docs/YAML.md) for the YAML format Envy supports, including nested mappings, lists, supported scalar values, comments, and empty values.

⚠️ Non-null properties without an environment variable, a YAML value, or `@EnviedDefault` cause `EnvyLoaderException` at runtime. Generated loaders do not use Kotlin constructor default values. If a property may or may not be present, declare it as nullable.

## Supported types

### Scalar types

| Type |
|------|
| `String` |
| `Int` |
| `Long` |
| `Double` |
| `Float` |
| `Boolean` |
| `Byte` |
| `Short` |
| `Char` |
| Kotlin `enum class` types |

Scalar `String`, `Char`, and enum values are **not** trimmed. Other scalars are trimmed before parsing. See [Trim rules](docs/TRIMLOGIC.md).

### List types

A property of type `List<T>` uses one value source. Environment variables and `@EnviedDefault` encode that value as comma-separated text; YAML uses a scalar sequence such as `[8080, 8443]`. In either format, each item is converted according to `T`, and a higher-priority list replaces the lower-priority list rather than merging with it.

| `T` | Parsing |
|-----|---------|
| `String` | Each item is kept as-is (not trimmed). |
| `Char` | Each item must be exactly one character (not trimmed). |
| `Int`, `Long`, `Short`, `Byte` | Each item is trimmed, then parsed. |
| `Double`, `Float` | Each item is trimmed, then parsed. |
| `Boolean` | Each item is trimmed, then parsed with `toBooleanStrict()`. |
| Kotlin `enum class` | Each item is trimmed, then passed to `valueOf()`. |

Use `List<T>?` when the whole list may be absent (same [resolution order](#resolution-order) as other nullable properties). Use `List<T?>` when individual items may be null or blank; in YAML, write a null item, and in environment/default text, use an empty comma-separated slot — see [Nullable list elements](#nullable-list-elements).

How values are trimmed, and how list segments map to elements (including blank slots), is documented in [Trim rules](docs/TRIMLOGIC.md) and [List mapping](docs/LISTMAPPING.md).

Names match property names by default, in both the environment and the YAML file. Use `@EnviedName` to choose a different name (for example, `DATABASE_URL` instead of `url`).

## Enum properties

Enum properties are resolved with `Enum.valueOf()`. The value, from the environment or from YAML, must match an enum **constant name** exactly (case-sensitive), for example `INFO` for `LogLevel.INFO`.

```kotlin
enum class LogLevel {
    INFO,
    WARN,
}

@Envied
class AppConfig(
    @EnviedName("LOG_LEVEL")
    @EnviedDefault("WARN")
    val logLevel: LogLevel,
)
```

```bash
export LOG_LEVEL=INFO
```

```kotlin
val config = Envy.load<AppConfig>()
// logLevel = LogLevel.INFO   (from LOG_LEVEL)
```

Nullable enum properties resolve to `null` when the name is unset in the environment and in YAML, and no `@EnviedDefault` is provided:

```kotlin
@Envied
class AppConfig(
    val logLevel: LogLevel?,
)
```

With `@EnviedDefault`, the default constant name is passed to `valueOf()` when the name is unset in both sources.

For several enum values in one property, use `List<YourEnum>` with the same comma-separated constant names (each segment is trimmed before `valueOf()`):

```kotlin
enum class Role { ADMIN, USER }

@Envied
class AppConfig(
    @EnviedDefault("USER,ADMIN")
    val roles: List<Role>,
)
```

## List properties

Declare a `List<T>` property when one configured value holds several items. Supported element types are listed under [List types](#list-types).

```kotlin
@Envied
class AppConfig(
    val hosts: List<String>,

    @EnviedDefault("8080,8443")
    val ports: List<Int>,

    @EnviedDefault("STRING_ONE,STRING_TWO")
    val tags: List<String>,

    val optionalTags: List<String>?,

    val labelsWithGaps: List<String?>,
)
```

```bash
export hosts="STRING_ONE,STRING_TWO"
export optionalTags=""
export labelsWithGaps="prod,, staging"
```

```kotlin
val config = Envy.load<AppConfig>()
// hosts           = ["STRING_ONE", "STRING_TWO"]   (from the environment or YAML)
// ports           = [8080, 8443]                   (from @EnviedDefault; name unset)
// tags            = ["STRING_ONE", "STRING_TWO"]   (from @EnviedDefault; name unset)
// optionalTags    = [""]                           (an empty value is still present)
// labelsWithGaps  = ["prod", null, " staging"]     (List<String?>; middle slot empty)
```

`@EnviedDefault` uses the same comma-separated form as environment variables. Its segments and YAML sequence items follow the same trim and conversion rules (see [Trim rules](docs/TRIMLOGIC.md)).

An **empty** environment variable, and a quoted empty YAML string (`""`), are still present, so they are parsed rather than falling through to `@EnviedDefault` or `null`. For a list, `""` is one empty slot, while `[]` is a present empty list. A plain empty YAML value, `null`, and `~` count as unset.

### `List<String>` examples

| Value | `List<String>` result |
|-------------------|------------------------|
| `STRING_ONE,STRING_TWO` | `["STRING_ONE", "STRING_TWO"]` |
| `STRING_ONE, STRING_TWO` | `["STRING_ONE", " STRING_TWO"]` (segments are not trimmed) |
| *(empty string)* | `[""]` |
| `,` | `["", ""]` |
| `,,` | `["", "", ""]` |
| `STRING_ONE,, STRING_TWO, ` | `["STRING_ONE", "", " STRING_TWO", " "]` |
| `1` | `["1"]` |
| `1.0` | `["1.0"]` |
| *(unset, non-null property)* | `EnvyLoaderException` unless `@EnviedDefault` is present |
| *(unset, `List<String>?`)* | `null` |

### Other list element types

Numeric and boolean lists trim each segment before parsing, so padding around commas is ignored:

```bash
export listOfIntsWithSpace="1, 2"   # -> [1, 2]
export listOfBooleans=" true , false "
```

Non-nullable element types (`List<Int>`, `List<Boolean>`, and so on) throw at load time when a segment is empty or whitespace-only after trim, because there is no value to parse.

### Nullable list elements

With `List<T?>`, blank slots in the comma-separated value can become `null`. The rules depend on `T`:

| Element type | Becomes `null` when the segment is… |
|--------------|-------------------------------------|
| `String?`, `Char?` | Empty (`""`) only. Whitespace-only segments stay as-is (`" "` is a valid string or char). |
| Other nullable types (`Int?`, `Boolean?`, enums, …) | Empty **or** whitespace-only (after considering list trim rules). |

| Value | `List<String?>` | `List<Int?>` |
|-------------------|-----------------|--------------|
| *(empty string)* | `[null]` | `[null]` |
| `,` | `[null, null]` | `[null, null]` |
| `a,,b` | `["a", null, "b"]` | — |
| `10,,20,   ` | — | `[10, null, 20, null]` |

Full tables and edge cases are in [List mapping](docs/LISTMAPPING.md).

## Custom names

When the configured name differs from the Kotlin property, annotate it with `@EnviedName`. That name is used for the environment variable and for the YAML key:

```kotlin
@Envied
class DatabaseConfig(
    @EnviedName("DATABASE_URL")
    val url: String,

    @EnviedName("DATABASE_POOL_SIZE")
    @EnviedDefault("10")
    val poolSize: Int,
)
```

```bash
export DATABASE_URL="postgres://localhost/mydb"
export DATABASE_POOL_SIZE=20
```

```yaml
DATABASE_URL: postgres://localhost/mydb
DATABASE_POOL_SIZE: 20
```

```kotlin
val config = Envy.load<DatabaseConfig>()
// url = "postgres://localhost/mydb"     (from DATABASE_URL)
// poolSize = 20                         (from DATABASE_POOL_SIZE)
```

## Usage

The class must have a primary constructor whose parameters are declared as `val` or `var` properties.

Use `@EnviedDefault` on a property to supply a fallback when that name is unset in the environment and in YAML. The `defaultValue` is always a string. KSP writes the conversion to the property type into the generated loader, instead of reflecting on the type at runtime (for example `"5432"` for an `Int`, `"false"` for a `Boolean`, `"INFO"` for a `LogLevel` enum, `"8080,8443"` for a `List<Int>`, or `"STRING_ONE,,STRING_TWO"` for a `List<String?>`).

### 3. Load at runtime

```kotlin
import io.github.allopensource.envy.Envy

val config = Envy.load<AppConfig>()
println(config.databaseUrl)
```

`Envy.load()` can be called multiple times; it returns the same cached instance.


## How it works

1. **Compile time** — [KSP](https://kotlinlang.org/docs/ksp-overview.html) scans classes annotated with `@Envied` and generates an `EnvyLoader` per class. Generation is only how Envy avoids reflection: the loader already contains the conversion for each property type. The source is written to `build/generated/ksp`, and an entry is added to `META-INF/services/io.github.allopensource.envy.EnvyLoader`.
2. **Runtime** — `Envy.load` opens the environment, the YAML file, and `@EnviedDefault` once, then the generated loader converts each value to its property type. `Envy` finds the loader with [ServiceLoader](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/ServiceLoader.html). The instance is cached, so later `load()` calls for the same type return it again.

Classes without a generated loader, missing required values, or invalid values cause `EnvyConfigurationException` when you call `Envy.load()`.

## Project structure

| Module | Description |
|--------|-------------|
| `envy` | Runtime library (`@Envied`, `@EnviedDefault`, `@EnviedName`, `Envy`, `EnvyLoader`) |
| `envy-ksp` | KSP processor that generates loaders |
| `envy-tests` | Integration tests |

## Development
Requires JDK 17+.

```bash
# Build all modules
./gradlew build

# Run tests
./gradlew test

# Format Kotlin sources
./gradlew ktlintFormat

# Coverage report
./gradlew jacocoRootReport
```

Test reports are written to `envy-tests/build/reports/tests/test/index.html`. JaCoCo output is in `build/reports/jacoco/jacocoRootReport/html/`.

## Community & feedback

If you're using envy — or trying it out — I'd love to hear from you. Feedback helps prioritize fixes, new features, and documentation.

- **[Issues](https://github.com/allopensource/envy/issues)** — report bugs, request features, or ask questions
- **[Discussions](https://github.com/allopensource/envy/discussions)** — share how you're using envy, suggest improvements, or say hello

See [CONTRIBUTING.md](CONTRIBUTING.md) for development setup, coding guidelines, and how to submit pull requests.

## License

This project is licensed under the [MIT License](LICENSE).
