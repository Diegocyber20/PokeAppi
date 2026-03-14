package com.example.mipokeappi.data.repository

import com.example.mipokeappi.data.local.FavoritePokemonEntity
import com.example.mipokeappi.data.local.PokemonDao
import com.example.mipokeappi.data.remote.RetrofitClient
import com.example.mipokeappi.domain.model.PokemonDetail
import com.example.mipokeappi.domain.model.PokemonItem
import com.example.mipokeappi.domain.model.Stat
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PokemonRepository(private val dao: PokemonDao) {

    private val api = RetrofitClient.api

    private val typeTranslations = mapOf(
        "normal" to "Normal", "fire" to "Fuego", "water" to "Agua",
        "electric" to "Eléctrico", "grass" to "Planta", "ice" to "Hielo",
        "fighting" to "Lucha", "poison" to "Veneno", "ground" to "Tierra",
        "flying" to "Volador", "psychic" to "Psíquico", "bug" to "Bicho",
        "rock" to "Roca", "ghost" to "Fantasma", "dragon" to "Dragón",
        "dark" to "Siniestro", "steel" to "Acero", "fairy" to "Hada"
    )

    private val statTranslations = mapOf(
        "hp" to "PS", "attack" to "Ataque", "defense" to "Defensa",
        "special-attack" to "At. Esp.", "special-defense" to "Def. Esp.",
        "speed" to "Velocidad"
    )

    suspend fun getPokemonList(limit: Int = 20, offset: Int = 0): List<PokemonItem> = coroutineScope {
        val listResponse = api.getPokemonList(limit, offset)
        
        // Peticiones de detalle en paralelo para obtener el TIPO principal
        listResponse.results.map { entry ->
            async {
                val id = entry.url.trimEnd('/').split("/").last().toInt()
                val detail = api.getPokemonDetail(id)
                PokemonItem(
                    id = id,
                    name = entry.name.replaceFirstChar { it.uppercase() },
                    imageUrl = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/$id.png",
                    type = detail.types.firstOrNull()?.type?.name
                )
            }
        }.awaitAll()
    }

    suspend fun getPokemonDetail(id: Int): PokemonDetail = coroutineScope {
        val detailDeferred = async { api.getPokemonDetail(id) }
        val speciesDeferred = async { api.getPokemonSpecies(id) }

        val response = detailDeferred.await()
        val species = speciesDeferred.await()

        val spanishName = species.names.firstOrNull { it.language.name == "es" }?.name
            ?: response.name.replaceFirstChar { it.uppercase() }

        val genus = species.genera.firstOrNull { it.language.name == "es" }?.genus ?: ""

        val description = species.flavorTextEntries.lastOrNull { it.language.name == "es" }
            ?.flavorText?.replace("\n", " ")?.replace("\u000c", " ") ?: ""

        PokemonDetail(
            id = response.id,
            name = spanishName,
            height = response.height,
            weight = response.weight,
            types = response.types.map { typeSlot ->
                typeTranslations[typeSlot.type.name] ?: typeSlot.type.name.replaceFirstChar { it.uppercase() }
            },
            imageUrl = response.sprites.other?.officialArtwork?.frontDefault ?: "",
            stats = response.stats.map { statSlot ->
                Stat(name = statTranslations[statSlot.stat.name] ?: statSlot.stat.name, value = statSlot.baseStat)
            },
            genus = genus,
            description = description
        )
    }

    fun getAllFavorites(): Flow<List<PokemonItem>> {
        return dao.getAllFavorites().map { entities ->
            entities.map { entity ->
                PokemonItem(entity.id, entity.name, entity.imageUrl, entity.type)
            }
        }
    }

    suspend fun toggleFavorite(pokemon: PokemonItem) {
        val isFav = dao.isFavorite(pokemon.id)
        if (isFav) {
            dao.deleteFavorite(FavoritePokemonEntity(pokemon.id, pokemon.name, pokemon.imageUrl, pokemon.type))
        } else {
            dao.insertFavorite(FavoritePokemonEntity(pokemon.id, pokemon.name, pokemon.imageUrl, pokemon.type))
        }
    }

    suspend fun isFavorite(id: Int): Boolean = dao.isFavorite(id)
}