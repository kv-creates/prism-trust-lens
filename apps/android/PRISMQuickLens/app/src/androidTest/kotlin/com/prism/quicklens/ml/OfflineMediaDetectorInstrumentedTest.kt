package com.prism.quicklens.ml

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineMediaDetectorInstrumentedTest {

    @Test
    fun bothBundledVisionModelsLoadAndRunOnDevice() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val faceCrop = Bitmap.createBitmap(224, 224, Bitmap.Config.ARGB_8888)

        OfflineMediaDetector(context).use { detector ->
            detector.warmUp()
            val aiScore = detector.aiGeneratedScore(image)
            val faceScore = detector.faceManipulationScore(faceCrop)

            assertTrue("AI image score must be finite and bounded", aiScore.isFinite() && aiScore in 0f..1f)
            assertTrue("Face score must be finite and bounded", faceScore.isFinite() && faceScore in 0f..1f)
        }

        image.recycle()
        faceCrop.recycle()
    }
}
