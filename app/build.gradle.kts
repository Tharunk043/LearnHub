plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.gms.google.services)

}

android {
    namespace = "com.example.firebasetest"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.firebasetest"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        viewBinding= true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.firebase.database)
    // Firebase Auth
    implementation("com.google.firebase:firebase-auth:24.0.1")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    // Firebase BOM + Auth, Realtime DB, Storage
    implementation(platform("com.google.firebase:firebase-bom:33.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-storage")

// Navigation
    implementation("androidx.navigation:navigation-compose:2.8.0")

// Coil Compose
    implementation("io.coil-kt:coil-compose:2.4.0")

// Material3
    implementation("androidx.compose.material3:material3:1.2.0")
    implementation(libs.androidx.animation.core)
    implementation(libs.generativeai)
    implementation(libs.androidx.datastore.core)
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:10.0.3")
    implementation("com.google.firebase:firebase-database:20.1.0")
    implementation("com.squareup.okhttp3:okhttp:4.9.0")
    implementation(platform("com.google.firebase:firebase-bom:33.3.0"))
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:11.1.0")
    implementation("androidx.navigation:navigation-compose:2.7.3")
    implementation(libs.androidx.foundation)
    implementation(libs.ui)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.ui.text)
    implementation(libs.androidx.animation)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

}