---
name: kotlin-envy-configuration
description: Set up and use Envy, the KSP-powered Kotlin configuration library, in Kotlin/JVM projects. Use when adding Envy dependencies, defining @Envied configuration classes, mapping environment variables or YAML, choosing supported types, integrating with Spring Boot or Android, or diagnosing Envy configuration and KSP errors.
---

# Kotlin Envy Configuration

Use this skill to help users add and configure [Envy](https://github.com/allopensource/envy), a Kotlin configuration library that generates typed loaders with KSP. Envy reads process environment variables, YAML, and `@EnviedDefault` values; it does not use Spring's property binding or Kotlin constructor default arguments.

## Workflow

1. Identify the target module, Kotlin/KSP versions, runtime, and whether the user wants environment variables, YAML, or defaults.
2. Read the relevant guide in `references` before proposing or changing configuration. For a general setup, start with `installation.md` and `configuration.md`.
3. Use matching versions for the Envy runtime and processor. The repository's current release is `0.4.0`; confirm the desired release before changing a project that pins another version.
4. Preserve source precedence and exact parsing behavior described in the references. Do not assume framework-managed properties, nested Kotlin objects, or constructor defaults are picked up automatically.
5. For a project change, inspect its existing Gradle conventions and validate with the narrowest relevant build or test. Do not claim Android or framework compatibility was tested unless it was.

## Reference guides

- [Installation](references/installation.md): Gradle/KSP dependencies and a minimal loader example.
- [Configuration](references/configuration.md): names, source precedence, YAML sources, defaults, required values, and caching.
- [Supported types](references/supported-types.md): scalar and list types, nullability, and trimming.
- [Spring Boot](references/spring-boot.md): explicit bean integration and differences from Spring property binding.
- [Android](references/android.md): KSP setup considerations and runtime/resource limitations.
- [Troubleshooting](references/troubleshooting.md): common build, loading, mapping, and conversion failures.

## Trust and compatibility notes

- Consult the repository's README and `../../docs` pages when an edge case is not covered here; they are the detailed project documentation.
- Envy currently publishes separate runtime (`io.github.allopensource:envy`) and processor (`io.github.allopensource:envy-ksp`) artifacts.
- Treat framework-specific integration as explicit application wiring. This repository does not provide Spring Boot auto-configuration, an Android-specific configuration API, or a framework starter.