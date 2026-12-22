// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing (guide: LjLies/Android-Development). The keystore and its password never go
// in the repository: Gradle takes them from ~/.gradle/gradle.properties (releaseStoreFile,
// releaseStorePassword, optional releaseKeyAlias) or, on CI, from environment variables
// (RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, RELEASE_KEY_ALIAS). Without them, release builds
// come out unsigned.
fun signingSetting(property: String, variable: String): String? =
    (providers.gradleProperty(property).orNull ?: providers.environmentVariable(variable).orNull)
        ?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingSetting("releaseStoreFile", "RELEASE_STORE_FILE")
    ?.let { if (it.startsWith("~/")) System.getProperty("user.home") + it.substring(1) else it }

// Debug builds made by CI take their versionCode from the workflow run, which only grows on every
// branch: any newer CI debug APK installs over an older one (from main, a pull request or a test
// branch) without uninstalling, whatever versionCode the branch has. Release builds and local
// builds keep the plain versionCode. 100000 runs per versionCode step before they would overlap.
val ciRunNumber = providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toIntOrNull()

/**
 * The languages the app is translated into: English, in the default resources, and each
 * values-xx folder with a strings.xml. The language setting, the locale config Android shows in
 * its own per-app language setting, and the resources kept in the APK all come from this.
 */
val appLanguages = listOf("en") + file("src/main/res").listFiles().orEmpty()
    .filter { Regex("values-[a-z]{2,3}(-r[A-Z]{2})?").matches(it.name) && File(it, "strings.xml").exists() }
    .map { it.name.removePrefix("values-").replace("-r", "-") }
    .sorted()

/** LiteRT-LM, the language model runtime: a new version calls for a new CPU/GPU speed test. */
val litertlm = "0.20.1"

android {
    namespace = "io.github.ljlies.innerspeech"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.ljlies.innerspeech"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "0.1.0-alpha11"
        buildConfigField("String", "SOURCE_URL", "\"https://github.com/LjLies/InnerSpeech\"")
        buildConfigField("String", "LITERTLM_VERSION", "\"$litertlm\"")
        buildConfigField("String[]", "APP_LANGUAGES", appLanguages.joinToString(", ", "{", "}") { "\"$it\"" })
        // LiteRT-LM, the language model runtime, ships only these two
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }

    androidResources {
        localeFilters += appLanguages
        generateLocaleConfig = true
    }

    signingConfigs {
        // Debug builds are signed with the key in the repository, so debug APKs built anywhere
        // update each other. It's a throwaway debug key (password "android"), not a secret.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = signingSetting("releaseStorePassword", "RELEASE_STORE_PASSWORD")
                keyAlias = signingSetting("releaseKeyAlias", "RELEASE_KEY_ALIAS") ?: "release"
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        debug {
            if (ciRunNumber != null) versionNameSuffix = "-ci$ciRunNumber"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true
    }

    // F-Droid: no Google-encrypted dependency metadata blob in the APK signing block.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    lint {
        abortOnError = false
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                // Robolectric downloads Android framework jars from Maven Central by itself; this
                // optional Gradle property points it at a mirror (e.g. when Central rate-limits)
                providers.gradleProperty("robolectricRepoUrl").orNull?.let {
                    test.systemProperty("robolectric.dependency.repo.url", it)
                }
                // -Pscreenshots=DIR renders the screens to PNGs (ScreenshotTest)
                providers.gradleProperty("screenshots").orNull?.let { test.systemProperty("screenshots", it) }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // Reminder times: InTime (GPL-3.0-or-later, plain Kotlin, no dependencies)
    implementation(project(":intime"))
    // All Apache-2.0. No Google Play Services anywhere.
    val composeBom = platform("androidx.compose:compose-bom:2026.11.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    // On-device language model runtime (Google AI Edge LiteRT-LM, Apache-2.0); see docs/research.md
    // LiteRT's API library pulls in Google Play's model delivery (ai-delivery, asset-delivery,
    // play-services-basement/tasks, and WorkManager with them), used only by its
    // AiPackModelProvider, which this app never touches: non-free, and not needed
    implementation("com.google.ai.edge.litertlm:litertlm-android:$litertlm") {
        exclude(group = "com.google.android.play")
        exclude(group = "com.google.android.gms")
    }

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

/**
 * The licence texts the APK has to carry, as assets for About > Licences: this repository's
 * LICENSES/, and the LICENSE and THIRD_PARTY_NOTICE.txt that Google's native libraries (LiteRT-LM,
 * LiteRT) keep at the top of their AARs, where Android's build leaves them out of the APK. Taken
 * from the AARs of the build itself, so they always match the versions used.
 */
abstract class LicenceTexts : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val libraries: ConfigurableFileCollection

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val texts: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @TaskAction
    fun write() {
        val dir = output.get().asFile.apply { deleteRecursively() }.resolve("licences").apply { mkdirs() }
        texts.get().asFile.listFiles().orEmpty().forEach { it.copyTo(dir.resolve(it.name)) }
        val seen = HashSet<String>() // litert and litert-gpu carry the same texts
        for (aar in libraries.files.sortedBy { it.name }) ZipFile(aar).use { zip ->
            val text = listOf("LICENSE", "THIRD_PARTY_NOTICE.txt").joinToString("\n\n") { name ->
                val entry = zip.getEntry(name) ?: throw GradleException("${aar.name} has no $name")
                zip.getInputStream(entry).readBytes().toString(Charsets.UTF_8)
            }
            if (seen.add(text)) dir.resolve(aar.nameWithoutExtension + ".txt").writeText(text)
        }
        if (seen.isEmpty()) throw GradleException("No native library found to take the licence texts from")
    }
}

androidComponents {
    onVariants { variant ->
        val task = tasks.register<LicenceTexts>("licenceTexts" + variant.name.replaceFirstChar { it.uppercase() }) {
            texts.set(rootProject.layout.projectDirectory.dir("LICENSES"))
            libraries.from(
                variant.runtimeConfiguration.incoming.artifactView {
                    lenient(true) // only the AARs
                    attributes { attribute(Attribute.of("artifactType", String::class.java), "aar") }
                    componentFilter { it is ModuleComponentIdentifier && it.module in setOf("litertlm-android", "litert", "litert-gpu") }
                }.files,
            )
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, LicenceTexts::output)
    }
    onVariants(selector().withBuildType("debug")) { variant ->
        if (ciRunNumber != null) {
            val base = android.defaultConfig.versionCode ?: 1
            variant.outputs.forEach { it.versionCode.set(base * 100_000 + ciRunNumber) }
        }
    }
}
