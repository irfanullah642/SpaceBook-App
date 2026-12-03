package pk.wantuch.spacebook.domain.repository

import java.io.File

/** What a private download is. Shown by the Downloads screen (its tabs: Papers, Books). */
enum class PrivateKind { PAPER, CHAPTER }

/** One file saved privately inside the app (never in the phone's Downloads, Files or Gallery). [bytes] is the size of the PDF itself. */
data class PrivateFile(val id: String, val title: String, val kind: PrivateKind, val bytes: Long, val savedAt: Long)

/**
 * The papers and chapter PDFs the learner downloaded to work offline. They live in the app's own storage, encrypted like the offline books
 * (data/downloads/PrivateFileStoreImpl.kt), are opened only inside the app and are never handed to another app: there is no FileProvider
 * path, no share and no export for them. Deleting the app deletes them.
 */
interface PrivateFileStore {
    /** Saves a made PDF under [title]; [source] is read and the caller deletes it. A second save with the same title replaces the first. */
    fun save(title: String, kind: PrivateKind, source: File): PrivateFile
    fun save(title: String, kind: PrivateKind, bytes: ByteArray): PrivateFile
    fun list(): List<PrivateFile>
    fun delete(id: String)
    fun deleteAll()
    /** Decrypts the file to a temporary file for the in-app viewer (PdfRenderer needs a seekable file). The viewer calls [clearTemp] when it closes. */
    fun openTemp(id: String): File?
    fun clearTemp()
}

/** The one store of the process for code Hilt does not build (the WebView bridge, PdfSave); set once by the Application. */
object PrivateDownloads {
    @Volatile var store: PrivateFileStore? = null
}
