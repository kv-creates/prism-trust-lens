import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

fun isValidPrismDetectorModel(file: File): Boolean {
    if (!file.isFile || file.length() < 15_000_000L) return false
    return FileInputStream(file).use { input ->
        input.skip(4)
        val magic = ByteArray(4)
        input.read(magic) == 4 && String(magic, Charsets.US_ASCII) == "TFL3"
    }
}

val prismDetectorModel = layout.projectDirectory.file("src/main/assets/prism_ai_image_detector.tflite").asFile
val downloadPrismDetectorModel = tasks.register("downloadPrismDetectorModel") {
    outputs.file(prismDetectorModel)
    outputs.upToDateWhen { isValidPrismDetectorModel(prismDetectorModel) }
    doLast {
        if (isValidPrismDetectorModel(prismDetectorModel)) return@doLast
        prismDetectorModel.parentFile?.mkdirs()
        val temporary = File(prismDetectorModel.parentFile, prismDetectorModel.name + ".download")
        val modelUrl = URL(
            "https://huggingface.co/juandaram/deepfake-detector/resolve/bd7fe53/model.tflite"
        )
        val connection = modelUrl.openConnection().apply {
            connectTimeout = 20_000
            readTimeout = 180_000
            setRequestProperty("User-Agent", "PRISM-QuickLens-Android-Build/2.2")
        }
        try {
            connection.getInputStream().use { input ->
                temporary.outputStream().buffered().use { output -> input.copyTo(output) }
            }
            check(isValidPrismDetectorModel(temporary)) {
                "Downloaded PRISM TFLite model is incomplete or is not a TFLite FlatBuffer."
            }
            prismDetectorModel.delete()
            check(temporary.renameTo(prismDetectorModel)) {
                "Could not move the validated PRISM model into app assets."
            }
        } finally {
            temporary.delete()
            (connection as? HttpURLConnection)?.disconnect()
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(downloadPrismDetectorModel)
}

android {
    namespace = "com.prism.quicklens"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.prism.quicklens"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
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

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_1_8)
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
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
    // LiteRT is the maintained TensorFlow Lite successor. Version 2.4.1 supports
    // the FULLY_CONNECTED v12 operator used by the pinned model.
    // The CPU Interpreter API and existing org.tensorflow.lite imports remain source-compatible.
    implementation("com.google.ai.edge.litert:litert:2.4.1")
    // ML Kit Text Recognition for on-device OCR
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // Await ML Kit OCR Task results inside structured coroutines.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test:runner:1.5.2")
}
