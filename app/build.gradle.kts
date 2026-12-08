import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(FileInputStream(localPropertiesFile))
}

fun getSecret(key: String, defaultValue: String = ""): String {
    val envVal = System.getenv(key)
    if (envVal != null && envVal.trim().isNotEmpty()) return envVal.trim()

    val propKey1 = key.lowercase().replace('_', '.')
    val propVal1 = localProperties.getProperty(propKey1)
    if (propVal1 != null && propVal1.trim().isNotEmpty()) return propVal1.trim()

    val propVal2 = localProperties.getProperty(key)
    if (propVal2 != null && propVal2.trim().isNotEmpty()) return propVal2.trim()

    return defaultValue
}

android {
    namespace = "com.app.projectcecily"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.app.projectcecily"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val avKey1 = getSecret("AVIATIONSTACK_KEY_1", "YOUR_AVIATIONSTACK_KEY_1")
        val avKey2 = getSecret("AVIATIONSTACK_KEY_2", "YOUR_AVIATIONSTACK_KEY_2")
        val stripePub = getSecret("STRIPE_PUBLISHABLE_KEY", "YOUR_STRIPE_PUBLISHABLE_KEY")
        val stripeSec = getSecret("STRIPE_SECRET_KEY", "YOUR_STRIPE_SECRET_KEY")

        buildConfigField("String", "AVIATIONSTACK_KEY_1", "\"$avKey1\"")
        buildConfigField("String", "AVIATIONSTACK_KEY_2", "\"$avKey2\"")
        buildConfigField("String", "STRIPE_PUBLISHABLE_KEY", "\"$stripePub\"")
        buildConfigField("String", "STRIPE_SECRET_KEY", "\"$stripeSec\"")
    }

    buildFeatures {
        buildConfig = true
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
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.database)
    implementation(libs.material)
    implementation(libs.play.services.maps)
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.0")
    implementation("androidx.work:work-runtime:2.11.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("org.osmdroid:osmdroid-android:6.1.18")
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
