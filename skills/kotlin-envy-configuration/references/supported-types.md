# Supported types

Envy's KSP processor generates conversions for Kotlin scalar properties, enums, nullable properties, and `List<T>` properties with supported scalar or enum elements.

## Scalars

Supported scalar types:

- `String`
- `Int`, `Long`, `Double`, `Float`, `Byte`, and `Short`
- `Boolean`
- `Char`
- Kotlin `enum class` types

Scalar `String` and `Char` values are not trimmed. Numeric and boolean values are trimmed before parsing. Enum names are trimmed and then matched exactly and case-sensitively to an enum constant. An invalid or empty value fails during loading.

## Lists

For environment variables and `@EnviedDefault`, a list is encoded as comma-separated text. In YAML, use a sequence. Each source produces one list value; a higher-priority list replaces, rather than merges with, a lower-priority list.

| Element type | Conversion |
|---|---|
| `String` | Kept as-is; list items are not trimmed. |
| `Char` | Kept as-is and must contain exactly one character. |
| Numeric and `Boolean` | Trimmed before parsing. |
| Enum | Trimmed, then matched exactly and case-sensitively to a constant. |

Use `List<T>?` when the entire list may be absent. Use `List<T?>` when individual elements may be absent. For nullable `String` or `Char` elements, only a zero-length item becomes `null`; whitespace is preserved. For other nullable element types, empty or whitespace-only items become `null`.

An empty present value is parsed: an empty environment variable represents one empty list slot. A YAML `[]` is flattened to empty text by the current implementation and then parsed as a blank list item, so it does not guarantee an empty Kotlin list; the element type determines whether that slot remains empty, becomes `null`, or fails conversion. A plain empty YAML value, `null`, and `~` are unset. For non-nullable numeric, boolean, or enum list elements, an empty item cannot be converted and causes loading to fail.

YAML sequences are flattened to comma-separated text before list conversion. As a result, sequence items containing commas are ambiguous; YAML null/empty sequence items follow the same comma-separated blank-item rules. See the detailed [list mapping](https://github.com/allopensource/envy/blob/main/docs/LISTMAPPING.md) and [trim rules](https://github.com/allopensource/envy/blob/main/docs/TRIMLOGIC.md).