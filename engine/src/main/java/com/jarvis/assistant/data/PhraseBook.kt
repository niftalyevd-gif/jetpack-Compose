package com.jarvis.assistant.data

object PhraseBook {

    val openAppPhrases = listOf(
        "открой",
        "запусти",
        "включи",
        "покажи",
        "aç",
        "başlat",
        "göstər"
    )

    val callPhrases = listOf(
        "позвони",
        "набери",
        "ara",
        "zəng et"
    )

    val alarmPhrases = listOf(
        "поставь будильник",
        "разбуди",
        "alarm kur",
        "alarm qur"
    )

    fun matchAction(text: String): String? {
        val lower = text.lowercase()

        return when {
            openAppPhrases.any { lower.contains(it) } ->
                "OPEN_APP"

            callPhrases.any { lower.contains(it) } ->
                "CALL_CONTACT"

            alarmPhrases.any { lower.contains(it) } ->
                "SET_ALARM"

            else -> null
        }
    }
}
