package com.tvshot.launcher.core.data.backup

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Файл копії, знайдений на накопичувачі: [uri] (SAF) або [path] (звичайний файл, лише читання). */
data class BackupFileRef(
    val id: String,
    val name: String,
    val modifiedMillis: Long,
    val uri: String? = null,
    val path: String? = null,
)

sealed interface ExportResult {
    /** [where] = підпис папки для користувача, [name] = ім'я файлу. */
    data class Saved(val where: UiText, val name: String) : ExportResult
    data class Failed(val reason: UiText) : ExportResult
}

/**
 * Резервна копія в DataStore й на накопичувачі (LN-16). Усе блокуюче виконується на IO.
 * Запис на USB іде лише через SAF (дозвіл на дерево користувач дає один раз, CLAUDE.md §7);
 * читання знімних томів без SAF.
 */
class BackupRepository(
    context: Context,
    private val dataStore: DataStore<Preferences>,
    private val appVersion: String,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) {
    private val appContext = context.applicationContext
    private val resolver: ContentResolver get() = appContext.contentResolver
    private val treeKey = stringPreferencesKey("backup_tree_uri")

    /** Папка для експорту, яку користувач уже вибрав і яка ще має дозвіл на запис. */
    val tree: Flow<String?> = dataStore.data.map { p -> p[treeKey]?.takeIf(::hasWritePermission) }

    suspend fun saveTree(uri: Uri) = withContext(Dispatchers.IO) {
        resolver.takePersistableUriPermission(
            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        dataStore.edit { it[treeKey] = uri.toString() }
    }

    suspend fun snapshot(): BackupDocument = BackupMerge.fromPreferences(
        dataStore.data.first(), appVersion, now().withNano(0).toString(),
    )

    /** Застосовує копію одним `edit` (атомарно). */
    suspend fun apply(doc: BackupDocument) {
        dataStore.edit { BackupMerge.apply(it, doc) }
    }

    /** Записує копію в [tree] (SAF) або, якщо `null`, у `Download`. */
    suspend fun export(tree: String?): ExportResult = withContext(Dispatchers.IO) {
        try {
            val at = now()
            val name = backupFileName(at)
            val text = BackupCodec.encode(BackupMerge.fromPreferences(dataStore.data.first(), appVersion, at.withNano(0).toString()))
            if (tree != null) {
                val treeUri = tree.toUri()
                val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri))
                val created = DocumentsContract.createDocument(resolver, parent, "application/json", name)
                    ?: return@withContext ExportResult.Failed(UiText.res(R.string.core_backup_err_create))
                resolver.openOutputStream(created, "w")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    ?: return@withContext ExportResult.Failed(UiText.res(R.string.core_backup_err_open))
                ExportResult.Saved(treeLabel(DocumentsContract.getTreeDocumentId(treeUri)), name)
            } else {
                val dir = downloadDir()
                    ?: return@withContext ExportResult.Failed(UiText.res(R.string.core_backup_err_no_folder))
                File(dir, name).writeText(text, Charsets.UTF_8)
                ExportResult.Saved(UiText.Raw("Download"), name)
            }
        } catch (e: Exception) {
            ExportResult.Failed(UiText.res(R.string.core_backup_err_save, e.message ?: e.javaClass.simpleName))
        }
    }

    /** Копії з вибраної папки, знімних томів ([volumeRoots]) і `Download`; нові спочатку. */
    suspend fun list(tree: String?, volumeRoots: List<File>): List<BackupFileRef> = withContext(Dispatchers.IO) {
        val fromTree = if (tree != null) runCatching { listTree(tree.toUri()) }.getOrDefault(emptyList()) else emptyList()
        val fromFiles = mutableListOf<BackupFileRef>()
        val dirs = volumeRoots + listOfNotNull(downloadDir(), publicDownload())
        for (dir in dirs) {
            val files = runCatching { dir.listFiles() }.getOrNull() ?: continue
            for (f in files) {
                if (f.isFile && isBackupFileName(f.name)) {
                    fromFiles += BackupFileRef("file:" + f.absolutePath, f.name, f.lastModified(), path = f.absolutePath)
                }
            }
        }
        mergeBackupRefs(fromTree, fromFiles, MAX_FILES)
    }

    suspend fun read(ref: BackupFileRef): BackupParseResult = withContext(Dispatchers.IO) {
        try {
            val bytes = (ref.uri?.let { resolver.openInputStream(it.toUri()) } ?: File(ref.path.orEmpty()).inputStream())
                .use { it.readNBytesCompat(MAX_BYTES + 1) }
            if (bytes.size > MAX_BYTES) BackupParseResult.Invalid
            else BackupCodec.decode(bytes.toString(Charsets.UTF_8))
        } catch (e: Exception) {
            BackupParseResult.Invalid
        }
    }

    private fun listTree(tree: Uri): List<BackupFileRef> {
        val docId = DocumentsContract.getTreeDocumentId(tree)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
        val cols = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val out = mutableListOf<BackupFileRef>()
        resolver.query(children, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(1) ?: continue
                if (!isBackupFileName(name)) continue
                val uri = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)).toString()
                out += BackupFileRef(uri, name, c.getLong(2), uri = uri)
            }
        }
        return out
    }

    private fun hasWritePermission(uri: String): Boolean =
        resolver.persistedUriPermissions.any { it.isWritePermission && it.uri.toString() == uri }

    private fun publicDownload(): File? =
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)

    /** Публічний `Download`, якщо туди можна писати; інакше `Download` власної папки застосунку (без дозволів). */
    private fun downloadDir(): File? {
        publicDownload()?.takeIf { (it.isDirectory || it.mkdirs()) && it.canWrite() }?.let { return it }
        return appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)?.also { it.mkdirs() }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val buf = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(8 * 1024)
        while (buf.size() < limit) {
            val n = read(chunk, 0, minOf(chunk.size, limit - buf.size()))
            if (n < 0) break
            buf.write(chunk, 0, n)
        }
        return buf.toByteArray()
    }

    private companion object {
        const val MAX_FILES = 10
        const val MAX_BYTES = 1_000_000
    }
}
