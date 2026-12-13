package cl.duoc.tutorvirtual.cloud

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timestampFormat = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.forLanguageTag("es-CL"))

private fun displayDate(value: String): String =
    runCatching { OffsetDateTime.parse(value).format(timestampFormat) }.getOrDefault(value.take(16))

private fun reviewTitle(decision:String): String =
    if (decision=="APPROVED") "Aprobado por el profesor guía" else "Observaciones del profesor guía"

/** Descarga privada con JWT y comparte exclusivamente una URI temporal de FileProvider. */
@Composable
fun EvidenceList(files:List<SubmissionFile>,vm:EsucarViewModel) {
    val context=LocalContext.current
    if(files.isEmpty()) {
        Text("No hay documentos adjuntos a este hito.",
            style=MaterialTheme.typography.bodyMedium,
            color=MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
            files.forEach { evidence ->
                OutlinedButton(
                    modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),
                    onClick={
                        vm.openFile(context,evidence) { uri,mime ->
                            val intent=Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri,mime)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try { context.startActivity(intent) }
                            catch (_: ActivityNotFoundException) {
                                Toast.makeText(context,"No hay una aplicación para abrir este formato.",Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("Abrir · ${evidence.fileName}",maxLines=2)
                }
                Text(
                    "${(evidence.byteSize / 1024).coerceAtLeast(1)} KB · ${displayDate(evidence.uploadedAt)}",
                    style=MaterialTheme.typography.bodySmall,
                    color=MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Solo permite elegir formatos que admite el bucket privado. */
@Composable
fun EvidencePicker(
    submission:Submission?,
    vm:EsucarViewModel,
    loading:Boolean
) {
    val context=LocalContext.current
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri:Uri? ->
        if(uri!=null && submission!=null) vm.uploadFile(context,submission,uri)
    }
    val captureDirectory = File(context.cacheDir, "evidence-capture")
    var pendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSubmission by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val photo = pendingPhoto?.let { File(captureDirectory, it) }
        val target = submission?.takeIf { it.id == pendingSubmission }
        pendingPhoto = null
        pendingSubmission = null
        if (captured && photo != null && target != null && photo.length() > 0) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photo)
            vm.uploadFile(context, target, uri, photo)
        } else {
            photo?.delete()
        }
    }
    val editable=submission?.status in setOf("NOT_STARTED","IN_PROGRESS","OBSERVED")
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Button(
            onClick={launcher.launch(arrayOf("application/pdf","image/jpeg","image/png"))},
            enabled=editable && !loading,
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)
        ) { Text("Adjuntar PDF o imagen") }
        OutlinedButton(
            onClick = {
                if (!captureDirectory.isDirectory && !captureDirectory.mkdirs()) {
                    Toast.makeText(context, "No se pudo preparar la foto.", Toast.LENGTH_LONG).show()
                } else {
                    try {
                        val photo = File.createTempFile("foto-", ".jpg", captureDirectory)
                        pendingPhoto = photo.name
                        pendingSubmission = submission?.id
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photo)
                        camera.launch(uri)
                    } catch (error: Exception) {
                        if (error !is IOException && error !is ActivityNotFoundException &&
                            error !is SecurityException && error !is IllegalArgumentException
                        ) throw error
                        pendingPhoto?.let { File(captureDirectory, it).delete() }
                        pendingPhoto = null
                        pendingSubmission = null
                        Toast.makeText(context, "No se pudo abrir la cámara.", Toast.LENGTH_LONG).show()
                    }
                }
            },
            enabled = editable && !loading && pendingPhoto == null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text("Tomar foto") }
        Text(
            when {
                submission==null -> "Primero marca este hito en desarrollo para habilitar sus documentos."
                !editable -> "La entrega está enviada o aprobada. No es posible adjuntar archivos hasta que el profesor devuelva observaciones."
                else -> "Archivos privados en Supabase, máximo 10 MB cada uno. Solo tú y el profesor guía asignado pueden acceder."
            },
            style=MaterialTheme.typography.bodySmall,
            color=MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Historial real del servidor: cada revisión se lee desde PostgREST, no desde estados locales. */
@Composable
fun ReviewHistory(reviews:List<ReviewEntry>) {
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        if(reviews.isEmpty()) {
            Text("Todavía no se registran evaluaciones para esta entrega.",
                style=MaterialTheme.typography.bodyMedium,
                color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        reviews.forEach { review ->
            Surface(
                shape=RoundedCornerShape(14.dp),
                color=MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(reviewTitle(review.decision),
                        style=MaterialTheme.typography.titleSmall)
                    Text(displayDate(review.reviewedAt),
                        style=MaterialTheme.typography.bodySmall,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                    if(review.comment.isNotBlank()) Text(review.comment,style=MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
