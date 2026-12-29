package com.sotaytuvung.app.domain.srs

import com.sotaytuvung.app.data.local.SrsProgressEntity
import com.sotaytuvung.app.domain.model.SrsStatus
import kotlin.math.max
import kotlin.math.roundToInt

enum class SrsRating(val score: Int, val label: String) {
    AGAIN(0, "Quên"),
    HARD(1, "Khó"),
    GOOD(2, "Nhớ"),
    EASY(3, "Dễ")
}

enum class CardStatusFilter(val label: String) {
    ALL("Tất cả"),
    NEW("Chưa học"),
    LEARNING("Đang học"),
    DUE("Cần ôn"),
    MASTERED("Đã thuộc")
}

data class SrsScheduleResult(
    val status: SrsStatus,
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Float,
    val lapses: Int,
    val nextReviewAt: Long,
    val isHardFlagged: Boolean,
    val labelText: String
)

/**
 * Modified SM-2 spaced repetition scheduler.
 * - Again (0): repetitions=0, lapses++, review in 10 minutes, EF - 0.2 (floor 1.3), isHardFlagged=true
 * - Hard  (1): new -> 12 hours, else interval * 1.2 days, EF - 0.15 (floor 1.3)
 * - Good  (2): rep 0 -> 1d, rep 1 -> 3d, else round(interval * EF). interval >= 21 -> MASTERED
 * - Easy  (3): rep 0 -> 4d, else round(interval * EF * 1.3), EF + 0.15
 */
object SrsScheduler {
    const val MINUTE_MS = 60_000L
    const val HOUR_MS = 60 * MINUTE_MS
    const val DAY_MS = 24 * HOUR_MS

    private const val MIN_EASE = 1.3f
    private const val DEFAULT_EASE = 2.5f
    private const val MASTERED_THRESHOLD_DAYS = 21

    fun schedule(
        current: SrsProgressEntity?,
        rating: SrsRating,
        nowMillis: Long = System.currentTimeMillis()
    ): SrsScheduleResult {
        val reps = current?.repetitions ?: 0
        val intervalDays = current?.intervalDays ?: 0
        val ease = (current?.easeFactor ?: DEFAULT_EASE).coerceAtLeast(MIN_EASE)
        val lapses = current?.lapses ?: 0
        val isNewOrUnseen = current == null || (reps == 0 && intervalDays == 0)

        return when (rating) {
            SrsRating.AGAIN -> {
                val newEase = max(MIN_EASE, ease - 0.2f)
                SrsScheduleResult(
                    status = SrsStatus.LEARNING,
                    repetitions = 0,
                    intervalDays = 0,
                    easeFactor = newEase,
                    lapses = lapses + 1,
                    nextReviewAt = nowMillis + 10 * MINUTE_MS,
                    isHardFlagged = true,
                    labelText = "10p"
                )
            }

            SrsRating.HARD -> {
                val newEase = max(MIN_EASE, ease - 0.15f)
                if (isNewOrUnseen) {
                    SrsScheduleResult(
                        status = SrsStatus.LEARNING,
                        repetitions = 0,
                        intervalDays = 0,
                        easeFactor = newEase,
                        lapses = lapses,
                        nextReviewAt = nowMillis + 12 * HOUR_MS,
                        isHardFlagged = true,
                        labelText = "12g"
                    )
                } else {
                    val baseDays = max(1, intervalDays)
                    val nextDays = max(1, (baseDays * 1.2f).roundToInt())
                    val nextStatus = if (nextDays >= MASTERED_THRESHOLD_DAYS) {
                        SrsStatus.MASTERED
                    } else {
                        SrsStatus.REVIEW
                    }
                    SrsScheduleResult(
                        status = nextStatus,
                        repetitions = max(1, reps),
                        intervalDays = nextDays,
                        easeFactor = newEase,
                        lapses = lapses,
                        nextReviewAt = nowMillis + nextDays * DAY_MS,
                        isHardFlagged = false,
                        labelText = formatDays(nextDays)
                    )
                }
            }

            SrsRating.GOOD -> {
                val nextDays = when (reps) {
                    0 -> 1
                    1 -> 3
                    else -> max(intervalDays + 1, (max(1, intervalDays) * ease).roundToInt())
                }
                val nextStatus = if (nextDays >= MASTERED_THRESHOLD_DAYS) {
                    SrsStatus.MASTERED
                } else {
                    SrsStatus.REVIEW
                }
                SrsScheduleResult(
                    status = nextStatus,
                    repetitions = reps + 1,
                    intervalDays = nextDays,
                    easeFactor = ease,
                    lapses = lapses,
                    nextReviewAt = nowMillis + nextDays * DAY_MS,
                    isHardFlagged = false,
                    labelText = formatDays(nextDays)
                )
            }

            SrsRating.EASY -> {
                val newEase = ease + 0.15f
                val nextDays = if (reps == 0) {
                    4
                } else {
                    max(intervalDays + 2, (max(1, intervalDays) * newEase * 1.3f).roundToInt())
                }
                val nextStatus = if (nextDays >= MASTERED_THRESHOLD_DAYS) {
                    SrsStatus.MASTERED
                } else {
                    SrsStatus.REVIEW
                }
                SrsScheduleResult(
                    status = nextStatus,
                    repetitions = reps + 1,
                    intervalDays = nextDays,
                    easeFactor = newEase,
                    lapses = lapses,
                    nextReviewAt = nowMillis + nextDays * DAY_MS,
                    isHardFlagged = false,
                    labelText = formatDays(nextDays)
                )
            }
        }
    }

    fun previewLabel(current: SrsProgressEntity?, rating: SrsRating): String {
        return schedule(current, rating, nowMillis = 0L).labelText
    }

    fun matchesFilter(
        progress: SrsProgressEntity?,
        filter: CardStatusFilter,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val status = SrsStatus.fromRaw(progress?.status)
        val isDue = progress?.nextReviewAt != null && progress.nextReviewAt <= nowMillis
        return when (filter) {
            CardStatusFilter.ALL -> true
            CardStatusFilter.NEW -> progress == null || status == SrsStatus.NEW
            CardStatusFilter.LEARNING -> status == SrsStatus.LEARNING || (progress?.isHardFlagged == true)
            CardStatusFilter.DUE -> isDue
            CardStatusFilter.MASTERED -> status == SrsStatus.REVIEW || status == SrsStatus.MASTERED
        }
    }

    private fun formatDays(days: Int): String = when {
        days >= 30 -> "${(days / 30f).roundToInt()}th"
        else -> "${days}n"
    }
}
