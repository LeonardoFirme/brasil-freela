// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/PublicProfileScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileScreen(
    userId: String,
    onNavigateBack: () -> Unit,
    onStartChat: (String, String) -> Unit
) {
    val firestore = Firebase.firestore
    val uriHandler = LocalUriHandler.current

    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var cidadeEstado by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(userId) {
        try {
            val doc = firestore.collection("users").document(userId).get()
            nome = doc.get<String>("nome") ?: ""
            email = doc.get<String>("email") ?: ""
            whatsapp = doc.get<String>("whatsapp") ?: ""
            val city = doc.get<String>("cidade") ?: ""
            val state = doc.get<String>("estado") ?: ""
            cidadeEstado = if (city.isNotEmpty()) "$city / $state" else "Não informado"
        } catch (_: Exception) {
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Perfil do Profissional", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White,
        bottomBar = {
            if (!isLoading) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 8.dp,
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp).navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (whatsapp.isNotBlank()) {
                                    val cleanNumber = whatsapp.filter { it.isDigit() }
                                    val url = "https://api.whatsapp.com/send?phone=55$cleanNumber"
                                    try {
                                        uriHandler.openUri(url)
                                    } catch (_: Exception) {}
                                }
                            },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFC000))
                        ) {
                            Icon(Icons.Default.Phone, null, tint = Color(0xFFFFC000))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("WhatsApp", color = Color.Black)
                        }

                        Button(
                            onClick = { onStartChat(userId, nome) },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC000))
                        ) {
                            Icon(Icons.Default.Chat, null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Chat", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFFFC000))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(32.dp))

                Surface(
                    modifier = Modifier.size(120.dp),
                    shape = CircleShape,
                    color = Color(0xFFF3F4F6)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(60.dp), tint = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(nome, fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color(0xFF1F2937))
                Text("Freelancer verificado", color = Color(0xFF10B981), fontSize = 14.sp, fontWeight = FontWeight.Medium)

                Spacer(modifier = Modifier.height(40.dp))

                InfoSection(label = "Localização", value = cidadeEstado)
                InfoSection(label = "E-mail de contato", value = email)
                InfoSection(label = "WhatsApp", value = if (whatsapp.isBlank()) "Não informado" else whatsapp)

                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

@Composable
private fun InfoSection(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(label, color = Color.Gray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color(0xFF1F2937))
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = Color(0xFFF3F4F6))
    }
}