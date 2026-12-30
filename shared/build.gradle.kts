import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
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
        listOf(iosArm64(), iosSimulatorArm64()).forEach {
            it.binaries.framework {
                baseName = "Shared"
                isStatic = true
            }
        }
    }

    android {
        namespace = "chat.stoat.shared"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.minSdk.get().toInt()

        withHostTest {}

        androidResources {
            enable = true
        }

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:api"))
            implementation(project(":core:designsystem"))

            implementation(libs.compose.multiplatform.runtime)
            implementation(libs.compose.multiplatform.foundation)
            implementation(libs.compose.multiplatform.ui)
            implementation(libs.compose.multiplatform.material3)
            implementation(libs.compose.multiplatform.material3.windowsizeclass)
            implementation(libs.compose.multiplatform.resources)
            implementation(libs.compose.multiplatform.ui.tooling.preview)
            implementation(libs.shimmer)
            api(libs.navigation3.runtime)
            implementation(libs.navigation3.ui)
            implementation(libs.material3.adaptive.layout)
            implementation(libs.kotlin.serialization.json)
            implementation(libs.kotlin.serialization.cbor)
            implementation(libs.haze)
            implementation(libs.haze.blur)
            implementation(libs.haze.blur.materials)
            implementation(libs.haze.glass)
            implementation(libs.haze.glass.material3)
            implementation(libs.navigationevent.compose)
            implementation(libs.kotlin.serialization.core)
            implementation(libs.jetbrains.lifecycle.viewmodel)
            implementation(libs.lifecycle.viewmodel.navigation3)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlin.datetime)
            implementation(libs.jetbrains.markdown)
            api(libs.multiplatform.markdown)
            implementation(libs.multiplatform.markdown.m3)
            implementation(libs.multiplatform.markdown.coil3)
            implementation(libs.multiplatform.markdown.code)
            implementation(libs.highlights)
            implementation(libs.ratex)
            implementation(libs.reorderable)
            implementation(libs.kermit)
            implementation(libs.qrose)
            implementation(libs.materialkolor)
            implementation(libs.ktor.http)
            implementation(libs.ktor.client.core)
            api(libs.filekit.dialogs.compose)
        }

        if (desktopEnabled) {
            jvmMain.dependencies {
                implementation(libs.coil.compose)
                implementation(libs.kotlin.coroutines.swing)
            }
        }

        if (iosEnabled) {
            iosMain.dependencies {
                implementation(libs.coil.compose)
                implementation(libs.sqldelight.native.driver)
                implementation(libs.android.datastore.preferences.core)
                implementation(libs.ktor.client.darwin)
            }
        }

        androidMain.dependencies {
            implementation(libs.android.core.ktx)
            implementation(libs.android.browser)
            implementation(libs.quickie.bundled)
            implementation(libs.glide)
            implementation(libs.hcaptcha)
            implementation(libs.media3.exoplayer)
            implementation(libs.media3.muxer)
            implementation(libs.lifecycle.process)
            implementation(libs.media3.ui.compose)
            implementation(libs.photopicker.compose)
        }

        getByName("androidHostTest").dependencies {
            implementation(libs.junit4)
        }
    }
}

compose.resources {
    packageOfResClass = "chat.stoat.shared.resources"
    publicResClass = true
}
