# List mapping

A list property is one value from a source. Environment variables and `@EnviedDefault` encode it as comma-separated text; YAML uses a sequence of scalar values. List items are replaced as a whole by a higher-priority source, not merged. Each item is mapped using the same rules below. Trim rules for each type are in [Trim rules](TRIMLOGIC.md).

## 1. Nullable list (List<T>?), name unset

- The name is missing from the environment and from YAML, and there is no `@EnviedDefault`.
- The property is `null` at runtime.

## 2. Nullable list (List<T>?), value present

- The value is parsed into the list at runtime.
- An empty value that is present is still set: it is parsed, and does not fall through to `null`. A plain empty YAML value, `null`, and `~` count as unset.

## 3. Non-null element type (List<T>)

Blank items are kept and passed through.

| Element type | Behavior |
|--------------|----------|
| `String` | Each item is passed as-is. |
| `Char` | Each item must be a single character, and is not trimmed. |
| Other element types | Each item is trimmed, then converted to that type. |

## 4. Nullable element type (List<T?>)

### `String` and `Char`

- An **empty** item (length 0) is `null`.
- Every other item is kept as-is.
- A whitespace-only string is not empty, so it stays a string. A space is a valid `Char`.

### Other element types

- A **whitespace-only** item of any length is `null`.
- Every other item is trimmed, then converted to that type.
