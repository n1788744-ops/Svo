package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NotebookRepository
import com.example.data.PhotoStorage
import com.example.model.ChecklistEntry
import com.example.model.NotebookCover
import com.example.model.NotebookPage
import com.example.model.PageFilter
import com.example.model.PageKind
import com.example.model.PageTheme
import com.example.model.SnowIntensity
import com.example.model.UiState
import com.example.model.encodeChecklistEntry
import com.example.pdf.PdfExporter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface PdfExportState {
    data object Idle : PdfExportState
    data object Generating : PdfExportState
    data class Ready(val file: File, val pageCount: Int) : PdfExportState
    data class Error(val message: String) : PdfExportState
}

enum class MainTab(val labelRu: String) {
    OVERVIEW("Листки"),
    BOOK("Блокнот"),
}

class NotebookViewModel(
    private val repository: NotebookRepository,
    private val currentUserId: String,
    val photoStorage: PhotoStorage,
) : ViewModel() {

    val pagesState: StateFlow<UiState<List<NotebookPage>>> = repository.observePages(currentUserId)
        .map<List<NotebookPage>, UiState<List<NotebookPage>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.localizedMessage ?: "Не удалось загрузить листки блокнота"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    val coverState: StateFlow<NotebookCover> = repository.observeCover(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(NotebookCover())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = NotebookCover(),
        )

    private val _selectedTab = MutableStateFlow(MainTab.OVERVIEW)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _activeFilter = MutableStateFlow(PageFilter.ALL)
    val activeFilter: StateFlow<PageFilter> = _activeFilter.asStateFlow()

    private val _snowIntensity = MutableStateFlow(SnowIntensity.GENTLE)
    val snowIntensity: StateFlow<SnowIntensity> = _snowIntensity.asStateFlow()

    private val _selectedPageId = MutableStateFlow<String?>(null)
    val selectedPageId: StateFlow<String?> = _selectedPageId.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _pdfExportState = MutableStateFlow<PdfExportState>(PdfExportState.Idle)
    val pdfExportState: StateFlow<PdfExportState> = _pdfExportState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val result = repository.seedDefaultsIfEmpty(currentUserId)
            if (result.isFailure) {
                _snackbarEvents.tryEmit("Проверьте подключение для загрузки праздничных шаблонов")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun openPage(pageId: String) {
        _selectedPageId.value = pageId
        _selectedTab.value = MainTab.BOOK
    }

    fun setFilter(filter: PageFilter) {
        _activeFilter.value = filter
    }

    fun cycleSnowIntensity() {
        val next = _snowIntensity.value.next()
        _snowIntensity.value = next
        _snackbarEvents.tryEmit("Анимация: ${next.labelRu}")
    }

    fun createNewSheet(
        title: String,
        subtitle: String,
        theme: PageTheme,
        kind: PageKind,
        dateLabel: String,
        currentCount: Int,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createPage(
                userId = currentUserId,
                title = title,
                subtitle = subtitle,
                theme = theme,
                kind = kind,
                orderIndex = currentCount.toLong(),
                dateLabel = dateLabel,
            )
            _isSaving.value = false
            result.onSuccess { docId ->
                _selectedPageId.value = docId
                _selectedTab.value = MainTab.BOOK
                _snackbarEvents.tryEmit("Добавлен новый праздничный листок ✨")
            }.onFailure {
                _snackbarEvents.tryEmit("Не удалось создать листок. Попробуйте ещё раз.")
            }
        }
    }

    fun savePage(page: NotebookPage, silent: Boolean = true) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updatePage(currentUserId, page)
            _isSaving.value = false
            result.onSuccess {
                if (!silent) {
                    _snackbarEvents.tryEmit("Изменения сохранены")
                }
            }.onFailure {
                _snackbarEvents.tryEmit("Ошибка сохранения в облаке")
            }
        }
    }

    fun toggleFavorite(page: NotebookPage) {
        savePage(page.copy(favorite = !page.favorite), silent = true)
    }

    fun changeTheme(page: NotebookPage, theme: PageTheme) {
        savePage(page.copy(theme = theme.id), silent = true)
    }

    fun toggleChecklistItem(page: NotebookPage, index: Int) {
        val entries = page.decodedItems().toMutableList()
        if (index !in entries.indices) return
        val current = entries[index]
        entries[index] = current.copy(checked = !current.checked)
        savePage(
            page.copy(items = entries.map { encodeChecklistEntry(it.checked, it.text) }),
            silent = true,
        )
    }

    fun addChecklistItem(page: NotebookPage, text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        if (page.items.size >= 60) {
            _snackbarEvents.tryEmit("Достигнут лимит пунктов на одном листке (60)")
            return
        }
        val updated = page.items + encodeChecklistEntry(false, trimmed)
        savePage(page.copy(items = updated), silent = true)
    }

    fun removeChecklistItem(page: NotebookPage, index: Int) {
        val updated = page.items.toMutableList()
        if (index !in updated.indices) return
        updated.removeAt(index)
        savePage(page.copy(items = updated), silent = true)
    }

    fun attachPhoto(page: NotebookPage, uri: Uri) {
        if (page.photoFiles.size >= 8) {
            _snackbarEvents.tryEmit("На одном листке можно разместить до 8 фото")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val imported = photoStorage.importPhoto(uri)
            imported.onSuccess { fileName ->
                val updatedFiles = page.photoFiles + fileName
                val updatedCaptions = page.photoCaptions + ""
                val res = repository.updatePage(
                    currentUserId,
                    page.copy(photoFiles = updatedFiles, photoCaptions = updatedCaptions),
                )
                if (res.isSuccess) {
                    _snackbarEvents.tryEmit("Фото добавлено на листок ❄")
                } else {
                    photoStorage.deletePhoto(fileName)
                    _snackbarEvents.tryEmit("Не удалось сохранить фото на листке")
                }
            }.onFailure {
                _snackbarEvents.tryEmit("Не удалось импортировать выбранное фото")
            }
            _isSaving.value = false
        }
    }

    fun updatePhotoCaption(page: NotebookPage, index: Int, caption: String) {
        if (index !in page.photoFiles.indices) return
        val captions = page.photoCaptions.toMutableList()
        while (captions.size < page.photoFiles.size) captions.add("")
        captions[index] = caption.trim().take(200)
        savePage(page.copy(photoCaptions = captions), silent = false)
    }

    fun removePhoto(page: NotebookPage, index: Int) {
        if (index !in page.photoFiles.indices) return
        val fileName = page.photoFiles[index]
        val files = page.photoFiles.toMutableList().also { it.removeAt(index) }
        val captions = page.photoCaptions.toMutableList().also {
            if (index < it.size) it.removeAt(index)
        }
        photoStorage.deletePhoto(fileName)
        savePage(page.copy(photoFiles = files, photoCaptions = captions), silent = false)
    }

    fun deletePage(page: NotebookPage) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deletePage(currentUserId, page.id)
            _isSaving.value = false
            res.onSuccess {
                page.photoFiles.forEach { photoStorage.deletePhoto(it) }
                if (_selectedPageId.value == page.id) {
                    _selectedPageId.value = null
                }
                _snackbarEvents.tryEmit("Листок удалён")
            }.onFailure {
                _snackbarEvents.tryEmit("Не удалось удалить листок")
            }
        }
    }

    fun updateCover(title: String, subtitle: String, yearLabel: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveCover(currentUserId, title, subtitle, yearLabel)
            _isSaving.value = false
            res.onSuccess {
                _snackbarEvents.tryEmit("Обложка обновлена ✨")
            }.onFailure {
                _snackbarEvents.tryEmit("Не удалось сохранить обложку")
            }
        }
    }

    fun exportPdf(
        context: Context,
        pages: List<NotebookPage>,
        includeCover: Boolean,
    ) {
        if (pages.isEmpty()) {
            _pdfExportState.value = PdfExportState.Error("Нет листков для экспорта")
            return
        }
        viewModelScope.launch {
            _pdfExportState.value = PdfExportState.Generating
            val res = PdfExporter.exportToPdf(
                context = context,
                cover = coverState.value,
                pages = pages,
                photoStorage = photoStorage,
                includeCover = includeCover,
            )
            res.onSuccess { file ->
                _pdfExportState.value = PdfExportState.Ready(
                    file = file,
                    pageCount = pages.size + if (includeCover) 1 else 0,
                )
            }.onFailure { err ->
                _pdfExportState.value = PdfExportState.Error(
                    err.localizedMessage ?: "Не удалось сформировать PDF",
                )
            }
        }
    }

    fun resetPdfExportState() {
        _pdfExportState.value = PdfExportState.Idle
    }

    fun filterPages(pages: List<NotebookPage>, filter: PageFilter): List<NotebookPage> = when (filter) {
        PageFilter.ALL -> pages
        PageFilter.FAVORITES -> pages.filter { it.favorite }
        PageFilter.CHECKLISTS -> pages.filter { it.resolvedKind() == PageKind.CHECKLIST || it.items.isNotEmpty() }
        PageFilter.PHOTOS -> pages.filter { it.resolvedKind() == PageKind.PHOTOS || it.photoFiles.isNotEmpty() }
        PageFilter.LETTERS -> pages.filter { it.resolvedKind() == PageKind.LETTER }
    }
}
