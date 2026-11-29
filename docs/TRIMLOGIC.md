# Trim rules

## Scalar `String`

- **Not trimmed.** The environment value is used as set.
- Leading and trailing spaces stay part of the value (tokens, passwords, formatted text).

## Other scalars (`Int`, `Long`, `Boolean`, `Double`, `Float`, `Short`, `Byte`)

- **Trimmed** before parsing.
- The parsers reject surrounding whitespace, and spaces around a number or boolean are not part of the value.
- `@EnviedDefault` is trimmed the same way before it is converted at generation time.

## `Char`

- **Not trimmed.** The value must be exactly one character.
- A space is a valid `Char`, so stripping whitespace would change the value.

## `Enum`

- **Not trimmed.** `valueOf` requires the constant name exactly.

## Lists

- Split on comma.
- **String items** are not trimmed. Leading and trailing spaces stay part of each item (`"a, b"` → `["a", " b"]`).
- **Char items** are not trimmed; each item must be a single character.
- **Other item types** are trimmed before parsing. Spaces beside commas are separator padding, including list enums.
- For those types, a whitespace-only item becomes empty before parsing (`" ,b"` → `["", "b"]`).
- An **empty variable is still set**: it parses to a one-item list, and does not fall through to the default or to a null list.

## Blank items in a string list

A **blank item** is either empty (`""`) or whitespace only (`" "`). String items are not trimmed, so these two cases stay different. The same rules apply to the environment value and to `@EnviedDefault`.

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