import java.util.Properties
import java.util.Base64
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localSettings = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun configuration(name: String): String =
    providers.gradleProperty(name).orNull ?: System.getenv(name) ?: localSettings.getProperty(name, "")
fun kotlinString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

fun supabasePublicKey(): String {
    val key = configuration("SUPABASE_PUBLISHABLE_KEY").trim()
    if (key.isEmpty() || key.matches(Regex("sb_publishable_[A-Za-z0-9_-]+"))) return key

    val parts = key.split('.')
    val role = if (parts.size == 3 && parts.all { it.matches(Regex("[A-Za-z0-9_-]+")) }) {
        runCatching {
            val payload = Base64.getUrlDecoder().decode(parts[1]).decodeToString()
            (JsonSlurper().parseText(payload) as? Map<*, *>)?.get("role")
        }.getOrNull()
    } else null
    require(role == "anon") { "Configura SUPABASE_PUBLISHABLE_KEY con una clave publishable o anon." }
    return key
}

val edition=providers.gradleProperty("eftEdition").orNull ?: "original"
require(edition in setOf("original","portable","usb"))
val signingFile=System.getenv("ESUCAR_STORE_FILE")?.takeIf { it.isNotBlank() }

android {
    if (edition=="usb") {
        sourceSets.getByName("main").res.srcDir("src/usb/res")
        sourceSets.getByName("main").manifest.srcFile("src/usb/AndroidManifest.xml")
    }
    if (signingFile!=null) {
        signingConfigs.create("evaluacion") {
            storeFile=file(signingFile)
            storePassword=System.getenv("ESUCAR_STORE_PASSWORD")
            keyAlias=System.getenv("ESUCAR_KEY_ALIAS") ?: "eft"
            keyPassword=System.getenv("ESUCAR_KEY_PASSWORD") ?: storePassword
        }
    }
    namespace = "cl.duoc.tutorvirtual"

    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = when(edition) {
            "portable" -> "cl.duoc.tutorvirtual.eft"
            "usb" -> "cl.duoc.tutorvirtual.usb"
            else -> "cl.duoc.tutorvirtual"
        }
        manifestPlaceholders["editionLabel"] = when(edition) {
            "portable" -> "ESUCAR EFT"
            "usb" -> "ESUCAR USB"
            else -> "TutorVirtualESUCAR"
        }
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "1.2.2-eft"
        buildConfigField("String", "CALENDAR_URL", kotlinString(when(edition) {
            "usb" -> "https://localhost:18443/"
            "portable" -> ""
            else -> configuration("CALENDAR_URL")
        }))
        buildConfigField("String", "SUPABASE_URL", kotlinString(configuration("SUPABASE_URL")))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", kotlinString(supabasePublicKey()))

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".qa"
            enableUnitTestCoverage = true
        }
        release {
            if(signingFile!=null) signingConfig=signingConfigs.getByName("evaluacion")
            // Release crash observado en Lenovo: IllegalAccessError en
            // kotlin.sequences tras optimización R8. Desactivar hasta
            // aislar el problema y verificar un APK firmado en dispositivo.
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    implementation(
        "androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4"
    )
    implementation(
        "androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4"
    )
    implementation(
        "androidx.datastore:datastore-preferences:1.1.7"
    )
    implementation(
        "androidx.work:work-runtime-ktx:2.12.0"
    )
    implementation(
        "com.squareup.retrofit2:retrofit:2.11.0"
    )
    implementation(
        "com.squareup.retrofit2:converter-gson:2.11.0"
    )

    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")

    androidTestImplementation(
        platform(libs.androidx.compose.bom)
    )
    androidTestImplementation(
        libs.androidx.compose.ui.test.junit4
    )
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(
        libs.androidx.compose.ui.test.manifest
    )
    debugImplementation(libs.androidx.compose.ui.tooling)
}
