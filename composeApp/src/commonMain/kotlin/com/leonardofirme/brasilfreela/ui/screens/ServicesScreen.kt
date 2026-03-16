// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/ServicesScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.where
import kotlinx.coroutines.launch

data class ServiceItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: String = "",
    val category: String = "",
    val isActive: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToEdit: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val firestore = Firebase.firestore
    val auth = Firebase.auth

    var allServices by remember { mutableStateOf<List<ServiceItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var currentPage by remember { mutableStateOf(0) }
    val itemsPerPage = 10

    var isLoading by remember { mutableStateOf(true) }
    var serviceToDelete by remember { mutableStateOf<ServiceItem?>(null) }

    LaunchedEffect(Unit) {
        val userId = auth.currentUser?.uid
        if (userId != null) {
            firestore.collection("services")
                .where { "userId" equalTo userId }
                .snapshots()
                .collect { snapshot ->
                    allServices = snapshot.documents.map { doc ->
                        ServiceItem(
                            id = doc.id,
                            name = doc.get<String>("nome") ?: "",
                            description = doc.get<String>("descricao") ?: "",
                            price = doc.get<String>("preco") ?: "",
                            category = doc.get<String>("categoria") ?: "",
                            isActive = doc.get<Boolean>("ativo") ?: true
                        )
                    }
                    isLoading = false
                }
        }
    }

    val filteredServices = allServices.filter { it.name.contains(searchQuery, ignoreCase = true) }
    val totalPages = if (filteredServices.isEmpty()) 1 else (filteredServices.size + itemsPerPage - 1) / itemsPerPage
    val pagedServices = filteredServices.drop(currentPage * itemsPerPage).take(itemsPerPage)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Meus Serviços", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreate,
                containerColor = Color(0xFFFFC000),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, null, tint = Color.Black)
            }
        },
        containerColor = Color.White
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(Color.White)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it; currentPage = 0 },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                placeholder = { Text("Pesquisar serviço...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFFFFC000),
                    unfocusedBorderColor = Color(0xFFF3F4F6),
                    focusedContainerColor = Color(0xFFF9FAFB),
                    unfocusedContainerColor = Color(0xFFF9FAFB)
                )
            )

            Box(modifier = Modifier.weight(1f)) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color(0xFFFFC000))
                } else if (filteredServices.isEmpty()) {
                    EmptyServicesState()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(pagedServices) { service ->
                            ServiceCard(
                                service = service,
                                onEdit = { onNavigateToEdit(service.id) },
                                onDelete = { serviceToDelete = service }
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { if (currentPage > 0) currentPage-- },
                                    enabled = currentPage > 0
                                ) { Text("Anterior", color = if (currentPage > 0) Color.Black else Color.Gray) }

                                Text("${currentPage + 1} de $totalPages", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                                TextButton(
                                    onClick = { if (currentPage < totalPages - 1) currentPage++ },
                                    enabled = currentPage < totalPages - 1
                                ) { Text("Próximo", color = if (currentPage < totalPages - 1) Color.Black else Color.Gray) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (serviceToDelete != null) {
        AlertDialog(
            onDismissRequest = { serviceToDelete = null },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            firestore.collection("services").document(serviceToDelete?.id ?: "").delete()
                            serviceToDelete = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) { Text("Excluir", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { serviceToDelete = null }) { Text("Cancelar", color = Color.Gray) } },
            title = { Text("Confirmar exclusão", fontWeight = FontWeight.Black) },
            text = { Text("Deseja realmente excluir o serviço \"${serviceToDelete?.name}\"?") },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
private fun ServiceCard(service: ServiceItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuExpandido by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFF9FAFB),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(service.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(if (service.isActive) Color(0xFF10B981) else Color.Gray, CircleShape))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (service.isActive) "Ativo" else "Inativo", fontSize = 12.sp, color = Color.Gray)
                }
            }
            Box {
                IconButton(onClick = { menuExpandido = true }) { Icon(Icons.Default.MoreVert, null) }
                DropdownMenu(expanded = menuExpandido, onDismissRequest = { menuExpandido = false }) {
                    DropdownMenuItem(text = { Text("Editar") }, onClick = { menuExpandido = false; onEdit() })
                    DropdownMenuItem(text = { Text("Excluir", color = Color.Red) }, onClick = { menuExpandido = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun EmptyServicesState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.DesignServices, null, modifier = Modifier.size(64.dp), tint = Color(0xFFE5E7EB))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Nenhum serviço encontrado", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("Tente buscar por outro termo.", fontSize = 14.sp, color = Color.Gray, textAlign = TextAlign.Center)
    }
}