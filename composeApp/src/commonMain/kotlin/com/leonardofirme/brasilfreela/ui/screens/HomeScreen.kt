// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/HomeScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.firestore.where
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class HomeServiceItem(
    val id: String = "",
    val nome: String = "",
    val userId: String = "",
    val preco: String = "",
    val categoria: String = "",
    val tipo: String = "",
    val cidade: String = "",
    val estado: String = "",
    val isFavorite: Boolean = false
)

data class BannerData(val title: String, val subtitle: String, val color: Color)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userType: String,
    onLogout: () -> Unit,
    onNavigateToProjects: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToPublicProfile: (String) -> Unit,
    onNavigateToFavorites: () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val firestore = Firebase.firestore
    val auth = Firebase.auth
    val currentUid = auth.currentUser?.uid ?: ""

    var itemsList by remember { mutableStateOf<List<HomeServiceItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lastUnreadMessage by remember { mutableStateOf<ChatConversation?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todas") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var filterEstado by remember { mutableStateOf("") }
    var filterCidade by remember { mutableStateOf("") }
    val categories = listOf("Todas", "Desenvolvimento Web", "Design Gráfico", "Marketing Digital", "Edição de Vídeo", "Redação", "Consultoria")

    val pullToRefreshState = rememberPullToRefreshState()

    suspend fun loadData() {
        if (currentUid.isEmpty()) return
        try {
            val query = if (userType == "Freelancer") {
                firestore.collection("services").where { "userId" equalTo currentUid }
            } else {
                firestore.collection("services").where { "ativo" equalTo true }
            }

            val snapshot = query.get()
            val services = snapshot.documents.map { doc ->
                val uid: String = doc.get("userId")
                val userDoc = firestore.collection("users").document(uid).get()
                HomeServiceItem(
                    id = doc.id,
                    nome = doc.get("nome"),
                    userId = uid,
                    preco = doc.get("preco"),
                    categoria = doc.get("categoria"),
                    tipo = doc.get("tipo"),
                    cidade = userDoc.get("cidade"),
                    estado = userDoc.get("estado"),
                    isFavorite = favoriteIds.contains(doc.id)
                )
            }.reversed()

            val filtered = services.filter { service ->
                val matchesSearch = searchQuery.isEmpty() || service.nome.contains(searchQuery, ignoreCase = true)
                val matchesCategory = selectedCategory == "Todas" || service.categoria == selectedCategory
                val matchesEstado = filterEstado.isEmpty() || service.estado.contains(filterEstado, ignoreCase = true)
                val matchesCidade = filterCidade.isEmpty() || service.cidade.contains(filterCidade, ignoreCase = true)
                matchesSearch && matchesCategory && matchesEstado && matchesCidade
            }

            itemsList = if (userType == "Freelancer") filtered.take(5) else filtered.take(20)
        } catch (_: Exception) {}
    }

    LaunchedEffect(currentUid) {
        if (currentUid.isNotEmpty()) {
            firestore.collection("users").document(currentUid).collection("favorites")
                .snapshots().collect { snapshot ->
                    favoriteIds = snapshot.documents.map { it.id }.toSet()
                }
        }
    }

    LaunchedEffect(currentUid) {
        if (currentUid.isNotEmpty()) {
            firestore.collection("chats")
                .where { "participants" contains currentUid }
                .snapshots().collect { snapshot ->
                    val conversations = snapshot.documents.map { doc ->
                        val ts = doc.get<Timestamp?>("lastUpdate")
                        ChatConversation(
                            id = doc.id,
                            participantName = doc.get("name"),
                            lastMessage = doc.get("lastMessage"),
                            lastUpdate = ts?.let { it.seconds * 1000 } ?: 0L
                        )
                    }.sortedByDescending { it.lastUpdate }
                    lastUnreadMessage = conversations.firstOrNull { it.lastMessage.isNotEmpty() }
                }
        }
    }

    LaunchedEffect(userType, currentUid, favoriteIds, searchQuery, selectedCategory, filterEstado, filterCidade) {
        if (currentUid.isNotEmpty()) {
            isLoading = true
            loadData()
            isLoading = false
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color.White,
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier.width(300.dp)
            ) {
                SidebarContent(
                    userType = userType,
                    favoritesCount = favoriteIds.size,
                    onLogout = onLogout,
                    onProjectsClick = { scope.launch { drawerState.close(); onNavigateToProjects() } },
                    onChatClick = { scope.launch { drawerState.close(); onNavigateToChat() } },
                    onProfileClick = { scope.launch { drawerState.close(); onNavigateToProfile() } },
                    onFavoritesClick = { scope.launch { drawerState.close(); onNavigateToFavorites() } }
                )
            }
        }
    ) {
        Scaffold(
            topBar = { Header(onMenuClick = { scope.launch { drawerState.open() } }) },
            containerColor = Color.White
        ) { padding ->
            PullToRefreshBox(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                onRefresh = {
                    scope.launch {
                        isRefreshing = true
                        loadData()
                        delay(500)
                        isRefreshing = false
                    }
                },
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().background(Color.White),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item { FadeBannerCarousel() }

                    if (userType != "Freelancer") {
                        item {
                            Column(Modifier.padding(horizontal = 24.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("Buscar serviço...") },
                                        modifier = Modifier.weight(1f),
                                        leadingIcon = { Icon(Icons.Default.Search, null) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    IconButton(
                                        onClick = { showFilterSheet = true },
                                        modifier = Modifier.background(Color(0xFFF8F8F8), RoundedCornerShape(12.dp))
                                    ) { Icon(Icons.Default.Tune, null) }
                                }
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(categories) { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat) },
                                            shape = CircleShape,
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Color(0xFFFFC000),
                                                selectedLabelColor = Color.Black
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(Modifier.padding(horizontal = 24.dp)) {
                            Text(
                                text = if (userType == "Freelancer") "Meus últimos serviços" else "Profissionais disponíveis",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF1F2937)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    if (isLoading && !isRefreshing) {
                        item { Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) { CircularProgressIndicator(color = Color(0xFFFFC000)) } }
                    } else if (itemsList.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                                Text("Nenhum serviço encontrado.", color = Color.Gray, fontSize = 14.sp)
                            }
                        }
                    } else {
                        items(itemsList) { service ->
                            Box(Modifier.padding(horizontal = 24.dp)) {
                                DashboardListItem(
                                    service = service,
                                    onClick = { onNavigateToPublicProfile(service.userId) },
                                    onFavoriteToggle = {
                                        scope.launch {
                                            val favRef = firestore.collection("users").document(currentUid).collection("favorites").document(service.id)
                                            if (service.isFavorite) favRef.delete() else favRef.set(mapOf("savedAt" to 0L))
                                        }
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    lastUnreadMessage?.let { chat ->
                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            LastMessageCard(chat = chat, onClick = onNavigateToChat)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppRatingCard()
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        AlertDialog(
            onDismissRequest = { showFilterSheet = false },
            confirmButton = {
                Button(onClick = { showFilterSheet = false }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC000)))
                { Text("Aplicar", color = Color.Black) }
            },
            title = { Text("Filtros avançados", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = filterCidade, onValueChange = { filterCidade = it }, label = { Text("Cidade") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = filterEstado, onValueChange = { filterEstado = it }, label = { Text("Estado (UF)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun LastMessageCard(chat: ChatConversation, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth().clickable { onClick() },
        color = Color(0xFFF9FAFB),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).background(Color(0xFFFFC000), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.Chat, null, tint = Color.Black, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(chat.participantName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (chat.lastUpdate > 0L) {
                        Text(formatTimeOnly(chat.lastUpdate), color = Color.Gray, fontSize = 10.sp)
                    }
                }
                Text(text = chat.lastMessage, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(8.dp).background(Color.Red, CircleShape))
        }
    }
}

@Composable
fun FadeBannerCarousel() {
    val banners = listOf(
        BannerData("Segurança", "Seus dados são protegidos e criptografados.", Color(0xFFFFC000)),
        BannerData("Brasil Freela Pro", "Aumente suas chances de ser contratado.", Color(0xFFFFC000)),
        BannerData("Suporte", "Atendimento de seg-sab das 09h Às 17h.", Color(0xFFFFC000))
    )
    var currentBannerIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(5000); currentBannerIndex = (currentBannerIndex + 1) % banners.size } }

    Box(modifier = Modifier.fillMaxWidth().padding(24.dp).height(110.dp)) {
        AnimatedContent(targetState = banners[currentBannerIndex], transitionSpec = { fadeIn(animationSpec = tween(1000)) togetherWith fadeOut(animationSpec = tween(1000)) }) { banner ->
            Surface(modifier = Modifier.fillMaxSize(), color = banner.color, shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.Center) {
                    Text(banner.title, color = Color.Black, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    Text(banner.subtitle, color = Color.Black.copy(0.7f), fontSize = 13.sp)
                }
            }
        }
        Row(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            banners.indices.forEach { index -> Box(modifier = Modifier.size(6.dp).background(if (index == currentBannerIndex) Color.Black else Color.Black.copy(0.2f), CircleShape)) }
        }
    }
}

@Composable
fun AppRatingCard() {
    Surface(modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(), color = Color(0xFFF9FAFB), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFFF0F0F0))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.StarHalf, null, tint = Color(0xFFFFC000), modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Avalie nossa plataforma", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Sua opinião é fundamental para nós.", color = Color.Gray, fontSize = 11.sp)
            }
            TextButton(onClick = {}) { Text("Avaliar", color = Color.Black, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun DashboardListItem(service: HomeServiceItem, onClick: () -> Unit, onFavoriteToggle: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth().clickable { onClick() }, color = Color.White, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0xFFF0F0F0))) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(48.dp).background(Color(0xFFEEEEEE), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Bolt, null, tint = Color(0xFFFFC000))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = service.nome, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(text = "${service.cidade} - ${service.estado}", color = Color.Gray, fontSize = 11.sp)
                Text(text = service.categoria, color = Color(0xFFFFC000), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onFavoriteToggle) {
                Icon(imageVector = if (service.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = null, tint = if (service.isFavorite) Color.Red else Color.Gray)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Header(onMenuClick: () -> Unit) {
    CenterAlignedTopAppBar(title = { Text("BRASIL FREELA", fontWeight = FontWeight.Black, fontSize = 16.sp) }, navigationIcon = { IconButton(onClick = onMenuClick) { Icon(Icons.Default.Menu, null) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White))
}

@Composable
private fun SidebarContent(userType: String, favoritesCount: Int, onLogout: () -> Unit, onProjectsClick: () -> Unit, onChatClick: () -> Unit, onProfileClick: () -> Unit, onFavoritesClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxHeight().padding(24.dp)) {
        Box(modifier = Modifier.size(50.dp).background(Color(0xFFFFC000), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Text("L", fontWeight = FontWeight.Black, fontSize = 20.sp) }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Painel Brasil Freela", fontWeight = FontWeight.Bold); Text(userType, fontSize = 12.sp, color = Color.Gray); Spacer(modifier = Modifier.height(40.dp))
        SidebarItem(Icons.Default.Dashboard, "Home", active = true, onClick = {})
        SidebarItem(Icons.Default.Person, "Perfil", onClick = onProfileClick)
        SidebarItem(Icons.AutoMirrored.Filled.Assignment, "Gerenciar Serviços", onClick = onProjectsClick)
        SidebarItem(icon = Icons.Default.Favorite, label = "Meus Favoritos", badgeCount = favoritesCount, onClick = onFavoritesClick)
        SidebarItem(Icons.AutoMirrored.Filled.Chat, "Mensagens", onClick = onChatClick)
        Spacer(modifier = Modifier.weight(1f))
        TextButton(onClick = onLogout) { Text("Sair", color = Color.Red, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun SidebarItem(icon: ImageVector, label: String, active: Boolean = false, badgeCount: Int = 0, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (active) Color(0xFFFFC000) else Color.Gray)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, modifier = Modifier.weight(1f), color = if (active) Color.Black else Color.Gray, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
        if (badgeCount > 0) {
            Surface(color = Color(0xFFFFC000), shape = CircleShape, modifier = Modifier.size(20.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(text = badgeCount.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black) }
            }
        }
    }
}