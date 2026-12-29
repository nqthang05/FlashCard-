package com.sotaytuvung.app.domain.validation

object Validators {
    fun validateProjectName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Vui lòng nhập tên bộ học (Project)."
            trimmed.length > 60 -> "Tên quá dài (tối đa 60 ký tự)."
            else -> null
        }
    }

    fun validateLangCode(code: String): String? {
        val trimmed = code.trim()
        return when {
            trimmed.isEmpty() -> "Vui lòng nhập mã ngôn ngữ (VD: en, fr, de)."
            trimmed.length > 10 -> "Mã ngôn ngữ không hợp lệ."
            else -> null
        }
    }

    fun validateTtsCode(code: String): String? {
        val trimmed = code.trim()
        return when {
            trimmed.isEmpty() -> "Vui lòng nhập mã TTS (VD: en-US, fr-FR)."
            !Regex("^[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,4})*$").matches(trimmed) ->
                "Mã TTS chưa đúng định dạng (VD: en-US, zh-CN)."
            else -> null
        }
    }

    fun validateDeckTitle(title: String): String? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> "Vui lòng nhập tên bộ thẻ (VD: Day 01)."
            trimmed.length > 80 -> "Tên bộ thẻ quá dài (tối đa 80 ký tự)."
            else -> null
        }
    }
}
