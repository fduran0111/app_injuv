import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

/** URL de la API: `-P<key>=...`, luego `<key>=...` en local.properties y si no, [default]. Siempre termina en "/". */
fun apiUrl(key: String, default: String): String {
    val url = (findProperty(key) as String?) ?: localProps.getProperty(key) ?: default
    return url.trim().removeSuffix("/") + "/"
}

android {
    namespace = "com.injuv.voluntariado"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.injuv.voluntariado"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        debug {
            // Por defecto, emulador de Android Studio → API local (`py main.py` en el PC). Para usar
            // Render o un teléfono físico agrega en local.properties, por ejemplo:
            //   injuv.api.debug=https://plataforma-web-injuv-r05k.onrender.com/
            //   injuv.api.debug=http://192.168.1.20:8000/
            buildConfigField("String", "API_BASE_URL", "\"${apiUrl("injuv.api.debug", "http://10.0.2.2:8000/")}\"")
            // Web pública para "¿Olvidaste tu contraseña?" (se abre en el navegador).
            buildConfigField("String", "WEB_BASE_URL", "\"${apiUrl("injuv.web.debug", "https://plataforma-web-injuv.vercel.app/")}\"")
        }
        release {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${apiUrl("injuv.api.release", "https://plataforma-web-injuv-r05k.onrender.com/")}\"",
            )
            buildConfigField(
                "String",
                "WEB_BASE_URL",
                "\"${apiUrl("injuv.web.release", "https://plataforma-web-injuv.vercel.app/")}\"",
            )
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.10"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("androidx.activity:activity-compose:1.9.0")

    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Carga de imágenes remotas (equivalente a <img src=...> en el diseño original)
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Conexión con el backend FastAPI (REST + JSON + JWT)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
