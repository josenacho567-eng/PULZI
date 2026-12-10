import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    id("com.google.gms.google-services")
}

val localProperties = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

val signingPropertiesFile = rootProject.file("keystore.properties")
val signingProperties = Properties().apply {
    if (signingPropertiesFile.exists()) signingPropertiesFile.inputStream().use { load(it) }
}
val signingReady = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    .all { !signingProperties.getProperty(it).isNullOrBlank() } &&
    signingProperties.getProperty("storeFile")?.let { file(it).isFile } == true

android {
    signingConfigs {
        if (signingReady) {
            create("release") {
                storeFile = file(signingProperties.getProperty("storeFile"))
                storePassword = signingProperties.getProperty("storePassword")
                keyAlias = signingProperties.getProperty("keyAlias")
                keyPassword = signingProperties.getProperty("keyPassword")
            }
        }
    }
    namespace = "com.example.pulzy"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.pulzi.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val sqliteCloudToken = localProperties.getProperty("SQLITE_CLOUD_TOKEN", "")
            .replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "SQLITE_CLOUD_TOKEN", "\"$sqliteCloudToken\"")

        val latLngServerKey = localProperties.getProperty("LATLNG_SERVER_KEY", "")
        buildConfigField("String", "LATLNG_SERVER_KEY", "\"$latLngServerKey\"")
    }

    buildTypes {
        release {
            if (signingReady) signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

androidComponents {
    onVariants(selector().withBuildType("debug")) {
        // Conserva Firebase de desarrollo mientras se registra com.pulzi.app.
        it.applicationId.set("com.example.pulzy")
    }
}

val validateReleaseSigning = tasks.register("validateReleaseSigning") {
    inputs.property("signingReady", signingReady)
    doLast {
        check(inputs.properties["signingReady"] == true) {
            "Release SIN FIRMA: completa keystore.properties y crea la llave externa. No se generará un paquete distribuible."
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(validateReleaseSigning)
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    // Capa de red y serialización (Etapa 1)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Base de datos local (Room) y sesión (DataStore)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Firebase Authentication. El BoM fija las versiones compatibles entre si (por eso firebase-auth no lleva version)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-auth")
    // Misma versión que el resto de corrutinas del proyecto.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:${libs.versions.kotlinxCoroutines.get()}")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}