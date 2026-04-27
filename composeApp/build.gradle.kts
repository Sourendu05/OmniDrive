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
            implementation(libs.ktor.client.okhttp)
            implementation(libs.coroutines.android)
            implementation(libs.androidx.browser)
            implementation(libs.androidx.security.crypto)
        }

        commonMain.dependencies {
            // Compose — Use direct version catalog dependencies to fix deprecation warnings
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.components.uiToolingPreview)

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
            implementation(libs.settings.no.arg)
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

        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
            implementation(libs.ktor.client.okhttp)
            // Embedded HTTP server used for the Desktop OAuth redirect callback
            implementation(libs.ktor.server.core)
            implementation(libs.ktor.server.cio)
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
        //
        // We use a **Desktop** type OAuth client ID because:
        // - Google blocks custom URI scheme redirects on Android
        // - We use a loopback HTTP server (http://127.0.0.1:<port>)
        // - Only Desktop-type clients automatically allow loopback
        //   redirects on ANY port without pre-registration
        // - Desktop clients use PKCE — no client secret needed
        val localProps = Properties().also { props ->
            val f = rootProject.file("local.properties")
            if (f.exists()) props.load(f.inputStream())
        }

        val desktopClientIdRaw = localProps.getProperty("GOOGLE_OAUTH_CLIENT_ID_DESKTOP", "")
        val desktopClientId = desktopClientIdRaw.removeSurrounding("\"").removeSurrounding("'")
        val desktopSecretRaw = localProps.getProperty("GOOGLE_OAUTH_CLIENT_SECRET_DESKTOP", "")
        val desktopSecret = desktopSecretRaw.removeSurrounding("\"").removeSurrounding("'")

        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"$desktopClientId\"")
        buildConfigField("String", "GOOGLE_CLIENT_SECRET", "\"$desktopSecret\"")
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
