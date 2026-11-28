package com.jarvis.assistant.automation

import com.jarvis.assistant.data.PhraseBook

/**
 * Маршрутизатор намерений.
 * Берёт текст пользователя и решает, какое действие нужно выполнить.
 * В оригинальном проекте это более сложный парсер, но мы начинаем с базы.
 */
object IntentRouter {

    data class ParsedIntent(
        val actionType: ActionType,
        val target: String? = null // Например, название приложения или контакта
    )

    fun route(text: String): ParsedIntent {
        val lower = text.lowercase().trim()
        
        // 1. Проверяем, не открыть ли приложение
        if (PhraseBook.openAppPhrases.any { lower.contains(it) }) {
            // Пытаемся вытащить название приложения после ключевого слова
            val target = PhraseBook.openAppPhrases
                .firstOrNull { lower.contains(it) }
                ?.let { phrase -> lower.substringAfter(phrase).trim() }
                ?.takeIf { it.isNotBlank() }
            
            return ParsedIntent(ActionType.OPEN_APP, target)
        }

        // 2. Проверяем звонок
        if (PhraseBook.callPhrases.any { lower.contains(it) }) {
            val target = PhraseBook.callPhrases
                .firstOrNull { lower.contains(it) }
                ?.let { phrase -> lower.substringAfter(phrase).trim() }
                ?.takeIf { it.isNotBlank() }
            return ParsedIntent(ActionType.CALL_CONTACT, target)
        }

        // 3. Проверяем будильник
        if (PhraseBook.alarmPhrases.any { lower.contains(it) }) {
            val target = PhraseBook.alarmPhrases
                .firstOrNull { lower.contains(it) }
                ?.let { phrase -> lower.substringAfter(phrase).trim() }
                ?.takeIf { it.isNotBlank() }
            return ParsedIntent(ActionType.SET_ALARM, target)
        }

        // Если ничего не подошло
        return ParsedIntent(ActionType.UNKNOWN, null)
    }
}
