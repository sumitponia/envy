# YAML configuration

Want to put your Envy settings in a YAML file? This guide walks through the forms you can use, shows how they map to Kotlin properties, and explains how empty or missing values behave. Envy supports a configuration-focused subset of YAML—not every kind of YAML document—so only the scalar spellings documented here receive special meaning.

## Where to put your YAML file

Name your configuration file with the `.yaml` or `.yml` extension. You can point Envy to a filesystem file with `-Denvy.file` or `ENVY_FILE`. Or, package it as a classpath resource using one of these names: `application.yaml`, `application.yml`, `envy.yaml`, or `envy.yml`.

## How YAML values fit with other sources

Envy can get a property from several places. If more than one source provides it, the first source in this list wins:

1. The matching environment variable (the property name, or the name from `@EnviedName`).
2. The YAML file selected by `-Denvy.file`.
3. The YAML file selected by `ENVY_FILE`.
4. Classpath `envy.yaml`.
5. Classpath `envy.yml`.
6. Classpath `application.yaml`.
7. Classpath `application.yml`.
8. `@EnviedDefault`.
9. `null` for a nullable property with no value.

For `-Denvy.file` and `ENVY_FILE`, Envy first checks whether the configured name is a file on disk. If it is not, Envy tries the name as a classpath resource. Missing optional sources simply have no values to contribute. When a higher-priority source supplies a value, it replaces the lower-priority value; lists are replaced in full, not combined item by item.

One detail is worth keeping in mind: a missing value in one source does not erase a value from another. YAML `null` and a plain empty YAML value are **unset**, so Envy keeps looking in lower-priority sources or uses the default. That is like an environment variable that has not been set. A quoted empty string is different: `""`, `''`, and `@EnviedDefault("")` are all present empty values and override lower-priority values. For a `String`, the result is `""`. In a list, an empty scalar is one empty item, interpreted according to the element type; it is not the same as an empty list, `[]`.

## Match YAML keys to Kotlin properties

At the top level, a YAML key matches a Kotlin configuration property with the same name. What if your YAML is nested? Join the keys with dots to get the property path, then use that name for the property or in `@EnviedName`:

```yaml
database:
  host: db.internal
  connection:
    timeoutSeconds: 30
```

Here, the paths Envy looks for are `database.host` and `database.connection.timeoutSeconds`:

```kotlin
@Envied
class DatabaseConfig(
    @EnviedName("database.host")
    val host: String,
    @EnviedName("database.connection.timeoutSeconds")
    val timeoutSeconds: Int,
)
```

Mappings can contain more mappings, scalar values, or lists. Keep mapping keys as strings. Envy matches a property using the full path to its leaf key; the YAML mapping does not automatically create a nested Kotlin object for you.

## Write lists of values

Need a property to hold several values? Use a list of scalars. You can write it on separate lines (block style) or between brackets (flow style):

```yaml
hosts:
  - api.internal
  - "api.internal:8443"
ports: [8080, 8443]
```

These examples can map to `List<String>` for `hosts` and `List<Int>` for `ports`. Envy converts each item using the Kotlin property's element type. A list item written as `null` or `~` is a null item, so the element type must be nullable—for example, `List<String?>`. For nullable elements, this behaves like an empty slot in the equivalent comma-separated environment/default list. An empty quoted item, `""`, is present and follows the element-specific blank rules for that kind of list. A whitespace-only item is different from an empty one; see [Trim rules](TRIMLOGIC.md) and [List mapping](LISTMAPPING.md) for the details.

Keep lists flat: lists of mappings, nested lists, and other collections are outside this format. If you need a list of configuration values, use a sequence of scalar items like the examples above.

## Which values can I write?

YAML scalars are the individual values assigned to keys or list items. Envy uses each scalar's text and converts it to the declared Kotlin property type. Here are the supported forms:

| Value kind | Examples | Notes |
|---|---|---|
| Strings | `name: Envy`, `name: "Envy config"`, `name: 'Envy config'` | Plain, single-quoted, and double-quoted strings are supported. Quotes control YAML syntax; Envy still converts the resulting text according to the Kotlin property's type. |
| Integers | `port: 8080`, `offset: -2` | Use base-10 integer notation with an optional sign. |
| Floating-point numbers | `ratio: 0.75`, `temperature: -2.5`, `large: 6.02e23` | Use decimal notation, optionally with an exponent. |
| Booleans | `enabled: true`, `enabled: false` | Only lowercase `true` and `false` are boolean values. Words such as `yes`, `no`, `on`, and `off` are not boolean aliases. |
| Null | `description: null`, `description: ~` | These forms are unset at the property level and fall through to a lower-priority source or default. |
| Empty values | `description:`, `description: ""`, `ports: []` | A plain empty value is unset. Quoted empty strings are present empty strings; `[]` is a present empty list that replaces any lower-priority list. |

Quotes affect how YAML reads a value, but they do not change the Kotlin property's type. For example, `port: "8080"` supplies the text `8080`, which Envy can convert for an `Int` property. Plain `yes`, `no`, `on`, and `off` are strings—not boolean aliases—so a `Boolean` property accepts only `true` or `false`. Likewise, `"null"` is the literal text `null`, not a null value.

## Add comments

Use `#` to leave a note for someone reading the file. Put a comment on its own line or after a value, separating the `#` from that value with whitespace. Inside quotes, `#` is part of the string instead:

```yaml
# The port used by the HTTP server
port: 8080 # Change this for local development
label: "blue # green" # The hash inside quotes is part of the value
```

If a string contains `#`, quote it when needed to make clear that the hash is part of the value.

## Keep longer text readable

For text that spans multiple lines, YAML has block scalars. Use `|` when you want to keep line breaks, or `>` when you want ordinary line breaks folded into spaces. By default, a block scalar keeps one final line break. Add `-` to remove trailing line breaks, or `+` to preserve them all:

```yaml
certificate: |-
  -----BEGIN CERTIFICATE-----
  certificate-data
  -----END CERTIFICATE-----
message: >-
  This is one long message
  written across two YAML lines.
```

In this example, `certificate` keeps its line breaks, while `message` becomes one folded line. Both are present string values, so they override lower-priority values just like other non-empty strings.

## Tell empty, missing, and null apart

These forms may look similar, but they do different things. Envy treats them consistently with environment variables and defaults:

```yaml
unsetValue:       # no value; treated as unset
nullValue: null   # no value; treated as unset
tildeValue: ~     # no value; treated as unset
emptyString: ""  # present empty string; overrides a default
emptyList: []     # present list containing no items; replaces a lower-priority list
spaceString: " " # present one-space string, not empty or null
```

The same rules apply no matter where the value comes from:

- An unset environment variable, YAML `null`, YAML `~`, and a plain empty YAML value mean **no value in that source**. A lower-priority value or `@EnviedDefault` can supply the property; if none does, a nullable Kotlin property resolves to `null` and a required non-null property fails to load.
- An environment variable set to the empty string, YAML `""`/`''`, and an empty-string `@EnviedDefault` are **present values**. They override lower-priority sources. For a `String`, the resulting value is `""`; for a non-string scalar, conversion follows the property's normal rules and an empty value may fail (for example, an empty `Int` cannot be parsed).
- Whitespace is not automatically empty. A quoted whitespace-only string is present. `String` and `Char` values preserve whitespace; other scalar and list element conversions follow [Trim rules](TRIMLOGIC.md).
- For lists, a missing/null/empty-plain property falls through, `[]` is an explicitly present empty list, and a quoted `""` is a present scalar empty value (not an empty list). Element-level nulls require nullable element types. See [List mapping](LISTMAPPING.md) for blank and null slots.

The unquoted word `null` means null only when it is the entire YAML value. `"null"` and `'null'` are the literal text `null`. Environment variables and defaults are strings, so the text `null` in either source does not automatically mean a null value.

## What Envy rejects

Some mistakes are reported rather than silently ignored. Malformed YAML, duplicate keys in one mapping, unsupported syntax, and collisions between mapping paths are errors. Envy throws `EnvyLoaderException` with the source file and, when available, the line and property path. For example, `database.host` cannot be written both as a literal key and as a nested `database` mapping.

Both of these patterns are invalid: the first repeats a key, and the second defines the same path in two ways.

```yaml
# Duplicate key
port: 8080
port: 8443

# Collision after nested mappings are flattened
database.host: first.internal
database:
  host: second.internal
```

Use one YAML document per file and ordinary string keys. This configuration format does not include lists of mappings, nested lists, complex keys, YAML anchors and aliases, custom tags, or directives. If Envy encounters an unsupported form, it gives a useful error instead of partially reading it or silently skipping it.