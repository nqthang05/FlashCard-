package com.sotaytuvung.app.domain.model

data class LanguagePreset(
    val code: String,
    val label: String,
    val targetLang: String,
    val ttsCode: String,
    val defaultLevelSystem: String?,
    val suggestedProjectName: String,
    val shortBadge: String
)

object LanguagePresets {
    val English = LanguagePreset(
        code = "en",
        label = "Tiếng Anh",
        targetLang = "en",
        ttsCode = "en-US",
        defaultLevelSystem = "TOEIC",
        suggestedProjectName = "Tiếng Anh TOEIC",
        shortBadge = "EN"
    )

    val Chinese = LanguagePreset(
        code = "zh",
        label = "Tiếng Trung",
        targetLang = "zh",
        ttsCode = "zh-CN",
        defaultLevelSystem = "HSK",
        suggestedProjectName = "Tiếng Trung HSK",
        shortBadge = "ZH"
    )

    val Japanese = LanguagePreset(
        code = "ja",
        label = "Tiếng Nhật",
        targetLang = "ja",
        ttsCode = "ja-JP",
        defaultLevelSystem = "JLPT",
        suggestedProjectName = "Tiếng Nhật JLPT",
        shortBadge = "JA"
    )

    val Korean = LanguagePreset(
        code = "ko",
        label = "Tiếng Hàn",
        targetLang = "ko",
        ttsCode = "ko-KR",
        defaultLevelSystem = "TOPIK",
        suggestedProjectName = "Tiếng Hàn TOPIK",
        shortBadge = "KO"
    )

    val Custom = LanguagePreset(
        code = "custom",
        label = "Tùy chỉnh",
        targetLang = "en",
        ttsCode = "en-US",
        defaultLevelSystem = null,
        suggestedProjectName = "Ngôn ngữ mới",
        shortBadge = "LG"
    )

    val all: List<LanguagePreset> = listOf(English, Chinese, Japanese, Korean, Custom)
}
