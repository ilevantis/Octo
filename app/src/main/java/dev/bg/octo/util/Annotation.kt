package dev.bg.octo.util

import javax.inject.Named
import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
@Named("octopus")
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.VALUE_PARAMETER
)
annotation class OctopusAPI

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
@Named("ntfy")
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.VALUE_PARAMETER
)
annotation class NtfyAPI

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY
)
annotation class Authenticated

@Qualifier
@Retention(AnnotationRetention.RUNTIME)
@Named("mmkv")
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.VALUE_PARAMETER
)
annotation class InjectMMKV