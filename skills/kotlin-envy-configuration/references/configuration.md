# Configuration

Annotate a Kotlin class with `@Envied`, then call `Envy.load<Config>()`. KSP generates a loader for the class at compile time. The primary constructor's `val`/`var` properties are configured independently by matching names in environment variables and YAML.

## Source precedence

For each configured name, the first available value wins, in this order:

1. Process environment variable.
2. YAML selected by the `envy.file` Java system property (`-Denvy.file=...`).
3. YAML selected by the `ENVY_FILE` process environment variable.
4. Classpath `envy.yaml`.
5. Classpath `envy.yml`.
6. Classpath `application.yaml`.
7. Classpath `application.yml`.
8. `@EnviedDefault`.
9. `null`, if the Kotlin property is nullable.

For `-Denvy.file` and `ENVY_FILE`, Envy reads the configured name from the filesystem if it is an existing file; otherwise it tries that name as a classpath resource. A missing optional source adds no values. If the same YAML key appears in multiple YAML sources, the higher-priority source wins. A list from a higher-priority source replaces the entire lower-priority list.

Java system properties are not environment variables. `-Dport=8080` does not set the `port` property; only the special `-Denvy.file` property selects a YAML source. Set a field through an environment variable such as `port=8080`, YAML, or a declared default.

## Names and YAML paths

Names match property names by default. `@EnviedName` overrides the name used for both the environment variable and YAML key:

```kotlin
@Envied
class DatabaseConfig(
    @EnviedName("DATABASE_URL") val url: String,
)
```

Nested YAML mappings are flattened to dotted names. For example, `database: { host: db.internal }` maps to the name `database.host`; it does not instantiate a nested Kotlin configuration object.

```yaml
database:
  host: db.internal
```

```kotlin
@Envied
class DatabaseConfig(
    @EnviedName("database.host") val host: String,
)
```

See [YAML configuration](https://github.com/allopensource/envy/blob/main/docs/YAML.md) for formats, scalar behavior, and document handling.

## Defaults, missing values, and nulls

`@EnviedDefault` takes a string and supplies a fallback after the environment and YAML sources. KSP converts it to the property's declared type. Kotlin constructor default arguments are not used by generated loaders.

A required non-null property with no environment value, YAML value, or `@EnviedDefault` fails when loaded. Declare a property nullable when absence should resolve to `null`.

An empty environment variable and a quoted empty YAML string are present values, not missing values. YAML `null`, `~`, and a plain empty YAML value are unset and allow lower-priority values or defaults to apply. YAML sequences are flattened to comma-separated text before list conversion; in the current implementation, `[]` becomes empty text and is parsed as a blank list item according to the element type, not as a guaranteed empty Kotlin list.

## Cache behavior

`Envy.load<Config>()` caches the instance by configuration class. Repeated calls return the same instance; changing process/environment or YAML inputs after the first load does not reload that configuration in the same process.