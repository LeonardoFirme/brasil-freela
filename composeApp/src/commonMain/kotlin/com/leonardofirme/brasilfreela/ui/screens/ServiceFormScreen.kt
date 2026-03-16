// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/ServiceFormScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
fun ServiceFormScreen(
    serviceId: String? = null,
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val firestore = Firebase.firestore
    val auth = Firebase.auth

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var oldPrice by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(true) }

    var expandType by remember { mutableStateOf(false) }
    val typeOptions = listOf("Remoto", "Presencial")
    var selectedType by remember { mutableStateOf(typeOptions[0]) }

    var expandCategory by remember { mutableStateOf(false) }
    val categories = listOf("Desenvolvimento Web", "Desenvolvimento Mobile", "Design Gráfico", "Marketing Digital", "Edição de Vídeo", "Redação e Tradução", "Consultoria de Negócios", "Suporte Técnico", "Fotografia", "Educação e Aulas", "Outros")
    var selectedCategory by remember { mutableStateOf(categories.last()) }

    var isLoading by remember { mutableStateOf(serviceId != null) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(serviceId) {
        if (serviceId != null) {
            try {
                val doc = firestore.collection("services").document(serviceId).get()
                name = doc.get<String>("nome") ?: ""
                description = doc.get<String>("descricao") ?: ""
                price = doc.get<String>("preco") ?: ""
                oldPrice = price
                selectedType = doc.get<String>("tipo") ?: "Remoto"
                selectedCategory = doc.get<String>("categoria") ?: "Outros"
                isActive = doc.get<Boolean>("ativo") ?: true
            } catch (_: Exception) {
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(text = if (serviceId == null) "Novo Serviço" else "Editar Serviço", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color(0xFFFFC000)) }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Título do serviço") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000)))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descrição detalhada") }, modifier = Modifier.fillMaxWidth().height(120.dp), shape = RoundedCornerShape(8.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000)))

                OutlinedTextField(
                    value = price,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.isEmpty()) {
                            price = ""
                        } else {
                            val value = digits.toDouble() / 100
                            val formatted = value.toString().split(".")
                            val integers = formatted[0]
                            val decimals = if (formatted.size > 1) formatted[1].padEnd(2, '0').take(2) else "00"
                            price = "R$ $integers,$decimals"
                        }
                    },
                    label = { Text("Valor") },
                    placeholder = { Text("R$ 0,00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                )

                ExposedDropdownMenuBox(expanded = expandCategory, onExpandedChange = { expandCategory = !expandCategory }) {
                    OutlinedTextField(value = selectedCategory, onValueChange = {}, readOnly = true, label = { Text("Categoria") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandCategory) }, modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000)))
                    ExposedDropdownMenu(expanded = expandCategory, onDismissRequest = { expandCategory = false }) {
                        categories.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { selectedCategory = option; expandCategory = false }) }
                    }
                }

                ExposedDropdownMenuBox(expanded = expandType, onExpandedChange = { expandType = !expandType }) {
                    OutlinedTextField(value = selectedType, onValueChange = {}, readOnly = true, label = { Text("Tipo de serviço") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandType) }, modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000)))
                    ExposedDropdownMenu(expanded = expandType, onDismissRequest = { expandType = false }) {
                        typeOptions.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { selectedType = option; expandType = false }) }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Status do serviço", fontWeight = FontWeight.Bold)
                        Text(text = if (isActive) "Ativo (Visível para contratantes)" else "Inativo (Oculto)", fontSize = 12.sp, color = Color.Gray)
                    }
                    Switch(checked = isActive, onCheckedChange = { isActive = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFFC000)))
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (name.isBlank() || price.isBlank()) return@Button
                        isSaving = true
                        scope.launch {
                            try {
                                val userId = auth.currentUser?.uid ?: ""
                                if (userId.isEmpty()) {
                                    isSaving = false
                                    return@launch
                                }

                                val data = mutableMapOf(
                                    "userId" to userId,
                                    "nome" to name,
                                    "descricao" to description,
                                    "preco" to price,
                                    "tipo" to selectedType,
                                    "ativo" to isActive,
                                    "categoria" to selectedCategory
                                )

                                if (serviceId != null && price != oldPrice) {
                                    data["priceChanged"] = true
                                }

                                if (serviceId == null) {
                                    // Criação simples sem merge (ID automático)
                                    firestore.collection("services").add(data)
                                } else {
                                    // Edição com merge para não sobrescrever campos inesperados
                                    firestore.collection("services").document(serviceId).set(data, merge = true)
                                }
                                onNavigateBack()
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
                        Text(text = if (serviceId == null) "Publicar serviço" else "Salvar alterações", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}