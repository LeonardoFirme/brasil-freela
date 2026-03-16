// composeApp/src/commonMain/kotlin/com/leonardofirme/brasilfreela/models/Message.kt
package com.leonardofirme.brasilfreela.modals

data class Message(
    val id: Int,
    val text: String,
    val isFromMe: Boolean,
    val time: String
)