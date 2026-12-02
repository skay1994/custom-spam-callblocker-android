import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Assinatura estável opcional (CI): sem as variáveis o build local segue com o debug padrão.
val stableKeystorePath = System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
val stableKeystorePassword = System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
val stableKeyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
val stableKeyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
val stableKeystoreFile = stableKeystorePath?.let { path -> file(path) }

val missingSigning = buildList {
    if (stableKeystorePath == null) add("KEYSTORE_PATH")
    if (stableKeystorePassword == null) add("KEYSTORE_PASSWORD")
    if (stableKeyAlias == null) add("KEY_ALIAS")
    if (stableKeyPassword == null) add("KEY_PASSWORD")
    if (stableKeystorePath != null && stableKeystoreFile?.isFile != true) {
        add("arquivo do keystore (${stableKeystoreFile?.absolutePath ?: stableKeystorePath})")
    }
}
val signingValues = listOf(
    stableKeystorePath,
    stableKeystorePassword,
    stableKeyAlias,
    stableKeyPassword,
)
val signingTouched = signingValues.any { value -> !value.isNullOrBlank() }
val hasStableSigning = missingSigning.isEmpty()

check(!signingTouched || hasStableSigning) {
    "Assinatura estável incompleta: falta ${missingSigning.joinToString(", ")}. " +
        "Defina as quatro variáveis e o keystore, ou nenhuma delas."
}
gradle.taskGraph.whenReady {
    val packagesRelease = allTasks.any { task ->
        task.name == "packageRelease" ||
            task.name == "packageReleaseBundle" ||
            task.name == "packageReleaseUniversalApk"
    }
    if (packagesRelease && System.getenv("CI") != null && !hasStableSigning) {
        error(
            "No CI a release precisa do keystore estável; falta " +
                missingSigning.joinToString(", ") + "."
        )
    }
}

// Versão do app: o CI passa a tag via -P; sem ela, valem estes defaults do build local.
val appVersionName = providers.gradleProperty("appVersionName").getOrElse("0.1.2")
val appVersionCode = providers.gradleProperty("appVersionCode").getOrElse("102").toIntOrNull() ?: 102

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "dev.skay1994.callblocker"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.skay1994.callblocker"
        minSdk = 29
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (hasStableSigning) {
            create("stable") {
                storeFile = stableKeystoreFile
                storePassword = stableKeystorePassword
                keyAlias = stableKeyAlias
                keyPassword = stableKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ""
            if (hasStableSigning) {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            applicationIdSuffix = ""
            // Sem keystore estável, o release local usa o debug para continuar instalável.
            signingConfig = if (hasStableSigning) {
                signingConfigs.getByName("stable")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.systemProperty("robolectric.graphicsMode", "NATIVE")
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
