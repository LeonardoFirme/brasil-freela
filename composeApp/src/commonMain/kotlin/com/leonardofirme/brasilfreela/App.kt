// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/App.kt
package com.leonardofirme.brasilfreela

import androidx.compose.runtime.*
import com.leonardofirme.brasilfreela.ui.screens.*
import com.leonardofirme.brasilfreela.ui.theme.BrasilFreelaTheme
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.launch

enum class Screen {
    Splash, Login, Register, Home, Projects, CreateService, EditService, Chat, Profile, EditProfile, PublicProfile, Favorites
}

@Composable
fun App() {
    var currentScreen by remember { mutableStateOf(Screen.Splash) }
    var userType by remember { mutableStateOf("") }
    var selectedServiceId by remember { mutableStateOf<String?>(null) }
    var selectedPublicUserId by remember { mutableStateOf<String?>(null) }
    var chatTargetContext by remember { mutableStateOf("Mensagens") }

    val scope = rememberCoroutineScope()
    val auth = Firebase.auth
    val firestore = Firebase.firestore

    LaunchedEffect(currentScreen) {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            val userRef = firestore.collection("users").document(currentUser.uid)
            try {
                userRef.update("online" to true)
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(Unit) {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            try {
                val userDoc = firestore.collection("users").document(currentUser.uid).get()
                userType = userDoc.get<String>("tipo") ?: ""
                currentScreen = Screen.Home
            } catch (_: Exception) {
                currentScreen = Screen.Login
            }
        } else {
            currentScreen = Screen.Login
        }
    }

    BrasilFreelaTheme {
        when (currentScreen) {
            Screen.Splash -> SplashScreen(onNavigateToNext = {})
            Screen.Login -> LoginScreen(
                onLoginSuccess = { type -> userType = type; currentScreen = Screen.Home },
                onNavigateToRegister = { currentScreen = Screen.Register }
            )
            Screen.Register -> RegisterScreen(
                onRegisterSuccess = { type -> userType = type; currentScreen = Screen.Home },
                onNavigateBack = { currentScreen = Screen.Login }
            )
            Screen.Home -> HomeScreen(
                userType = userType,
                onLogout = {
                    scope.launch {
                        val uid = auth.currentUser?.uid
                        if (uid != null) {
                            firestore.collection("users").document(uid).update("online" to false)
                        }
                        auth.signOut()
                        userType = ""
                        currentScreen = Screen.Login
                    }
                },
                onNavigateToProjects = { currentScreen = Screen.Projects },
                onNavigateToChat = {
                    chatTargetContext = "Mensagens"
                    currentScreen = Screen.Chat
                },
                onNavigateToProfile = { currentScreen = Screen.Profile },
                onNavigateToPublicProfile = { userId ->
                    selectedPublicUserId = userId
                    currentScreen = Screen.PublicProfile
                },
                onNavigateToFavorites = { currentScreen = Screen.Favorites }
            )
            Screen.Projects -> ServicesScreen(
                onNavigateBack = { currentScreen = Screen.Home },
                onNavigateToCreate = { currentScreen = Screen.CreateService },
                onNavigateToEdit = { id -> selectedServiceId = id; currentScreen = Screen.EditService }
            )
            Screen.CreateService -> ServiceFormScreen(
                serviceId = null,
                onNavigateBack = { currentScreen = Screen.Projects }
            )
            Screen.EditService -> ServiceFormScreen(
                serviceId = selectedServiceId,
                onNavigateBack = { selectedServiceId = null; currentScreen = Screen.Projects }
            )
            Screen.Chat -> ChatScreen(
                userName = chatTargetContext,
                onNavigateBack = { currentScreen = Screen.Home }
            )
            Screen.Profile -> ProfileScreen(
                onNavigateBack = { currentScreen = Screen.Home },
                onNavigateToEdit = { currentScreen = Screen.EditProfile }
            )
            Screen.EditProfile -> EditProfileScreen(
                onNavigateBack = { currentScreen = Screen.Profile }
            )
            Screen.PublicProfile -> {
                selectedPublicUserId?.let { id ->
                    PublicProfileScreen(
                        userId = id,
                        onNavigateBack = { currentScreen = Screen.Home },
                        onStartChat = { freelancerId, freelancerNome ->
                            chatTargetContext = "$freelancerNome|$freelancerId"
                            currentScreen = Screen.Chat
                        }
                    )
                }
            }
            Screen.Favorites -> FavoritesScreen(
                onNavigateBack = { currentScreen = Screen.Home },
                onNavigateToPublicProfile = { userId ->
                    selectedPublicUserId = userId
                    currentScreen = Screen.PublicProfile
                }
            )
        }
    }
}