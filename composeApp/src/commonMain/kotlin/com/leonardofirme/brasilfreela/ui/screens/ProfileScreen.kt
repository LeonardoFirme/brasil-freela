// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/ProfileScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit
) {
    val auth = Firebase.auth
    val firestore = Firebase.firestore
    val currentUser = auth.currentUser

    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var endereco by remember { mutableStateOf("") }
    var cidadeEstado by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        if (currentUser != null) {
            try {
                val doc = firestore.collection("users").document(currentUser.uid).get()
                nome = doc.get<String>("nome") ?: ""
                email = doc.get<String>("email") ?: ""
                tipo = doc.get<String>("tipo") ?: ""
                whatsapp = doc.get<String>("whatsapp") ?: "Não informado"
                endereco = doc.get<String>("endereco") ?: "Não informado"

                val city = doc.get<String>("cidade") ?: ""
                val state = doc.get<String>("estado") ?: ""
                cidadeEstado = if (city.isNotEmpty() || state.isNotEmpty()) "$city / $state" else "Não informado"

            } catch (_: Exception) {
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Meu Perfil", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToEdit) {
                        Icon(Icons.Default.Edit, null, tint = Color(0xFF1F2937))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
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
                Spacer(modifier = Modifier.height(24.dp))

                Surface(
                    modifier = Modifier.size(100.dp),
                    shape = CircleShape,
                    color = Color(0xFFF3F4F6)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, null, modifier = Modifier.size(48.dp), tint = Color.LightGray)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(nome, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color(0xFF1F2937))
                Text(tipo, color = Color(0xFFFFC000), fontWeight = FontWeight.Bold, fontSize = 14.sp)

                Spacer(modifier = Modifier.height(40.dp))

                InfoRow(label = "E-mail", value = email)
                InfoRow(label = "WhatsApp", value = whatsapp)
                InfoRow(label = "Endereço", value = endereco)
                InfoRow(label = "Cidade / Estado", value = cidadeEstado)

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
    ) {
        Text(label, color = Color.Gray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Color(0xFF1F2937))
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = Color(0xFFF3F4F6))
    }
}