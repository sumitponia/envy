# Installation

Envy consists of a runtime library and a KSP processor. Add both to the same module that declares the `@Envied` configuration class. Use matching versions for the artifacts; the current repository release is `0.4.0`.

## Gradle Kotlin DSL

Apply Kotlin and KSP plugins compatible with the project's Kotlin toolchain. This example uses the plugin versions currently configured by the Envy repository; use versions compatible with your own project when they differ.

```kotlin
plugins {
    kotlin("jvm") version "2.2.0"
    id("com.google.devtools.ksp") version "2.3.11"
}

dependencies {
    implementation("io.github.allopensource:envy:0.4.0")
    ksp("io.github.allopensource:envy-ksp:0.4.0")
}
```

The runtime targets Kotlin/JVM and JDK 17+. The processor belongs in the `ksp` configuration, not `implementation`. In a multi-module build, configure the KSP plugin and both dependencies in the module containing the annotated configuration classes.

## Define and load a configuration

The annotated class needs a primary constructor whose parameters are `val` or `var` properties:

```kotlin
import io.github.allopensource.envy.Envied
import io.github.allopensource.envy.EnviedDefault
import io.github.allopensource.envy.Envy

@Envied
class ServerConfig(
    val host: String,
    @EnviedDefault("8080") val port: Int,
)

val config = Envy.load<ServerConfig>()
```

Set `host` in the process environment or in a YAML source; otherwise loading this required non-null property fails. `port` uses its default only when no higher-priority source provides a value. Imports for `EnviedName` and other annotations are in `io.github.allopensource.envy` as well.

## Verify generation

Build the module with Gradle and confirm KSP runs without errors. Generated source is under that module's `build/generated/ksp` directory. At runtime, Envy discovers generated loaders with Java `ServiceLoader`, so package the generated service metadata along with the application.

See the project [README](https://github.com/allopensource/envy/blob/main/README.md) for additional examples and the [KSP documentation](https://kotlinlang.org/docs/ksp-quickstart.html) for plugin setup.