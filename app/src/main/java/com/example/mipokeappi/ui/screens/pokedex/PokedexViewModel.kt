package com.example.mipokeappi.ui.screens.pokedex

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mipokeappi.data.local.AppDatabase
import com.example.mipokeappi.data.repository.PokemonRepository
import com.example.mipokeappi.domain.model.PokemonItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PokedexViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: PokemonRepository
    private var allPokemon: MutableList<PokemonItem> = mutableListOf()
    
    private val _uiState = MutableStateFlow<PokedexUiState>(PokedexUiState.Loading)
    val uiState: StateFlow<PokedexUiState> = _uiState

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private var currentOffset = 0
    private val pageSize = 20
    private var isLoadingNextPage = false
    private var isEndReached = false

    // Traducciones para búsqueda avanzada (Español -> Inglés)
    private val searchTranslations = mapOf(
        "normal" to "normal", "fuego" to "fire", "agua" to "water",
        "electrico" to "electric", "eléctrico" to "electric",
        "planta" to "grass", "hierba" to "grass", "hielo" to "ice",
        "lucha" to "fighting", "veneno" to "poison", "tierra" to "ground",
        "volador" to "flying", "psiquico" to "psychic", "psíquico" to "psychic",
        "bicho" to "bug", "roca" to "rock", "fantasma" to "ghost",
        "dragon" to "dragon", "dragón" to "dragon", "siniestro" to "dark",
        "acero" to "steel", "hada" to "fairy"
    )

    val favoritePokemon: StateFlow<List<PokemonItem>>

    init {
        val dao = AppDatabase.getDatabase(application).pokemonDao()
        repository = PokemonRepository(dao)
        favoritePokemon = repository.getAllFavorites().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
        loadInitialPokemon()
    }

    fun loadInitialPokemon() {
        currentOffset = 0
        allPokemon.clear()
        isEndReached = false
        loadPokemonList()
    }

    private fun loadPokemonList() {
        viewModelScope.launch {
            if (currentOffset == 0) _uiState.value = PokedexUiState.Loading
            try {
                val newItems = repository.getPokemonList(limit = pageSize, offset = currentOffset)
                if (newItems.isEmpty()) {
                    isEndReached = true
                } else {
                    allPokemon.addAll(newItems)
                    currentOffset += pageSize
                }
                filterPokemon(_searchQuery.value)
            } catch (e: Exception) {
                if (currentOffset == 0) _uiState.value = PokedexUiState.Error(e.message ?: "Error desconocido")
            } finally {
                isLoadingNextPage = false
            }
        }
    }

    fun loadNextPage() {
        if (isLoadingNextPage || isEndReached || _searchQuery.value.isNotEmpty()) return
        isLoadingNextPage = true
        loadPokemonList()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        filterPokemon(query)
    }

    private fun filterPokemon(query: String) {
        val q = query.lowercase().trim()
        if (q.isBlank()) {
            _uiState.value = PokedexUiState.Success(allPokemon.toList())
        } else {
            // Buscamos si la palabra ingresada coincide con un TIPO traducido
            val targetType = searchTranslations[q] ?: q

            val filtered = allPokemon.filter { pokemon ->
                pokemon.name.lowercase().contains(q) ||
                pokemon.id.toString() == q ||
                pokemon.type?.lowercase() == targetType
            }
            _uiState.value = PokedexUiState.Success(filtered)
        }
    }

    fun toggleFavorite(pokemon: PokemonItem) {
        viewModelScope.launch {
            repository.toggleFavorite(pokemon)
        }
    }
}