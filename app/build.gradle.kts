import java.util.Properties
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

/** Reads a config value from local.properties first, then gradle.properties. */
fun cfg(key: String, fallback: String = ""): String {
    val local = rootProject.file("local.properties")
    if (local.exists()) {
        val p = Properties().apply { local.inputStream().use { load(it) } }
        p.getProperty(key)?.let { if (it.isNotBlank()) return it }
    }
    return (project.findProperty(key) as String?)?.takeIf { it.isNotBlank() } ?: fallback
}

android {
    namespace  = "com.catokids.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.catokids.app"
        minSdk        = 24
        targetSdk     = 35
        versionCode   = 1
        versionName   = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        buildConfigField("String", "SUPABASE_URL",      "\"${cfg("CATO_SUPABASE_URL")}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${cfg("CATO_SUPABASE_ANON_KEY")}\"")
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix   = "-debug"
        }
        release {
            isMinifyEnabled   = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the debug key so `assembleRelease` produces an installable APK
            // out of the box. Replace with your own keystore before publishing.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = false
    }

    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose     = true
        buildConfig = true
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/INDEX.LIST",
            "/META-INF/DEPENDENCIES",
        )
    }

    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation("org.godotengine:godot:4.5.2.stable")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.prefs)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.lottie.compose)   // Pre-KG cartoon animations (Apache 2.0)
    implementation(libs.sceneview)        // Pre-KG 3D games: Filament + glTF (Apache 2.0)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
}

// Android Studio can build the committed pack without requiring the Godot editor.
// Editing game source requires a fresh pack; fail instead of shipping stale gameplay.
val verifyGodotPack by tasks.registering {
    val gameDir = rootProject.file("game/lkg")
    val pack = file("src/main/assets/lkg_game.pck")
    inputs.dir(gameDir).withPropertyName("godotSource")
    inputs.file(pack).withPropertyName("godotPack")
    doLast {
        fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }
        fun hash(bytes: ByteArray) = hex(MessageDigest.getInstance("SHA-256").digest(bytes))
        val manifest = gameDir.resolve("pack_manifest.json").readText()
        fun field(name: String) = Regex("\"$name\"\\s*:\\s*\"([^\"]+)\"").find(manifest)?.groupValues?.get(1)
        val digest = MessageDigest.getInstance("SHA-256")
        gameDir.walkTopDown().filter { it.isFile }.filter { source ->
            val rel = source.relativeTo(gameDir)
            rel.invariantSeparatorsPath.split('/').none { it in setOf(".godot", "dev", "tests") } && source.name !in setOf("pack_manifest.json", ".gitignore")
        }.sortedBy { it.relativeTo(gameDir).invariantSeparatorsPath }.forEach { source ->
            digest.update(source.relativeTo(gameDir).invariantSeparatorsPath.toByteArray(Charsets.UTF_8))
            digest.update(0.toByte())
            val data = if (source.extension in setOf("gd", "tscn", "godot", "cfg", "json", "import", "uid", "txt"))
                source.readText(Charsets.UTF_8).replace("\r\n", "\n").toByteArray(Charsets.UTF_8) else source.readBytes()
            digest.update(hash(data).toByteArray(Charsets.UTF_8))
            digest.update(10.toByte())
        }
        check(field("godot") == "4.5.2.stable" && field("source_sha256") == hex(digest.digest()) && field("pack_sha256") == hash(pack.readBytes())) {
            "Godot pack is stale. Run: python tools/build_godot.py --godot <Godot-4.5.2-executable>"
        }
    }
}
tasks.named("preBuild") { dependsOn(verifyGodotPack) }
