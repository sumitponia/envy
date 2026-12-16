<p align="center">
  <img src="assets/logo.png" alt="envy logo" width="512" />
</p>
<h1 align="center">Type-safe, reflection-free environment configuration for Kotlin, powered by KSP.</h1>

**Website:** [sumitponia.github.io/envy](https://sumitponia.github.io/envy)

### Usage: Super simple and easy to use.

Assuming the following environment variables.
```bash
export tags="web,api,worker"
export featureFlags="true, false"
export logLevels="DEBUG,INFO,ERROR"
export labelsWithGaps="prod,,staging"
export nullableFlags="true,,false"
export LOG_LEVEL_SLOTS="INFO,,ERROR"
```

1. Declare a configuration class with the environment variables and annotate it with envy annotations.
```kotlin
@Envied
class AppConfig(
    @EnviedDefault("8080")
    val port: Int,
    val databaseUrl: String?,
    @EnviedName("API_KEY")
    val apiKey: String?,
    @EnviedDefault("development")
    val appEnv: String,
    @EnviedDefault("false")
    val debug: Boolean,
    val greetMessage: String?,
    @EnviedDefault("alpha,beta")
    val tags: List<String>,
    @EnviedDefault("true,false,true")
    val featureFlags: List<Boolean>,
    @EnviedDefault("INFO,WARN")
    val logLevels: List<LogLevel>,
    val optionalHosts: List<String>?,
    @EnviedDefault("prod,,staging")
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

2. Load the configuration class with envy. Pass a classpath resource when this deployment should read a file other than `application.yaml` / `application.yml`.
```kotlin
val config = Envy.load<AppConfig>()
val deployed = Envy.load<AppConfig>("prod.yaml")

// port: 8080
// databaseUrl: null
// apiKey: null
// appEnv: "development"
// debug: false
// greetMessage: null
// tags: ["web", "api", "worker"]
// featureFlags: [true, false]
// logLevels: ["DEBUG", "INFO", "ERROR"]
// optionalHosts: null
// labelsWithGaps: ["prod", null, "staging"]
// nullableFlags: [true, null, false]
// logLevelSlots: ["INFO", null, "ERROR"]
```

### Dependencies

```kotlin
plugins {
    id("com.google.devtools.ksp") // to enable KSP
}

dependencies {
    implementation("io.github.allopensource:envy:0.3.4") // runtime component
    ksp("io.github.allopensource:envy-ksp:0.3.4")        // compiletime component
}
```

## Features

- Compile-time code generation via KSP — no reflection at runtime
- Supports Kotlin primitives, enums, nullable types, and comma-separated `List<T>` properties for every scalar and enum type (including `List<T?>` for nullable elements — see [Supported types](#supported-types))
- Supports default values with `@EnviedDefault`
- Custom environment variable names with `@EnviedName`
- Classpath `application.yaml` (or `application.yml`), or another YAML resource chosen at runtime with `Envy.load<T>(file)`, overridden by environment variables
- Singleton caching — repeated `load()` calls return the same instance

## Resolution order

For each property, envy resolves the value in this order:

1. **Environment variable** — when set (property name, or the name from `@EnviedName`)
2. **Application YAML** — the same name in the classpath file passed to `Envy.load<T>(file)`. When `file` is omitted, envy reads `application.yaml`, then `application.yml`. Those default files are optional. A file named by the caller must exist, or `Envy.load` throws `EnvyLoaderException`
3. **`@EnviedDefault`** — compile-time default when the name is unset in both the environment and the file
4. **`null`** — for nullable properties with no other value

The YAML file is one flat mapping. Values are read as literal text, including numbers and booleans, then parsed the same way as environment variables. An empty plain value, `null`, and `~` count as unset. Quoted strings, including `""`, are present. Nested values, collections, and multiline scalars are rejected with `EnvyLoaderException`.

⚠️ Non-null properties without an environment variable, an application YAML value, or `@EnviedDefault` cause `EnvyLoaderException` at runtime. Generated loaders do not use Kotlin constructor default values. If a property may or may not be present, declare it as nullable.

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

A property of type `List<T>` is read from **one** environment variable. The value is split on commas; each segment is then parsed according to `T`.

| `T` | Parsing |
|-----|---------|
| `String` | Each segment is kept as-is (not trimmed). |
| `Char` | Each segment must be exactly one character (not trimmed). |
| `Int`, `Long`, `Short`, `Byte` | Each segment is trimmed, then parsed. |
| `Double`, `Float` | Each segment is trimmed, then parsed. |
| `Boolean` | Each segment is trimmed, then parsed with `toBooleanStrict()`. |
| Kotlin `enum class` | Each segment is trimmed, then passed to `valueOf()`. |

Use `List<T>?` when the whole list may be absent (same [resolution order](#resolution-order) as other nullable properties). Use `List<T?>` when individual comma-separated slots may be empty or whitespace-only — see [Nullable list elements](#nullable-list-elements).

How values are trimmed, and how list segments map to elements (including blank slots), is documented in [Trim rules](docs/TRIMLOGIC.md) and [List mapping](docs/LISTMAPPING.md).

Environment variable names match property names by default. Use `@EnviedName` to map a property to a different environment variable name (for example, `DATABASE_URL` instead of `url`).

## Enum properties

Enum properties are resolved with `Enum.valueOf()`. The environment variable value must match an enum **constant name** exactly (case-sensitive), for example `INFO` for `LogLevel.INFO`.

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

Nullable enum properties resolve to `null` when the environment variable is unset and no `@EnviedDefault` is provided:

```kotlin
@Envied
class AppConfig(
    val logLevel: LogLevel?,
)
```

With `@EnviedDefault`, the default constant name is passed to `valueOf()` when the variable is unset.

For several enum values in one variable, use `List<YourEnum>` with the same comma-separated constant names (each segment is trimmed before `valueOf()`):

```kotlin
enum class Role { ADMIN, USER }

@Envied
class AppConfig(
    @EnviedDefault("USER,ADMIN")
    val roles: List<Role>,
)
```

## List properties

Declare a `List<T>` property when one environment variable holds several values. Supported element types are listed under [List types](#list-types).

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
// hosts           = ["STRING_ONE", "STRING_TWO"]   (from env)
// ports           = [8080, 8443]                   (from @EnviedDefault; env unset)
// tags            = ["STRING_ONE", "STRING_TWO"]   (from @EnviedDefault; env unset)
// optionalTags    = [""]                           (empty env var is still "set")
// labelsWithGaps  = ["prod", null, " staging"]     (List<String?>; middle slot empty)
```

`@EnviedDefault` uses the same comma-separated form as the environment variable. Segments follow the same trim and conversion rules as when reading from the environment (see [Trim rules](docs/TRIMLOGIC.md)).

An **empty** environment variable is still set, so it is parsed rather than falling through to `@EnviedDefault` or `null`.

### `List<String>` examples

| Environment value | `List<String>` result |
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

| Environment value | `List<String?>` | `List<Int?>` |
|-------------------|-----------------|--------------|
| *(empty string)* | `[null]` | `[null]` |
| `,` | `[null, null]` | `[null, null]` |
| `a,,b` | `["a", null, "b"]` | — |
| `10,,20,   ` | — | `[10, null, 20, null]` |

Full tables and edge cases are in [List mapping](docs/LISTMAPPING.md).

## Custom environment variable names

When your deployment environment uses conventional names like `DATABASE_URL` or `API_KEY`, annotate properties with `@EnviedName` instead of renaming Kotlin properties:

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

```kotlin
val config = Envy.load<DatabaseConfig>()
// url = "postgres://localhost/mydb"     (from DATABASE_URL)
// poolSize = 20                         (from DATABASE_POOL_SIZE)
```

## Usage

The class must have a primary constructor whose parameters are declared as `val` or `var` properties.

Use `@EnviedDefault` on a property to supply a fallback when the corresponding environment variable is not set. The `defaultValue` is always a string and is parsed to the property type at compile time (for example `"5432"` for an `Int`, `"false"` for a `Boolean`, `"INFO"` for a `LogLevel` enum, `"8080,8443"` for a `List<Int>`, or `"STRING_ONE,,STRING_TWO"` for a `List<String?>`).

### 3. Load at runtime

```kotlin
import io.github.allopensource.envy.Envy

val config = Envy.load<AppConfig>()
println(config.databaseUrl)
```

`Envy.load()` can be called multiple times; it returns the same cached instance.


## How it works

1. **Compile time** — [KSP](https://kotlinlang.org/docs/ksp-overview.html) scans classes annotated with `@Envied` and generates an `EnvyLoader` implementation per class. The loader is a source code file (not class file) generated in `build/generated/ksp`, the corresponding class files are generated under `build/classes`. 
The loader contains the code which reads the environment variables and returns the instance of the annotated class. An entry for the loader is added to the  `META-INF/services/io.github.allopensource.envy.EnvyLoader` file.
2. **Runtime** — `Envy` discovers loaders via [ServiceLoader](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/ServiceLoader.html) on startup. When `Envy.load..` is called, the relevant loader is identified by the config type and used to construct the instance.
The instance is cached so that .load() can be called multiple times in the application.

Classes without a generated loader, missing required values, or invalid env values cause `EnvyConfigurationException` when you call `Envy.load()`.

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
