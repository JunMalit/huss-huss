plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.huss.valley"
    compileSdk = 35
    defaultConfig { applicationId = "com.huss.valley"; minSdk = 24; targetSdk = 35; versionCode = 3; versionName = "3.0" }
    // A fixed throwaway debug key, so each new build installs over the last one and keeps the save.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore"); storePassword = "android"
            keyAlias = "androiddebugkey"; keyPassword = "android"
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies { testImplementation("junit:junit:4.13.2") }
