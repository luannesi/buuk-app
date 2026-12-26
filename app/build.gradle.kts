import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

android {
    namespace = "br.luan.leitura"
    compileSdk =
        libs.versions.compileSdk
            .get()
            .toInt()
    compileSdkMinor =
        libs.versions.compileSdkMinor
            .get()
            .toInt()

    defaultConfig {
        applicationId = "br.luan.leitura"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // Signing key of the published builds, from the environment (docs/apk-signing.md).
    val storeFromEnv = System.getenv("SIGNING_STORE_FILE")
    signingConfigs {
        if (storeFromEnv != null) {
            create("release") {
                storeFile = file(storeFromEnv)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = "t"
                keyPassword = System.getenv("SIGNING_STORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // The build published in releases. The suffix is historical and never changes (docs/adr/family/0016).
        create("previa") {
            initWith(getByName("release"))
            applicationIdSuffix = ".teste"
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    // As telas são abertas e fotografadas nos testes (app/build/screenshots).
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":familia"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(project(":regras"))
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Só este app lê PDF: fica fora do catálogo comum (docs/adr/app/0003).
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
