plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "com.gestureX"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("GESTUREX_KEYSTORE_FILE") ?: "release-keystore.jks")
            storePassword = System.getenv("GESTUREX_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("GESTUREX_KEY_ALIAS")
            keyPassword = System.getenv("GESTUREX_KEY_PASSWORD")
        }
    }
    defaultConfig {
        applicationId = "com.gestureX"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("appVersionCode").orElse("1").get().toInt()
        versionName = providers.gradleProperty("appVersionName").orElse("0.1.0").get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug {
            buildConfigField("boolean", "UNITY_TEST_MODE", "true")
        }
        create("realAds") {
            initWith(getByName("debug"))
            matchingFallbacks += listOf("debug")
            isDebuggable = false
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("boolean", "UNITY_TEST_MODE", "false")
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            buildConfigField("boolean", "UNITY_TEST_MODE", "false")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation("com.unity3d.ads:unity-ads:4.21.0")
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
