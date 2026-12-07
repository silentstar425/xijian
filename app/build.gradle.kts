plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "app.xijian.still"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.xijian.still"
        minSdk = 26
        targetSdk = 35
        versionCode = (project.findProperty("xijianVersionCode") as String?)?.toIntOrNull() ?: 2
        versionName = (project.findProperty("xijianVersionName") as String?) ?: "1.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Narrow update channel only — no other networking features.
        val updateManifestUrl =
            (project.findProperty("xijianUpdateManifestUrl") as String?)
                ?: "https://github.com/silentstar425/xijian/releases/latest/download/latest.json"
        buildConfigField(
            "String",
            "UPDATE_MANIFEST_URL",
            "\"${updateManifestUrl}\"",
        )
    }

    signingConfigs {
        create("xijianDebug") {
            // Durable copy of the historical debug keystore so overlay updates keep working.
            storeFile = rootProject.projectDir.resolve("../focus-app-notes/signing/xijian-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("xijianDebug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ""
            signingConfig = signingConfigs.getByName("xijianDebug")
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
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    testOptions {
        unitTests.isIncludeAndroidResources = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    // Do NOT use downloadable fonts at runtime; ui-text-google-fonts can pull network.
    // Explicitly omit it. (comment kept as warning — dependency not added)

    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}


fun checkManifestsForForbiddenPermissions(files: Collection<File>) {
    // INTERNET + REQUEST_INSTALL_PACKAGES are allowed only for the user-tapped update channel.
    // ACCESS_NETWORK_STATE and every other network/storage/privacy permission stay forbidden.
    val forbidden = listOf(
        "android.permission.ACCESS_NETWORK_STATE",
        "android.permission.ACCESS_WIFI_STATE",
        "android.permission.CHANGE_NETWORK_STATE",
        "android.permission.CHANGE_WIFI_STATE",
        "android.permission.CHANGE_WIFI_MULTICAST_STATE",
        "android.permission.NEARBY_WIFI_DEVICES",
        "android.permission.PACKAGE_USAGE_STATS",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.QUERY_ALL_PACKAGES",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_AUDIO",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.CAMERA",
        "android.permission.RECORD_AUDIO",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.GET_ACCOUNTS",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_PHONE_STATE",
        "android.permission.READ_PHONE_NUMBERS",
        "android.permission.READ_CALL_LOG",
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.ACTIVITY_RECOGNITION",
        "android.permission.READ_CALENDAR",
        "android.permission.WRITE_CALENDAR",
        "com.google.android.c2dm.permission.RECEIVE",
        "com.google.android.gms.permission.AD_ID",
        "com.google.android.providers.gsf.permission.READ_GSERVICES",
    )
    val report = StringBuilder()
    var failed = false
    val seen = mutableSetOf<File>()
    files.filter { it.exists() }.forEach { f ->
        if (!seen.add(f.canonicalFile)) return@forEach
        val text = f.readText()
        forbidden.forEach { perm ->
            if (text.contains(perm)) {
                failed = true
                report.appendLine("FORBIDDEN $perm in ${f.relativeTo(project.projectDir)}")
            }
        }
    }
    val out = layout.buildDirectory.get().asFile.resolve("reports/permission-check")
    out.mkdirs()
    val reportFile = out.resolve("report.txt")
    if (failed) {
        reportFile.writeText(report.toString())
        throw GradleException(
            "Disallowed permissions found:\n$report\n" +
                "息间 may only use INTERNET/REQUEST_INSTALL_PACKAGES for the tapped update channel; other disallowed permissions were found.",
        )
    } else {
        reportFile.writeText("OK: no disallowed permissions in ${seen.size} manifest file(s) checked.\n")
        logger.lifecycle("Permission check OK (${seen.size} manifests).")
    }
}

val checkSourceManifestPermissions by tasks.registering {
    group = "verification"
    description = "Reject disallowed permissions in the source AndroidManifest."
    val srcManifest = file("src/main/AndroidManifest.xml")
    inputs.file(srcManifest)
    doLast {
        checkManifestsForForbiddenPermissions(listOf(srcManifest))
        val text = srcManifest.readText()
        val required = listOf(
            "android.permission.INTERNET",
            "android.permission.REQUEST_INSTALL_PACKAGES",
        )
        val missing = required.filter { it !in text }
        if (missing.isNotEmpty()) {
            throw GradleException("Source manifest missing required update permissions: $missing")
        }
    }
}

val checkMergedManifestPermissions by tasks.registering {
    group = "verification"
    description = "Reject disallowed permissions in merged manifests after processing."
    doLast {
        val files = fileTree(layout.buildDirectory) {
            include("**/*AndroidManifest.xml")
            include("**/AndroidManifest.xml")
        }.files + file("src/main/AndroidManifest.xml")
        checkManifestsForForbiddenPermissions(files)
    }
}

tasks.named("preBuild").configure { dependsOn(checkSourceManifestPermissions) }

afterEvaluate {
    listOf("processDebugManifest", "processReleaseManifest").forEach { name ->
        tasks.findByName(name)?.finalizedBy(checkMergedManifestPermissions)
    }
    tasks.findByName("check")?.dependsOn(checkSourceManifestPermissions)
}


tasks.register("printApkPath") {
    dependsOn("assembleDebug")
    doLast {
        val apk = file("build/outputs/apk/debug/app-debug.apk")
        println("APK: ${apk.absolutePath} exists=${apk.exists()} size=${if (apk.exists()) apk.length() else 0}")
    }
}
