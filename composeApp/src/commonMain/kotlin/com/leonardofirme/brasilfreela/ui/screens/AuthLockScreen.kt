// composeApp/src/commonMain/kotlin/com/leonardofirme/brasilfreela/ui/screens/AuthLockScreen.kt
package com.leonardofirme.brasilfreela.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AuthLockScreen(onVerify: () -> Unit) {
    // Aqui deve ser chamada a função que dispara o sensor nativo
    LaunchedEffect(Unit) {
        onVerify()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = CircleShape,
            color = Color(0xFFF9F9F9)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = Color(0xFFFFC000)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "App Bloqueado",
            color = Color(0xFF1F2937),
            fontWeight = FontWeight.Black,
            fontSize = 20.sp,
            letterSpacing = (-1).sp
        )

        Text(
            text = "Toque no sensor para continuar",
            color = Color(0xFF6B7280),
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onVerify,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1F2937),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(50.dp).fillMaxWidth(0.6f)
        ) {
            Text(
                text = "Tentar novamente",
                fontWeight = FontWeight.Bold
            )
        }
    }
}