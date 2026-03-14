package com.example.mipokeappi.domain.model

data class PokemonItem(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val type: String? = null // Nuevo campo para el color
)