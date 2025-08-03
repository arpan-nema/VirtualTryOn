
plugins {

    id("kotlin-android")
    id("kotlin-kapt")
    id("de.undercouch.download") version "5.3.0"
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    //alias(libs.plugins.kotlin.compose)
    id("androidx.navigation.safeargs.kotlin")
    kotlin("kapt")
}


android {
    namespace = "com.unruffled.unruffledtryon_1"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.unruffled.unruffledtryon_1"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        defaultConfig {
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
        }
    }
    dataBinding {
        enable = true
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
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        //compose = true
        viewBinding=true
    }
//    androidResources {
//        noCompress+="tflite"
//    }
}
// import DownloadModels task
extra.set("ASSET_DIR", "$projectDir/src/main/assets")

// Download default models; if you wish to use your own models then
// place them in the "assets" directory and comment out this line.
apply(mapOf("from" to "download_models.gradle") )
dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("jp.co.cyberagent.android:gpuimage:2.1.0")

    implementation("com.github.bumptech.glide:glide:4.16.0")
    kapt("com.github.bumptech.glide:compiler:4.16.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    // Kotlin lang
    implementation("androidx.core:core-ktx:1.6.0")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // App compat and UI things
    implementation("androidx.appcompat:appcompat:1.3.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.3.1")
    implementation ("com.google.android.material:material:1.0.0")
    implementation ("androidx.localbroadcastmanager:localbroadcastmanager:1.0.0")
    implementation ("androidx.fragment:fragment-ktx:1.5.4")

    // Navigation library
    implementation("androidx.fragment:fragment-ktx:1.7.0")
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.7")

    // CameraX core library
    implementation ("androidx.camera:camera-core:1.1.0")

    // CameraX Camera2 extensions
    implementation ("androidx.camera:camera-camera2:1.1.0")

    // CameraX Lifecycle library
    implementation ("androidx.camera:camera-lifecycle:1.1.0")

    // CameraX View class
    implementation ("androidx.camera:camera-view:1.1.0")

    //WindowManager
    implementation ("androidx.window:window:1.0.0-alpha09")

    // Unit testing
    testImplementation ("androidx.test.ext:junit:1.1.3")
    testImplementation ("androidx.test:rules:1.4.0")
    testImplementation ("androidx.test:runner:1.4.0")
    testImplementation ("androidx.test.espresso:espresso-core:3.4.0")
    testImplementation ("org.robolectric:robolectric:4.4")

    // Instrumented testing
    androidTestImplementation ("androidx.test.ext:junit:1.1.3")
    androidTestImplementation ("androidx.test:core:1.4.0")
    androidTestImplementation ("androidx.test:rules:1.4.0")
    androidTestImplementation("androidx.test:runner:1.4.0")
    androidTestImplementation ("androidx.test.espresso:espresso-core:3.4.0")

    implementation ("com.google.mediapipe:tasks-vision:0.10.14")
    // MediaPipe for Hand Gestures (Google"s solution)
//    implementation("com.google.mediapipe:tasks-vision:0.10.11")
//
//    // CameraX (for modern camera handling)
//    implementation("androidx.camera:camera-core:1.3.2")
//    implementation("androidx.camera:camera-camera2:1.3.2")
//    implementation("androidx.camera:camera-lifecycle:1.3.2")
//    implementation("androidx.camera:camera-view:1.3.2")
//    implementation("androidx.fragment:fragment:1.2.5")
//
//    implementation(libs.androidx.core.ktx)
//    implementation(libs.androidx.lifecycle.runtime.ktx)
//    implementation(libs.androidx.activity.compose)
//    implementation(platform(libs.androidx.compose.bom))
//    implementation(libs.androidx.ui)
//    implementation(libs.androidx.ui.graphics)
//    implementation(libs.androidx.ui.tooling.preview)
//    implementation(libs.androidx.material3)
//    testImplementation(libs.junit)
//    androidTestImplementation(libs.androidx.junit)
//    androidTestImplementation(libs.androidx.espresso.core)
//    androidTestImplementation(platform(libs.androidx.compose.bom))
//    androidTestImplementation(libs.androidx.ui.test.junit4)
//    debugImplementation(libs.androidx.ui.tooling)
//    debugImplementation(libs.androidx.ui.test.manifest)
}