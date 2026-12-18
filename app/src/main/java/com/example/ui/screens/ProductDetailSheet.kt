package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ProductEntity
import com.example.data.local.ReviewEntity
import com.example.data.local.ShopEntity
import com.example.domain.model.ProductCategory
import com.example.domain.model.ProductCondition
import com.example.ui.components.*
import com.example.ui.theme.MaliGold
import com.example.ui.theme.SahelEmerald

@Composable
fun ProductDetailDialog(
    product: ProductEntity,
    shop: ShopEntity?,
    reviews: List<ReviewEntity>,
    isFavorite: Boolean,
    reservationHours: Int,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: (Int) -> Unit,
    onOpenShop: (String) -> Unit
) {
    var selectedPhotoIndex by remember(product.id) { mutableIntStateOf(0) }
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    val photos = product.photoList
    val category = ProductCategory.entries.firstOrNull { it.name == product.category }
    val condition = ProductCondition.entries.firstOrNull { it.name == product.condition }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Retour")
                    }
                    Text("Détail produit", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favori",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Main Photo + Thumbnails
                    item {
                        BenkanPhoto(
                            photoRef = photos.getOrElse(selectedPhotoIndex) { product.primaryPhoto },
                            contentDescription = product.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        if (photos.size > 1) {
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(photos.indices.toList()) { idx ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            width = if (idx == selectedPhotoIndex) 2.dp else 1.dp,
                                            color = if (idx == selectedPhotoIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clickable { selectedPhotoIndex = idx }
                                    ) {
                                        BenkanPhoto(
                                            photoRef = photos[idx],
                                            contentDescription = "Photo ${idx + 1}",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title & Price
                    item {
                        Text(
                            text = "${category?.label ?: product.category} • ${product.brand}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(product.name, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatFcfa(product.effectivePrice),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (product.promoPriceFcfa != null) {
                                Text(
                                    text = formatFcfa(product.priceFcfa),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = TextDecoration.LineThrough,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Specs Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SpecRow(category?.filterSpecLabel ?: "Format", product.sizeOrSpec)
                                SpecRow("Couleur", product.color)
                                SpecRow("État", condition?.label ?: product.condition)
                                SpecRow("Ville vendeur", product.city)
                                SpecRow(
                                    "Stock disponible",
                                    "${product.availableStock} unité(s) (${product.reservedStock} réservée(s))"
                                )
                            }
                        }
                    }

                    // Description
                    item {
                        Text("Description", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(product.description, style = MaterialTheme.typography.bodyLarge)
                    }

                    // Shop Card
                    if (shop != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenShop(shop.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BenkanPhoto(
                                        photoRef = shop.logoRef,
                                        contentDescription = shop.name,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(shop.name, style = MaterialTheme.typography.titleSmall)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = SahelEmerald, modifier = Modifier.size(16.dp))
                                        }
                                        Text("${shop.city} • ${shop.hours}", style = MaterialTheme.typography.bodySmall)
                                        Text(shop.salesConditions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                                }
                            }
                        }
                    }

                    // Reviews
                    item {
                        Text("Avis clients (${reviews.size})", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        if (reviews.isEmpty()) {
                            Text(
                                "Aucun avis pour le moment. Soyez le premier après votre livraison !",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                reviews.forEach { rev ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(rev.authorName, style = MaterialTheme.typography.labelLarge)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Star, contentDescription = null, tint = MaliGold, modifier = Modifier.size(14.dp))
                                                    Text(" ${rev.rating}/5", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Bar
                Surface(
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (quantity > 1) quantity-- }) {
                                Icon(Icons.Default.Remove, contentDescription = "Moins")
                            }
                            Text("$quantity", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { if (quantity < product.availableStock) quantity++ }) {
                                Icon(Icons.Default.Add, contentDescription = "Plus")
                            }
                        }
                        Button(
                            onClick = {
                                onAddToCart(quantity)
                                onDismiss()
                            },
                            enabled = product.availableStock > 0,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                        ) {
                            Text(
                                if (product.availableStock > 0) "Ajouter • Réservation ${reservationHours}h"
                                else "Rupture de stock"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopDetailDialog(
    shop: ShopEntity,
    products: List<ProductEntity>,
    onDismiss: () -> Unit,
    onOpenProduct: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(shop.name, modifier = Modifier.weight(1f))
                Icon(Icons.Default.Verified, contentDescription = null, tint = SahelEmerald)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BenkanPhoto(
                    photoRef = shop.coverRef,
                    contentDescription = shop.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Text("${shop.city}, ${shop.country} • ${shop.hours}", style = MaterialTheme.typography.labelLarge)
                Text(shop.description, style = MaterialTheme.typography.bodySmall)
                Text("Conditions : ${shop.salesConditions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                HorizontalDivider()
                Text("Articles de la boutique (${products.size})", style = MaterialTheme.typography.titleSmall)
                products.take(4).forEach { prod ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onOpenProduct(prod.id)
                            }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(prod.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(formatFcfa(prod.effectivePrice), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } }
    )
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
