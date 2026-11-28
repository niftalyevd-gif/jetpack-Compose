package com.jarvis.assistant.data

object PhraseBook {

    // Фразы для открытия приложений (русский, турецкий, азербайджанский)
    val openAppPhrases = listOf(
        "открой", "запусти", "включи", "покажи", // RU
        "aç", "başlat", "göster",                 // TR
        "aç", "başlat", "göstər"                  // AZ
    )

    // Фразы для звонков
    val callPhrases = listOf(
        "позвони", "набери", "сделай звонок", // RU
        "ara", "telefon et",                   // TR
        "zəng et", "yığ"                       // AZ
    )

    // Фразы для будильника
    val alarmPhrases = listOf(
        "поставь будильник", "разбуди меня в", "будильник на", // RU
        "alarm kur", "beni uyandır",                            // TR
        "alarm qur", "məni oyat"                                // AZ
    )

    /**
     * Определяет тип действия по тексту пользователя.
     * В оригинале это делает более сложный парсер, но мы пока используем простое совпадение.
     */
    fun matchAction(text: String): String? {
        val lower = text.lowercase()
        return when {
            openAppPhrases.any { lower.contains(it) } -> "OPEN_APP"
            callPhrases.any { lower.contains(it) } -> "CALL_CONTACT"
            alarmPhrases.any { lower.contains(it) } -> "SET_ALARM"
            else -> null
        }
    }
}
