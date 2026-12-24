import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    FileInputStream(file).use { input ->
        val buffer = ByteArray(1024 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count <= 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

fun isValidModel(file: File, expectedSha256: String, minimumBytes: Long): Boolean {
    return file.isFile && file.length() >= minimumBytes &&
        runCatching { sha256(file) == expectedSha256 }.getOrDefault(false)
}

fun downloadPinnedModel(file: File, url: String, expectedSha256: String, minimumBytes: Long) {
    if (isValidModel(file, expectedSha256, minimumBytes)) return
    file.parentFile?.mkdirs()
    val temporary = File(file.parentFile, file.name + ".download")
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 30_000
        connection.readTimeout = 300_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "PRISM-QuickLens-Android/3.0")
        connection.connect()
        check(connection.responseCode in 200..299) {
            "PRISM model download failed (HTTP ${connection.responseCode})."
        }
        connection.inputStream.use { input ->
            temporary.outputStream().buffered().use { output -> input.copyTo(output) }
        }
        check(temporary.length() >= minimumBytes) { "A PRISM model download was incomplete." }
        check(sha256(temporary) == expectedSha256) { "A PRISM model failed its integrity check." }
        if (file.exists()) check(file.delete()) { "Could not replace an outdated PRISM model." }
        check(temporary.renameTo(file)) { "Could not install a verified PRISM model." }
    } finally {
        temporary.delete()
        connection.disconnect()
    }
}

val aiImageModel = layout.projectDirectory.file("src/main/assets/prism_ai_image_detector_v3.onnx").asFile
val faceDeepfakeModel = layout.projectDirectory.file("src/main/assets/prism_face_deepfake_detector_q4f16.onnx").asFile
val aiImageSha = "1414b9aafaa01a644ed706224973f09b53a1388282104409862df9893b1b962b"
val faceDeepfakeSha = "d3ac808c1e632abe7d62160e67db63d10f6a952ebc0507cf3b6d5cd0de4a2594"

val downloadPrismModels = tasks.register("downloadPrismModels") {
    outputs.files(aiImageModel, faceDeepfakeModel)
    outputs.upToDateWhen {
        isValidModel(aiImageModel, aiImageSha, 40L * 1024L * 1024L) &&
            isValidModel(faceDeepfakeModel, faceDeepfakeSha, 45L * 1024L * 1024L)
    }
    doLast {
        downloadPinnedModel(
            aiImageModel,
            "https://huggingface.co/TensorFold/detectra-v1/resolve/d8709d3/model.onnx",
            aiImageSha,
            40L * 1024L * 1024L
        )
        downloadPinnedModel(
            faceDeepfakeModel,
            "https://huggingface.co/onnx-community/Deep-Fake-Detector-v2-Model-ONNX/resolve/4ea3d66dfb1bedca29727c6a0c6fa061d5f3f9c9/onnx/model_q4f16.onnx",
            faceDeepfakeSha,
            45L * 1024L * 1024L
        )
    }
}

tasks.named("preBuild").configure {
    dependsOn(downloadPrismModels)
}

android {
    namespace = "com.prism.quicklens"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.prism.quicklens"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity:1.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.room:room-runtime:2.5.2")
    implementation("androidx.room:room-ktx:2.5.2")
    annotationProcessor("androidx.room:room-compiler:2.5.2")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // Both vision models are bundled in the APK and use CPU/NNAPI-capable ONNX Runtime.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    implementation("com.google.mlkit:face-detection:16.1.7")
    implementation("com.google.mlkit:text-recognition:16.0.1")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test:runner:1.5.2")
}
