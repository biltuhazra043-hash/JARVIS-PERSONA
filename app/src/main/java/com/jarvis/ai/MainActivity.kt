package com.jarvis.ai

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jarvis.ai.telegram.TelegramBotService
import com.jarvis.ai.ui.ChatViewModel
import com.jarvis.ai.ui.SettingsViewModel
import com.jarvis.ai.voice.WakeWordService

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* results handled implicitly - user can retry the action */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())

        setContent {
            MaterialTheme {
                JarvisRoot()
            }
        }
    }
}

@Composable
fun JarvisRoot() {
    var tab by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Chat") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Settings") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Setup") })
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (tab) {
                0 -> ChatScreen()
                1 -> SettingsScreen()
                else -> SetupScreen()
            }
        }
    }
}

@Composable
fun ChatScreen(viewModel: ChatViewModel = viewModel()) {
    val messages by viewModel.messages.collectAsState()
    val thinking by viewModel.thinking.collectAsState()
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(messages) { item ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(
                        text = (if (item.fromUser) "Tum: " else "Jarvis: ") + item.text,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            if (thinking) {
                item { Text("Jarvis soch raha hai...", modifier = Modifier.padding(8.dp)) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Jarvis se kuch pucho...") }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = {
                viewModel.sendMessage(input)
                input = ""
            }) { Text("Send") }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp)
    ) {
        Text("AI Provider", style = MaterialTheme.typography.titleMedium)
        Row {
            listOf("openrouter", "ollama", "custom").forEach { p ->
                FilterChip(
                    selected = state.provider == p,
                    onClick = { viewModel.update { it.copy(provider = p) } },
                    label = { Text(p) },
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("OpenRouter", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = state.openRouterApiKey,
            onValueChange = { viewModel.update { s -> s.copy(openRouterApiKey = it) } },
            label = { Text("API Key (openrouter.ai/keys)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.openRouterModel,
            onValueChange = { viewModel.update { s -> s.copy(openRouterModel = it) } },
            label = { Text("Model (e.g. openrouter/auto, anthropic/claude-3.5-sonnet)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Ollama (local/self-hosted)", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = state.ollamaBaseUrl,
            onValueChange = { viewModel.update { s -> s.copy(ollamaBaseUrl = it) } },
            label = { Text("Server URL") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.ollamaModel,
            onValueChange = { viewModel.update { s -> s.copy(ollamaModel = it) } },
            label = { Text("Model (e.g. llama3, mistral)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Custom OpenAI-compatible API", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = state.customBaseUrl,
            onValueChange = { viewModel.update { s -> s.copy(customBaseUrl = it) } },
            label = { Text("Full chat/completions URL") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.customApiKey,
            onValueChange = { viewModel.update { s -> s.copy(customApiKey = it) } },
            label = { Text("API Key (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.customModel,
            onValueChange = { viewModel.update { s -> s.copy(customModel = it) } },
            label = { Text("Model name") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Persona / Brain", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = state.personaPrompt,
            onValueChange = { viewModel.update { s -> s.copy(personaPrompt = it) } },
            label = { Text("System prompt") },
            modifier = Modifier.fillMaxWidth().height(120.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("Telegram Bot", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = state.telegramBotToken,
            onValueChange = { viewModel.update { s -> s.copy(telegramBotToken = it) } },
            label = { Text("Bot token (from @BotFather)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.telegramAllowedChatId,
            onValueChange = { viewModel.update { s -> s.copy(telegramAllowedChatId = it) } },
            label = { Text("Your chat id (only this id gets replies)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hey Jarvis wake word")
            Spacer(modifier = Modifier.weight(1f))
            Switch(
                checked = state.wakeWordEnabled,
                onCheckedChange = { viewModel.update { s -> s.copy(wakeWordEnabled = it) } }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { viewModel.save() }, modifier = Modifier.fillMaxWidth()) {
            Text("Save")
        }
    }
}

@Composable
fun SetupScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Setup steps", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val intent = Intent(context, WakeWordService::class.java)
                ContextCompat.startForegroundService(context, intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("1. Start \"Hey Jarvis\" listener") }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                val intent = Intent(context, TelegramBotService::class.java)
                ContextCompat.startForegroundService(context, intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("2. Start Telegram bot") }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("3. Enable Accessibility (device control)") }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                }.onFailure {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("4. Set Jarvis as default Assistant app") }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Note: step 4 ka exact settings path phone brand ke hisaab se alag " +
                "hota hai - agar seedha nahi khule, to Settings me \"Digital " +
                "assistant app\" ya \"Assist & voice input\" search karo aur Jarvis " +
                "AI select karo."
        )
    }
}
