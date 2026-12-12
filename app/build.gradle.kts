import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 시트 주소와 접속 키는 깃에 올리지 않는 secrets.properties에서 읽습니다.
val secrets = Properties().apply {
    val file = rootProject.file("secrets.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun secret(name: String) = "\"${secrets.getProperty(name, "")}\""

android {
    namespace = "com.householdledger"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.householdledger"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "SHEET_SCRIPT_URL", secret("sheet.scriptUrl"))
        buildConfigField("String", "SHEET_ACCESS_KEY", secret("sheet.accessKey"))
    }
    buildTypes {
        release {
            // 스토어에 올리지 않고 직접 설치하므로 이 맥의 디버그 키로 서명합니다.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2026.03.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    testImplementation(kotlin("test-junit"))
}
