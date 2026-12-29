package com.sotaytuvung.app.ui.screens.importdata

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.parser.DuplicatePolicy
import com.sotaytuvung.app.data.parser.ImportExecutionResult
import com.sotaytuvung.app.data.parser.MappedVocabPreviewRow
import com.sotaytuvung.app.data.parser.ParsedEmbeddedImage
import com.sotaytuvung.app.data.parser.VocabField
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.components.PosBadge
import com.sotaytuvung.app.ui.components.SectionHeader
import com.sotaytuvung.app.ui.theme.NotebookTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportTabScreen(
    activeProject: ProjectEntity,
    viewModel: ImportViewModel,
    onImportCompleted: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val palette = NotebookTheme.palette
    var showColumnMapper by remember { mutableStateOf(false) }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.loadFile(context, uri)
        }
    }

    val createSampleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportSampleTemplate(context, uri) { _, msg ->
                onShowMessage(msg)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.barSurface)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nhập file Excel / CSV",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Đích nhập: ${activeProject.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
                if (state.bundle != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.borderSubtle),
                        modifier = Modifier.clickable { viewModel.clearSelection() }
                    ) {
                        Text(
                            text = "Chọn file khác",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Error banner
            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.srsAgainBg,
                        border = BorderStroke(1.25.dp, palette.srsAgain),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.srsAgainText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Last import result banner
            state.lastResult?.let { result ->
                item {
                    ImportResultBanner(
                        result = result,
                        onDismiss = viewModel::dismissResult
                    )
                }
            }

            // Loading state
            if (state.isLoadingFile || state.isImporting) {
                item {
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = palette.activeBg)
                            Text(
                                text = if (state.isLoadingFile) {
                                    "Đang đọc file & bóc ảnh nhúng..."
                                } else {
                                    "Đang nén WebP & lưu vào sổ tay..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            // Initial Picker View
            if (state.bundle == null && !state.isLoadingFile && !state.isImporting) {
                item {
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Chọn file để nhập từ vựng",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Hỗ trợ .xlsx (kể cả ảnh nhúng trong Excel/WPS/LibreOffice), .csv (UTF-8 / BOM) và .zip kèm thư mục images/.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            NotebookButton(
                                text = "Chọn file .xlsx / .csv / .zip",
                                leadingIcon = NotebookIcons.ImportFile,
                                onClick = {
                                    openFileLauncher.launch(arrayOf("*/*"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            NotebookSecondaryButton(
                                text = "Xuất file .xlsx mẫu (2 sheet chuẩn)",
                                leadingIcon = NotebookIcons.Book,
                                onClick = {
                                    createSampleLauncher.launch("mau_tu_vung_2_sheet.xlsx")
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    FormatGuideCard(
                        title = "1. File tối giản 2 cột (.csv / .xlsx)",
                        description = "Chỉ bắt buộc word và meaning. Tự tạo 1 bộ thẻ theo tên file nếu không có cột lesson."
                    )
                }
                item {
                    FormatGuideCard(
                        title = "2. File .xlsx chuẩn 2 sheet",
                        description = "Sheet vocab (lesson, word, meaning, pos, ipa, example, example_meaning, image_file, image_url, image_prompt, level_tag) và sheet exercises (lesson, order_no, type, question chứa ___, base_word, answer, distractors, form_hint)."
                    )
                }
                item {
                    FormatGuideCard(
                        title = "3. Ảnh nhúng & File .zip",
                        description = "Mọi ảnh nổi trong Excel (twoCellAnchor lấy tâm dọc / oneCellAnchor), ảnh Place-in-Cell (best-effort) và ảnh trong .zip đều tự nén sang WebP <= 640px để dùng offline."
                    )
                }
            }

            // Preview & Mapping View
            val bundle = state.bundle
            if (bundle != null && !state.isLoadingFile && !state.isImporting) {
                item {
                    NotebookCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = bundle.fileName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // Summary KPI row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SummaryMiniChip("Bộ thẻ", state.deckCount.toString(), palette.srsEasyBg, palette.srsEasyText, Modifier.weight(1f))
                                SummaryMiniChip("Từ vựng", state.mappedVocabRows.size.toString(), palette.srsGoodBg, palette.srsGoodText, Modifier.weight(1f))
                                SummaryMiniChip("Bài tập", state.mappedExerciseRows.size.toString(), palette.srsHardBg, palette.srsHardText, Modifier.weight(1f))
                                SummaryMiniChip("Ảnh khớp", state.matchedImageCount.toString(), palette.posBg, palette.posText, Modifier.weight(1f))
                            }

                            // Sheet selectors if workbook has multiple sheets
                            if (bundle.sheets.size > 1) {
                                HorizontalDivider(color = palette.borderSubtle)
                                Text(
                                    text = "Chọn Sheet dữ liệu",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                                SheetSelectorRow(
                                    label = "Sheet từ vựng:",
                                    options = bundle.sheets.map { it.name },
                                    selected = state.vocabSheetName,
                                    allowNone = false,
                                    onSelect = { if (it != null) viewModel.selectVocabSheet(it) }
                                )
                                SheetSelectorRow(
                                    label = "Sheet bài tập:",
                                    options = bundle.sheets.filter { it.name != state.vocabSheetName }.map { it.name },
                                    selected = state.exerciseSheetName,
                                    allowNone = true,
                                    onSelect = viewModel::selectExerciseSheet
                                )
                            }
                        }
                    }
                }

                // Warnings
                if (state.warnings.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.srsHardBg,
                            border = BorderStroke(1.dp, palette.srsHard),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Cảnh báo sau khi quét (${state.warnings.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.srsHardText
                                )
                                state.warnings.forEach { w ->
                                    Text(
                                        text = "• $w",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Column Mapping collapsible section
                item {
                    val headers = state.vocabSheet?.headers.orEmpty()
                    NotebookCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showColumnMapper = !showColumnMapper },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ghép cột thủ công (Column Mapping)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Đã tự nhận diện từ tiêu đề • Chạm để ${if (showColumnMapper) "thu gọn" else "chỉnh sửa"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = NotebookIcons.ChevronDown,
                                    contentDescription = null,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (showColumnMapper) {
                                HorizontalDivider(color = palette.borderSubtle)
                                VocabField.entries.forEach { field ->
                                    ColumnMappingRow(
                                        field = field,
                                        headers = headers,
                                        selectedColIndex = state.columnMapping[field],
                                        onSelect = { idx -> viewModel.updateColumnMapping(field, idx) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Unmatched Embedded Images manual re-assignment
                if (state.unmatchedImages.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Ảnh chưa khớp dòng (${state.unmatchedImages.size})",
                            subtitle = "Chọn từ vựng để gắn thủ công"
                        )
                    }
                    items(state.unmatchedImages, key = { it.id }) { img ->
                        UnmatchedImageCard(
                            image = img,
                            vocabRows = state.mappedVocabRows,
                            onAssignRow = { rowNo -> viewModel.assignImageToRow(img.id, rowNo) }
                        )
                    }
                }

                // Duplicate Policy & Remote URL Opt-in
                item {
                    NotebookCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Quy tắc xử lý từ trùng trong cùng bài học",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Chỉ kiểm tra trùng trong cùng 1 lesson (Deck), không chặn lặp giữa các ngày khác nhau.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DuplicatePolicy.entries.forEach { policy ->
                                    val selected = policy == state.duplicatePolicy
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) palette.activeBg else palette.paperBackground,
                                        border = BorderStroke(
                                            1.25.dp,
                                            if (selected) palette.borderPen else palette.borderSubtle
                                        ),
                                        modifier = Modifier.clickable { viewModel.setDuplicatePolicy(policy) }
                                    ) {
                                        Text(
                                            text = policy.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) palette.activeText else palette.textPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            if (state.remoteImageUrlCount > 0) {
                                HorizontalDivider(color = palette.borderSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tải ảnh từ URL (${state.remoteImageUrlCount} dòng)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Mặc định tắt để ưu tiên offline. Bật để tải và nén WebP.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Switch(
                                        checked = state.downloadRemoteImages,
                                        onCheckedChange = viewModel::setDownloadRemoteImages,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = palette.cardSurface,
                                            checkedTrackColor = palette.srsGood,
                                            uncheckedThumbColor = palette.textSecondary,
                                            uncheckedTrackColor = palette.progressTrack
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Preview table (first 10 rows)
                item {
                    val previewCount = state.mappedVocabRows.size.coerceAtMost(10)
                    SectionHeader(
                        title = "Xem trước dữ liệu ($previewCount / ${state.mappedVocabRows.size} dòng)",
                        subtitle = "Kiểm tra nhanh từ, nghĩa, bài học và ảnh đã khớp"
                    )
                }

                items(state.mappedVocabRows.take(10), key = { "prev_${it.sourceRowNumber}" }) { row ->
                    PreviewVocabRowCard(row = row)
                }

                // Confirm import button
                item {
                    NotebookButton(
                        text = "Xác nhận nhập ${state.mappedVocabRows.size} từ vào \"${activeProject.name}\"",
                        enabled = state.mappedVocabRows.isNotEmpty(),
                        onClick = {
                            viewModel.executeImport(activeProject.id) {
                                onImportCompleted()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SummaryMiniChip(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.9f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SheetSelectorRow(
    label: String,
    options: List<String>,
    selected: String?,
    allowNone: Boolean,
    onSelect: (String?) -> Unit
) {
    val palette = NotebookTheme.palette
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        Box {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.paperBackground,
                border = BorderStroke(1.dp, palette.borderPen),
                modifier = Modifier.clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = selected ?: "Không dùng",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary
                    )
                    Icon(
                        imageVector = NotebookIcons.ChevronDown,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = palette.cardSurface
            ) {
                if (allowNone) {
                    DropdownMenuItem(
                        text = { Text("Không dùng", color = palette.textSecondary) },
                        onClick = { expanded = false; onSelect(null) }
                    )
                }
                options.forEach { name ->
                    DropdownMenuItem(
                        text = { Text(name, color = palette.textPrimary) },
                        onClick = { expanded = false; onSelect(name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnMappingRow(
    field: VocabField,
    headers: List<String>,
    selectedColIndex: Int?,
    onSelect: (Int?) -> Unit
) {
    val palette = NotebookTheme.palette
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = selectedColIndex?.let { idx ->
        headers.getOrNull(idx)?.ifBlank { "Cột ${idx + 1}" }
    } ?: "— Bỏ qua —"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (field.required) "${field.label} *" else field.label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (field.required) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Box {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selectedColIndex != null) palette.posBg else palette.paperBackground,
                border = BorderStroke(1.dp, palette.borderSubtle),
                modifier = Modifier.clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedColIndex != null) palette.posText else palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = NotebookIcons.ChevronDown,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = palette.cardSurface
            ) {
                DropdownMenuItem(
                    text = { Text("— Bỏ qua —", color = palette.textSecondary) },
                    onClick = { expanded = false; onSelect(null) }
                )
                headers.forEachIndexed { idx, header ->
                    val label = header.ifBlank { "Cột ${idx + 1}" }
                    DropdownMenuItem(
                        text = { Text(label, color = palette.textPrimary) },
                        onClick = { expanded = false; onSelect(idx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UnmatchedImageCard(
    image: ParsedEmbeddedImage,
    vocabRows: List<MappedVocabPreviewRow>,
    onAssignRow: (Int?) -> Unit
) {
    val palette = NotebookTheme.palette
    var expanded by remember { mutableStateOf(false) }
    val thumb = remember(image.id) {
        runCatching { BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size) }.getOrNull()
    }

    NotebookCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.paperBackground)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb.asImageBitmap(),
                        contentDescription = image.sourceName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = image.sourceName,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Chưa khớp dòng tự động",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            Box {
                NotebookSecondaryButton(
                    text = "Gắn dòng",
                    onClick = { expanded = true }
                )
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    containerColor = palette.cardSurface
                ) {
                    vocabRows.take(50).forEach { row ->
                        DropdownMenuItem(
                            text = { Text("Dòng ${row.sourceRowNumber}: ${row.word}", color = palette.textPrimary) },
                            onClick = { expanded = false; onAssignRow(row.sourceRowNumber) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewVocabRowCard(row: MappedVocabPreviewRow) {
    val palette = NotebookTheme.palette
    val thumb = remember(row.sourceRowNumber, row.matchedImageLabel) {
        row.matchedImageBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }
    }

    NotebookCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        shadowOffsetY = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = row.word,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = row.word,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!row.pos.isNullOrBlank()) PosBadge(label = row.pos)
                }
                Text(
                    text = row.meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("Dòng ${row.sourceRowNumber} • ${row.lesson}")
                        if (!row.phonetic.isNullOrBlank()) append(" • ${row.phonetic}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ImportResultBanner(
    result: ImportExecutionResult,
    onDismiss: () -> Unit
) {
    val palette = NotebookTheme.palette
    NotebookCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = palette.srsGoodBg,
        borderColor = palette.srsGood,
        shadowOffsetY = 2.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nhập dữ liệu thành công!",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.srsGoodText
                )
                Text(
                    text = "Đóng",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.srsGoodText,
                    modifier = Modifier.clickable(onClick = onDismiss)
                )
            }
            Text(
                text = buildString {
                    append("• Bộ thẻ mới: ${result.decksCreated}\n")
                    append("• Thêm mới: ${result.cardsInserted} từ")
                    if (result.cardsUpdated > 0) append(" • Ghi đè: ${result.cardsUpdated}")
                    if (result.cardsMerged > 0) append(" • Gộp nghĩa: ${result.cardsMerged}")
                    if (result.cardsSkipped > 0) append(" • Bỏ qua trùng: ${result.cardsSkipped}")
                    if (result.exercisesInserted > 0) append("\n• Bài tập: ${result.exercisesInserted} câu")
                    if (result.imagesSaved > 0) append("\n• Ảnh WebP đã lưu: ${result.imagesSaved}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
            if (result.warnings.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                result.warnings.take(5).forEach { w ->
                    Text(
                        text = "! $w",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.srsHardText
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatGuideCard(
    title: String,
    description: String
) {
    val palette = NotebookTheme.palette
    NotebookCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
    }
}
