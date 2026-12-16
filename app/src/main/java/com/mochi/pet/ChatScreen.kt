package com.mochi.pet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.google.firebase.functions.FirebaseFunctions

private data class ChatMessage(val fromUser: Boolean, val text: String)

@Composable
fun ChatScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val messages = remember {
        mutableStateListOf(ChatMessage(false, "Meow! Main Mochi hoon. Mujhse kuch bhi poochho!"))
    }
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun sendMessage() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        if (FirebaseApp.getApps(context).isEmpty()) {
            error = "Connect this app to your Firebase project before chatting."
            return
        }

        val conversation = (messages.toList() + ChatMessage(true, text)).takeLast(12)
        messages.add(ChatMessage(true, text))
        input = ""
        error = null
        sending = true

        val history = conversation.map {
            mapOf("role" to if (it.fromUser) "user" else "model", "text" to it.text)
        }
        FirebaseFunctions.getInstance("us-central1")
            .getHttpsCallable("mochiChat")
            .call(mapOf("history" to history))
            .addOnSuccessListener { result ->
                val reply = (result.getData() as? Map<*, *>)?.get("reply") as? String
                if (reply.isNullOrBlank()) {
                    error = "Mochi received an empty reply. Please try again."
                } else {
                    messages.add(ChatMessage(false, reply))
                }
            }
            .addOnFailureListener { exception ->
                error = exception.localizedMessage ?: "Mochi couldn't reply. Please try again."
            }
            .addOnCompleteListener {
                sending = false
            }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Chat with Mochi", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages) { message ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (message.fromUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        )
                    ) {
                        Text(message.text, Modifier.padding(12.dp))
                    }
                }
            }
            if (sending) {
                item { Text("Mochi is thinking…", style = MaterialTheme.typography.bodySmall) }
            }
        }
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask Mochi something…") },
                enabled = !sending,
                maxLines = 4
            )
            Button(onClick = { sendMessage() }, enabled = input.isNotBlank() && !sending) {
                Text("Send")
            }
        }
    }
}
