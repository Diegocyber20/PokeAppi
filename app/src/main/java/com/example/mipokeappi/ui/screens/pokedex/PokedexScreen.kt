package com.example.mipokeappi.ui.screens.pokedex

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.mipokeappi.domain.model.PokemonItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokedexScreen(
    onPokemonClick: (Int) -> Unit,
    viewModel: PokedexViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val favoritePokemon by viewModel.favoritePokemon.collectAsState()
    
    // Estado para controlar qué pestaña estamos viendo (0 = Todos, 1 = Favoritos)
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selectedTab == 0) "Pokédex" else "Mis Favoritos") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Todos") },
                    label = { Text("Todos") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Favorite, contentDescription = "Favoritos") },
                    label = { Text("Favoritos") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            // Buscador solo en la pestaña de "Todos" (o en ambas si prefieres)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChange(it) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                placeholder = { Text("Buscar por nombre o número...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true
            )

            if (selectedTab == 0) {
                // --- PESTAÑA TODOS ---
                when (val state = uiState) {
                    is PokedexUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is PokedexUiState.Error -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(state.message, color = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = { viewModel.loadInitialPokemon() }) { Text("Reintentar") }
                            }
                        }
                    }
                    is PokedexUiState.Success -> {
                        PokemonGrid(
                            pokemonList = state.pokemonList,
                            favoritePokemon = favoritePokemon,
                            onPokemonClick = onPokemonClick,
                            onFavoriteClick = { viewModel.toggleFavorite(it) },
                            onLoadMore = { viewModel.loadNextPage() }
                        )
                    }
                }
            } else {
                // --- PESTAÑA FAVORITOS ---
                if (favoritePokemon.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No tienes Pokémon favoritos todavía")
                    }
                } else {
                    // Filtramos los favoritos localmente según la búsqueda si hay alguna
                    val filteredFavs = if (searchQuery.isBlank()) {
                        favoritePokemon
                    } else {
                        favoritePokemon.filter { 
                            it.name.contains(searchQuery, ignoreCase = true) || it.id.toString() == searchQuery 
                        }
                    }

                    PokemonGrid(
                        pokemonList = filteredFavs,
                        favoritePokemon = favoritePokemon,
                        onPokemonClick = onPokemonClick,
                        onFavoriteClick = { viewModel.toggleFavorite(it) },
                        onLoadMore = {} // No hay paginación en favoritos
                    )
                }
            }
        }
    }
}

@Composable
fun PokemonGrid(
    pokemonList: List<PokemonItem>,
    favoritePokemon: List<PokemonItem>,
    onPokemonClick: (Int) -> Unit,
    onFavoriteClick: (PokemonItem) -> Unit,
    onLoadMore: () -> Unit
) {
    if (pokemonList.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No se encontraron resultados")
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(pokemonList.size) { index ->
                if (index >= pokemonList.size - 1) onLoadMore()
                val pokemon = pokemonList[index]
                val isFavorite = favoritePokemon.any { it.id == pokemon.id }
                PokemonCard(
                    pokemon = pokemon,
                    isFavorite = isFavorite,
                    onPokemonClick = { onPokemonClick(pokemon.id) },
                    onFavoriteClick = { onFavoriteClick(pokemon) }
                )
            }
        }
    }
}

@Composable
fun PokemonCard(
    pokemon: PokemonItem,
    isFavorite: Boolean,
    onPokemonClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val backgroundColor = getPokemonColor(pokemon.type ?: "")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPokemonClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor.copy(alpha = 0.2f))
    ) {
        Box {
            IconButton(
                onClick = onFavoriteClick,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = if (isFavorite) Color.Red else Color.Gray
                )
            }

            Column(
                modifier = Modifier.padding(8.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = pokemon.imageUrl,
                    contentDescription = pokemon.name,
                    modifier = Modifier.size(120.dp)
                )
                Text(
                    "#${pokemon.id}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.DarkGray
                )
                Text(
                    pokemon.name,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

fun getPokemonColor(type: String): Color {
    return when (type.lowercase()) {
        "fire" -> Color(0xFFF08030)
        "water" -> Color(0xFF6890F0)
        "grass" -> Color(0xFF78C850)
        "electric" -> Color(0xFFF8D030)
        "ice" -> Color(0xFF98D8D8)
        "fighting" -> Color(0xFFC03028)
        "poison" -> Color(0xFFA040A0)
        "ground" -> Color(0xFFE0C068)
        "flying" -> Color(0xFFA890F0)
        "psychic" -> Color(0xFFF85888)
        "bug" -> Color(0xFFA8B820)
        "rock" -> Color(0xFFB8A038)
        "ghost" -> Color(0xFF705898)
        "dragon" -> Color(0xFF7038F8)
        "dark" -> Color(0xFF705848)
        "steel" -> Color(0xFFB8B8D0)
        "fairy" -> Color(0xFFEE99AC)
        else -> Color(0xFFA8A878)
    }
}