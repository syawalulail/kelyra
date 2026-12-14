plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    // TAHAP XXI (FASE 69, docs/RENCANA_BACKEND_UTAMA.md) — diterapkan 2026-09-01
    // sekarang google-services.json sungguhan ada di app/.
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.kelyra"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.aistudio.kelyra.mryqza"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GEMINI_API_KEY", "\"${System.getenv("GEMINI_API_KEY") ?: ""}\"")
        // TAHAP XX (FASE 61) — penyedia AI kedua (DeepSeek), konvensi kunci sama seperti
        // GEMINI_API_KEY: dari environment variable saat build, bukan basis data/Firestore
        // (keputusan keamanan yang sama seperti Gemini, lihat catatan di KonfigurasiMesin).
        buildConfigField("String", "DEEPSEEK_API_KEY", "\"${System.getenv("DEEPSEEK_API_KEY") ?: ""}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlinOptions {
        jvmTarget = "21"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.security.crypto)
    implementation(libs.billing.ktx)
    // TAHAP XXI (FASE 69, docs/RENCANA_BACKEND_UTAMA.md) — cuma deklarasi
    // dependensi, AMAN dikompilasi tanpa google-services.json (cuma artefak
    // Maven, resolve tidak butuh file itu). Plugin com.google.gms.google-services
    // SENGAJA belum diterapkan di berkas ini (lihat root build.gradle.kts) --
    // Firebase belum benar-benar bisa dipakai (runtime init) sampai plugin itu
    // aktif + file itu ada, tapi kode yang mengimpor tipe-tipe Firebase (mis.
    // AuthRepository.kt) sudah bisa dikompilasi dari sekarang.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    // TAHAP XXII (FASE 71 lanjutan) — Google Sign-In nyata lewat Credential Manager.
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
