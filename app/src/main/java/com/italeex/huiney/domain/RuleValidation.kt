package com.italeex.huiney.domain

sealed interface RuleValidation {
    data object Ok : RuleValidation
    data class Error(val reason: String) : RuleValidation
}

fun validateRule(name: String, daysMask: Int?, startMinute: Int?, endMinute: Int?): RuleValidation {
    if (name.isBlank()) return RuleValidation.Error("Введите название")
    if (daysMask == null || daysMask == 0) return RuleValidation.Error("Выберите хотя бы один день")
    if (startMinute == null || endMinute == null) return RuleValidation.Error("Укажите время")
    if (startMinute == endMinute) return RuleValidation.Error("Начало и конец не должны совпадать")
    return RuleValidation.Ok
}

fun parseTimeToMinute(text: String): Int? {
    val parts = text.trim().split(':')
    if (parts.size != 2) return null
    val hours = parts[0].toIntOrNull() ?: return null
    val minutes = parts[1].toIntOrNull() ?: return null
    if (hours !in 0..23 || minutes !in 0..59) return null
    return hours * 60 + minutes
}
