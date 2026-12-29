package com.sotaytuvung.app.ui.screens.importdata

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sotaytuvung.app.data.parser.ColumnAutoMapper
import com.sotaytuvung.app.data.parser.DuplicatePolicy
import com.sotaytuvung.app.data.parser.ImportExecutionResult
import com.sotaytuvung.app.data.parser.ImportFileLoader
import com.sotaytuvung.app.data.parser.MappedExercisePreviewRow
import com.sotaytuvung.app.data.parser.MappedVocabPreviewRow
import com.sotaytuvung.app.data.parser.ParsedEmbeddedImage
import com.sotaytuvung.app.data.parser.ParsedImportBundle
import com.sotaytuvung.app.data.parser.ParsedSheet
import com.sotaytuvung.app.data.parser.SampleXlsxWriter
import com.sotaytuvung.app.data.parser.VocabField
import com.sotaytuvung.app.data.repository.ImportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class ImportUiState(
    val isLoadingFile: Boolean = false,
    val isImporting: Boolean = false,
    val bundle: ParsedImportBundle? = null,
    val vocabSheetName: String? = null,
    val exerciseSheetName: String? = null,
    val columnMapping: Map<VocabField, Int?> = emptyMap(),
    val manualImageAssignments: Map<String, Int> = emptyMap(), // imageId -> rowNumber1Based
    val duplicatePolicy: DuplicatePolicy = DuplicatePolicy.SKIP,
    val downloadRemoteImages: Boolean = false,
    val mappedVocabRows: List<MappedVocabPreviewRow> = emptyList(),
    val mappedExerciseRows: List<MappedExercisePreviewRow> = emptyList(),
    val unmatchedImages: List<ParsedEmbeddedImage> = emptyList(),
    val warnings: List<String> = emptyList(),
    val lastResult: ImportExecutionResult? = null,
    val errorMessage: String? = null
) {
    val vocabSheet: ParsedSheet?
        get() = bundle?.sheets?.firstOrNull { it.name == vocabSheetName }

    val deckCount: Int
        get() = mappedVocabRows.map { it.lesson.trim().lowercase(Locale.ROOT) }.distinct().size

    val matchedImageCount: Int
        get() = mappedVocabRows.count { it.matchedImageBytes != null }

    val remoteImageUrlCount: Int
        get() = mappedVocabRows.count {
            it.matchedImageBytes == null && !it.imageUrl.isNullOrBlank() &&
                (it.imageUrl.startsWith("http://") || it.imageUrl.startsWith("https://"))
        }
}

class ImportViewModel(
    private val importRepository: ImportRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    fun loadFile(context: Context, uri: Uri) {
        _uiState.update {
            it.copy(
                isLoadingFile = true,
                errorMessage = null,
                lastResult = null
            )
        }
        viewModelScope.launch {
            runCatching {
                ImportFileLoader.load(context, uri)
            }.onSuccess { bundle ->
                if (bundle.sheets.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isLoadingFile = false,
                            bundle = null,
                            errorMessage = bundle.warnings.firstOrNull()
                                ?: "Không tìm thấy sheet dữ liệu hợp lệ trong file."
                        )
                    }
                    return@onSuccess
                }

                val vocabSheet = bundle.sheets.firstOrNull {
                    it.name.equals("vocab", ignoreCase = true) ||
                        it.name.equals("vocabulary", ignoreCase = true) ||
                        it.name.contains("tu", ignoreCase = true)
                } ?: bundle.sheets.first()

                val exerciseSheet = bundle.sheets.firstOrNull {
                    it.name != vocabSheet.name && (
                        it.name.equals("exercises", ignoreCase = true) ||
                            it.name.equals("exercise", ignoreCase = true) ||
                            it.name.contains("bai tap", ignoreCase = true)
                        )
                }

                val autoMapping = ColumnAutoMapper.autoMapVocabHeaders(vocabSheet.headers)

                _uiState.update {
                    it.copy(
                        isLoadingFile = false,
                        bundle = bundle,
                        vocabSheetName = vocabSheet.name,
                        exerciseSheetName = exerciseSheet?.name,
                        columnMapping = autoMapping,
                        manualImageAssignments = emptyMap(),
                        downloadRemoteImages = false,
                        errorMessage = null
                    )
                }
                recomputePreview()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingFile = false,
                        errorMessage = "Lỗi đọc file: ${err.message ?: "Định dạng không hỗ trợ"}"
                    )
                }
            }
        }
    }

    fun selectVocabSheet(sheetName: String) {
        val bundle = _uiState.value.bundle ?: return
        val sheet = bundle.sheets.firstOrNull { it.name == sheetName } ?: return
        val newMapping = ColumnAutoMapper.autoMapVocabHeaders(sheet.headers)
        _uiState.update {
            it.copy(
                vocabSheetName = sheetName,
                columnMapping = newMapping,
                manualImageAssignments = emptyMap(),
                exerciseSheetName = if (it.exerciseSheetName == sheetName) null else it.exerciseSheetName
            )
        }
        recomputePreview()
    }

    fun selectExerciseSheet(sheetName: String?) {
        _uiState.update { it.copy(exerciseSheetName = sheetName) }
        recomputePreview()
    }

    fun updateColumnMapping(field: VocabField, colIndex: Int?) {
        _uiState.update { state ->
            val updated = state.columnMapping.toMutableMap()
            updated[field] = colIndex
            state.copy(columnMapping = updated)
        }
        recomputePreview()
    }

    fun setDuplicatePolicy(policy: DuplicatePolicy) {
        _uiState.update { it.copy(duplicatePolicy = policy) }
    }

    fun setDownloadRemoteImages(enabled: Boolean) {
        _uiState.update { it.copy(downloadRemoteImages = enabled) }
    }

    fun assignImageToRow(imageId: String, targetRowNumber: Int?) {
        _uiState.update { state ->
            val updated = state.manualImageAssignments.toMutableMap()
            if (targetRowNumber == null) {
                updated.remove(imageId)
            } else {
                updated[imageId] = targetRowNumber
            }
            state.copy(manualImageAssignments = updated)
        }
        recomputePreview()
    }

    fun clearSelection() {
        _uiState.value = ImportUiState()
    }

    fun dismissResult() {
        _uiState.update { it.copy(lastResult = null) }
    }

    private fun recomputePreview() {
        val state = _uiState.value
        val bundle = state.bundle ?: return
        val vSheet = bundle.sheets.firstOrNull { it.name == state.vocabSheetName } ?: return
        val eSheet = state.exerciseSheetName?.let { name ->
            bundle.sheets.firstOrNull { it.name == name }
        }

        val (vocabRows, vocabWarnings) = ColumnAutoMapper.buildVocabPreview(
            sheet = vSheet,
            mapping = state.columnMapping,
            defaultLesson = bundle.defaultDeckTitle,
            zipImages = bundle.zipImagesByName,
            manualImageAssignments = state.manualImageAssignments
        )

        val (exerciseRows, exerciseWarnings) = ColumnAutoMapper.buildExercisePreview(
            sheet = eSheet,
            defaultLesson = bundle.defaultDeckTitle
        )

        val validRowNumbers = vocabRows.map { it.sourceRowNumber }.toSet()
        val unmatched = vSheet.embeddedImages.filter { img ->
            val mappedRow = state.manualImageAssignments[img.id] ?: img.rowNumber1Based
            mappedRow == null || mappedRow !in validRowNumbers
        }

        val allWarnings = buildList {
            addAll(bundle.warnings.filterNot { it.contains("ảnh nhúng chưa khớp") })
            if (unmatched.isNotEmpty()) {
                add("Có ${unmatched.size} ảnh nhúng chưa khớp được dòng từ vựng — bạn có thể gắn thủ công bên dưới.")
            }
            addAll(vocabWarnings)
            addAll(exerciseWarnings)
        }

        _uiState.update {
            it.copy(
                mappedVocabRows = vocabRows,
                mappedExerciseRows = exerciseRows,
                unmatchedImages = unmatched,
                warnings = allWarnings
            )
        }
    }

    fun executeImport(projectId: Long, onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.mappedVocabRows.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Không có dòng từ vựng hợp lệ nào để nhập.") }
            return
        }
        _uiState.update { it.copy(isImporting = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                importRepository.executeImport(
                    projectId = projectId,
                    vocabRows = state.mappedVocabRows,
                    exerciseRows = state.mappedExerciseRows,
                    duplicatePolicy = state.duplicatePolicy,
                    downloadRemoteImages = state.downloadRemoteImages
                )
            }.onSuccess { result ->
                _uiState.update {
                    ImportUiState(lastResult = result)
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = "Lỗi khi nhập dữ liệu: ${err.message ?: "Không xác định"}"
                    )
                }
            }
        }
    }

    fun exportSampleTemplate(context: Context, uri: Uri, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val out = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Không mở được nơi lưu file.")
                    SampleXlsxWriter.writeSampleTemplate(out)
                }
            }
            if (result.isSuccess) {
                onComplete(true, "Đã xuất file mẫu .xlsx (2 sheet: vocab & exercises).")
            } else {
                onComplete(false, "Không thể xuất file mẫu: ${result.exceptionOrNull()?.message ?: ""}")
            }
        }
    }

    class Factory(private val importRepository: ImportRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ImportViewModel(importRepository) as T
        }
    }
}
