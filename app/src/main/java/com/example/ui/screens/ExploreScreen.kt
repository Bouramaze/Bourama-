package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ProductCategory
import com.example.domain.model.ProductCondition
import com.example.domain.model.SortOption
import com.example.ui.components.*
import com.example.ui.state.BenkanUiState
import com.example.ui.state.SearchFilters

@Composable
fun ExploreScreen(
    state: BenkanUiState,
    onUpdateFilters: ((SearchFilters) -> SearchFilters) -> Unit,
    onResetFilters: () -> Unit,
    onVisualSearchPhoto: (String?) -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvancedFilters by remember { mutableStateOf(false) }
    val filters = state.searchFilters

    val visualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onVisualSearchPhoto(uri.toString())
        }
    }

    val displayedProducts = if (state.aiVisualSearchResult != null && filters.query.isBlank() && filters.category == null) {
        state.aiVisualSearchResult.matchedProducts
    } else {
        state.filteredExploreProducts
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Explorer le catalogue", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = filters.query,
                onValueChange = { q -> onUpdateFilters { it.copy(query = q) } },
                placeholder = { Text("Chaussures Nike, Montre, Robe, Bracelet...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    Row {
                        if (filters.query.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilters { it.copy(query = "") } }) {
                                Icon(Icons.Default.Clear, contentDescription = "Effacer recherche")
                            }
                        }
                        IconButton(
                            onClick = {
                                visualPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("explore_visual_search_button")
                        ) {
                            Icon(
                                Icons.Default.PhotoCamera,
                                contentDescription = "Recherche par photo",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input")
            )
        }

        // Visual Search Banner if active
        if (state.aiVisualSearchResult != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recherche visuelle par photo",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            TextButton(onClick = onResetFilters) {
                                Text("Réinitialiser")
                            }
                        }
                        Text(
                            text = state.aiVisualSearchResult.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        AiFirebaseNoticeBanner()
                    }
                }
            }
        }

        // Category Filter Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filters.category == null,
                        onClick = { onUpdateFilters { it.copy(category = null, sizeQuery = "") } },
                        label = { Text("Toutes") }
                    )
                }
                items(ProductCategory.entries) { cat ->
                    FilterChip(
                        selected = filters.category == cat,
                        onClick = { onUpdateFilters { it.copy(category = cat, sizeQuery = "") } },
                        label = { Text(cat.label) }
                    )
                }
            }
        }

        // Sort & Advanced Filters Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showAdvancedFilters = !showAdvancedFilters },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_filters_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showAdvancedFilters) "Masquer filtres" else "Filtres avancés")
                }

                TextButton(onClick = onResetFilters, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Réinitialiser")
                }
            }

            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SortOption.entries) { option ->
                    FilterChip(
                        selected = filters.sortOption == option,
                        onClick = { onUpdateFilters { it.copy(sortOption = option) } },
                        label = { Text(option.label) }
                    )
                }
            }
        }

        // Dynamic Category-Aware Filters Panel (Section 3.2)
        item {
            AnimatedVisibility(visible = showAdvancedFilters) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val specLabel = filters.category?.filterSpecLabel ?: "Taille / Pointure / Spécification"
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = filters.sizeQuery,
                                onValueChange = { s -> onUpdateFilters { it.copy(sizeQuery = s) } },
                                label = { Text(specLabel) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = filters.colorQuery,
                                onValueChange = { c -> onUpdateFilters { it.copy(colorQuery = c) } },
                                label = { Text("Couleur") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = filters.brandQuery,
                            onValueChange = { b -> onUpdateFilters { it.copy(brandQuery = b) } },
                            label = { Text("Marque / Atelier") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("État du produit", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = filters.condition == null,
                                    onClick = { onUpdateFilters { it.copy(condition = null) } },
                                    label = { Text("Tous") }
                                )
                            }
                            items(ProductCondition.entries) { cond ->
                                FilterChip(
                                    selected = filters.condition == cond,
                                    onClick = { onUpdateFilters { it.copy(condition = cond) } },
                                    label = { Text(cond.label) }
                                )
                            }
                        }

                        val sliderPrice = (filters.maxPriceFcfa ?: 100_000L).toFloat()
                        Text(
                            text = "Prix max : ${if (filters.maxPriceFcfa == null) "Illimité" else formatFcfa(filters.maxPriceFcfa)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = sliderPrice,
                            onValueChange = { v ->
                                val rounded = (v.toLong() / 2500L) * 2500L
                                onUpdateFilters {
                                    it.copy(maxPriceFcfa = if (rounded >= 97_500L) null else rounded.coerceAtLeast(5_000L))
                                }
                            },
                            valueRange = 5_000f..100_000f
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Disponible en stock uniquement", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = filters.inStockOnly,
                                onCheckedChange = { checked -> onUpdateFilters { it.copy(inStockOnly = checked) } }
                            )
                        }
                    }
                }
            }
        }

        // Results Count
        item {
            Text(
                text = "${displayedProducts.size} résultat(s) trouvé(s)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (displayedProducts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.SearchOff,
                    title = "Aucun produit correspondant",
                    subtitle = "Modifiez vos filtres ou réinitialisez la recherche."
                )
            }
        } else {
            items(displayedProducts.chunked(2)) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { product ->
                        ProductCard(
                            product = product,
                            isFavorite = product.id in state.favoriteProductIds,
                            onToggleFavorite = { onToggleFavorite(product.id) },
                            onClick = { onOpenProduct(product.id) },
                            onQuickAddToCart = { onAddToCart(product.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
