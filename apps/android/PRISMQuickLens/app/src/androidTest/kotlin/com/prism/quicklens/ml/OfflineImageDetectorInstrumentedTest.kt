package com.prism.quicklens.ml

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device-level regression test for the bundled model/runtime pair.
 *
 * This creates the native interpreter and invokes the model. It fails on the
 * exact "Didn't find op ... FULLY_CONNECTED version 12" error seen with the
 * previous TensorFlow Lite 2.16.1 runtime.
 */
@RunWith(AndroidJUnit4::class)
class OfflineImageDetectorInstrumentedTest {

    @Test
    fun bundledModelCreatesInterpreterAndRunsInference() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)

        val score = OfflineImageDetector(context).use { detector ->
            detector.fakeLikeScore(bitmap)
        }

        bitmap.recycle()
        assertTrue("Model score must be finite", score.isFinite())
        assertTrue("Model score must be in [0, 1]", score in 0f..1f)
    }
}
