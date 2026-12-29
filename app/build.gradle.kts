plugins {
    id("com.android.application")
}

android {
    namespace = "eu.schnuff.bofilo"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "eu.schnuff.bofilo"
        minSdk = 26
        targetSdk = 37
        versionCode = 21
        versionName = "2.0.0-dev"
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
    testImplementation("junit:junit:4.13.2")
}
