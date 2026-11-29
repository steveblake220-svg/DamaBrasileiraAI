plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "com.dama.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.dama.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":engine"))
}
