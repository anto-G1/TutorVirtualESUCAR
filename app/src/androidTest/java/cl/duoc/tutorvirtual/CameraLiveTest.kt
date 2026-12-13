package cl.duoc.tutorvirtual

import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class CameraLiveTest {
    @Test fun captureWithConsent() {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("cameraConsent")=="yes")
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        check(ctx.packageName.endsWith(".qa"))
        val dir=File(ctx.cacheDir,"evidence-capture").apply {mkdirs()}
        val photo=File.createTempFile("qa-camera-", ".jpg",dir)
        val latch=CountDownLatch(1)
        var ok=false
        val scenario=ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { a ->
                val uri=FileProvider.getUriForFile(a,a.packageName+".fileprovider",photo)
                val launcher=a.activityResultRegistry.register("qa_capture",ActivityResultContracts.TakePicture()){
                    ok=it
                    latch.countDown()
                }
                launcher.launch(uri)
            }
            assertTrue(latch.await(120,TimeUnit.SECONDS))
            assertTrue(ok)
            val opts=android.graphics.BitmapFactory.Options().apply {inJustDecodeBounds=true}
            android.graphics.BitmapFactory.decodeFile(photo.path,opts)
            assertTrue(opts.outWidth>0 && opts.outHeight>0 && photo.length()>0)
        } finally {
            photo.delete()
            scenario.close()
        }
    }
}
