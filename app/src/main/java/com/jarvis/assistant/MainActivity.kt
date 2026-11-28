package com.jarvis.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.automation.IntentRouter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var input by remember { mutableStateOf("") }
                var result by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Jarvis", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(16.dp))
                    TextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("Команда") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        val intent = IntentRouter.route(input)
                        result = "Действие: ${intent.actionType}\nЦель: ${intent.target ?: "нет"}"
                    }) {
                        Text("Проверить")
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(result)
                }
            }
        }
    }
}
