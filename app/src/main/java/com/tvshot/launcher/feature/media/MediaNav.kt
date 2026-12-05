package com.tvshot.launcher.feature.media

import com.tvshot.launcher.core.data.media.parentWithinRoot

/**
 * Позиція в браузері: [sourceId] = `null` означає рівень «Накопичувачі». [focusPath] — папка,
 * з якої щойно піднялися (на неї повертається фокус).
 */
data class MediaNavState(
    val sourceId: String? = null,
    val path: String? = null,
    val focusPath: String? = null,
)

data class MediaBackResult(val state: MediaNavState, val leave: Boolean)

/** Чиста логіка переходів: папка → батьківська → накопичувачі → вихід з Медіа. */
object MediaNav {
    fun openSource(id: String, rootPath: String) = MediaNavState(id, rootPath)

    fun openFolder(state: MediaNavState, path: String) = state.copy(path = path, focusPath = null)

    fun back(state: MediaNavState, rootPath: String?): MediaBackResult {
        val id = state.sourceId ?: return MediaBackResult(state, leave = true)
        val path = state.path
        val parent = if (path != null && rootPath != null) parentWithinRoot(rootPath, path) else null
        return if (parent != null) {
            MediaBackResult(MediaNavState(id, parent, focusPath = path), leave = false)
        } else {
            MediaBackResult(MediaNavState(), leave = false)
        }
    }

    /** Якщо накопичувач зник (відмонтовано), повертає на рівень «Накопичувачі». */
    fun reconcile(state: MediaNavState, availableIds: Set<String>): MediaNavState =
        if (state.sourceId != null && state.sourceId !in availableIds) MediaNavState() else state
}
