plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.lfa.bbplaybook"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lfa.bbplaybook"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":design-system"))
    implementation(project(":launcher-playbook"))
    implementation(project(":app-calculator"))
    implementation(project(":app-clock"))
    implementation(project(":app-calendar"))
    implementation(project(":app-messages-hub"))
    implementation(project(":app-contacts"))
    implementation(project(":app-notes-memos"))
    implementation(project(":app-media-gallery"))
    implementation(project(":app-file-browser"))
    implementation(project(":app-browser-shell"))
    implementation(libs.androidx.activity.compose)
}
