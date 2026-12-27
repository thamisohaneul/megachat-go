package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.viewmodel.MegaAICopilotViewModel

@Composable
fun MegaAICopilotScreen(viewModel: MegaAICopilotViewModel = viewModel()) {
    var text by remember { mutableStateOf("") }
    val response by viewModel.chatState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ask MegaAI Copilot") }
        )
        Button(
            onClick = { viewModel.sendMessage(text) },
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Send")
        }
        Text(
            text = remember(response) {
                com.example.ui.components.formatMegaRichText(response)
            },
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}
