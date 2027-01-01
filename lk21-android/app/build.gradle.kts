import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

fun resolveMirrorUrl(propName: String, fallback: String): String {
    var candidate = (project.findProperty(propName) as? String)?.trim().orEmpty()
    if (candidate.isEmpty()) candidate = fallback
    if (!candidate.startsWith("http://", ignoreCase = true) &&
        !candidate.startsWith("https://", ignoreCase = true)
    ) {
        candidate = "https://$candidate"
    }
    if (candidate.startsWith("http://", ignoreCase = true)) {
        candidate = "https://" + candidate.substring(7)
    }
    if (!candidate.endsWith("/")) candidate += "/"
    return candidate.replace("\\", "\\\\").replace("\"", "\\\"")
}

val resolvedMovieUrl = resolveMirrorUrl("movieBaseUrl", "https://tv14.lk21official.cc/")
val resolvedDramaUrl = resolveMirrorUrl("dramaBaseUrl", "https://tv1.nontondrama.vip/")

android {
    namespace = "cc.lk21official.app"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "cc.lk21official.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 21
        versionName = "2.0.0"
        buildConfigField("String", "DEFAULT_MOVIE_URL", "\"$resolvedMovieUrl\"")
        buildConfigField("String", "DEFAULT_DRAMA_URL", "\"$resolvedDramaUrl\"")
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-datasource:1.5.1")
    implementation("com.google.zxing:core:3.5.3")
}
