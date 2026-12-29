package com.example.travelapp.domain.model

enum class AppLanguage(
    val code: String,
    val label: String,
    val nativeLabel: String,
) {
    ENGLISH("en", "English", "English"),
    KHMER("km", "Khmer", "ខ្មែរ"),
    CHINESE("zh", "Chinese", "中文");

    val displayName: String
        get() = if (label == nativeLabel) label else "$nativeLabel ($label)"

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true) }
                ?: ENGLISH
    }
}
