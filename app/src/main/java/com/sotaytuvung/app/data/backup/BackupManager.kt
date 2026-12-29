package com.sotaytuvung.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.sotaytuvung.app.data.local.AppDatabase
import com.sotaytuvung.app.data.local.DeckEntity
import com.sotaytuvung.app.data.local.ExerciseEntity
import com.sotaytuvung.app.data.local.GrammarNoteEntity
import com.sotaytuvung.app.data.local.ProjectEntity
import com.sotaytuvung.app.data.local.SrsProgressEntity
import com.sotaytuvung.app.data.local.StudyLogEntity
import com.sotaytuvung.app.data.local.StudySettingsEntity
import com.sotaytuvung.app.data.local.VocabCardEntity
import com.sotaytuvung.app.data.media.ImageStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val projectCount: Int,
    val deckCount: Int,
    val cardCount: Int,
    val exerciseCount: Int,
    val imageCount: Int
)

data class CacheCleanupResult(
    val filesDeleted: Int,
    val bytesFreed: Long
)

/**
 * Full offline backup & restore manager using pure org.json + ZipOutputStream/ZipInputStream.
 * Exports all 8 Room tables into `backup.json` + all local WebP files into `images/`.
 */
class BackupManager(
    private val db: AppDatabase,
    private val imageStorage: ImageStorageManager
) {

    suspend fun exportBackup(context: Context, destinationUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sqlDb = db.openHelper.readableDatabase

                val projectsJson = JSONArray()
                sqlDb.query("SELECT id, name, source_lang, target_lang, tts_code, level_system, created_at FROM projects").use { c ->
                    while (c.moveToNext()) {
                        projectsJson.put(JSONObject().apply {
                            put("id", c.getLong(0))
                            put("name", c.getString(1))
                            put("source_lang", c.getString(2))
                            put("target_lang", c.getString(3))
                            put("tts_code", c.getString(4))
                            put("level_system", if (c.isNull(5)) JSONObject.NULL else c.getString(5))
                            put("created_at", c.getLong(6))
                        })
                    }
                }

                val decksJson = JSONArray()
                sqlDb.query("SELECT id, project_id, title, level_tag, sort_order, is_completed, created_at FROM decks").use { c ->
                    while (c.moveToNext()) {
                        decksJson.put(JSONObject().apply {
                            put("id", c.getLong(0))
                            put("project_id", c.getLong(1))
                            put("title", c.getString(2))
                            put("level_tag", if (c.isNull(3)) JSONObject.NULL else c.getString(3))
                            put("sort_order", c.getInt(4))
                            put("is_completed", c.getInt(5) != 0)
                            put("created_at", c.getLong(6))
                        })
                    }
                }

                val referencedImages = LinkedHashSet<String>()
                val cardsJson = JSONArray()
                sqlDb.query(
                    "SELECT id, deck_id, word, meaning, pos, phonetic, example, example_meaning, image_path, image_prompt, user_sentence, sort_order, created_at FROM vocab_cards"
                ).use { c ->
                    while (c.moveToNext()) {
                        val imgPath = if (c.isNull(8)) null else c.getString(8)
                        val imgFileName = imgPath?.let { File(it).name }?.takeIf { File(imageStorage.imagesDir, it).exists() }
                        if (imgFileName != null) referencedImages.add(imgFileName)

                        cardsJson.put(JSONObject().apply {
                            put("id", c.getLong(0))
                            put("deck_id", c.getLong(1))
                            put("word", c.getString(2))
                            put("meaning", c.getString(3))
                            put("pos", if (c.isNull(4)) JSONObject.NULL else c.getString(4))
                            put("phonetic", if (c.isNull(5)) JSONObject.NULL else c.getString(5))
                            put("example", if (c.isNull(6)) JSONObject.NULL else c.getString(6))
                            put("example_meaning", if (c.isNull(7)) JSONObject.NULL else c.getString(7))
                            put("image_file", imgFileName ?: JSONObject.NULL)
                            put("image_prompt", if (c.isNull(9)) JSONObject.NULL else c.getString(9))
                            put("user_sentence", if (c.isNull(10)) JSONObject.NULL else c.getString(10))
                            put("sort_order", c.getInt(11))
                            put("created_at", c.getLong(12))
                        })
                    }
                }

                val exercisesJson = JSONArray()
                sqlDb.query("SELECT id, deck_id, order_no, type, question, base_word, answer, distractors, form_hint FROM exercises").use { c ->
                    while (c.moveToNext()) {
                        exercisesJson.put(JSONObject().apply {
                            put("id", c.getLong(0))
                            put("deck_id", c.getLong(1))
                            put("order_no", c.getInt(2))
                            put("type", c.getString(3))
                            put("question", c.getString(4))
                            put("base_word", c.getString(5))
                            put("answer", c.getString(6))
                            put("distractors", if (c.isNull(7)) JSONObject.NULL else c.getString(7))
                            put("form_hint", if (c.isNull(8)) JSONObject.NULL else c.getString(8))
                        })
                    }
                }

                val srsJson = JSONArray()
                sqlDb.query(
                    "SELECT id, item_type, item_id, project_id, deck_id, status, repetitions, interval_days, ease_factor, lapses, last_reviewed_at, next_review_at, is_hard_flagged FROM srs_progress"
                ).use { c ->
                    while (c.moveToNext()) {
                        srsJson.put(JSONObject().apply {
                            put("id", c.getLong(0))
                            put("item_type", c.getString(1))
                            put("item_id", c.getLong(2))
                            put("project_id", c.getLong(3))
                            put("deck_id", c.getLong(4))
                            put("status", c.getString(5))
                            put("repetitions", c.getInt(6))
                            put("interval_days", c.getInt(7))
                            put("ease_factor", c.getDouble(8))
                            put("lapses", c.getInt(9))
                            put("last_reviewed_at", if (c.isNull(10)) JSONObject.NULL else c.getLong(10))
                            put("next_review_at", if (c.isNull(11)) JSONObject.NULL else c.getLong(11))
                            put("is_hard_flagged", c.getInt(12) != 0)
                        })
                    }
                }

                val settingsJson = JSONArray()
                sqlDb.query(
                    "SELECT project_id, daily_new_limit, daily_review_limit, reminder_enabled, reminder_hour, reminder_minute, evening_review_enabled, evening_hour, evening_minute, streak_count, last_study_date, auto_show_image, card_mode_simple FROM study_settings"
                ).use { c ->
                    while (c.moveToNext()) {
                        settingsJson.put(JSONObject().apply {
                            put("project_id", c.getLong(0))
                            put("daily_new_limit", c.getInt(1))
                            put("daily_review_limit", c.getInt(2))
                            put("reminder_enabled", c.getInt(3) != 0)
                            put("reminder_hour", c.getInt(4))
                            put("reminder_minute", c.getInt(5))
                            put("evening_review_enabled", c.getInt(6) != 0)
                            put("evening_hour", c.getInt(7))
                            put("evening_minute", c.getInt(8))
                            put("streak_count", c.getInt(9))
                            put("last_study_date", if (c.isNull(10)) JSONObject.NULL else c.getString(10))
                            put("auto_show_image", c.getInt(11) != 0)
                            put("card_mode_simple", c.getInt(12) != 0)
                        })
                    }
                }

                val grammarJson = JSONArray()
                sqlDb.query("SELECT id, deck_id, project_id, title, formula, explanation, examples_json, level_tag FROM grammar_notes").use { c ->
                    while (c.moveToNext()) {
                        grammarJson.put(JSONObject().apply {
                            put("id", c.getLong(0))
                            put("deck_id", if (c.isNull(1)) JSONObject.NULL else c.getLong(1))
                            put("project_id", c.getLong(2))
                            put("title", c.getString(3))
                            put("formula", c.getString(4))
                            put("explanation", c.getString(5))
                            put("examples_json", c.getString(6))
                            put("level_tag", if (c.isNull(7)) JSONObject.NULL else c.getString(7))
                        })
                    }
                }

                val logsJson = JSONArray()
                sqlDb.query("SELECT id, project_id, date, cards_reviewed, exercises_completed FROM study_logs").use { c ->
                    while (c.moveToNext()) {
                        logsJson.put(JSONObject().apply {
                            put("id", c.getLong(0))
                            put("project_id", c.getLong(1))
                            put("date", c.getString(2))
                            put("cards_reviewed", c.getInt(3))
                            put("exercises_completed", c.getInt(4))
                        })
                    }
                }

                val root = JSONObject().apply {
                    put("version", 1)
                    put("exported_at", System.currentTimeMillis())
                    put("projects", projectsJson)
                    put("decks", decksJson)
                    put("vocab_cards", cardsJson)
                    put("exercises", exercisesJson)
                    put("srs_progress", srsJson)
                    put("study_settings", settingsJson)
                    put("grammar_notes", grammarJson)
                    put("study_logs", logsJson)
                }

                val out = context.contentResolver.openOutputStream(destinationUri)
                    ?: throw IllegalStateException("Không thể mở file đích để xuất sao lưu.")

                ZipOutputStream(out).use { zos ->
                    zos.putNextEntry(ZipEntry("backup.json"))
                    zos.write(root.toString().toByteArray(StandardCharsets.UTF_8))
                    zos.closeEntry()

                    for (fileName in referencedImages) {
                        val file = File(imageStorage.imagesDir, fileName)
                        if (file.exists()) {
                            zos.putNextEntry(ZipEntry("images/$fileName"))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }

                BackupSummary(
                    projectCount = projectsJson.length(),
                    deckCount = decksJson.length(),
                    cardCount = cardsJson.length(),
                    exerciseCount = exercisesJson.length(),
                    imageCount = referencedImages.size
                )
            }
        }

    suspend fun restoreBackup(context: Context, sourceUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IllegalStateException("Không thể đọc file sao lưu.")

                var jsonText: String? = null
                var restoredImages = 0
                val restoredImagePaths = mutableMapOf<String, String>()

                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    val buffer = ByteArray(8192)
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val name = entry.name.replace('\\', '/').trimStart('/')
                            when {
                                name == "backup.json" -> {
                                    val baos = ByteArrayOutputStream()
                                    var read: Int
                                    while (zis.read(buffer).also { read = it } != -1) {
                                        baos.write(buffer, 0, read)
                                    }
                                    jsonText = String(baos.toByteArray(), StandardCharsets.UTF_8)
                                }
                                name.startsWith("images/") -> {
                                    val fileName = name.substringAfterLast('/')
                                    if (fileName.isNotBlank() && !fileName.contains("..")) {
                                        val targetFile = File(imageStorage.imagesDir, fileName)
                                        FileOutputStream(targetFile).use { fos ->
                                            var read: Int
                                            while (zis.read(buffer).also { read = it } != -1) {
                                                fos.write(buffer, 0, read)
                                            }
                                        }
                                        restoredImagePaths[fileName] = targetFile.absolutePath
                                        restoredImages++
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                val rawJson = jsonText ?: throw IllegalStateException("File ZIP thiếu backup.json.")
                val root = JSONObject(rawJson)

                val projectsArr = root.optJSONArray("projects") ?: JSONArray()
                val decksArr = root.optJSONArray("decks") ?: JSONArray()
                val cardsArr = root.optJSONArray("vocab_cards") ?: JSONArray()
                val exercisesArr = root.optJSONArray("exercises") ?: JSONArray()
                val srsArr = root.optJSONArray("srs_progress") ?: JSONArray()
                val settingsArr = root.optJSONArray("study_settings") ?: JSONArray()
                val grammarArr = root.optJSONArray("grammar_notes") ?: JSONArray()
                val logsArr = root.optJSONArray("study_logs") ?: JSONArray()

                db.withTransaction {
                    db.clearAllTables()

                    for (i in 0 until projectsArr.length()) {
                        val o = projectsArr.getJSONObject(i)
                        db.projectDao().insert(
                            ProjectEntity(
                                id = o.getLong("id"),
                                name = o.getString("name"),
                                sourceLang = o.optString("source_lang", "vi"),
                                targetLang = o.getString("target_lang"),
                                ttsCode = o.getString("tts_code"),
                                levelSystem = o.optNullableString("level_system"),
                                createdAt = o.optLong("created_at", System.currentTimeMillis())
                            )
                        )
                    }

                    for (i in 0 until decksArr.length()) {
                        val o = decksArr.getJSONObject(i)
                        db.deckDao().insert(
                            DeckEntity(
                                id = o.getLong("id"),
                                projectId = o.getLong("project_id"),
                                title = o.getString("title"),
                                levelTag = o.optNullableString("level_tag"),
                                sortOrder = o.optInt("sort_order", i),
                                isCompleted = o.optBoolean("is_completed", false),
                                createdAt = o.optLong("created_at", System.currentTimeMillis())
                            )
                        )
                    }

                    for (i in 0 until cardsArr.length()) {
                        val o = cardsArr.getJSONObject(i)
                        val fileName = o.optNullableString("image_file")
                        val resolvedPath = fileName?.let { fn ->
                            restoredImagePaths[fn] ?: File(imageStorage.imagesDir, fn).takeIf { it.exists() }?.absolutePath
                        }
                        db.vocabCardDao().insert(
                            VocabCardEntity(
                                id = o.getLong("id"),
                                deckId = o.getLong("deck_id"),
                                word = o.getString("word"),
                                meaning = o.getString("meaning"),
                                pos = o.optNullableString("pos"),
                                phonetic = o.optNullableString("phonetic"),
                                example = o.optNullableString("example"),
                                exampleMeaning = o.optNullableString("example_meaning"),
                                imagePath = resolvedPath,
                                imagePrompt = o.optNullableString("image_prompt"),
                                userSentence = o.optNullableString("user_sentence"),
                                sortOrder = o.optInt("sort_order", i),
                                createdAt = o.optLong("created_at", System.currentTimeMillis())
                            )
                        )
                    }

                    val exEntities = mutableListOf<ExerciseEntity>()
                    for (i in 0 until exercisesArr.length()) {
                        val o = exercisesArr.getJSONObject(i)
                        exEntities.add(
                            ExerciseEntity(
                                id = o.getLong("id"),
                                deckId = o.getLong("deck_id"),
                                orderNo = o.optInt("order_no", i),
                                type = o.optString("type", "both"),
                                question = o.getString("question"),
                                baseWord = o.getString("base_word"),
                                answer = o.getString("answer"),
                                distractors = o.optNullableString("distractors"),
                                formHint = o.optNullableString("form_hint")
                            )
                        )
                    }
                    if (exEntities.isNotEmpty()) db.exerciseDao().insertAll(exEntities)

                    for (i in 0 until srsArr.length()) {
                        val o = srsArr.getJSONObject(i)
                        db.srsProgressDao().upsert(
                            SrsProgressEntity(
                                id = o.getLong("id"),
                                itemType = o.optString("item_type", "vocab"),
                                itemId = o.getLong("item_id"),
                                projectId = o.getLong("project_id"),
                                deckId = o.getLong("deck_id"),
                                status = o.optString("status", "NEW"),
                                repetitions = o.optInt("repetitions", 0),
                                intervalDays = o.optInt("interval_days", 0),
                                easeFactor = o.optDouble("ease_factor", 2.5).toFloat(),
                                lapses = o.optInt("lapses", 0),
                                lastReviewedAt = if (o.isNull("last_reviewed_at")) null else o.getLong("last_reviewed_at"),
                                nextReviewAt = if (o.isNull("next_review_at")) null else o.getLong("next_review_at"),
                                isHardFlagged = o.optBoolean("is_hard_flagged", false)
                            )
                        )
                    }

                    for (i in 0 until settingsArr.length()) {
                        val o = settingsArr.getJSONObject(i)
                        db.studySettingsDao().upsert(
                            StudySettingsEntity(
                                projectId = o.getLong("project_id"),
                                dailyNewLimit = o.optInt("daily_new_limit", 15),
                                dailyReviewLimit = o.optInt("daily_review_limit", 100),
                                reminderEnabled = o.optBoolean("reminder_enabled", true),
                                reminderHour = o.optInt("reminder_hour", 20),
                                reminderMinute = o.optInt("reminder_minute", 0),
                                eveningReviewEnabled = o.optBoolean("evening_review_enabled", true),
                                eveningHour = o.optInt("evening_hour", 21),
                                eveningMinute = o.optInt("evening_minute", 30),
                                streakCount = o.optInt("streak_count", 0),
                                lastStudyDate = o.optNullableString("last_study_date"),
                                autoShowImage = o.optBoolean("auto_show_image", true),
                                cardModeSimple = o.optBoolean("card_mode_simple", false)
                            )
                        )
                    }

                    for (i in 0 until grammarArr.length()) {
                        val o = grammarArr.getJSONObject(i)
                        db.grammarNoteDao().upsert(
                            GrammarNoteEntity(
                                id = o.getLong("id"),
                                deckId = if (o.isNull("deck_id")) null else o.getLong("deck_id"),
                                projectId = o.getLong("project_id"),
                                title = o.getString("title"),
                                formula = o.getString("formula"),
                                explanation = o.getString("explanation"),
                                examplesJson = o.optString("examples_json", "[]"),
                                levelTag = o.optNullableString("level_tag")
                            )
                        )
                    }

                    for (i in 0 until logsArr.length()) {
                        val o = logsArr.getJSONObject(i)
                        db.studyLogDao().upsert(
                            StudyLogEntity(
                                id = o.getLong("id"),
                                projectId = o.getLong("project_id"),
                                date = o.getString("date"),
                                cardsReviewed = o.optInt("cards_reviewed", 0),
                                exercisesCompleted = o.optInt("exercises_completed", 0)
                            )
                        )
                    }
                }

                BackupSummary(
                    projectCount = projectsArr.length(),
                    deckCount = decksArr.length(),
                    cardCount = cardsArr.length(),
                    exerciseCount = exercisesArr.length(),
                    imageCount = restoredImages
                )
            }
        }

    suspend fun cleanupUnusedImages(): CacheCleanupResult = withContext(Dispatchers.IO) {
        val usedFileNames = HashSet<String>()
        db.openHelper.readableDatabase.query(
            "SELECT image_path FROM vocab_cards WHERE image_path IS NOT NULL AND image_path != ''"
        ).use { c ->
            while (c.moveToNext()) {
                val path = c.getString(0)
                if (!path.isNullOrBlank()) {
                    usedFileNames.add(File(path).name)
                }
            }
        }

        var deleted = 0
        var freed = 0L
        val files = imageStorage.imagesDir.listFiles().orEmpty()
        for (file in files) {
            if (file.isFile && file.name !in usedFileNames) {
                val len = file.length()
                if (file.delete()) {
                    deleted++
                    freed += len
                }
            }
        }
        CacheCleanupResult(filesDeleted = deleted, bytesFreed = freed)
    }

    private fun JSONObject.optNullableString(key: String): String? {
        return if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
    }
}
