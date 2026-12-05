package com.tvshot.launcher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.media.parentWithinRoot
import com.tvshot.launcher.core.system.storage.VolumeKind
import com.tvshot.launcher.feature.idle.IdleSettingsState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Налаштування заставки (LN-12.4) і вибір папки з фото (LN-12.7). Запис не блокує UI. */
class IdleSettingsViewModel(private val graph: AppGraph) : ViewModel() {
    private val store = graph.idleSettings

    val settings: StateFlow<IdleSettingsState> = store.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IdleSettingsState())

    fun update(transform: (IdleSettingsState) -> IdleSettingsState) {
        viewModelScope.launch { store.update(transform) }
    }

    // -- вибір папки --------------------------------------------------------------------------

    private val _picker = MutableStateFlow<FolderPickerState?>(null)

    /** `null` = вибір папки закрито. */
    val picker: StateFlow<FolderPickerState?> = _picker

    private var rootPath: String? = null
    private var pickerJob: Job? = null

    fun openPicker() {
        rootPath = null
        showVolumes()
    }

    fun openFolder(path: String) {
        if (rootPath == null) rootPath = path
        showFolder(path)
    }

    /** Back: вгору, на «Накопичувачі», далі закриття. Повертає `true`, якщо вибір папки був відкритий. */
    fun pickerBack(): Boolean {
        val current = _picker.value ?: return false
        val path = current.currentPath
        val root = rootPath
        when {
            path == null -> _picker.value = null
            root == null -> showVolumes()
            else -> {
                val parent = parentWithinRoot(root, path)
                if (parent == null) {
                    rootPath = null
                    showVolumes()
                } else {
                    showFolder(parent)
                }
            }
        }
        return true
    }

    fun choosePickedFolder() {
        val path = _picker.value?.currentPath ?: return
        _picker.value = null
        update { it.copy(photoFolder = path) }
    }

    /** Перечитати поточний каталог (наприклад, після видачі дозволу). */
    fun reloadPicker() {
        val p = _picker.value ?: return
        val path = p.currentPath
        if (path == null) showVolumes() else showFolder(path)
    }

    private fun showVolumes() {
        pickerJob?.cancel()
        _picker.value = FolderPickerState(loading = true)
        pickerJob = viewModelScope.launch {
            val rows = withContext(Dispatchers.IO) {
                graph.storageMonitor.snapshot().map {
                    FolderRow(it.label ?: it.id, if (it.kind == VolumeKind.Sd) "SD-картка" else "USB", it.root.path)
                }
            }
            _picker.value = FolderPickerState(rows = rows)
        }
    }

    private fun showFolder(path: String) {
        pickerJob?.cancel()
        _picker.value = FolderPickerState(currentPath = path, loading = true)
        pickerJob = viewModelScope.launch {
            val rows = graph.mediaBrowser.list(File(path))
                .filter { it.isDirectory }
                .sortedBy { it.name.lowercase() }
                .map { FolderRow(it.name, "", it.path) }
            _picker.value = FolderPickerState(currentPath = path, rows = rows)
        }
    }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { IdleSettingsViewModel(graph) }
        }
    }
}
