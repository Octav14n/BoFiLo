plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "eu.schnuff.bofilo"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "eu.schnuff.bofilo"
        minSdk = 26
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = providers.gradleProperty("bofiloVersionCode").orElse("21").get().toInt()
        versionName = providers.gradleProperty("bofiloVersionCode").map { "2.0.$it" }.orElse("2.0.0-dev").get()
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
    }
    flavorDimensions += "browser"
    productFlavors {
        create("gecko") { dimension = "browser" }
        create("webview") { dimension = "browser" }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.uiautomator)
}
