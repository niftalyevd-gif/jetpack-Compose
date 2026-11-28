package com.user.jarviscompose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                JarvisScreen()
            }
        }
    }
}

@Composable
fun JarvisScreen() {
    var statusText by remember { mutableStateOf("Джарвис готов") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05080F))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = statusText,
            color = Color(0xFF00E5FF),
            modifier = Modifier.padding(top = 16.dp)
        )
        
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text("Сфера Джарвиса (заглушка)", color = Color.White)
        }
        
        TextField(
            value = "",
            onValueChange = {},
            placeholder = { Text("Напишите Джарвису...", color = Color.Gray) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
