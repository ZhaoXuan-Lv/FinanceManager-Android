plugins {
    alias(libs.plugins.androidApplication)
}

android {
    namespace = "com.lzx.financemanager"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.lzx.financemanager"
        minSdk = 24
        targetSdk = 34
        versionCode = 10
        versionName = "1.2.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        // Gradle runs on JDK 25, but AGP's built-in Kotlin supports JVM targets up to 24.
        sourceCompatibility = JavaVersion.VERSION_24
        targetCompatibility = JavaVersion.VERSION_24
    }
}

dependencies {
    implementation(libs.bundles.androidx)
    implementation(libs.bundles.lifecycle)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // MPAndroidChart for statistics
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Material Design Components (确保这一行存在)
    implementation("com.google.android.material:material:1.11.0")
}
