buildscript {
    repositories {
        google()
        mavenCentral()
    }
    // AGP 9 内置 Kotlin：KGP 版本统一从版本目录读取（必须 ≥ 2.2.10）
    val catalogs = rootProject.extensions.getByType<org.gradle.api.artifacts.VersionCatalogsExtension>()
    val kotlinVersion = catalogs.named("libs").findVersion("kotlin").get().requiredVersion
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlinVersion")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
