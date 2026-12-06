import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

val desktopEnabled = providers.gradleProperty("stoat.desktop").orNull == "true"
val iosEnabled = providers.gradleProperty("stoat.ios").orNull == "true"

kotlin {
    if (desktopEnabled) {
        jvm {
            compilerOptions { jvmTarget = JvmTarget.JVM_17 }
        }
    }

    if (iosEnabled) {
        iosArm64()
        iosSimulatorArm64()
    }

    android {
        namespace = "chat.stoat.core.api"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.minSdk.get().toInt()

        withHostTest {}

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:model"))
            implementation(libs.kotlin.serialization.json)
            implementation(libs.kotlin.serialization.cbor)
            implementation(libs.kotlin.datetime)
            implementation(libs.compose.multiplatform.runtime)
            implementation(libs.kermit)
            implementation(libs.android.datastore.preferences.core)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.client.contentnegotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
        }

        if (desktopEnabled) {
            jvmMain.dependencies {
                implementation(libs.sentry.kotlin.multiplatform)
                implementation(libs.ktor.client.okhttp)
                implementation(libs.sqldelight.sqlite.driver)
            }
        }

        if (iosEnabled) {
            iosMain.dependencies {
                implementation(libs.ktor.client.darwin)
                implementation(libs.sqldelight.native.driver)
            }
        }

        androidMain.dependencies {
            implementation(libs.sentry.kotlin.multiplatform)
            implementation(libs.ktor.client.okhttp)

            implementation(libs.lifecycle.process)
            implementation(libs.android.datastore.preferences)
        }
    }
}

sqldelight {
    databases {
        create("Database") {
            packageName.set("chat.stoat.persistence")
        }
    }
}
