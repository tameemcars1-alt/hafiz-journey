plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.hafiz.journey"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.hafiz.journey"
        minSdk = 26
        targetSdk = 34
        // رقم النسخة يأتي من رقم البناء في GitHub حتى يعرف التطبيق أن هناك تحديثاً
        val ciBuild = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
        versionCode = if (ciBuild != null) 100 + ciBuild else 2
        versionName = if (ciBuild != null) "2.$ciBuild" else "2.0"
    }
    // مفتاح توقيع ثابت حتى تُثبَّت التحديثات فوق النسخة القديمة بدون حذفها
    // في GitHub يُستعاد المفتاح من الإعدادات السرية؛ على جهاز آخر يُستخدم مفتاح Android Studio الافتراضي
    val hafizKey = rootProject.file("keystore/hafiz-debug.jks")
    signingConfigs {
        getByName("debug") {
            if (hafizKey.exists()) {
                storeFile = hafizKey
                storePassword = "android"
                keyAlias = "hafiz"
                keyPassword = "android"
            }
        }
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
