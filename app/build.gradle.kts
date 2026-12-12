plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.examcountdown.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.examcountdown.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true; buildConfig = true }
    val analysisEndpoint = (project.findProperty("AI_ANALYSIS_ENDPOINT") as String?)
        ?: System.getenv("AI_ANALYSIS_ENDPOINT")
        ?: ""
    val summaryEndpoint = (project.findProperty("AI_SUMMARY_ENDPOINT") as String?) ?: ""
    fun buildConfigString(value: String) =
        "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
    defaultConfig {
        buildConfigField("String", "AI_ANALYSIS_ENDPOINT", buildConfigString(analysisEndpoint))
        buildConfigField("String", "AI_SUMMARY_ENDPOINT", buildConfigString(summaryEndpoint))
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work)
    implementation(libs.dagger.hilt.android)
    ksp(libs.dagger.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.glance)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.coil.compose)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.coroutines)
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.tooling)
}
