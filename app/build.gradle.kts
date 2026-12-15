import org.gradle.api.tasks.testing.Test
import java.util.Properties

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use(::load)
    }
}

fun String.escapeForBuildConfig(): String =
    replace("\\", "\\\\").replace("\"", "\\\"")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    kotlin("plugin.serialization") version "2.0.21"
}

android {
    namespace = "com.moexmonitor.app"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.moexmonitor.app"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        val gigaChatAuthKey = (
                providers.gradleProperty("gigachatAuthKey").orNull
                    ?: System.getenv("GIGACHAT_AUTH_KEY")
                    ?: localProperties.getProperty("gigachatAuthKey")
                    ?: ""
                ).escapeForBuildConfig()

        debug {
            buildConfigField("String", "GIGACHAT_AUTH_KEY", "\"${gigaChatAuthKey}\"")

        }
        release {
            buildConfigField("String", "GIGACHAT_AUTH_KEY", "\"\"")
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.material3)
    implementation(libs.com.squareup.retrofit2)
    implementation(libs.com.squareup.retrofit2.converter)
    implementation(libs.androidx.room)
    implementation(libs.androidx.room.ktx)
    implementation(libs.com.google.dagger.hilt)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.navigation.navigation.ui)
    implementation(libs.org.jetbrains.kotlinx.serialization)
    implementation(libs.androidx.hilt.nav.compose)

    ksp(libs.androidx.room.compiler)
    ksp(libs.com.google.dagger.hilt.compiler)

    testImplementation(libs.org.json.json)
    testImplementation(libs.junit)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// Local unit tests live in `com.moexmonitor.app.local` and never touch the network.
// Live tests live in `com.moexmonitor.app.live` and are excluded from regular unit
// test tasks because they call the real MOEX ISS API. Run them separately:
//   ./gradlew :app:liveTest
// or a specific package:
//   ./gradlew :app:liveTest --tests "com.moexmonitor.app.live.*"
tasks.withType<Test>().configureEach {
    if (name != "liveTest") {
        exclude("com/moexmonitor/app/live/**")
    }
}

afterEvaluate {
    val unitTestTask = tasks.named<Test>("testDebugUnitTest").get()

    tasks.register<Test>("liveTest") {
        group = "verification"
        description = "Runs live MOEX ISS API tests (requires network access)."
        dependsOn(unitTestTask.dependsOn)
        testClassesDirs = unitTestTask.testClassesDirs
        classpath = unitTestTask.classpath
        include("com/moexmonitor/app/live/**")
        outputs.upToDateWhen { false }
        reports.junitXml.outputLocation.set(layout.buildDirectory.dir("test-results/liveTest"))
        reports.html.outputLocation.set(layout.buildDirectory.dir("reports/tests/liveTest"))
    }
}