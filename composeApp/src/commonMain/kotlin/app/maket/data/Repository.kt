package app.maket.data

import app.maket.model.Document
import app.maket.model.DocumentMeta
import app.maket.platform.appDataDir
import app.maket.platform.deleteFile
import app.maket.platform.ioDispatcher
import app.maket.platform.listFileNames
import app.maket.platform.readTextFile
import app.maket.platform.writeTextFile
import app.maket.ui.theme.ThemeMode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val snapToPixels: Boolean = true,
    val smartGuides: Boolean = true,
    val showHints: Boolean = true,
    val showFrameNames: Boolean = true,
    val language: app.maket.ui.AppLanguage = app.maket.ui.AppLanguage.EN,
    val haptics: Boolean = true,
    val seeded: Boolean = false,
    val uiScale: Float = 0.92f,
    /** The update version whose banner on the home screen was closed. */
    val dismissedUpdate: String = "",
)

object Repository {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        coerceInputValues = true
    }

    private val docsDir get() = appDataDir() + "/docs"
    private val settingsPath get() = appDataDir() + "/settings.json"
    private fun docPath(id: String) = "$docsDir/$id.json"
    private fun metaPath(id: String) = "$docsDir/$id.meta"

    suspend fun listDocuments(): List<DocumentMeta> = withContext(ioDispatcher) {
        listFileNames(docsDir)
            .filter { it.endsWith(".meta") }
            .mapNotNull { name ->
                readTextFile("$docsDir/$name")?.let {
                    runCatching { json.decodeFromString(DocumentMeta.serializer(), it) }.getOrNull()
                }
            }
            .sortedByDescending { it.updatedAt }
    }

    suspend fun load(id: String): Document? = withContext(ioDispatcher) {
        readTextFile(docPath(id))?.let { runCatching { json.decodeFromString(Document.serializer(), it) }.getOrNull() }
    }

    private val writeLock = Mutex()

    suspend fun save(doc: Document) = withContext(ioDispatcher) {
        val clean = doc.pruned()
        writeLock.withLock {
            writeTextFile(docPath(clean.id), json.encodeToString(Document.serializer(), clean))
            writeTextFile(metaPath(clean.id), json.encodeToString(DocumentMeta.serializer(), DocumentMeta(clean.id, clean.name, clean.updatedAt)))
        }
    }

    suspend fun delete(id: String) = withContext(ioDispatcher) {
        deleteFile(docPath(id))
        deleteFile(metaPath(id))
    }

    fun loadSettings(): AppSettings =
        readTextFile(settingsPath)?.let { runCatching { json.decodeFromString(AppSettings.serializer(), it) }.getOrNull() }
            ?: AppSettings()

    suspend fun saveSettings(s: AppSettings) = withContext(ioDispatcher) {
        writeTextFile(settingsPath, json.encodeToString(AppSettings.serializer(), s))
    }
}

/** Drops embedded images no longer used by any node. */
fun Document.pruned(): Document {
    if (images.isEmpty()) return this
    val used = (pages.flatMap { p -> p.nodes.mapNotNull { it.imageId } } + components.flatMap { c -> c.nodes.mapNotNull { it.imageId } }).toSet()
    return if (images.keys.all { it in used }) this else copy(images = images.filterKeys { it in used })
}

/** Holds the document being edited so it can be flushed when the app goes to background / closes. */
object AppLifecycle {
    var pending: Document? = null

    suspend fun flush() {
        val d = pending ?: return
        pending = null
        Repository.save(d)
    }
}
