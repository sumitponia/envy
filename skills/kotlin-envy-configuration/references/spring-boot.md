# Spring Boot

Envy can be called from a Spring Boot application, but it does not provide a Spring Boot starter, auto-configuration, or binding to Spring's `Environment`/`@ConfigurationProperties`. It reads process environment variables and its own YAML sources. Spring profile files and values supplied only through Spring property sources are not automatically passed to Envy.

## Explicit bean wiring

Add the Envy runtime and KSP processor to the module that defines the configuration class, as described in [installation](installation.md). Then expose the loaded configuration as a Spring bean:

```kotlin
import io.github.allopensource.envy.Envied
import io.github.allopensource.envy.Envy
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Envied
class ServiceConfig(
    val endpoint: String,
)

@Configuration
class EnvyBeans {
    @Bean
    fun serviceConfig(): ServiceConfig = Envy.load()
}
```

Spring can inject `ServiceConfig` into other beans. `Envy.load()` caches the instance by class; Spring's bean scope is a separate concern.

## YAML and profiles

Envy recognizes `-Denvy.file`, `ENVY_FILE`, and the classpath files `envy.yaml`, `envy.yml`, `application.yaml`, and `application.yml`. It does not interpret Spring profile activation or automatically discover profile-specific names such as `application-prod.yaml`. If Spring Boot and Envy both read `application.yaml`, their property resolution rules remain separate.

Use Envy's documented sources for Envy properties, or use Spring's own configuration binding consistently when the values must follow Spring profiles or Spring property-source precedence. Avoid assuming that `@Value`, `@ConfigurationProperties`, or the Spring `Environment` changes what `Envy.load()` returns.