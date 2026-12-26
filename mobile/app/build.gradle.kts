import java.net.DatagramSocket
import java.net.InetAddress

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsKotlinAndroid)
}

/**
 * Where a real phone finds the server: this computer's address on the Wi-Fi, looked up on every build
 * because routers hand out new ones. To set it yourself: ./gradlew assembleDebug -Ppeertayo.host=192.168.1.6
 * The virtual phone doesn't need it, see RetrofitClient.
 */
val apiHost: String = providers.gradleProperty("peertayo.host").orNull ?: runCatching {
    DatagramSocket().use {
        it.connect(InetAddress.getByName("192.0.2.1"), 9) // sends nothing, only picks the network card
        it.localAddress.hostAddress
    }
}.getOrNull() ?: "10.0.2.2"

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
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "API_HOST", "\"$apiHost\"")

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
