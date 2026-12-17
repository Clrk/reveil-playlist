plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
    id("app.cash.paparazzi")
}

android {
    namespace = "fr.clrk.reveil"
    compileSdk = 36

    defaultConfig {
        applicationId = "fr.clrk.reveil"
        minSdk = 28
        targetSdk = 36
        versionCode = 39
        versionName = "0.9.23"
        // A test build says which one it is (-Ptest=14 gives « 0.9.16-test14 » in the phone's app info).
        versionNameSuffix = providers.gradleProperty("test").map { "-test$it" }.orNull
    }

    buildTypes {
        // The trial build has its own identity, so it installs next to the published app without replacing it.
        debug { applicationIdSuffix = ".essai" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
        // The trial build to pass around: small like the release, with the trial identity of the debug one.
        create("essai") {
            initWith(getByName("release"))
            applicationIdSuffix = ".essai"
            matchingFallbacks += "release"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures { compose = true }
    lint {
        warningsAsErrors = true
        // Checks whose verdict depends on what was published since, not on this code: they would fail an untouched branch.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "InlinedApi", "OldTargetApi", "AndroidGradlePluginVersion")
    }
    testOptions.unitTests.isIncludeAndroidResources = true
    packaging { resources.excludes += setOf("META-INF/{AL2.0,LGPL2.1}", "META-INF/versions/9/OSGI-INF/MANIFEST.MF") }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":app-logic"))
    implementation(project(":reveil-youtube"))
    implementation(project(":reveil-ring"))
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.webkit:webkit:1.14.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.media3:media3-exoplayer:1.8.0")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.squareup.okhttp3:okhttp:5.1.0")
    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")

    testImplementation("junit:junit:4.13.2")
    // The screens that load while they are touched are driven for real, on the JVM.
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Paparazzi and Robolectric each bring their own Android: one JVM per test class keeps them apart.
tasks.withType<Test>().configureEach { setForkEvery(1) }
