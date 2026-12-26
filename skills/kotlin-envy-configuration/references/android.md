# Android

Envy publishes a Kotlin/JVM runtime and a KSP processor. The repository does not include an Android sample, Android-specific API, or Android build verification, so treat Android use as an integration to validate against the application's Kotlin, Android Gradle Plugin, and KSP versions rather than as a verified Android feature.

## Build integration

If evaluating Envy in an Android module, follow that module's compatible Kotlin/KSP setup and add the runtime and processor to the module that declares `@Envied` classes. Use the `ksp` configuration for the processor and matching Envy artifact versions; see [installation](installation.md). Confirm KSP processes the Android source set and the generated loader/service metadata is packaged in the built app.

## Runtime limitations to account for

- Environment variables are process environment values; they are not a normal Android user/app settings mechanism. Do not use them as a substitute for Android preferences, user input, or secure secret storage.
- Envy's configured YAML lookup reads an existing filesystem file, then tries a classpath resource. Android assets are not necessarily classpath resources. Envy does not expose an API to load YAML from `AssetManager` or an arbitrary Android stream.
- Envy's classpath YAML support is limited to the exact names `envy.yaml`, `envy.yml`, `application.yaml`, and `application.yml`, plus the configured `ENVY_FILE` or `-Denvy.file` name. Do not assume Android resource/asset names are discovered automatically.
- `Envy.load()` caches each configuration class's first loaded instance. It is not a live settings observer and does not reload when a file or environment input changes.

Before recommending the integration, build and run it on the target Android configuration, checking KSP generation, resource packaging, YAML lookup, and the behavior of required values. If the application needs Android assets, encrypted preferences, or runtime-updatable configuration, use an Android-specific adapter/source rather than claiming Envy supports those sources directly.