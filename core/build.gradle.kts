import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 업무 규칙만 담는 모듈입니다. 안드로이드나 구글 시트에 의존하지 않습니다.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    testImplementation(kotlin("test-junit"))
}
