import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:api"))
    implementation(project(":core:designsystem"))
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.compose.multiplatform.material3)
    implementation(libs.compose.multiplatform.material3.windowsizeclass)
    implementation(libs.kotlin.coroutines.swing)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.kermit)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.sqldelight.sqlite.driver)
    implementation(libs.android.datastore.preferences.core)
    implementation(libs.filekit.dialogs.compose)
}

compose.desktop {
    application {
        mainClass = "chat.stoat.desktop.MainKt"

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
            // FIXME: ProGuard's optimizer emits weird bytecode for large composables
            optimize.set(false)
        }
    }
}
