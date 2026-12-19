plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "et.moti.amharickeyboard"
    compileSdk = 36

    defaultConfig {
        applicationId = "et.moti.amharickeyboard"
        minSdk = 24
        targetSdk = 36
        // Every GitHub build gets a higher number, so a new APK installs over the old one.
        val build = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionCode = build
        versionName = "1.0.$build"
    }

    // One fixed key for all builds, so Android accepts each APK as an update.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    // "direct" is the sideload build (checks GitHub for updates). "play" is for Google Play.
    flavorDimensions += "dist"
    productFlavors {
        create("direct") { dimension = "dist" }
        create("play") { dimension = "dist" }
    }

    // Upload key for Google Play. Present only when the build gets the key from the environment.
    val uploadStore = System.getenv("UPLOAD_KEYSTORE_FILE")
    if (uploadStore != null && File(uploadStore).exists()) {
        signingConfigs {
            create("upload") {
                storeFile = File(uploadStore)
                storePassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = "upload"
                keyPassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfigs.findByName("upload")?.let { signingConfig = it }
        }
    }

    lint {
        // Report problems but do not stop the build for warnings.
        abortOnError = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    testImplementation("junit:junit:4.13.2")
}
