import java.util.Properties

// SPDF Reader: a small separate app (pk.wantuch.spdfreader) that opens SpaceBook .spdf files (also .sdf and the older .sbk) with no internet.
// No permissions, no libraries. The reader page (src/main/assets/spdf_reader.html) is SpaceBook-Web tools/sbk/windows-reader/reader.html.
plugins {
    alias(libs.plugins.android.application)
}

// Upload key for Google Play: kept OUTSIDE the repo. The properties file holds storeFile, storePassword, keyAlias, keyPassword.
// Default C:/sbw-keys/spdf-reader-signing.properties; another one with -Pspdfreader.signing=<path>. Without it the release build is unsigned.
val signingFile = file(providers.gradleProperty("spdfreader.signing").orNull ?: "C:/sbw-keys/spdf-reader-signing.properties")
val signingProps = Properties().apply { if (signingFile.exists()) signingFile.inputStream().use { load(it) } }

android {
    namespace = "pk.wantuch.spdfreader"
    compileSdk = 36

    defaultConfig {
        applicationId = "pk.wantuch.spdfreader"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
    }

    signingConfigs {
        if (signingProps.getProperty("storeFile") != null) {
            create("upload") {
                storeFile = file(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfigs.findByName("upload")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { buildConfig = true }

    lint {
        abortOnError = false
    }
}
