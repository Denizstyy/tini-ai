import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.URI
import java.security.MessageDigest
import java.util.Properties
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// İmza anahtarı depoda durmaz: android/imza.properties (dosya, parola, ad) varsa onunla imzalanır.
val imza = Properties().apply {
    rootProject.file("imza.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}

// Telefonlar arm64'tür; bilgisayardaki öykünücüde denemek için: ./gradlew installDebug -Pabi=x86_64
val abi: String = providers.gradleProperty("abi").getOrElse("arm64-v8a")

android {
    namespace = "com.tini.ai"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.tini.ai"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"
        ndk.abiFilters += abi
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (imza.isNotEmpty()) create("tini") {
            storeFile = rootProject.file(imza.getProperty("dosya"))
            storePassword = imza.getProperty("parola")
            keyAlias = imza.getProperty("ad")
            keyPassword = imza.getProperty("parola")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName(if (imza.isNotEmpty()) "tini" else "debug")
        }
    }

    // Tini's model server is built from the llama.cpp submodule (see buildLlamaServer below).
    ndkVersion = "29.0.14206865"
    sourceSets["main"].jniLibs.directories += layout.buildDirectory.dir("llama/jniLibs-$abi").get().asFile.path
    sourceSets["main"].jniLibs.directories += layout.buildDirectory.dir("sherpa/jniLibs-$abi").get().asFile.path
    // Tini'nin elleri iki yerde denenir: bilgisayarda ve gerçek Android'de (düzenli ifadeleri farklı işler).
    sourceSets["test"].kotlin.directories += "src/ortakTest/java"
    sourceSets["androidTest"].kotlin.directories += "src/ortakTest/java"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "3g"
            // Gerçek modelle deneme (GercekModelTest): sherpa-onnx'in bilgisayar kitaplıkları.
            System.getenv("TINI_JNI")?.let { yol -> it.systemProperty("java.library.path", yol) }
            it.forkEvery = 1
            it.maxParallelForks = 2
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // The model server runs as a program: its files must exist on disk, not only inside the APK.
        jniLibs.useLegacyPackaging = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        optIn.addAll(
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "kotlinx.coroutines.ExperimentalCoroutinesApi",
            "kotlinx.coroutines.FlowPreview",
        )
    }
}

// --- Tini'nin kulağı ve sesi: sherpa-onnx (Whisper ve Supertonic) --------------------------------
val sherpaSurum = "2.0.4"
val sherpaOzet = "1a0408dd0b315e20c2f7a340476c56e5581e923f44e0dc38e9f7750640905efc"
val sherpaDir = layout.buildDirectory.dir("sherpa")
val sherpaGetir by tasks.registering {
    description = "sherpa-onnx'i indirir, özetini denetler ve açar"
    inputs.property("abi", abi)
    outputs.dir(sherpaDir)
    doLast {
        val dir = sherpaDir.get().asFile.apply { mkdirs() }
        val aar = dir.resolve("sherpa-onnx-$sherpaSurum.aar")
        fun ozet() = MessageDigest.getInstance("SHA-256").digest(aar.readBytes()).joinToString("") { "%02x".format(it) }
        if (!aar.isFile || ozet() != sherpaOzet) {
            URI("https://github.com/k2-fsa/sherpa-onnx/releases/download/v$sherpaSurum/${aar.name}").toURL()
                .openStream().use { g -> aar.outputStream().use { g.copyTo(it) } }
            if (ozet() != sherpaOzet) throw GradleException("sherpa-onnx dosyasının özeti tutmuyor")
        }
        ZipFile(aar).use { z ->
            fun cikar(ad: String, hedef: File) {
                hedef.parentFile.mkdirs()
                z.getInputStream(z.getEntry(ad)).use { g -> hedef.outputStream().use { g.copyTo(it) } }
            }
            cikar("classes.jar", dir.resolve("sherpa.jar"))
            for (so in listOf("libonnxruntime.so", "libsherpa-onnx-jni.so")) {
                cikar("jni/$abi/$so", dir.resolve("jniLibs-$abi/$abi/$so"))
            }
        }
    }
}

dependencies {
    implementation(files(sherpaDir.map { it.file("sherpa.jar") }).builtBy(sherpaGetir))
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
}

// --- Tini: llama.cpp's server for arm64 phones -------------------------------------------------
// Built with the NDK's CMake into build/llama; ninja only rebuilds what changed. The executable is
// renamed lib*.so so that Android installs it next to the libraries, where it may be run.
val llamaSource = rootProject.file("llama.cpp")
val llamaBuildDir = layout.buildDirectory.dir("llama/$abi")
val llamaJniDir = layout.buildDirectory.dir("llama/jniLibs-$abi/$abi")

val sdkDir = androidComponents.sdkComponents.sdkDirectory
val ndkDir = androidComponents.sdkComponents.ndkDirectory

val buildLlamaServer by tasks.registering {
    description = "Builds llama-server and its libraries for $abi"
    doLast {
        val sdk = sdkDir.get().asFile
        val ndk = ndkDir.get().asFile
        val cmakeBin = sdk.resolve("cmake").listFiles()?.filter { it.resolve("bin/cmake").isFile }?.maxByOrNull { it.name }?.resolve("bin")
            ?: throw GradleException("CMake is missing from the Android SDK: sdkmanager \"cmake;3.31.6\"")
        if (!llamaSource.resolve("CMakeLists.txt").isFile) {
            throw GradleException("llama.cpp is missing: git submodule update --init android/llama.cpp")
        }
        val out = llamaBuildDir.get().asFile
        fun run(vararg args: String) {
            val p = ProcessBuilder(*args).inheritIO().start()
            if (p.waitFor() != 0) throw GradleException("Failed: ${args.joinToString(" ")}")
        }
        if (!out.resolve("build.ninja").isFile) {
            run(
                cmakeBin.resolve("cmake").path, "-S", llamaSource.path, "-B", out.path, "-G", "Ninja",
                "-DCMAKE_MAKE_PROGRAM=" + cmakeBin.resolve("ninja").path,
                "-DCMAKE_TOOLCHAIN_FILE=" + ndk.resolve("build/cmake/android.toolchain.cmake").path,
                "-DANDROID_ABI=$abi", "-DANDROID_PLATFORM=android-26", "-DCMAKE_BUILD_TYPE=Release",
                "-DBUILD_SHARED_LIBS=ON", "-DGGML_NATIVE=OFF", "-DGGML_BACKEND_DL=ON", "-DGGML_CPU_ALL_VARIANTS=ON",
                "-DGGML_OPENMP=OFF", "-DGGML_LLAMAFILE=OFF", "-DGGML_CCACHE=OFF", "-DLLAMA_OPENSSL=OFF",
                "-DLLAMA_BUILD_TESTS=OFF", "-DLLAMA_BUILD_EXAMPLES=OFF", "-DLLAMA_BUILD_TOOLS=ON", "-DLLAMA_BUILD_SERVER=ON",
                "-DLLAMA_BUILD_UI=OFF", "-DLLAMA_USE_PREBUILT_UI=OFF", "-DLLAMA_BUILD_APP=OFF", "-DLLAMA_SUBPROCESS=OFF",
            )
        }
        run(cmakeBin.resolve("ninja").path, "-C", out.path, "llama-server")
        val jni = llamaJniDir.get().asFile
        jni.deleteRecursively()
        jni.mkdirs()
        val bin = out.resolve("bin")
        bin.listFiles { f -> f.name.endsWith(".so") }!!.forEach { it.copyTo(jni.resolve(it.name)) }
        bin.resolve("llama-server").copyTo(jni.resolve("libllama-server.so"))
    }
}
tasks.named("preBuild") { dependsOn(buildLlamaServer, sherpaGetir) }
