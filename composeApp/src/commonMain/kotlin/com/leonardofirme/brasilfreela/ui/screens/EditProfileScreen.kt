// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/EditProfileScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(onNavigateBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val auth = Firebase.auth
    val firestore = Firebase.firestore
    val currentUser = auth.currentUser

    var nome by remember { mutableStateOf("") }
    var endereco by remember { mutableStateOf("") }
    var cidade by remember { mutableStateOf("") }
    var estado by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }

    var isSaving by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            try {
                val doc = firestore.collection("users").document(currentUser.uid).get()
                if (doc.exists) {
                    nome = doc.get<String>("nome") ?: ""
                    whatsapp = doc.get<String>("whatsapp") ?: ""
                    endereco = doc.get<String>("endereco") ?: ""
                    cidade = doc.get<String>("cidade") ?: ""
                    estado = doc.get<String>("estado") ?: ""
                }
            } catch (_: Exception) {
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Editar Perfil", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFFFFC000))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome Completo") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                )

                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 11) {
                            whatsapp = when {
                                digits.length <= 2 -> digits
                                digits.length <= 7 -> "(${digits.take(2)}) ${digits.drop(2)}"
                                else -> "(${digits.take(2)}) ${digits.substring(2, 7)}-${digits.drop(7)}"
                            }
                        }
                    },
                    label = { Text("WhatsApp") },
                    placeholder = { Text("(00) 00000-0000") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                )

                OutlinedTextField(
                    value = endereco,
                    onValueChange = { endereco = it },
                    label = { Text("Endereço Completo") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = cidade,
                        onValueChange = { cidade = it },
                        label = { Text("Cidade") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isSaving,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                    )

                    OutlinedTextField(
                        value = estado,
                        onValueChange = { if (it.length <= 2) estado = it.uppercase() },
                        label = { Text("UF") },
                        modifier = Modifier.width(80.dp),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isSaving,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (nome.isBlank()) return@Button
                        isSaving = true
                        scope.launch {
                            try {
                                if (currentUser != null) {
                                    val data = mapOf(
                                        "nome" to nome,
                                        "whatsapp" to whatsapp,
                                        "endereco" to endereco,
                                        "cidade" to cidade,
                                        "estado" to estado
                                    )
                                    firestore.collection("users").document(currentUser.uid).set(data, merge = true)
                                    onNavigateBack()
                                }
                            } catch (_: Exception) {
                                isSaving = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = !isSaving,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC000))
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black, strokeWidth = 2.dp)
                    } else {
                        Text("Salvar Alterações", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}