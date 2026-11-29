
package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.hardware.camera2.CameraManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.jarvis.assistant.automation.ActionType
import com.jarvis.assistant.automation.IntentRouter
import java.util.Locale

private val Night = Color(0xFF080D18)
private val Panel = Color(0xFF121B2B)
private val Accent = Color(0xFF55D6FF)
private val TextMain = Color(0xFFEAF3FF)
private val TextMuted = Color(0xFF8EA2BD)

data class ChatMessage(
    val text: String,
    val fromUser: Boolean
)

class MainActivity : ComponentActivity(),
    TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var torchOn = false
    private var torchId: String? = null

    private var pendingVoiceCallback: ((String) -> Unit)? = null
    private var voiceCallback: ((String) -> Unit)? = null

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { result ->

            val callback = pendingVoiceCallback
            pendingVoiceCallback = null

            if (
                result[Manifest.permission.RECORD_AUDIO] == true &&
                callback != null
            ) {
                launchVoiceInput(callback)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        setContent {
            JarvisScreen(
                onCommand = ::handleCommand,
                onVoice = ::startVoiceInput
            )
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("ru", "RU")
        }
    }

    private fun startVoiceInput(
        onResult: (String) -> Unit
    ) {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingVoiceCallback = onResult

            permissionLauncher.launch(
                arrayOf(Manifest.permission.RECORD_AUDIO)
            )

            return
        }

        launchVoiceInput(onResult)
    }

    private fun launchVoiceInput(
        onResult: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(
                this,
                "Распознавание речи недоступно",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                "ru-RU"
            )

            putExtra(
                RecognizerIntent.EXTRA_PREFER_OFFLINE,
                true
            )

            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                "Слушаю"
            )
        }

        voiceCallback = onResult

        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 410)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Не удалось запустить распознавание",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    @Deprecated("Legacy speech result callback")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (
            requestCode == 410 &&
            resultCode == Activity.RESULT_OK
        ) {
            val phrase = data
                ?.getStringArrayListExtra(
                    RecognizerIntent.EXTRA_RESULTS
                )
                ?.firstOrNull()

            if (!phrase.isNullOrBlank()) {
                voiceCallback?.invoke(phrase)
            }
        }
    }

    private fun handleCommand(raw: String): String {
        val parsed = IntentRouter.route(raw)

        val response = try {
            when (parsed.actionType) {

                ActionType.OPEN_APP ->
                    openApp(parsed.target.orEmpty())

                ActionType.CALL_CONTACT ->
                    dial(parsed.target.orEmpty())

                ActionType.SEND_MESSAGE ->
                    sendWhatsApp(
                        parsed.target.orEmpty(),
                        parsed.message.orEmpty()
                    )

                ActionType.TOGGLE_WIFI -> {
                    openWifiPanel()
                    parsed.response
                }

                ActionType.TOGGLE_BLUETOOTH -> {
                    startActivity(
                        Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    )
                    parsed.response
                }

                ActionType.TOGGLE_FLASHLIGHT ->
                    toggleTorch()

                ActionType.MOBILE_NETWORK -> {
                    startActivity(
                        Intent(Settings.ACTION_WIRELESS_SETTINGS)
                    )
                    parsed.response
                }

                ActionType.CLOSE_APP -> {
                    startActivity(
                        Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_HOME)
                    )
                    parsed.response
                }

                ActionType.SET_ALARM -> {
                    startActivity(
                        Intent(
                            android.provider.AlarmClock.ACTION_SET_ALARM
                        )
                    )
                    parsed.response
                }

                ActionType.UNKNOWN ->
                    localReply(raw)

                else ->
                    localReply(raw)
            }
        } catch (e: Exception) {
            "Не получилось выполнить команду: " +
                (e.localizedMessage ?: "ошибка Android")
        }

        tts?.speak(
            response,
            TextToSpeech.QUEUE_FLUSH,
            null,
            "jarvis-response"
        )

        return response
    }

    private fun openApp(target: String): String {
        val t = target.lowercase(Locale.ROOT)

        val packages = when {
            "whatsapp" in t ||
                "ватсап" in t ||
                "вотсап" in t ->
                listOf(
                    "com.whatsapp",
                    "com.whatsapp.w4b"
                )

            "youtube" in t || "ютуб" in t ->
                listOf("com.google.android.youtube")

            "telegram" in t || "телеграм" in t ->
                listOf("org.telegram.messenger")

            "chrome" in t || "браузер" in t ->
                listOf("com.android.chrome")

            "настрой" in t ->
                listOf("com.android.settings")

            else -> emptyList()
        }

        val launch = packages.firstNotNullOfOrNull {
            packageName ->
            packageManager.getLaunchIntentForPackage(
                packageName
            )
        }

        if (launch != null) {
            startActivity(launch)

            return "Открываю ${
                target.ifBlank { "приложение" }
            }."
        }

        return "Не нашёл приложение «$target». " +
            "Проверь название или установку."
    }

    private fun findContactNumber(
        name: String
    ): String? {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }

        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            null
        ) ?: return null

        cursor.use {
            while (it.moveToNext()) {
                val displayName = it.getString(0)
                    ?: continue

                if (
                    displayName.contains(
                        name,
                        ignoreCase = true
                    )
                ) {
                    return it.getString(1)
                }
            }
        }

        return null
    }

    private fun dial(target: String): String {
        val directNumber = target.filter {
            it.isDigit() || it == '+'
        }

        val number = if (directNumber.length >= 3) {
            directNumber
        } else {
            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.READ_CONTACTS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_CONTACTS
                    )
                )

                return "Нужно разрешение на контакты. " +
                    "Разреши доступ и повтори команду."
            }

            findContactNumber(target)
        }

        if (number.isNullOrBlank()) {
            return "Не нашёл номер контакта «$target»."
        }

        startActivity(
            Intent(
                Intent.ACTION_DIAL,
                Uri.parse("tel:$number")
            )
        )

        return "Открыл набор номера. " +
            "Подтверди звонок на экране телефона."
    }

    private fun sendWhatsApp(
        target: String,
        message: String
    ): String {
        if (
            target.isNotBlank() &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_CONTACTS
                )
            )

            return "Нужно разрешение на контакты. " +
                "Разреши доступ и повтори команду."
        }

        val contactNumber =
            if (target.isNotBlank()) {
                findContactNumber(target)
            } else {
                null
            }

        if (!contactNumber.isNullOrBlank()) {
            val digits = contactNumber.filter {
                it.isDigit()
            }

            val uri = Uri.parse(
                "https://wa.me/$digits?text=${Uri.encode(message)}"
            )

            val direct = Intent(
                Intent.ACTION_VIEW,
                uri
            ).setPackage("com.whatsapp")

            if (direct.resolveActivity(packageManager) != null) {
                startActivity(direct)

                return "Открыл чат с $target " +
                    "и подготовил текст. " +
                    "Отправка остаётся за тобой."
            }
        }

        val text = if (message.isBlank()) {
            "Сообщение для $target"
        } else {
            message
        }

        val intent = Intent(
            Intent.ACTION_SEND
        ).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, text)
        }

        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)

            return "Открыл WhatsApp с текстом. " +
                "Выбери контакт и нажми отправить."
        }

        return "WhatsApp не установлен или недоступен."
    }

    private fun openWifiPanel() {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            startActivity(
                Intent(Settings.Panel.ACTION_WIFI)
            )
        } else {
            startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS)
            )
        }
    }

    private fun toggleTorch(): String {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA)
            )

            return "Нужно разрешение на фонарик. " +
                "Разреши доступ и повтори команду."
        }

        val manager =
            getSystemService(CAMERA_SERVICE) as CameraManager

        if (torchId == null) {
            torchId = manager.cameraIdList.firstOrNull {
                id ->
                manager.getCameraCharacteristics(id).get(
                    android.hardware.camera2.CameraCharacteristics
                        .FLASH_INFO_AVAILABLE
                ) == true
            }
        }

        val id = torchId
            ?: return "На этом устройстве нет фонарика."

        torchOn = !torchOn

        manager.setTorchMode(id, torchOn)

        return if (torchOn) {
            "Фонарик включён."
        } else {
            "Фонарик выключен."
        }
    }

    private fun localReply(text: String): String {
        val s = text.lowercase(Locale.ROOT)

        return when {
            s.contains("привет") ||
                s.contains("здравств") ->
                "Привет. Я Jarvis. " +
                    "Пока работаю в локальном режиме команд."

            s.contains("как дела") ->
                "Работаю. Для приложения на телефоне " +
                    "это уже неплохое достижение."

            s.contains("что ты умеешь") ||
                s.contains("помощь") ->
                "Могу открывать поддерживаемые приложения, " +
                    "запускать набор номера, готовить текст " +
                    "для WhatsApp, открывать настройки Wi-Fi " +
                    "и мобильной сети, управлять фонариком " +
                    "и будильником."

            else ->
                "Команду понял как обычный текст. " +
                    "Для свободного диалога уровня ChatGPT " +
                    "нужно подключить локальную языковую модель."
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun JarvisScreen(
    onCommand: (String) -> String,
    onVoice: ((String) -> Unit) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "Система готова. Я работаю локально " +
                    "с командами устройства. " +
                    "Свободная LLM пока не подключена.",
                false
            )
        )
    }

    fun send(text: String) {
        val command = text.trim()

        if (command.isEmpty()) return

        messages.add(
            ChatMessage(command, true)
        )

        input = ""

        val answer = onCommand(command)

        messages.add(
            ChatMessage(answer, false)
        )
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Night,
            surface = Panel,
            primary = Accent,
            onBackground = TextMain,
            onSurface = TextMain
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B1424),
                            Night,
                            Color(0xFF050811)
                        )
                    )
                )
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 18.dp,
                        bottom = 14.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Accent,
                                    Color(0xFF567CFF)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Memory,
                        contentDescription = null,
                        tint = Night,
                        modifier = Modifier.size(27.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "JARVIS",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextMain
                    )

                    Text(
                        "LOCAL ASSISTANT  •  READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = Accent
                    )
                }

                Icon(
                    Icons.Default.WifiTethering,
                    contentDescription = "Локальный режим",
                    tint = Accent
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatusPill("ЛОКАЛЬНО", Accent)
                StatusPill("ГОЛОС", TextMuted)
                StatusPill("КОМАНДЫ", TextMuted)
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(
                    bottom = 16.dp
                )
            ) {
                items(messages) { message ->
                    ChatBubble(message)
                }
            }

            AnimatedVisibility(
                visible = listening
            ) {
                Text(
                    "Слушаю голосовую команду…",
                    color = Accent,
                    modifier = Modifier.padding(
                        bottom = 8.dp
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF111C2D))
                    .padding(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickCommand("Открой YouTube") {
                        send("Открой YouTube")
                    }

                    QuickCommand("Wi-Fi") {
                        send("Включи Wi-Fi")
                    }

                    QuickCommand("Фонарик") {
                        send("Включи фонарик")
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            listening = true

                            onVoice { spoken ->
                                listening = false
                                send(spoken)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = "Голосовой ввод",
                            tint = Accent
                        )
                    }

                    TextField(
                        value = input,
                        onValueChange = {
                            input = it
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                "Напиши Jarvis…",
                                color = TextMuted
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = Accent
                        ),
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                send(input)
                            }
                        ),
                        maxLines = 4
                    )

                    IconButton(
                        onClick = {
                            send(input)
                        }
                    ) {
                        Icon(
                            Icons.Default.Send,
                            contentDescription = "Отправить",
                            tint = Accent
                        )
                    }
                }
            }

            Text(
                "Фоновое wake-word прослушивание " +
                    "пока не включено.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(
                    vertical = 10.dp
                )
            )
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    color: Color
) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.09f))
            .padding(
                horizontal = 10.dp,
                vertical = 6.dp
            )
    )
}

@Composable
private fun ChatBubble(
    message: ChatMessage
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) {
            Arrangement.End
        } else {
            Arrangement.Start
        }
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (message.fromUser) {
                            20.dp
                        } else {
                            5.dp
                        },
                        bottomEnd = if (message.fromUser) {
                            5.dp
                        } else {
                            20.dp
                        }
                    )
                )
                .background(
                    if (message.fromUser) {
                        Color(0xFF173B55)
                    } else {
                        Color(0xFF152033)
                    }
                )
                .padding(
                    horizontal = 15.dp,
                    vertical = 12.dp
                )
        ) {
            if (!message.fromUser) {
                Text(
                    "JARVIS",
                    color = Accent,
                    style = MaterialTheme.typography.labelSmall
                )

                Spacer(Modifier.height(4.dp))
            }

            Text(
                message.text,
                color = TextMain,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun QuickCommand(
    label: String,
    action: () -> Unit
) {
    TextButton(
        onClick = action,
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(
            horizontal = 4.dp,
            vertical = 2.dp
        )
    ) {
        Text(
            label,
            color = Accent,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}
