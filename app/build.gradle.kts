import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.tvshot.launcher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tvshot.launcher"
        minSdk = 23
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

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
            // Release-підпис налаштовується в LN-17.1; до того release підписується debug-ключем,
            // щоб його можна було встановити й заміряти бюджет (CLAUDE.md §6).
            signingConfig = signingConfigs.getByName("debug")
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
