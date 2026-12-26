# Trim rules

## Scalar `String`

- **Not trimmed.** The value from YAML or the environment is used as set.
- Leading and trailing spaces stay part of the value (tokens, passwords, formatted text).

## Other scalars (`Int`, `Long`, `Boolean`, `Double`, `Float`, `Short`, `Byte`)

- **Trimmed** before parsing.
- The parsers reject surrounding whitespace, and spaces around a number or boolean are not part of the value.
- `@EnviedDefault` is trimmed the same way before it is converted at generation time.

## `Char`

- **Not trimmed.** The value must be exactly one character.
- A space is a valid `Char`, so stripping whitespace would change the value.

## `Enum`

- **Trimmed.** `valueOf` requires the constant name exactly.

## Lists

- Environment variables and `@EnviedDefault` encode a list as comma-separated text; YAML encodes it as a sequence. Both forms use the same element conversion rules below.
- Split comma-separated environment/default text on commas; YAML sequence items are supplied directly.
- **String items** are not trimmed. Leading and trailing spaces stay part of each item (`"a, b"` → `["a", " b"]`).
- **Char items** are not trimmed; each item must be a single character.
- **Other item types** are trimmed before parsing. In comma-separated text, spaces beside commas are padding; YAML sequence items are trimmed individually, including enum items.
- For those types, a whitespace-only item becomes empty before parsing (`" ,b"` → `["", "b"]`).
- An **empty value that is present** is still set: it parses to a one-item list, and does not fall through to the default or to a null list. That includes an empty environment variable and a quoted empty YAML string. A plain empty YAML value, `null`, and `~` count as unset.

## Blank items in a string list

A **blank item** is either empty (`""`) or whitespace only (`" "`). String items are not trimmed, so these two cases stay different. The same rules apply to YAML, the environment, and `@EnviedDefault`.

### `List<String>`

- An empty item stays `""` (`""` → `[""]`, `","` → `["", ""]`, `",,"` → `["", "", ""]`).
- A whitespace-only item stays that whitespace (`"a, ,b"` → `["a", " ", "b"]`).

### `List<String?>`

- An empty item becomes `null` (`""` → `[null]`, `","` → `[null, null]`, `"a,,b"` → `["a", null, "b"]`).
- A whitespace-only item is not empty, so it stays a string (`"a, ,b"` → `["a", " ", "b"]`).
- A default keeps surrounding spaces on the non-empty items (`"STRING_ONE,, STRING_TWO"` → `["STRING_ONE", null, " STRING_TWO"]`).

## Why strings are never trimmed

- Leading and trailing spaces are part of the value (tokens, passwords, formatted text).
- That holds for a scalar string and for each item in a list of strings.
