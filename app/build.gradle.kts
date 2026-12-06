plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

/** 版本号唯一真相源：appVersionName（CI 用 -P 覆盖）；versionCode 未指定时按 major*10000+minor*100+patch 派生。 */
val appVersionName: String = providers.gradleProperty("appVersionName").get()
val baseVersionCode: Int = appVersionName.substringBefore("-").split(".").let { parts ->
    require(parts.size == 3 && parts.all { it.toIntOrNull() != null }) {
        "appVersionName 必须是 major.minor.patch 格式（当前：$appVersionName）"
    }
    val major = parts[0].toInt()
    val minor = parts[1].toInt()
    val patch = parts[2].toInt()
    major * 10000 + minor * 100 + patch
}
// 预发布版 versionCode 比同名的正式版小 1，保证正式版能覆盖升级；多 beta 需 CI 显式传 -PappVersionCode。
val derivedVersionCode: Int = if (appVersionName.contains("-")) baseVersionCode - 1 else baseVersionCode
val appVersionCode: Int = providers.gradleProperty("appVersionCode")
    .map(String::toInt)
    .getOrElse(derivedVersionCode)

/** 调试包 API 地址（默认模拟器访问宿主机；可用 -PapiBaseUrl 覆盖）。 */
val debugApiBaseUrl: String = providers.gradleProperty("apiBaseUrl")
    .getOrElse("http://10.0.2.2:8090/ov2/api/")

/** APP 零 PoW 通道密钥（与服务端 ALTCHA_APP_SECRET 一致；本地用 -PaltchaAppSecret 注入）。 */
val altchaAppSecret: String = providers.gradleProperty("altchaAppSecret").getOrElse("")

android {
    namespace = "top.crazying.forum"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "top.crazying.forum"
        minSdk = 24
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        val storePath = System.getenv("ANDROID_KEYSTORE_PATH")
        if (!storePath.isNullOrBlank() && file(storePath).exists()) {
            create("release") {
                storeFile = file(storePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
            buildConfigField("String", "ALTCHA_APP_SECRET", "\"$altchaAppSecret\"")
        }
        release {
            if (providers.gradleProperty("requireAltchaSecret").isPresent && altchaAppSecret.isBlank()) {
                throw GradleException("release 构建缺少 -PaltchaAppSecret（必须与生产 ALTCHA_APP_SECRET 一致）")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_BASE_URL", "\"https://www.yjlt.top/ov2/api/\"")
            buildConfigField("String", "ALTCHA_APP_SECRET", "\"$altchaAppSecret\"")
            signingConfig = signingConfigs.findByName("release")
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
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }

    lint {
        abortOnError = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation.core)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.jsoup)

    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}
