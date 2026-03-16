// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/ChatScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.Direction
import dev.gitlive.firebase.firestore.where
import dev.gitlive.firebase.firestore.Timestamp
import dev.gitlive.firebase.firestore.FieldValue
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class Message(
    val id: String = "",
    val text: String = "",
    val senderId: String = "",
    val timestamp: Long = 0L,
    val isFromMe: Boolean = false
)

data class ChatConversation(
    val id: String = "",
    val participantName: String = "",
    val lastMessage: String = "",
    val otherUserId: String = "",
    val lastUpdate: Long = 0L
)

fun formatTimeOnly(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return try {
        val instant = Instant.fromEpochMilliseconds(timestamp)
        val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        "${dateTime.hour.toString().padStart(2, '0')}:${dateTime.minute.toString().padStart(2, '0')}"
    } catch (_: Exception) { "" }
}

fun formatFullDate(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return try {
        val instant = Instant.fromEpochMilliseconds(timestamp)
        val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
        "${dateTime.dayOfMonth.toString().padStart(2, '0')}/${dateTime.monthNumber.toString().padStart(2, '0')} ${dateTime.hour.toString().padStart(2, '0')}:${dateTime.minute.toString().padStart(2, '0')}"
    } catch (_: Exception) { "" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(userName: String, onNavigateBack: () -> Unit) {
    val auth = Firebase.auth
    val firestore = Firebase.firestore
    val currentUserId = auth.currentUser?.uid ?: ""
    val targetName = userName.substringBefore("|")
    val targetId = userName.substringAfter("|", "")

    var selectedChatId by remember { mutableStateOf<String?>(null) }
    var selectedOtherUserId by remember { mutableStateOf("") }
    var isCheckingChat by remember { mutableStateOf(false) }

    LaunchedEffect(userName) {
        if (userName != "Mensagens" && targetId.isNotEmpty() && !isCheckingChat) {
            isCheckingChat = true
            try {
                val query = firestore.collection("chats").where { "participants" contains currentUserId }.get()
                val existingChat = query.documents.find { doc ->
                    val parts: List<String> = doc.get("participants")
                    parts.contains(targetId)
                }

                if (existingChat != null) {
                    selectedChatId = existingChat.id
                    selectedOtherUserId = targetId
                } else {
                    val newChatRef = firestore.collection("chats").add(mapOf(
                        "name" to targetName,
                        "participants" to listOf(currentUserId, targetId),
                        "lastMessage" to "",
                        "lastUpdate" to FieldValue.serverTimestamp
                    ))
                    selectedChatId = newChatRef.id
                    selectedOtherUserId = targetId
                }
            } catch (_: Exception) { } finally { isCheckingChat = false }
        }
    }

    if (selectedChatId == null) {
        var conversations by remember { mutableStateOf<List<ChatConversation>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }

        LaunchedEffect(Unit) {
            try {
                firestore.collection("chats")
                    .where { "participants" contains currentUserId }
                    .snapshots()
                    .collect { snapshot ->
                        val list = mutableListOf<ChatConversation>()
                        snapshot.documents.forEach { doc ->
                            val participants: List<String> = doc.get("participants")
                            val otherId = participants.firstOrNull { it != currentUserId } ?: ""
                            val otherUserDoc = firestore.collection("users").document(otherId).get()
                            val realName = otherUserDoc.get<String?>("nome") ?: "Usuario"
                            val ts = doc.get<Timestamp?>("lastUpdate")

                            list.add(ChatConversation(
                                id = doc.id,
                                participantName = realName,
                                lastMessage = doc.get<String?>("lastMessage") ?: "",
                                otherUserId = otherId,
                                lastUpdate = ts?.let { it.seconds * 1000 } ?: 0L
                            ))
                        }
                        conversations = list.sortedByDescending { it.lastUpdate }
                        isLoading = false
                    }
            } catch (_: Exception) { isLoading = false }
        }

        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Mensagens", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            },
            containerColor = Color.White
        ) { padding ->
            if (isLoading || isCheckingChat) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFFFFC000)) }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                    items(conversations) { chat ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedChatId = chat.id
                                selectedOtherUserId = chat.otherUserId
                            }.padding(horizontal = 24.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(modifier = Modifier.size(48.dp), shape = CircleShape, color = Color(0xFFF5F5F5)) {
                                Box(contentAlignment = Alignment.Center) { Text(chat.participantName.take(1).uppercase(), fontWeight = FontWeight.Bold) }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(chat.participantName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    if (chat.lastUpdate > 0L) {
                                        Text(formatTimeOnly(chat.lastUpdate), color = Color.Gray, fontSize = 11.sp)
                                    }
                                }
                                Text(chat.lastMessage, color = Color.Gray, fontSize = 14.sp, maxLines = 1)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp), color = Color(0xFFF3F4F6))
                    }
                }
            }
        }
    } else {
        MessageListScreen(
            chatId = selectedChatId!!,
            otherUserId = selectedOtherUserId,
            currentUserId = currentUserId,
            onBack = { if (userName != "Mensagens") onNavigateBack() else selectedChatId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageListScreen(chatId: String, otherUserId: String, currentUserId: String, onBack: () -> Unit) {
    val firestore = Firebase.firestore
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var textState by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var otherUserName by remember { mutableStateOf("Carregando...") }
    var statusDisplay by remember { mutableStateOf("Visto recentemente") }

    LaunchedEffect(otherUserId) {
        if (otherUserId.isNotEmpty()) {
            try {
                firestore.collection("users").document(otherUserId).snapshots().collect { doc ->
                    if (doc.exists) {
                        otherUserName = doc.get<String?>("nome") ?: "Usuario"
                        val online = doc.get<Boolean?>("online") ?: false
                        val lastSeenTs = doc.get<Timestamp?>("lastSeen")
                        statusDisplay = if (online) "Online" else if (lastSeenTs != null) "Visto em ${formatFullDate(lastSeenTs.seconds * 1000)}" else "Visto recentemente"
                    }
                }
            } catch (_: Exception) { }
        }
    }

    LaunchedEffect(chatId) {
        firestore.collection("chats").document(chatId).collection("messages").orderBy("timestamp", Direction.ASCENDING).snapshots().collect { snapshot ->
            messages = snapshot.documents.map { doc ->
                val sId: String = doc.get("senderId")
                val ts = doc.get<Timestamp?>("timestamp")
                Message(
                    id = doc.id,
                    text = doc.get<String?>("text") ?: "",
                    senderId = sId,
                    timestamp = ts?.let { it.seconds * 1000 } ?: 0L,
                    isFromMe = sId == currentUserId
                )
            }
            if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(otherUserName, fontWeight = FontWeight.Black, fontSize = 16.sp)
                        Text(text = statusDisplay, fontSize = 11.sp, color = if (statusDisplay == "Online") Color(0xFF10B981) else Color.Gray)
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            ChatInput(
                text = textState,
                onValueChange = { textState = it },
                onSend = {
                    if (textState.isNotBlank()) {
                        val msgText = textState
                        textState = ""
                        scope.launch {
                            val data = mapOf("text" to msgText, "senderId" to currentUserId, "timestamp" to FieldValue.serverTimestamp)
                            firestore.collection("chats").document(chatId).collection("messages").add(data)
                            firestore.collection("chats").document(chatId).set(mapOf("lastMessage" to msgText, "lastUpdate" to FieldValue.serverTimestamp), merge = true)
                        }
                    }
                }
            )
        },
        containerColor = Color.White
    ) { padding ->
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 20.dp)) {
            items(messages) { message -> ChatBubble(message) }
        }
    }
}

@Composable
fun ChatBubble(message: Message) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = if (message.isFromMe) Alignment.End else Alignment.Start) {
        Surface(
            color = if (message.isFromMe) Color(0xFFFFC000) else Color(0xFFF3F4F6),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = if (message.isFromMe) 16.dp else 2.dp, bottomEnd = if (message.isFromMe) 2.dp else 16.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.End) {
                Text(text = message.text, fontSize = 14.sp, color = Color.Black)
                if (message.timestamp > 0L) {
                    Spacer(Modifier.height(2.dp))
                    Text(text = formatTimeOnly(message.timestamp), fontSize = 9.sp, color = Color.Black.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
fun ChatInput(text: String, onValueChange: (String) -> Unit, onSend: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), color = Color.White, shadowElevation = 8.dp) {
        Row(modifier = Modifier.padding(16.dp).navigationBarsPadding().imePadding(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = text, onValueChange = onValueChange, placeholder = { Text("Mensagem...") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000), unfocusedBorderColor = Color(0xFFE5E7EB), focusedContainerColor = Color(0xFFF9FAFB), unfocusedContainerColor = Color(0xFFF9FAFB)))
            Spacer(modifier = Modifier.width(12.dp))
            IconButton(onClick = onSend, modifier = Modifier.size(52.dp).background(Color(0xFFFFC000), CircleShape)) { Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.Black) }
        }
    }
}