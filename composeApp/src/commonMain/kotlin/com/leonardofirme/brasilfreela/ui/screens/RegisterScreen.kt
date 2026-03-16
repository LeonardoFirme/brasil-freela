// composeApp/src/commonMain/kotlin/com/leonardofirme.brasilfreela/ui/screens/RegisterScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onRegisterSuccess: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var senhaVisivel by remember { mutableStateOf(false) }
    var expandido by remember { mutableStateOf(false) }
    val opcoes = listOf("Freelancer", "Contratante")
    var tipoSelecionado by remember { mutableStateOf(opcoes[0]) }
    var carregando by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val auth = Firebase.auth
    val firestore = Firebase.firestore

    val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\$".toRegex()

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    containerColor = Color(0xFF323232),
                    contentColor = Color.White,
                    snackbarData = data
                )
            }
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Criar nova conta",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it },
                label = { Text("Seu nome completo") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !carregando,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Seu e-mail") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !carregando,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
            )

            Spacer(modifier = Modifier.height(16.dp))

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
                singleLine = true,
                enabled = !carregando,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = senha,
                onValueChange = { senha = it },
                label = { Text("Sua senha") },
                enabled = !carregando,
                visualTransformation = if (senhaVisivel) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { senhaVisivel = !senhaVisivel }) {
                        Icon(
                            imageVector = if (senhaVisivel) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = Color.Gray
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
            )

            Spacer(modifier = Modifier.height(16.dp))

            ExposedDropdownMenuBox(
                expanded = expandido,
                onExpandedChange = { if (!carregando) expandido = !expandido }
            ) {
                OutlinedTextField(
                    value = tipoSelecionado,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Perfil de usuário") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFC000))
                )
                ExposedDropdownMenu(
                    expanded = expandido,
                    onDismissRequest = { expandido = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    opcoes.forEach { selecao ->
                        DropdownMenuItem(
                            text = { Text(selecao) },
                            onClick = {
                                tipoSelecionado = selecao
                                expandido = false
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = {
                    scope.launch {
                        if (nome.isEmpty() || email.isEmpty() || senha.isEmpty() || whatsapp.length < 14) {
                            snackbarHostState.showSnackbar("Erro: Preencha todos os campos corretamente.")
                            return@launch
                        }
                        if (!email.matches(emailRegex)) {
                            snackbarHostState.showSnackbar("Erro: Formato de e-mail inválido.")
                            return@launch
                        }

                        carregando = true
                        try {
                            val result = auth.createUserWithEmailAndPassword(email, senha)
                            val uid = result.user?.uid

                            if (uid != null) {
                                val data = mapOf(
                                    "uid" to uid,
                                    "nome" to nome,
                                    "email" to email,
                                    "whatsapp" to whatsapp,
                                    "tipo" to tipoSelecionado
                                )

                                firestore.collection("users").document(uid).set(data)

                                snackbarHostState.showSnackbar("Cadastro realizado com sucesso!")
                                delay(1000)
                                onRegisterSuccess(tipoSelecionado)
                            }
                        } catch (e: Exception) {
                            carregando = false
                            val msg = when {
                                e.message?.contains("already in use") == true -> "Este e-mail já está cadastrado."
                                else -> "Erro no servidor: ${e.message}"
                            }
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                enabled = !carregando,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFC000))
            ) {
                if (carregando) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.Black, strokeWidth = 2.dp)
                } else {
                    Text("Finalizar cadastro", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(
                onClick = onNavigateBack,
                enabled = !carregando,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Já possui uma conta? Login", color = Color.Gray)
            }
        }
    }
}