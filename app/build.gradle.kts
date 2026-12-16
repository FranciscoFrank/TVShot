import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Версія задається лише тут (semver). versionCode виводиться з неї: MAJOR·10000 + MINOR·100 + PATCH,
// тож він зростає з кожним релізом і не потребує ручного лічильника (LN-17.1).
val tvshotVersionName = "1.0.0"
val tvshotVersionCode = tvshotVersionName.split('.').map { it.toInt() }
    .let { (major, minor, patch) ->
        require(minor < 100 && patch < 100) { "MINOR і PATCH мають бути < 100: $tvshotVersionName" }
        major * 10000 + minor * 100 + patch
    }

android {
    namespace = "com.tvshot.launcher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tvshot.launcher"
        minSdk = 23
        targetSdk = 37
        versionCode = tvshotVersionCode
        versionName = tvshotVersionName

        // Повна назва компонента для `android:settingsActivity` заставки (xml не підставляє applicationId).
        resValue("string", "dream_settings_activity", "com.tvshot.launcher/com.tvshot.launcher.IdleSettingsEntry")

        ndk {
            abiFilters += "armeabi-v7a"
        }
    }

    // Платформний ключ AOSP test-keys (LN-14.2): прошивка приставки підписана саме ним, тож APK
    // з цим підписом отримує signature-дозволи (REBOOT, DEVICE_POWER, HDMI_CEC, WRITE_SECURE_SETTINGS).
    // Ключ лише локально, поза репозиторієм: `tvshot.platformKeystore` у local.properties.
    val localProps = Properties().apply {
        rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    }
    val platformKeystore = localProps.getProperty("tvshot.platformKeystore")?.let { file(it) }
    if (platformKeystore != null && platformKeystore.exists()) {
        signingConfigs.create("platform") {
            storeFile = platformKeystore
            storeType = "pkcs12"
            storePassword = localProps.getProperty("tvshot.platformKeystorePassword", "android")
            keyAlias = localProps.getProperty("tvshot.platformKeyAlias", "platform")
            keyPassword = localProps.getProperty("tvshot.platformKeystorePassword", "android")
        }
    }

    // Власний release-ключ (LN-17.1), теж лише локально: `tvshot.releaseKeystore` (.p12),
    // `tvshot.releaseKeystorePassword`, `tvshot.releaseKeyAlias` (типово `tvshot`) у local.properties.
    // Без ключа (CI, чужа машина) release підписується debug-ключем, щоб збірка й заміри працювали.
    val releaseKeystore = localProps.getProperty("tvshot.releaseKeystore")?.let { file(it) }
    val releasePassword = localProps.getProperty("tvshot.releaseKeystorePassword")
    if (releaseKeystore != null && releaseKeystore.exists() && releasePassword != null) {
        signingConfigs.create("release") {
            storeFile = releaseKeystore
            storeType = "pkcs12"
            storePassword = releasePassword
            keyAlias = localProps.getProperty("tvshot.releaseKeyAlias", "tvshot")
            keyPassword = releasePassword
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "dream_settings_activity", "com.tvshot.launcher.debug/com.tvshot.launcher.IdleSettingsEntry")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        // Системна збірка (CLAUDE.md §11: лише окремо від звичайної): як release, але з платформним
        // підписом. Без ключа в local.properties лишається непідписаною і не встановиться.
        create("system") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            signingConfig = signingConfigs.findByName("platform")
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    // LN-37.2: the launcher speaks English (default) and Ukrainian; library strings in other
    // languages would only mix languages on screen and grow the APK.
    androidResources {
        localeFilters += listOf("en", "uk")
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.exifinterface)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.androidx.palette)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
