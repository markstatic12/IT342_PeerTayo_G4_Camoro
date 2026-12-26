plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsKotlinAndroid)
}

/**
 * The app talks to the live site. To use a backend on your own computer instead, name where it is:
 * ./gradlew assembleDebug -Ppeertayo.host=10.0.2.2 (virtual phone) or its Wi-Fi address (real phone).
 */
val ownHost: String? = providers.gradleProperty("peertayo.host").orNull
val apiUrl = if (ownHost == null) "https://peertayo.onrender.com/api/v1/" else "http://$ownHost:8080/api/v1/"

android {
    namespace = "com.example.peertayo_mobile"
    compileSdk = 34

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.peertayo_mobile"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"
        buildConfigField("String", "API_URL", "\"$apiUrl\"")
        manifestPlaceholders["plainHttp"] = ownHost != null // the live site is always https

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Shared as an APK, not through the Play Store. Google sign-in knows the app by this key.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    lint { checkReleaseBuilds = false }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    
    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    
    // Lifecycle
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)

    // Google Auth
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    // UI
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.androidx.arch.core.testing)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
}
