package com.leonardofirme.brasilfreela

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform