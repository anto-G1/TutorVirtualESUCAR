package cl.duoc.tutorvirtual

import android.content.ContentValues
import android.graphics.pdf.PdfDocument
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class PickerLiveTest {
    @Test fun pickTemporaryPdf() {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("pickerTest")=="yes")
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT>=29)
        val ctx=InstrumentationRegistry.getInstrumentation().targetContext
        check(ctx.packageName.endsWith(".qa"))
        val resolver=ctx.contentResolver
        val doc=PdfDocument()
        val bytes=java.io.ByteArrayOutputStream()
        try {
            val page=doc.startPage(PdfDocument.PageInfo.Builder(240,260,1).create())
            page.canvas.drawText("ESUCAR ensayo sin datos reales",12f,35f,android.graphics.Paint())
            doc.finishPage(page)
            doc.writeTo(bytes)
        } finally {doc.close()}
        val created=checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME,"ESUCAR-QA-72F6C9.pdf")
            put(MediaStore.MediaColumns.MIME_TYPE,"application/pdf")
            put(MediaStore.MediaColumns.IS_PENDING,1)
        }))
        try {
            checkNotNull(resolver.openOutputStream(created)).use {bytes.writeTo(it)}
            resolver.update(created,ContentValues().apply {put(MediaStore.MediaColumns.IS_PENDING,0)},null,null)
            val latch=CountDownLatch(1)
            var picked:android.net.Uri?=null
            val scenario=ActivityScenario.launch(MainActivity::class.java)
            try {
                scenario.onActivity { a ->
                    val open=a.activityResultRegistry.register("qa_pdf",ActivityResultContracts.OpenDocument()){
                        picked=it
                        latch.countDown()
                    }
                    open.launch(arrayOf("application/pdf","image/jpeg","image/png"))
                }
                assertTrue(latch.await(150,TimeUnit.SECONDS))
                val uri=checkNotNull(picked)
                assertEquals("application/pdf",resolver.getType(uri))
                assertArrayEquals(bytes.toByteArray(),checkNotNull(resolver.openInputStream(uri)).use { it.readBytes() })
            } finally {scenario.close()}
        } finally {assertEquals(1,resolver.delete(created,null,null))}
    }
}
