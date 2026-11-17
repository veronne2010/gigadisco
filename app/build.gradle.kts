plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

// Se le variabili d'ambiente della keystore sono presenti (CI con secrets) firma con quella,
// altrimenti usa la chiave debug così l'APK resta comunque installabile.
val ksFile: String? = System.getenv("KEYSTORE_FILE")

android {
    namespace = "com.example.gigadisco"
    compileSdk = 34
    defaultConfig { applicationId = "com.example.gigadisco"; minSdk = 24; targetSdk = 34; versionCode = 3; versionName = "2.1" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    signingConfigs {
        create("release") {
            if (ksFile != null) {
                storeFile = file(ksFile)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (ksFile != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }
}
