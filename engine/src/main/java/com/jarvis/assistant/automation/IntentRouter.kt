package com.jarvis.assistant.automation

import java.util.Locale

object IntentRouter {

    data class ParsedIntent(
        val actionType: ActionType,
        val target: String? = null,
        val message: String? = null,
        val response: String = "Готово."
    )

    fun route(text: String): ParsedIntent {
        val lower = text.lowercase(Locale.ROOT).trim()

        if (lower.isBlank()) {
            return ParsedIntent(ActionType.UNKNOWN)
        }

        if (
            lower.contains("напиши") ||
            lower.contains("отправь сообщение") ||
            lower.contains("whatsapp") ||
            lower.contains("ватсап")
        ) {
            val marker = listOf(
                "напиши в whatsapp",
                "напиши в ватсап",
                "напиши в вотсап",
                "сообщение в whatsapp",
                "отправь сообщение",
                "напиши"
            ).firstOrNull { lower.contains(it) }

            if (marker != null) {
                val tail = text.trim()
                    .drop(marker.length)
                    .trim()

                val separator = Regex(
                    "\\s+(?:текст|сообщение)\\s+",
                    RegexOption.IGNORE_CASE
                ).find(tail)

                val recipient: String
                val message: String

                if (separator != null) {
                    recipient = tail
                        .substring(0, separator.range.first)
                        .trim()

                    message = tail
                        .substring(separator.range.last + 1)
                        .trim()
                } else {
                    val parts = tail.split(
                        Regex("\\s+"),
                        limit = 2
                    )

                    recipient = parts.firstOrNull().orEmpty()
                    message = parts.getOrNull(1).orEmpty()
                }

                return ParsedIntent(
                    ActionType.SEND_MESSAGE,
                    recipient,
                    message,
                    "Подготавливаю сообщение в WhatsApp."
                )
            }
        }

        if (
            lower.contains("фонарик") ||
            lower.contains("flashlight")
        ) {
            return ParsedIntent(
                ActionType.TOGGLE_FLASHLIGHT,
                response = "Переключаю фонарик."
            )
        }

        if (
            lower.contains("wi-fi") ||
            lower.contains("wifi") ||
            lower.contains("вай фай") ||
            lower.contains("вайфай")
        ) {
            return ParsedIntent(
                ActionType.TOGGLE_WIFI,
                response = "Открываю настройки Wi-Fi."
            )
        }

        if (
            lower.contains("мобильную сеть") ||
            lower.contains("мобильный интернет") ||
            lower.contains("сотовую сеть")
        ) {
            return ParsedIntent(
                ActionType.MOBILE_NETWORK,
                response = "Открываю настройки мобильной сети."
            )
        }

        if (
            lower.contains("bluetooth") ||
            lower.contains("блютуз")
        ) {
            return ParsedIntent(
                ActionType.TOGGLE_BLUETOOTH,
                response = "Открываю настройки Bluetooth."
            )
        }

        if (
            lower.contains("закрой приложение") ||
            lower.contains("закрой программу") ||
            lower.contains("закрой всё") ||
            lower.contains("закрой все приложения")
        ) {
            return ParsedIntent(
                ActionType.CLOSE_APP,
                response = "Возвращаю на главный экран."
            )
        }

        val call = listOf(
            "позвони",
            "набери",
            "звони",
            "позвонить"
        ).firstOrNull { lower.startsWith(it) }

        if (call != null) {
            val target = text.trim()
                .drop(call.length)
                .trim()

            return ParsedIntent(
                ActionType.CALL_CONTACT,
                target,
                response = "Открываю набор номера."
            )
        }

        val open = listOf(
            "открой",
            "запусти",
            "включи",
            "покажи",
            "aç",
            "başlat",
            "göstər"
        ).firstOrNull { lower.startsWith(it) }

        if (open != null) {
            val target = text.trim()
                .drop(open.length)
                .trim()

            return ParsedIntent(
                ActionType.OPEN_APP,
                target,
                response = "Открываю $target."
            )
        }

        if (
            lower.contains("поставь будильник") ||
            lower.contains("разбуди") ||
            lower.contains("alarm kur") ||
            lower.contains("alarm qur")
        ) {
            return ParsedIntent(
                ActionType.SET_ALARM,
                response = "Открываю будильник."
            )
        }

        return ParsedIntent(ActionType.UNKNOWN)
    }
}
