package es.rubenseglop.escanerpdf

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun PdfToolsDialog(
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var splitSource by remember { mutableStateOf<File?>(null) }
    var splitPageCount by remember { mutableIntStateOf(0) }
    var pagesPerFile by remember { mutableStateOf("1") }

    LaunchedEffect(Unit) {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    val mergePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            if (uris.size < 2) {
                message = "Selecciona al menos dos archivos PDF para unirlos."
            } else {
                busy = true
                message = "Uniendo ${uris.size} documentos…"
                scope.launch {
                    try {
                        val output = withContext(Dispatchers.IO) { mergeSelectedPdfs(context, uris) }
                        onSaved("PDF unidos correctamente: ${output.name}")
                    } catch (error: Exception) {
                        message = error.localizedMessage ?: "No se pudieron unir los PDF."
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }

    val splitPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            busy = true
            message = "Leyendo documento…"
            scope.launch {
                var copied: File? = null
                try {
                    val result = withContext(Dispatchers.IO) {
                        val temp = copyPdfToCache(context, uri, "split_source")
                        val count = PDDocument.load(temp).use { it.numberOfPages }
                        temp to count
                    }
                    copied = result.first
                    splitSource?.delete()
                    splitSource = copied
                    splitPageCount = result.second
                    pagesPerFile = "1"
                    message = "El documento tiene ${result.second} páginas."
                } catch (error: Exception) {
                    copied?.delete()
                    message = error.localizedMessage ?: "No se pudo abrir el PDF."
                } finally {
                    busy = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) { splitSource?.delete(); onDismiss() } },
        title = { Text("Herramientas PDF") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Trabaja con tus documentos directamente en el teléfono. Los archivos originales no se modifican.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedButton(
                    onClick = { mergePicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) {
                    Icon(Icons.Default.MergeType, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Unir varios PDF")
                }
                Text(
                    "Selecciona dos o más documentos y se creará un único PDF en el orden elegido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                OutlinedButton(
                    onClick = { splitPicker.launch(arrayOf("application/pdf")) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy
                ) {
                    Icon(Icons.Default.CallSplit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Dividir un PDF")
                }
                Text(
                    "Crea varios documentos consecutivos indicando cuántas páginas tendrá cada archivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (splitSource != null) {
                    Text(
                        "${splitSource!!.name} · $splitPageCount páginas",
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedTextField(
                        value = pagesPerFile,
                        onValueChange = { value -> pagesPerFile = value.filter(Char::isDigit).take(4) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Páginas por archivo") },
                        supportingText = { Text("Por ejemplo: 1 crea un PDF por página; 5 crea bloques de cinco.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !busy
                    )
                    Button(
                        onClick = {
                            val source = splitSource
                            val chunkSize = pagesPerFile.toIntOrNull()
                            if (source == null || chunkSize == null || chunkSize < 1) {
                                message = "Indica un número de páginas válido."
                            } else {
                                busy = true
                                message = "Dividiendo documento…"
                                scope.launch {
                                    try {
                                        val count = withContext(Dispatchers.IO) {
                                            splitPdf(context, source, chunkSize)
                                        }
                                        source.delete()
                                        splitSource = null
                                        onSaved("PDF dividido correctamente en $count archivos.")
                                    } catch (error: Exception) {
                                        message = error.localizedMessage ?: "No se pudo dividir el PDF."
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy && pagesPerFile.toIntOrNull()?.let { it in 1..splitPageCount } == true
                    ) {
                        Text(if (busy) "Procesando…" else "Dividir documento")
                    }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (message != null) {
                    Text(message!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (!busy) { splitSource?.delete(); onDismiss() } }, enabled = !busy) {
                Text("Cerrar")
            }
        }
    )
}

private fun mergeSelectedPdfs(context: Context, uris: List<Uri>): File {
    val cacheFiles = mutableListOf<File>()
    val folder = File(context.filesDir, "documents").apply { mkdirs() }
    val output = File(folder, "Unido_${timestamp()}.pdf")
    try {
        uris.forEachIndexed { index, uri ->
            cacheFiles += copyPdfToCache(context, uri, "merge_${index}_")
        }
        val merger = PDFMergerUtility()
        cacheFiles.forEach { merger.addSource(it) }
        merger.destinationFileName = output.absolutePath
        merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
        check(output.exists() && output.length() > 0L) { "El PDF combinado está vacío." }
        return output
    } catch (error: Exception) {
        output.delete()
        throw error
    } finally {
        cacheFiles.forEach { it.delete() }
    }
}

private fun splitPdf(context: Context, source: File, pagesPerFile: Int): Int {
    val folder = File(context.filesDir, "documents").apply { mkdirs() }
    val baseName = source.nameWithoutExtension
        .replace(Regex("[^A-Za-z0-9_-]"), "_")
        .take(32)
        .ifBlank { "Documento" }
    val stamp = timestamp()
    val document = PDDocument.load(source)
    val parts = mutableListOf<PDDocument>()
    val created = mutableListOf<File>()
    try {
        require(pagesPerFile in 1..document.numberOfPages) { "El número de páginas no es válido." }
        val splitter = Splitter().apply { setSplitAtPage(pagesPerFile) }
        parts += splitter.split(document)
        parts.forEachIndexed { index, part ->
            val output = File(folder, "${baseName}_${stamp}_${index + 1}.pdf")
            part.save(output)
            created += output
        }
        return created.size
    } catch (error: Exception) {
        created.forEach { it.delete() }
        throw error
    } finally {
        parts.forEach { it.close() }
        document.close()
    }
}

private fun copyPdfToCache(context: Context, uri: Uri, prefix: String): File {
    val destination = File.createTempFile(prefix, ".pdf", context.cacheDir)
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Android no pudo leer el archivo seleccionado.")
        check(destination.length() > 0L) { "El archivo seleccionado está vacío." }
        return destination
    } catch (error: Exception) {
        destination.delete()
        throw error
    }
}

private fun timestamp(): String =
    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
