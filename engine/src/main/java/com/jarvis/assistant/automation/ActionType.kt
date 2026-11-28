package com.jarvis.assistant.automation

/**
 * Список действий, которые умеет выполнять Джарвис.
 * В оригинальном проекте их 58 [citation:1].
 * Начинаем с самых базовых, чтобы проверить работу архитектуры.
 */
enum class ActionType {
    OPEN_APP,
    CALL_CONTACT,
    SEND_MESSAGE,
    SET_ALARM,
    SET_TIMER,
    TOGGLE_WIFI,
    TOGGLE_BLUETOOTH,
    TAKE_PHOTO,
    READ_SCREEN,
    UNKNOWN
}
