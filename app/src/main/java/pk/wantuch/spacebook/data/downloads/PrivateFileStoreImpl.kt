package pk.wantuch.spacebook.data.downloads

import pk.wantuch.spacebook.data.offline.SiteVault
import pk.wantuch.spacebook.domain.model.DownloadRules
import pk.wantuch.spacebook.domain.repository.PrivateFile
import pk.wantuch.spacebook.domain.repository.PrivateFileStore
import pk.wantuch.spacebook.domain.repository.PrivateKind
import java.io.File

/**
 * Papers and chapter PDFs kept inside the app: [dir]/<id>.sbv is the PDF sealed with the books' vault (data/offline/Vault.kt), [dir]/<id>.meta
 * is a small text file (title, kind, saved time, size). [temp] holds the one decrypted copy the viewer is showing. Nothing here is on shared
 * storage and nothing is exposed through a FileProvider (res/xml/file_paths.xml lists only the exports and reports folders).
 */
class PrivateFileStoreImpl(private val dir: File, private val temp: File, private val vault: SiteVault) : PrivateFileStore {

    override fun save(title: String, kind: PrivateKind, source: File): PrivateFile {
        val clean = DownloadRules.cleanTitle(title)
        val id = DownloadRules.idOf(clean, kind)
        dir.mkdirs()
        val data = File(dir, "$id.sbv")
        val tmp = File(dir, "$id.tmp")
        source.inputStream().use { src -> vault.encrypt(tmp.outputStream().buffered()).use { dst -> src.copyTo(dst, 64 * 1024) } }
        if (!tmp.renameTo(data)) { tmp.copyTo(data, overwrite = true); tmp.delete() }
        val f = PrivateFile(id, clean, kind, source.length(), System.currentTimeMillis())
        File(dir, "$id.meta").writeText(listOf(f.title, f.kind.name, f.savedAt, f.bytes).joinToString("\n"))
        return f
    }

    override fun save(title: String, kind: PrivateKind, bytes: ByteArray): PrivateFile {
        dir.mkdirs()
        val t = File(dir, "in-${System.nanoTime()}.tmp")   // not a .meta file, so never listed; the viewer's clearTemp does not touch it
        return try { t.writeBytes(bytes); save(title, kind, t) } finally { t.delete() }
    }

    override fun list(): List<PrivateFile> {
        val metas = dir.listFiles { f -> f.isFile && f.name.endsWith(".meta") } ?: return emptyList()
        return metas.mapNotNull { m ->
            val id = m.name.removeSuffix(".meta")
            if (!DownloadRules.validId(id) || !File(dir, "$id.sbv").isFile) return@mapNotNull null
            runCatching {
                val l = m.readLines()
                PrivateFile(id, l[0], PrivateKind.valueOf(l[1]), l[3].toLong(), l[2].toLong())
            }.getOrNull()
        }.let { DownloadRules.ordered(it) }
    }

    override fun delete(id: String) {
        if (!DownloadRules.validId(id)) return
        File(dir, "$id.sbv").delete(); File(dir, "$id.meta").delete()
    }

    override fun deleteAll() { dir.listFiles()?.forEach { it.delete() } }

    override fun openTemp(id: String): File? {
        if (!DownloadRules.validId(id)) return null
        val data = File(dir, "$id.sbv")
        if (!data.isFile) return null
        clearTemp(); temp.mkdirs()
        val out = File(temp, "view-$id.pdf")
        return runCatching { vault.open(data).use { s -> out.outputStream().use { s.copyTo(it, 64 * 1024) } }; out }
            .getOrElse { out.delete(); null }
    }

    override fun clearTemp() { temp.listFiles()?.forEach { it.delete() } }
}
