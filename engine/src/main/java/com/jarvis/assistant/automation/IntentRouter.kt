package com.jarvis.assistant.automation

import com.jarvis.assistant.data.PhraseBook

object IntentRouter {
    data class ParsedIntent(val actionType: ActionType, val target: String? = null)

    fun route(text: String): ParsedIntent {
        val lower = text.lowercase().trim()
        val phrase = PhraseBook.openAppPhrases.firstOrNull { lower.contains(it) }
        if (phrase != null) {
            return ParsedIntent(ActionType.OPEN_APP, lower.substringAfter(phrase).trim())
        }
        if (PhraseBook.callPhrases.any { lower.contains(it) }) {
            return ParsedIntent(ActionType.CALL_CONTACT, lower)
        }
        if (PhraseBook.alarmPhrases.any { lower.contains(it) }) {
            return ParsedIntent(ActionType.SET_ALARM, lower)
        }
        return ParsedIntent(ActionType.UNKNOWN)
    }
}
