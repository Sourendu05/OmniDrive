import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm()

    js {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.ktor.client.android)
            implementation(libs.coroutines.android)
            implementation(libs.androidx.browser)
            implementation(libs.androidx.security.crypto)
        }

        commonMain.dependencies {
            // Compose — use the plugin BOM accessors so versions are always
            // aligned with the composeMultiplatform BOM (1.10.3).
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)           // BOM-managed, not libs.compose.material3
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)

            // Lifecycle / ViewModel
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            // Dependency Injection
            implementation(libs.koin.core)
            implementation(libs.koin.compose)

            // HTTP Client — Google Drive API v3
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.json)

            // Kotlinx
            implementation(libs.coroutines.core)
            implementation(libs.serialization.json)
            implementation(libs.datetime)

            // Navigation
            implementation(libs.voyager.navigator)
            implementation(libs.voyager.screenmodel)
            implementation(libs.voyager.koin)

            // Image Loading (Drive thumbnails / preview URLs)
            implementation(libs.coil.compose)
            implementation(libs.coil.network)

            // Secure Settings (token + account metadata persistence)
            implementation(libs.settings.core)
            implementation(libs.settings.coroutines)

            // Utilities
            implementation(libs.uuid)
            implementation(libs.napier)
        }

        // JS browser target needs its own Ktor engine
        jsMain.dependencies {
            implementation(libs.ktor.client.js)
        }

        // WasmJS browser target also uses the JS Ktor engine
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }

        val jvmMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutinesSwing)
                implementation(libs.ktor.client.okhttp)
                // Embedded HTTP server used for the Desktop OAuth redirect callback
                implementation(libs.ktor.server.core)
                implementation(libs.ktor.server.cio)
            }
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

// ─── Android ──────────────────────────────────────────────────────────────────

android {
    namespace  = "org.sourendu.omnidrive"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "org.sourendu.omnidrive"
        minSdk        = libs.versions.android.minSdk.get().toInt()
        targetSdk     = libs.versions.android.targetSdk.get().toInt()
        versionCode   = 1
        versionName   = "1.0.0"

        // Read OAuth credentials from local.properties (git-ignored).
        // Add these keys to local.properties:
        //   GOOGLE_OAUTH_CLIENT_ID_ANDROID=<your android client id>
        val localProps = Properties().also { props ->
            val f = rootProject.file("local.properties")
            if (f.exists()) props.load(f.inputStream())
        }

        val androidClientIdRaw = localProps.getProperty("GOOGLE_OAUTH_CLIENT_ID_ANDROID", "")
        val androidClientId = androidClientIdRaw.removeSurrounding("\"").removeSurrounding("'")
        // Reverse the client-ID to form the custom URI scheme used for OAuth redirects
        // e.g. "123-abc.apps.googleusercontent.com" → "com.googleusercontent.apps.123-abc"
        val reverseClientId = if (androidClientId.isNotBlank())
            androidClientId.split(".").reversed().joinToString(".")
        else
            "com.googleusercontent.apps.placeholder"

        manifestPlaceholders["googleOAuthRedirectScheme"] = reverseClientId
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"$androidClientId\"")
    }

    buildFeatures {
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// ─── Android debug tooling (not in commonMain to avoid inflating other targets) ─

dependencies {
    debugImplementation(libs.compose.uiTooling)
}

// ─── Desktop ──────────────────────────────────────────────────────────────────

compose.desktop {
    application {
        mainClass = "org.sourendu.omnidrive.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName    = "OmniDrive"
            packageVersion = "1.0.0"
        }
    }
}
