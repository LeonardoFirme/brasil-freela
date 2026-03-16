// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/FavoritesScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPublicProfile: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val firestore = Firebase.firestore
    val auth = Firebase.auth
    val currentUid = auth.currentUser?.uid ?: ""

    var favoriteServices by remember { mutableStateOf<List<HomeServiceItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(currentUid) {
        if (currentUid.isNotEmpty()) {
            firestore.collection("users").document(currentUid).collection("favorites")
                .snapshots().collect { snapshot ->
                    val ids = snapshot.documents.map { it.id }

                    if (ids.isEmpty()) {
                        favoriteServices = emptyList()
                        isLoading = false
                        return@collect
                    }

                    try {
                        val deferredServices = ids.map { serviceId ->
                            scope.async {
                                try {
                                    val doc = firestore.collection("services").document(serviceId).get()

                                    // Se o documento não existe mais no Firestore
                                    if (!doc.exists) {
                                        // Limpeza automática: Remove a referência órfã do usuário
                                        firestore.collection("users").document(currentUid)
                                            .collection("favorites").document(serviceId).delete()
                                        return@async null
                                    }

                                    val uId: String = doc.get("userId")
                                    val userDoc = firestore.collection("users").document(uId).get()

                                    HomeServiceItem(
                                        id = doc.id,
                                        nome = doc.get("nome"),
                                        userId = uId,
                                        preco = doc.get("preco"),
                                        categoria = doc.get("categoria"),
                                        tipo = doc.get("tipo"),
                                        cidade = userDoc.get("cidade"),
                                        estado = userDoc.get("estado"),
                                        isFavorite = true
                                    )
                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }

                        favoriteServices = deferredServices.awaitAll().filterNotNull()
                    } catch (_: Exception) {
                        favoriteServices = emptyList()
                    } finally {
                        isLoading = false
                    }
                }
        } else {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Meus Favoritos", fontWeight = FontWeight.Black, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color.White
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding).background(Color.White)) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color(0xFFFFC000))
            } else if (favoriteServices.isEmpty()) {
                EmptyFavoritesState()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(favoriteServices) { service ->
                        FavoriteListItem(
                            service = service,
                            onClick = { onNavigateToPublicProfile(service.userId) },
                            onRemove = {
                                scope.launch {
                                    try {
                                        firestore.collection("users").document(currentUid)
                                            .collection("favorites").document(service.id).delete()
                                    } catch (_: Exception) {}
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteListItem(
    service: HomeServiceItem,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        color = Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(Color(0xFFEEEEEE), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Bolt, null, tint = Color(0xFFFFC000))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = service.nome, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = service.categoria, color = Color.Gray, fontSize = 12.sp)
                Text(text = service.preco, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFFFFC000))
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Favorite, null, tint = Color.Red)
            }
        }
    }
}

@Composable
private fun EmptyFavoritesState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.HeartBroken, null, modifier = Modifier.size(64.dp), tint = Color(0xFFE5E7EB))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Sua lista está vazia", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(
            "Salve os serviços que você mais gostou para visualizá-los aqui depois.",
            fontSize = 14.sp, color = Color.Gray, textAlign = TextAlign.Center
        )
    }
}