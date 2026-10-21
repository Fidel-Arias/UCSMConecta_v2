import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

fun getProp(key: String): String =
    project.findProperty(key)?.toString()
        ?: "http://localhost:8080"

val apiBaseUrlDebug   = getProp("API_BASE_URL_DEBUG")
val apiBaseUrlRelease = getProp("API_BASE_URL_RELEASE")
val connectTimeout    = getProp("API_CONNECT_TIMEOUT")
val readTimeout       = getProp("API_READ_TIMEOUT")
val writeTimeout      = getProp("API_WRITE_TIMEOUT")

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    androidTarget {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    
    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }
    
    sourceSets {
        commonMain {
            kotlin.srcDir(layout.buildDirectory.dir("generated/kotlin"))
        }

        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation("androidx.compose.material:material-icons-extended:1.6.0")
            implementation("com.google.zxing:core:3.5.3")
            implementation(libs.ktor.client.okhttp)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.client.contentnegotiation)
            implementation(libs.ktor.client.websockets)
            implementation(libs.ktor.serialization.json)
            implementation(libs.androidx.security)
            implementation(libs.coil.network.ktor)
            implementation(libs.kamel.image)
            implementation(libs.kotlinx.datetime)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

val generateBuildConfig by tasks.registering {
    description = "Generación segura del archivo BuildConfig"
    
    val outputDirFile = layout.buildDirectory.dir("generated/kotlin/org/ucsmconecta/core").get().asFile
    val taskNamesList = gradle.startParameter.taskNames.toList()
    val debugUrl = apiBaseUrlDebug
    val releaseUrl = apiBaseUrlRelease
    val connTimeoutVal = connectTimeout.replace("L", "")
    val readTimeoutVal = readTimeout.replace("L", "")
    val writeTimeoutVal = writeTimeout.replace("L", "")

    inputs.property("taskNames", taskNamesList)
    inputs.property("debugUrl", debugUrl)
    inputs.property("releaseUrl", releaseUrl)
    inputs.property("connTimeout", connTimeoutVal)
    inputs.property("readTimeout", readTimeoutVal)
    inputs.property("writeTimeout", writeTimeoutVal)
    outputs.dir(outputDirFile)

    doLast {
        val isDebug = taskNamesList.any {
            it.contains("debug", ignoreCase = true)
        }
        val url = if (isDebug) debugUrl else releaseUrl

        outputDirFile.mkdirs()

        File(outputDirFile, "BuildConfig.kt").writeText(
            """
            package org.ucsmconecta.core

            object BuildConfig {
                const val BASE_URL        = "$url"
                const val CONNECT_TIMEOUT = ${connTimeoutVal}L
                const val READ_TIMEOUT    = ${readTimeoutVal}L
                const val WRITE_TIMEOUT   = ${writeTimeoutVal}L
                const val IS_DEBUG        = $isDebug
            }
            """.trimIndent()
        )
        println("[BuildConfig] Generado → BASE_URL=$url | IS_DEBUG=$isDebug")
    }
}

tasks.matching {
    it.name.contains("compile", ignoreCase = true)
}.configureEach {
    dependsOn(generateBuildConfig)
}

android {
    namespace = "org.ucsmconecta"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "org.ucsmconecta"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.1"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    debugImplementation(compose.uiTooling)
}