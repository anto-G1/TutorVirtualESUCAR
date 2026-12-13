package cl.duoc.tutorvirtual

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.core.content.FileProvider
import cl.duoc.tutorvirtual.cloud.*
import cl.duoc.tutorvirtual.ui.theme.*
import java.io.File
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import android.content.Intent
import android.provider.MediaStore
import android.graphics.pdf.PdfDocument

@RunWith(AndroidJUnit4::class)
class DeviceTest {
    private val ctx=InstrumentationRegistry.getInstrumentation().targetContext
    private fun isolated() { check(ctx.packageName.endsWith(".qa")) }
    @Test fun preferencesSurviveRecreation() {
        isolated()
        val pref=AppearancePreference(ctx)
        val old=pref.mode
        try {
            for(mode in AppearanceMode.entries){
                pref.chooseMode(mode)
                assertEquals(mode,AppearancePreference(ctx).mode)
            }
        } finally { pref.chooseMode(old) }
    }
    @Test fun encryptedSessionRoundTripAndLogout(){
        isolated()
        val store=SecureSession(ctx)
        val s=StoredSession("sample-access","sample-refresh","sample-id",123456789L)
        try {
            store.save(s)
            assertEquals(s,SecureSession(ctx).load())
            assertFalse(ctx.getSharedPreferences("esucar_secure_session",0).all.toString().contains(s.token))
        } finally { store.clear() }
        assertNull(SecureSession(ctx).load())
    }
    @Test fun privatePdfViaProvider(){
        isolated()
        val dir=File(ctx.filesDir,"respaldos/cloud").apply {mkdirs()}
        val f=File.createTempFile("qa-", ".pdf", dir)
        try {
            val doc=PdfDocument()
            try {
                val page=doc.startPage(PdfDocument.PageInfo.Builder(250,300,1).create())
                page.canvas.drawText("ESUCAR prueba local",12f,28f,android.graphics.Paint())
                doc.finishPage(page)
                f.outputStream().use { doc.writeTo(it) }
            } finally { doc.close() }
            val uri=FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",f)
            assertEquals("application/pdf",ctx.contentResolver.getType(uri))
            assertArrayEquals(f.readBytes(),ctx.contentResolver.openInputStream(uri)!!.use {readEvidence(it)})
        } finally {f.delete()}
    }
    @Test fun cameraDestinationAndCancel(){
        isolated()
        val dir=File(ctx.cacheDir,"evidence-capture").apply {mkdirs()}
        val f=File.createTempFile("qa-", ".jpg", dir)
        try {
            val uri=FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",f)
            val action=androidx.activity.result.contract.ActivityResultContracts.TakePicture()
            val intent=action.createIntent(ctx,uri)
            assertEquals(MediaStore.ACTION_IMAGE_CAPTURE,intent.action)
            assertEquals("image/jpeg",ctx.contentResolver.getType(uri))
            assertFalse(action.parseResult(android.app.Activity.RESULT_CANCELED,null))
            assertEquals(0L,f.length())
        } finally {f.delete()}
    }
    @Test fun documentChooserAcceptsSupportedTypes(){
        val types=arrayOf("application/pdf","image/jpeg","image/png")
        val intent=androidx.activity.result.contract.ActivityResultContracts.OpenDocument().createIntent(ctx,types)
        assertEquals(Intent.ACTION_OPEN_DOCUMENT,intent.action)
        assertArrayEquals(types,intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
    }
}
