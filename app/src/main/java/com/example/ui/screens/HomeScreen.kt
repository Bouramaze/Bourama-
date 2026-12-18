package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ShopEntity
import com.example.domain.model.ProductCategory
import com.example.ui.components.*
import com.example.ui.state.BenkanUiState
import com.example.ui.theme.MaliGold
import com.example.ui.theme.SahelEmerald

@Composable
fun HomeScreen(
    state: BenkanUiState,
    onSelectCity: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (ProductCategory) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenShop: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (String) -> Unit,
    onOpenCart: () -> Unit,
    onOpenNotifications: () -> Unit,
    onVisualSearchPhoto: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val cities = remember(state.platformConfig.supportedCities) {
        listOf("Toutes les villes") + state.platformConfig.supportedCities.split("|").filter { it.isNotBlank() }
    }
    var cityMenuExpanded by remember { mutableStateOf(false) }

    val visualSearchPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onVisualSearchPhoto(uri.toString())
        }
    }

    val promoProducts = remember(state.approvedProducts) {
        state.approvedProducts.filter { it.promoPriceFcfa != null }
    }
    val popularProducts = remember(state.approvedProducts, state.selectedCity) {
        state.approvedProducts
            .filter { state.selectedCity == "Toutes les villes" || it.city.equals(state.selectedCity, true) }
            .sortedByDescending { it.popularityScore }
    }
    val newestProducts = remember(state.approvedProducts, state.selectedCity) {
        state.approvedProducts
            .filter { state.selectedCity == "Toutes les villes" || it.city.equals(state.selectedCity, true) }
            .sortedByDescending { it.createdAt }
    }
    val approvedShops = remember(state.shops) {
        state.shops.filter { it.isApproved && !it.isSuspended }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Brand & City Selector Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BenkanLogoMark()

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        AssistChip(
                            onClick = { cityMenuExpanded = true },
                            label = {
                                Text(
                                    text = if (state.selectedCity == "Toutes les villes") "Mali +" else state.selectedCity,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Ville",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("city_selector_chip")
                        )
                        DropdownMenu(
                            expanded = cityMenuExpanded,
                            onDismissRequest = { cityMenuExpanded = false }
                        ) {
                            cities.forEach { city ->
                                DropdownMenuItem(
                                    text = { Text(city) },
                                    onClick = {
                                        onSelectCity(city)
                                        cityMenuExpanded = false
                                    },
                                    leadingIcon = if (city == state.selectedCity) {
                                        { Icon(Icons.Default.Check, contentDescription = null) }
                                    } else null
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationCount > 0) {
                                    Badge { Text("${state.unreadNotificationCount}") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                        }
                    }

                    IconButton(
                        onClick = onOpenCart,
                        modifier = Modifier.testTag("home_cart_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (state.cartCount > 0) {
                                    Badge { Text("${state.cartCount}") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = "Mon panier")
                        }
                    }
                }
            }
        }

        // Search Bar + Visual Search Trigger
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_search_bar"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Rechercher chaussures, montre, robe...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = {
                            visualSearchPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("home_visual_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Recherche visuelle par photo",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Slogan Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(196.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                BenkanPhoto(
                    photoRef = "drawable:img_hero_bamako",
                    contentDescription = "Marché BƐNKAN à Bamako",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xE614110F),
                                    Color(0x9914110F),
                                    Color(0x3314110F)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = SahelEmerald,
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = "NÉE AU MALI • CONFIANCE VÉRIFIÉE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Acheter en confiance,\nvendre sans frontières.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Réservation 24h garantie • Paiement après vérification en personne",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // 5 Launch Categories
        item {
            Column {
                SectionHeader(title = "Catégories Mali", actionLabel = "Tout voir", onAction = onOpenSearch)
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ProductCategory.entries) { category ->
                        CategoryPillCard(
                            category = category,
                            onClick = { onSelectCategory(category) }
                        )
                    }
                }
            }
        }

        // Promotional Offers
        if (promoProducts.isNotEmpty()) {
            item {
                Column {
                    SectionHeader(title = "Offres promotionnelles", actionLabel = "Explorer", onAction = onOpenSearch)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(promoProducts, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                isFavorite = product.id in state.favoriteProductIds,
                                onToggleFavorite = { onToggleFavorite(product.id) },
                                onClick = { onOpenProduct(product.id) },
                                onQuickAddToCart = { onAddToCart(product.id) },
                                modifier = Modifier.width(190.dp)
                            )
                        }
                    }
                }
            }
        }

        // Featured Verified Shops
        item {
            Column {
                SectionHeader(title = "Boutiques mises en avant")
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(approvedShops, key = { it.id }) { shop ->
                        FeaturedShopCard(shop = shop, onClick = { onOpenShop(shop.id) })
                    }
                }
            }
        }

        // Popular Products
        item {
            Column {
                SectionHeader(title = "Produits populaires", actionLabel = "Filtrer", onAction = onOpenSearch)
                Spacer(Modifier.height(10.dp))
                if (popularProducts.isEmpty()) {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Storefront,
                            title = "Aucun article pour ${state.selectedCity}",
                            subtitle = "Essayez « Toutes les villes » pour découvrir tout le catalogue."
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(popularProducts, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                isFavorite = product.id in state.favoriteProductIds,
                                onToggleFavorite = { onToggleFavorite(product.id) },
                                onClick = { onOpenProduct(product.id) },
                                onQuickAddToCart = { onAddToCart(product.id) },
                                modifier = Modifier.width(190.dp)
                            )
                        }
                    }
                }
            }
        }

        // Newest & AI Recommended
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Nouveautés & Recommandations",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(6.dp))
                AiFirebaseNoticeBanner()
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    newestProducts.chunked(2).forEach { rowItems ->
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
                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun CategoryPillCard(
    category: ProductCategory,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (category) {
        ProductCategory.VETEMENTS -> Icons.Default.Checkroom
        ProductCategory.CHAUSSURES -> Icons.Default.DirectionsRun
        ProductCategory.MONTRES -> Icons.Default.Watch
        ProductCategory.BIJOUX -> Icons.Default.Diamond
        ProductCategory.BESOINS_FEMININS -> Icons.Default.Spa
    }
    Surface(
        modifier = Modifier
            .width(114.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = category.label,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = category.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedShopCard(
    shop: ShopEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(248.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                BenkanPhoto(
                    photoRef = shop.coverRef,
                    contentDescription = shop.name,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = SahelEmerald,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Vérifiée", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = shop.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = "${shop.city}, ${shop.country} • ★ ${shop.ratingAvg}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = shop.description,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
