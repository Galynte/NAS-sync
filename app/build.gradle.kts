plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.galynte.nassync"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.galynte.nassync"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.0.1"
        // Tagged releases (0.0.1, no "v" prefix) set the version the same way Shush does.
        if (System.getenv("GITHUB_REF")?.startsWith("refs/tags/") == true) {
            val tag = System.getenv("GITHUB_REF")!!.removePrefix("refs/tags/")
            versionName = tag
            versionCode = tag.split(".").let { parts ->
                parts[0].toInt() * 10000 +
                    parts[1].toInt() * 100 +
                    (parts.getOrNull(2)?.toInt() ?: 0)
            }
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val uploadStore = sequenceOf(
            System.getenv("SIGNING_STORE_FILE"),
            "upload-keystore.jks",
        )
            .mapNotNull { path -> path?.takeIf { it.isNotBlank() }?.let(::file)?.takeIf { it.isFile } }
            .firstOrNull()
        val envStorePassword = System.getenv("SIGNING_STORE_PASSWORD")
        val envKeyAlias = System.getenv("SIGNING_ALIAS")
        val envKeyPassword = System.getenv("SIGNING_KEY_PASSWORD")
        val debugKeystore = file(System.getProperty("user.home") + "/.android/debug.keystore")
        val credentialsComplete =
            !envStorePassword.isNullOrEmpty() &&
                !envKeyAlias.isNullOrEmpty() &&
                !envKeyPassword.isNullOrEmpty()
        when {
            uploadStore != null && credentialsComplete -> {
                create("release") {
                    storeFile = uploadStore
                    storePassword = envStorePassword
                    keyAlias = envKeyAlias
                    keyPassword = envKeyPassword
                }
            }
            uploadStore != null -> {
                error(
                    "Found upload keystore at ${uploadStore.path} but " +
                        "SIGNING_STORE_PASSWORD / SIGNING_ALIAS / SIGNING_KEY_PASSWORD are incomplete.",
                )
            }
            debugKeystore.exists() -> {
                create("release") {
                    storeFile = debugKeystore
                    storePassword = "android"
                    keyAlias = "androiddebugkey"
                    keyPassword = "android"
                }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
            ndk {
                // Play Console asks for native debug symbols when the bundle contains .so files.
                debugSymbolLevel = "SYMBOL_TABLE"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/INDEX.LIST",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/*.kotlin_module",
            )
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation("com.hierynomus:smbj:0.14.0")
    implementation("org.bouncycastle:bcprov-jdk18on:1.78.1")
    implementation("org.slf4j:slf4j-nop:2.0.16")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
