package com.sotaytuvung.app.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sotaytuvung.app.data.backup.BackupManager
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.StudySettingsEntity
import com.sotaytuvung.app.data.prefs.AiImageConfig
import com.sotaytuvung.app.data.prefs.AppUserPrefs
import com.sotaytuvung.app.data.prefs.SecureAiPrefs
import com.sotaytuvung.app.notification.NotificationHelper
import com.sotaytuvung.app.notification.ReminderScheduler
import com.sotaytuvung.app.ui.components.NotebookButton
import com.sotaytuvung.app.ui.components.NotebookCard
import com.sotaytuvung.app.ui.components.NotebookIcons
import com.sotaytuvung.app.ui.components.NotebookSecondaryButton
import com.sotaytuvung.app.ui.screens.home.CreateProjectDialog
import com.sotaytuvung.app.ui.theme.NotebookTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsTabScreen(
    activeProject: ProjectEntity,
    projects: List<ProjectEntity>,
    prefs: AppUserPrefs,
    studySettings: StudySettingsEntity?,
    secureAiPrefs: SecureAiPrefs,
    backupManager: BackupManager,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectTtsRate: (Float) -> Unit,
    onToggleAutoRead: (Boolean) -> Unit,
    onUpdateReminder: (Boolean, Int, Int) -> Unit,
    onUpdateEveningReminder: (Boolean, Int, Int) -> Unit,
    onCreateProject: (name: String, targetLang: String, ttsCode: String, levelSystem: String?, onResult: (String?) -> Unit) -> Unit,
    onDataRestored: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = NotebookTheme.palette

    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var aiConfig by remember { mutableStateOf(secureAiPrefs.load()) }
    var isBusy by remember { mutableStateOf(false) }

    val speedOptions = listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x")
    val dailyTimeOptions = listOf(7 to 0, 12 to 30, 20 to 0, 21 to 0, 22 to 0)
    val eveningTimeOptions = listOf(20 to 30, 21 to 30, 22 to 30)

    val reminderEnabled = studySettings?.reminderEnabled ?: true
    val reminderHour = studySettings?.reminderHour ?: 20
    val reminderMinute = studySettings?.reminderMinute ?: 0
    val eveningEnabled = studySettings?.eveningReviewEnabled ?: true
    val eveningHour = studySettings?.eveningHour ?: 21
    val eveningMinute = studySettings?.eveningMinute ?: 30

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationHelper.sendTestNotification(context, activeProject.id, activeProject.name)
            onShowMessage("Đã cấp quyền và gửi thông báo thử!")
        } else {
            onShowMessage("Chưa được cấp quyền thông báo. Bạn có thể bật trong Cài đặt hệ thống.")
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val res = backupManager.exportBackup(context, uri)
                isBusy = false
                res.onSuccess { s ->
                    onShowMessage("Đã sao lưu ${s.projectCount} Project, ${s.deckCount} bộ thẻ, ${s.cardCount} từ và ${s.imageCount} ảnh.")
                }.onFailure { err ->
                    onShowMessage("Lỗi sao lưu: ${err.message ?: ""}")
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) pendingRestoreUri = uri
    }

    Column(modifier = Modifier.fillMaxSize()) {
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cài đặt",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Giao diện, giọng đọc, nhắc học, AI và sao lưu",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Appearance
            item {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = NotebookIcons.Moon,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Chế độ tối dịu mắt",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Soft Dark Mode bảo vệ mắt ban đêm",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Switch(
                            checked = prefs.darkMode,
                            onCheckedChange = onToggleDarkMode,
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

            // TTS Settings
            item {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = NotebookIcons.Volume,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Phát âm (TextToSpeech)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Mã giọng Project hiện tại: ${activeProject.ttsCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            speedOptions.forEach { (rate, label) ->
                                val selected = kotlin.math.abs(prefs.ttsRate - rate) < 0.05f
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectTtsRate(rate) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.activeBg else palette.paperBackground,
                                    border = BorderStroke(
                                        1.25.dp,
                                        if (selected) palette.borderPen else palette.borderSubtle
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) palette.activeText else palette.textPrimary,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = palette.borderSubtle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tự động đọc khi lật thẻ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Áp dụng trong màn học Flashcard",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = prefs.autoReadOnFlip,
                                onCheckedChange = onToggleAutoRead,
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

            // Notifications (AlarmManager + BootReceiver + Deep link)
            item {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = NotebookIcons.Bell,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Nhắc ôn hằng ngày",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = String.format(Locale.US, "Giờ nhắc: %02d:%02d", reminderHour, reminderMinute),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateReminder(enabled, reminderHour, reminderMinute)
                                    if (enabled) {
                                        ReminderScheduler.scheduleDailyReminder(context, activeProject.id, reminderHour, reminderMinute)
                                        onShowMessage("Đã đặt lịch nhắc ôn hằng ngày.")
                                    } else {
                                        ReminderScheduler.cancelDailyReminder(context, activeProject.id)
                                        onShowMessage("Đã tắt nhắc ôn hằng ngày.")
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.cardSurface,
                                    checkedTrackColor = palette.srsGood,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.progressTrack
                                )
                            )
                        }

                        if (reminderEnabled) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dailyTimeOptions.forEach { (h, m) ->
                                    val selected = h == reminderHour && m == reminderMinute
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) palette.activeBg else palette.paperBackground,
                                        border = BorderStroke(1.dp, if (selected) palette.borderPen else palette.borderSubtle),
                                        modifier = Modifier.clickable {
                                            onUpdateReminder(true, h, m)
                                            ReminderScheduler.scheduleDailyReminder(context, activeProject.id, h, m)
                                            onShowMessage(String.format(Locale.US, "Đã đổi giờ nhắc sang %02d:%02d.", h, m))
                                        }
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", h, m),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) palette.activeText else palette.textPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = palette.borderSubtle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nhắc ôn ngắt quãng buổi tối",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = String.format(Locale.US, "Chỉ báo nếu còn thẻ khó/đến hạn (%02d:%02d)", eveningHour, eveningMinute),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = eveningEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateEveningReminder(enabled, eveningHour, eveningMinute)
                                    if (enabled) {
                                        ReminderScheduler.scheduleEveningNudge(context, activeProject.id, eveningHour, eveningMinute)
                                    } else {
                                        ReminderScheduler.cancelEveningNudge(context, activeProject.id)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.cardSurface,
                                    checkedTrackColor = palette.srsGood,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.progressTrack
                                )
                            )
                        }

                        if (eveningEnabled) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                eveningTimeOptions.forEach { (h, m) ->
                                    val selected = h == eveningHour && m == eveningMinute
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) palette.activeBg else palette.paperBackground,
                                        border = BorderStroke(1.dp, if (selected) palette.borderPen else palette.borderSubtle),
                                        modifier = Modifier.clickable {
                                            onUpdateEveningReminder(true, h, m)
                                            ReminderScheduler.scheduleEveningNudge(context, activeProject.id, h, m)
                                        }
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", h, m),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) palette.activeText else palette.textPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NotebookSecondaryButton(
                                text = "Gửi thông báo thử",
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        NotificationHelper.sendTestNotification(context, activeProject.id, activeProject.name)
                                        onShowMessage("Đã gửi thông báo thử!")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                !ReminderScheduler.canScheduleExactAlarms(context)
                            ) {
                                NotebookButton(
                                    text = "Cấp quyền giờ chính xác",
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                            context.startActivity(intent)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            text = "Lưu ý pin (Xiaomi / Oppo / Samsung / Vivo): nếu hệ thống đóng băng app, hãy bật \"Không hạn chế pin\" và \"Tự khởi chạy\" cho Sổ Tay Từ Vựng.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Optional AI Image Generation Config (Android Keystore)
            item {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tạo ảnh minh họa AI (tùy chọn)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (aiConfig.isConfigured) {
                                        "Đã cấu hình • API Key mã hóa bằng Android Keystore"
                                    } else {
                                        "Chưa cấu hình (app vẫn chạy 100% offline)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (aiConfig.isConfigured) palette.srsGoodText else palette.textSecondary
                                )
                            }
                        }
                        NotebookSecondaryButton(
                            text = if (aiConfig.isConfigured) "Sửa cấu hình AI" else "Cấu hình Endpoint & API Key",
                            onClick = { showAiDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Backup & Restore ZIP + Image Cache Cleanup
            item {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Sao lưu & Khôi phục (.zip)",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Xuất toàn bộ 8 bảng dữ liệu (backup.json) kèm thư mục images/ WebP cục bộ.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NotebookButton(
                                text = "Xuất Backup",
                                enabled = !isBusy,
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportBackupLauncher.launch("sotay_backup_$stamp.zip")
                                },
                                modifier = Modifier.weight(1f)
                            )
                            NotebookSecondaryButton(
                                text = "Khôi phục",
                                enabled = !isBusy,
                                onClick = {
                                    restoreBackupLauncher.launch(arrayOf("application/zip", "*/*"))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        NotebookSecondaryButton(
                            text = "Xóa cache ảnh không còn sử dụng",
                            leadingIcon = NotebookIcons.Trash,
                            enabled = !isBusy,
                            onClick = {
                                isBusy = true
                                scope.launch {
                                    val res = backupManager.cleanupUnusedImages()
                                    isBusy = false
                                    val kb = res.bytesFreed / 1024L
                                    onShowMessage(
                                        if (res.filesDeleted == 0) "Không có file ảnh thừa nào cần xóa."
                                        else "Đã xóa ${res.filesDeleted} ảnh thừa (~${kb} KB)."
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Projects management
            item {
                NotebookCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = NotebookIcons.Globe,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Quản lý Project (${projects.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Học song song nhiều ngôn ngữ hoàn toàn độc lập",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        projects.forEach { proj ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = proj.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = proj.ttsCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                        }

                        NotebookSecondaryButton(
                            text = "Tạo Project mới",
                            leadingIcon = NotebookIcons.Plus,
                            onClick = { showCreateProjectDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCreateProjectDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateProjectDialog = false },
            onCreate = onCreateProject
        )
    }

    if (showAiDialog) {
        AiConfigDialog(
            initial = aiConfig,
            onDismiss = { showAiDialog = false },
            onSave = { updated ->
                secureAiPrefs.save(updated)
                aiConfig = updated
                showAiDialog = false
                onShowMessage("Đã lưu cấu hình AI an toàn (Android Keystore).")
            }
        )
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            containerColor = palette.cardSurface,
            title = { Text("Khôi phục từ file Backup?", color = palette.textPrimary) },
            text = {
                Text(
                    "Thao tác này sẽ ghi đè dữ liệu hiện tại bằng nội dung trong file backup .zip. Bạn nên xuất bản sao lưu mới trước khi tiếp tục.",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        isBusy = true
                        scope.launch {
                            val res = backupManager.restoreBackup(context, uri)
                            isBusy = false
                            res.onSuccess { s ->
                                onDataRestored()
                                onShowMessage("Đã khôi phục ${s.projectCount} Project, ${s.cardCount} từ và ${s.imageCount} ảnh.")
                            }.onFailure { err ->
                                onShowMessage("Khôi phục thất bại: ${err.message ?: ""}")
                            }
                        }
                    }
                ) {
                    Text("Khôi phục", color = palette.srsAgainText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Hủy", color = palette.textPrimary)
                }
            }
        )
    }
}

@Composable
private fun AiConfigDialog(
    initial: AiImageConfig,
    onDismiss: () -> Unit,
    onSave: (AiImageConfig) -> Unit
) {
    val palette = NotebookTheme.palette
    var endpoint by remember { mutableStateOf(initial.endpoint) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var model by remember { mutableStateOf(initial.model) }
    var prompt by remember { mutableStateOf(initial.promptTemplate) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.borderPen,
        unfocusedBorderColor = palette.borderSubtle,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary
    )

    Dialog(onDismissRequest = onDismiss) {
        NotebookCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cấu hình API tạo ảnh AI",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = "Hỗ trợ OpenAI Images (/images/generations) hoặc Gemini Imagen (:predict / :generateContent). Không bao giờ gọi khi lật thẻ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("API Endpoint URL") },
                    placeholder = { Text("https://api.openai.com/v1/images/generations") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key (mã hóa Android Keystore)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model name (tùy chọn)") },
                    placeholder = { Text("gpt-image-1 / imagen-3.0") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Prompt mẫu ({word}, {meaning})") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Khôi phục prompt mặc định",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.posText,
                    modifier = Modifier.clickable { prompt = AiImageConfig.DEFAULT_PROMPT_TEMPLATE }
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NotebookSecondaryButton(text = "Hủy", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    NotebookButton(
                        text = "Lưu",
                        onClick = {
                            onSave(
                                AiImageConfig(
                                    endpoint = endpoint,
                                    apiKey = apiKey,
                                    model = model,
                                    promptTemplate = prompt
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}
