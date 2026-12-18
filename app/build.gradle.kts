import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists())
        file.inputStream().use { load(it) }
}

fun prop(name: String): String? = localProps.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }

// Environment flavor -> local.properties keys it lacks. Only building or installing that flavor fails (see the end of
// this file), so a developer without QA/prod keys can still build dev and run the unit tests.
val missingEnvProps = mutableMapOf<String, List<String>>()

android {
    namespace = "com.viajerosligeros.viajeros"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.viajerosligeros.viajeros"
        minSdk = 24
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // One install per Supabase environment; they live side by side on the phone (different application ids).
    flavorDimensions += "env"
    productFlavors {
        create("dev") {
            dimension = "env"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "VL Viajero DEV")
        }
        create("qa") {
            dimension = "env"
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa"
            resValue("string", "app_name", "VL Viajero QA")
        }
        create("prod") {
            dimension = "env"
            resValue("string", "app_name", "VL Viajero")
        }
    }
    productFlavors.all {
        val keys = listOf("supabase.$name.url", "supabase.$name.key")
        keys.filter { prop(it) == null }.takeIf { it.isNotEmpty() }?.let { missingEnvProps[name] = it }
        buildConfigField("String", "SUPABASE_URL", "\"${prop(keys[0]).orEmpty()}\"")
        buildConfigField("String", "SUPABASE_KEY", "\"${prop(keys[1]).orEmpty()}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        aidl = false
        buildConfig = true
        resValues = true
        shaders = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Core Android dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Arch Components
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    // Tooling
    debugImplementation(libs.androidx.compose.ui.tooling)
    // Instrumented tests
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Local tests: jUnit, coroutines
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    // Instrumented tests: jUnit rules and runners
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)

    // Navigation
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    // Supabase: the trip comes from one RPC, so Postgrest is the only module needed.
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Push notices from the coordinator (FCM). google-services.json holds the three traveler apps (prod, dev, qa).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // Offline: refreshes the saved trip and its photos every 6 h, even with the app closed.
    implementation(libs.androidx.work.runtime.ktx)
}

// Fail with a clear message instead of shipping an app with an empty Supabase URL. Only the tasks that produce an app
// (assembleQa, installQaDebug, bundleProdRelease...) check it; tests and dev builds still work without QA/prod keys.
tasks.configureEach {
    val flavor = missingEnvProps.keys.firstOrNull { f ->
        Regex("(assemble|install|bundle)${f.replaceFirstChar { it.uppercase() }}(Debug|Release)?").matches(name)
    } ?: return@configureEach
    val message = "Missing ${missingEnvProps.getValue(flavor).joinToString()} in local.properties (project root). " +
        "Add them to build the '$flavor' app."
    doFirst { throw GradleException(message) }
}
