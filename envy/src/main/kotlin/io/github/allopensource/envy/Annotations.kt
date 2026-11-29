package io.github.allopensource.envy

/**
 * "The" annotation. Any classes annotated with @Envy are scanned at compile time and are eligible for a Loader to be generated.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.SOURCE)
annotation class Envied()


@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.SOURCE)
annotation class EnviedDefault(
    /*
        defaultValue is always going to be a String type parameter to be inline with reading from env variables.
        The default values are evaluated at compile time, to catch type mismatch issues early.
        The defaultValue can never be nullable. A nullable defaultValue mandates the annotated field to be nullable, thus the behavior can be
        achieved by leaving the nullable field unannotated with @EnviedDefault.
     */
    val defaultValue : String,
)

/**
 * Overrides the environment variable name for a property.
 * When omitted, the property name is used as the environment variable name.
 */
@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.SOURCE)
annotation class EnviedName(
    val value: String
)