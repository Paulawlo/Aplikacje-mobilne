package pl.edu.pwr.penguin.ml

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** All temporary images belong to this directory; gallery originals are never changed. */
class PhotoFiles(private val context: Context) {
    private val folder get() = File(context.cacheDir, "camera").apply { mkdirs() }
    fun create(): File = File.createTempFile("proof_", ".jpg", folder)
    fun owned(path: String?): File? = path?.let { File(it) }?.takeIf {
        it.parentFile?.canonicalFile == folder.canonicalFile && it.name.startsWith("proof_")
    }
    fun delete(path: String?) { owned(path)?.delete() }
    fun orphanPaths(except: String?): List<String> = folder.listFiles()?.filter {
        it.name.startsWith("proof_") && it.absolutePath != except
    }?.map { it.absolutePath } ?: emptyList()
    fun sweep(except: String?) { orphanPaths(except).forEach(::delete) }
    suspend fun copyFrom(uri: Uri, destination: File) = withContext(Dispatchers.IO) {
        require(owned(destination.absolutePath) != null)
        try {
            context.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input)
                destination.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        require(total <= 25L * 1024 * 1024) { "Zdjęcie jest zbyt duże." }
                        output.write(buffer, 0, read)
                    }
                }
            }
        } catch (e: Exception) { destination.delete(); throw e }
    }
}
