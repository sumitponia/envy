# Troubleshooting

## KSP did not generate a loader

- Verify the Kotlin and KSP plugins are applied to the module containing the `@Envied` class.
- Put `envy-ksp` on that module's `ksp(...)` configuration and `envy` on its `implementation(...)` configuration.
- Check Gradle's KSP task output and `build/generated/ksp` for generated source. Ensure plugin versions are compatible with the project's Kotlin and build plugins.
- The annotated class needs a primary constructor with `val` or `var` properties and supported property types.

## `Envy.load()` reports that no loader was found

The generated loader or its `META-INF/services/io.github.allopensource.envy.EnvyLoader` entry may not be present in the runtime artifact. Confirm KSP ran for the correct module, the generated service metadata is packaged, and the runtime and processor versions match. In multi-module builds, include the module containing the generated loader in the runtime classpath.

## A required property is missing

Check that the configured name matches the property or its `@EnviedName`, that the variable is set in the process environment (not only as `-Dname=value`), and that the YAML file is in one of Envy's recognized locations. Add `@EnviedDefault` or make the property nullable if absence is valid. Constructor default arguments do not provide Envy fallback values.

## Envy reads an unexpected value

Check precedence: environment, `-Denvy.file`, `ENVY_FILE`, classpath `envy.yaml`, `envy.yml`, `application.yaml`, `application.yml`, then default. A filesystem file is used for a configured name when it exists; otherwise that name is tried as a classpath resource. Remember that Spring profile/property sources and Java `-D` properties other than `envy.file` are not read as Envy field values.

## Conversion or YAML parsing fails

- For scalar values and list elements, check the declared Kotlin type, exact enum constant spelling/case, and the type-specific whitespace behavior in [supported types](supported-types.md).
- For non-nullable list element types, remove empty comma-separated slots or declare nullable elements if blanks should mean `null`.
- Check that YAML indentation and types are valid. Nested mapping keys become dotted names, YAML `null`/`~` and plain empty values are unset, and quoted empty strings are present values.
- Envy reports invalid YAML with its source name and, when available, the line number. Fix the source rather than relying on a lower-priority value to mask malformed YAML.

## Changed input is not reflected

`Envy.load()` caches one instance per configuration class for the process. Restart the process to load changed inputs; Envy does not watch files or refresh the cached instance.