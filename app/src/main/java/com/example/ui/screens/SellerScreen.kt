package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ShopEntity
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.state.BenkanUiState
import com.example.ui.theme.SahelEmerald
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusWarning

@Composable
fun SellerScreen(
    state: BenkanUiState,
    onSubmitApplication: (String, String, String, String, String, String) -> Unit,
    onSaveShop: (ShopEntity) -> Unit,
    onSaveProduct: (
        existingId: String?,
        name: String,
        category: ProductCategory,
        brand: String,
        priceFcfa: Long,
        promoPriceFcfa: Long?,
        description: String,
        sizeOrSpec: String,
        color: String,
        condition: ProductCondition,
        totalStock: Int,
        photoRefs: List<String>
    ) -> Unit,
    onTransitionOrder: (String, OrderStatus, String) -> Unit,
    onSendOrderMessage: (String, String) -> Unit,
    onGenerateAiListing: (String, ProductCategory, String) -> Unit,
    onClearAiListing: () -> Unit,
    onGenerateAiShopInsights: (String, Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val user = state.currentUser
    val approvalStatus = state.sellerApprovalStatus
    val shop = state.currentUserShop

    if (approvalStatus != SellerApprovalStatus.APPROUVE || shop == null) {
        SellerOnboardingGate(
            approvalStatus = approvalStatus,
            defaultCity = user?.city ?: "Bamako",
            defaultContact = user?.emailOrPhone ?: "",
            existingNote = state.currentUserApplication?.adminNote.orEmpty(),
            onSubmit = onSubmitApplication,
            modifier = modifier
        )
        return
    }

    var sellerTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showProductForm by remember { mutableStateOf(false) }
    var chatOrder by remember { mutableStateOf<OrderEntity?>(null) }

    val myProducts = remember(state.allProducts, shop.id) {
        state.allProducts.filter { it.shopId == shop.id }
    }
    val myOrders = remember(state.orders, shop.id) {
        state.orders.filter { it.shopId == shop.id }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Seller Sub-navigation
        ScrollableTabRow(selectedTabIndex = sellerTab, edgePadding = 16.dp) {
            Tab(selected = sellerTab == 0, onClick = { sellerTab = 0 }, text = { Text("Tableau") })
            Tab(selected = sellerTab == 1, onClick = { sellerTab = 1 }, text = { Text("Produits (${myProducts.size})") })
            Tab(selected = sellerTab == 2, onClick = { sellerTab = 2 }, text = { Text("Commandes (${myOrders.size})") })
            Tab(selected = sellerTab == 3, onClick = { sellerTab = 3 }, text = { Text("Ma Boutique") })
        }

        when (sellerTab) {
            0 -> {
                // Seller Dashboard (Section 5.7 + 13.1)
                val pendingMod = myProducts.count { it.moderationStatus == ModerationStatus.EN_ATTENTE.name }
                val lowStock = myProducts.count { it.availableStock <= 2 }
                val receivedOrders = myOrders.count { it.status == OrderStatus.EN_ATTENTE.name }
                val acceptedOrders = myOrders.count {
                    it.status in setOf(OrderStatus.ACCEPTEE.name, OrderStatus.EN_PREPARATION.name, OrderStatus.PRETE.name, OrderStatus.EN_LIVRAISON.name)
                }
                val completedOrders = myOrders.count { it.status == OrderStatus.LIVREE.name }
                val revenueFcfa = myOrders.filter { it.status == OrderStatus.LIVREE.name }.sumOf { it.totalFcfa }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(shop.name, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${shop.city} • ${shop.hours}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Produits", "${myProducts.size}", Modifier.weight(1f))
                            KpiCard("En modération", "$pendingMod", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("À traiter (24h)", "$receivedOrders", Modifier.weight(1f))
                            KpiCard("En cours", "$acceptedOrders", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard("Ventes livrées", "$completedOrders", Modifier.weight(1f))
                            KpiCard("Revenus", formatFcfa(revenueFcfa), Modifier.weight(1f))
                        }
                    }

                    if (lowStock > 0) {
                        item {
                            Surface(
                                color = StatusWarning.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Inventory, contentDescription = null, tint = StatusWarning)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "$lowStock produit(s) presque épuisé(s) (≤ 2 unités). Pensez à réapprovisionner.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }

                    // AI Seller Assistant (Section 13.1 & 13.4)
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Assistant IA Vendeur", style = MaterialTheme.typography.titleMedium)
                                    FilledTonalButton(
                                        onClick = {
                                            onGenerateAiShopInsights(shop.name, myProducts.size, completedOrders, lowStock)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Analyser")
                                    }
                                }
                                AiFirebaseNoticeBanner()
                                state.aiShopInsights?.let { insights ->
                                    Text(insights.headline, style = MaterialTheme.typography.titleSmall)
                                    insights.bullets.forEach { bullet ->
                                        Text("• $bullet", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // PRODUCTS MANAGEMENT + PHOTO EDITOR (Section 5.4 - 5.6)
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                editingProduct = null
                                onClearAiListing()
                                showProductForm = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("seller_add_product_button")
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Ajouter un produit + Éditeur photo")
                        }
                    }

                    items(myProducts, key = { it.id }) { prod ->
                        val modStatus = ModerationStatus.entries.firstOrNull { it.name == prod.moderationStatus } ?: ModerationStatus.EN_ATTENTE
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BenkanPhoto(
                                    photoRef = prod.primaryPhoto,
                                    contentDescription = prod.name,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall)
                                    Text(formatFcfa(prod.effectivePrice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "Stock : ${prod.availableStock} dispo / ${prod.reservedStock} réservé",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    StatusBadge(label = modStatus.label, color = moderationStatusColor(modStatus))
                                }
                                IconButton(
                                    onClick = {
                                        editingProduct = prod
                                        onClearAiListing()
                                        showProductForm = true
                                    }
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Modifier ${prod.name}")
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // SELLER RECEIVED ORDERS (24h Acceptance & Progress)
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (myOrders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.LocalShipping,
                                title = "Aucune commande reçue",
                                subtitle = "Les réservations 24h de vos clients s'afficheront ici."
                            )
                        }
                    } else {
                        items(myOrders, key = { it.id }) { order ->
                            val status = OrderStatus.entries.firstOrNull { it.name == order.status } ?: OrderStatus.EN_ATTENTE
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${order.id} • ${order.buyerName}", style = MaterialTheme.typography.titleSmall)
                                        StatusBadge(label = status.label, color = orderStatusColor(status))
                                    }
                                    Text("${order.quantity}x ${order.productName} — ${formatFcfa(order.totalFcfa)}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Adresse : ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                                    if (status == OrderStatus.EN_ATTENTE) {
                                        Text(
                                            "Délai 24h : ${formatRemainingCountdown(order.reservationExpiresAt)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StatusWarning
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { chatOrder = order },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Chat") }

                                        when (status) {
                                            OrderStatus.EN_ATTENTE -> {
                                                Button(
                                                    onClick = { onTransitionOrder(order.id, OrderStatus.ACCEPTEE, "") },
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) { Text("Accepter") }
                                                OutlinedButton(
                                                    onClick = { onTransitionOrder(order.id, OrderStatus.REFUSEE, "") },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("Refuser", color = StatusDanger) }
                                            }
                                            OrderStatus.ACCEPTEE -> Button(
                                                onClick = { onTransitionOrder(order.id, OrderStatus.EN_PREPARATION, "") },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Préparer") }
                                            OrderStatus.EN_PREPARATION -> Button(
                                                onClick = { onTransitionOrder(order.id, OrderStatus.PRETE, "") },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Marquer prête") }
                                            OrderStatus.PRETE -> Button(
                                                onClick = { onTransitionOrder(order.id, OrderStatus.EN_LIVRAISON, "") },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Expédier") }
                                            OrderStatus.EN_LIVRAISON -> Button(
                                                onClick = { onTransitionOrder(order.id, OrderStatus.LIVREE, "") },
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Confirmer livraison") }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // SHOP SETTINGS (Section 5.3)
                ShopSettingsEditor(shop = shop, onSave = onSaveShop)
            }
        }
    }

    if (showProductForm) {
        SellerProductFormDialog(
            existing = editingProduct,
            aiSuggestion = state.aiListingSuggestion,
            onGenerateAi = onGenerateAiListing,
            onDismiss = { showProductForm = false },
            onSave = { name, cat, brand, price, promo, desc, spec, color, cond, stock, photos ->
                onSaveProduct(editingProduct?.id, name, cat, brand, price, promo, desc, spec, color, cond, stock, photos)
                showProductForm = false
            }
        )
    }

    chatOrder?.let { order ->
        OrderChatDialog(
            order = order,
            messages = state.messages.filter { it.orderId == order.id },
            currentUserId = user?.id ?: "",
            onDismiss = { chatOrder = null },
            onSend = { body -> onSendOrderMessage(order.id, body) }
        )
    }
}

@Composable
private fun SellerOnboardingGate(
    approvalStatus: SellerApprovalStatus,
    defaultCity: String,
    defaultContact: String,
    existingNote: String,
    onSubmit: (String, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var phone by remember { mutableStateOf(defaultContact) }
    var email by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(defaultCity) }
    var shopName by remember { mutableStateOf("") }
    var activityDesc by remember { mutableStateOf("") }
    var docRef by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Espace Vendeur BƐNKAN", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Inscription gratuite au lancement au Mali. Chaque vendeur est vérifié avant publication pour garantir la confiance.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (approvalStatus == SellerApprovalStatus.EN_ATTENTE) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StatusWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Demande en cours d'examen", style = MaterialTheme.typography.titleMedium, color = StatusWarning)
                        Text(
                            "L'administration examine votre dossier. Vous pourrez ouvrir votre boutique et publier des articles dès approbation.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        } else {
            if (approvalStatus == SellerApprovalStatus.REFUSE || approvalStatus == SellerApprovalStatus.SUSPENDU) {
                item {
                    Surface(
                        color = StatusDanger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${approvalStatus.label} : ${existingNote.ifBlank { "Contactez le support BƐNKAN." }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusDanger,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Nom de votre future boutique") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Téléphone professionnel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-mail") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Ville (ex : Bamako, Sikasso, Ségou)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = docRef,
                    onValueChange = { docRef = it },
                    label = { Text("Référence pièce d'identité / NINA / RC") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = activityDesc,
                    onValueChange = { activityDesc = it },
                    label = { Text("Description de votre activité") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSubmit(phone, email, city, shopName, activityDesc, docRef) },
                    enabled = shopName.isNotBlank() && activityDesc.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                ) {
                    Text("Soumettre ma demande vendeur")
                }
            }
        }
    }
}

@Composable
private fun ShopSettingsEditor(
    shop: ShopEntity,
    onSave: (ShopEntity) -> Unit
) {
    var name by remember(shop.id) { mutableStateOf(shop.name) }
    var desc by remember(shop.id) { mutableStateOf(shop.description) }
    var city by remember(shop.id) { mutableStateOf(shop.city) }
    var hours by remember(shop.id) { mutableStateOf(shop.hours) }
    var conditions by remember(shop.id) { mutableStateOf(shop.salesConditions) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Configuration de la boutique", style = MaterialTheme.typography.titleLarge)
        }
        item {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom de la boutique") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Localisation") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Horaires d'ouverture") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = conditions, onValueChange = { conditions = it }, label = { Text("Conditions de vente") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        }
        item {
            Button(
                onClick = { onSave(shop.copy(name = name, description = desc, city = city, hours = hours, salesConditions = conditions)) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
            ) {
                Text("Enregistrer la boutique")
            }
        }
    }
}

@Composable
private fun SellerProductFormDialog(
    existing: ProductEntity?,
    aiSuggestion: com.example.data.repository.AiListingSuggestion?,
    onGenerateAi: (String, ProductCategory, String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: ProductCategory,
        brand: String,
        priceFcfa: Long,
        promoPriceFcfa: Long?,
        description: String,
        sizeOrSpec: String,
        color: String,
        condition: ProductCondition,
        totalStock: Int,
        photoRefs: List<String>
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember {
        mutableStateOf(ProductCategory.entries.firstOrNull { it.name == existing?.category } ?: ProductCategory.VETEMENTS)
    }
    var brand by remember { mutableStateOf(existing?.brand.orEmpty()) }
    var priceText by remember { mutableStateOf(existing?.priceFcfa?.toString().orEmpty()) }
    var promoText by remember { mutableStateOf(existing?.promoPriceFcfa?.toString().orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var sizeOrSpec by remember { mutableStateOf(existing?.sizeOrSpec.orEmpty()) }
    var color by remember { mutableStateOf(existing?.color.orEmpty()) }
    var condition by remember {
        mutableStateOf(ProductCondition.entries.firstOrNull { it.name == existing?.condition } ?: ProductCondition.NEUF)
    }
    var stockText by remember { mutableStateOf((existing?.totalStock ?: 1).toString()) }
    var photos by remember { mutableStateOf(existing?.photoList ?: emptyList()) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingCropUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nouveau produit" else "Modifier le produit") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("Photos (${photos.size})", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(photos) { ref ->
                            Box {
                                BenkanPhoto(
                                    photoRef = ref,
                                    contentDescription = "Photo produit",
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                                )
                                IconButton(
                                    onClick = { photos = photos - ref },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(Icons.Default.Cancel, contentDescription = "Retirer photo", tint = StatusDanger)
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.height(72.dp).testTag("pick_and_crop_photo_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Crop, contentDescription = null)
                                    Text("Choisir & recadrer", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nom du produit") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Text("Catégorie", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ProductCategory.entries) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter(Char::isDigit) }, label = { Text("Prix (FCFA)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = stockText, onValueChange = { stockText = it.filter(Char::isDigit) }, label = { Text("Stock") }, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = promoText, onValueChange = { promoText = it.filter(Char::isDigit) }, label = { Text("Promo FCFA (opt.)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Marque") }, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sizeOrSpec, onValueChange = { sizeOrSpec = it }, label = { Text(category.filterSpecLabel) }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = color, onValueChange = { color = it }, label = { Text("Couleur") }, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    FilledTonalButton(
                        onClick = { onGenerateAi(name, category, "$brand $sizeOrSpec $color") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Assistant IA : Rédiger la description")
                    }
                    if (aiSuggestion != null) {
                        Spacer(Modifier.height(6.dp))
                        AiFirebaseNoticeBanner()
                        Spacer(Modifier.height(4.dp))
                        Text(aiSuggestion.promoTip, style = MaterialTheme.typography.bodySmall, color = SahelEmerald)
                        TextButton(onClick = { description = aiSuggestion.improvedDescription }) {
                            Text("Appliquer la description suggérée")
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description générale (séparée des photos)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val parsedPrice = priceText.toLongOrNull() ?: 0L
            val parsedStock = stockText.toIntOrNull() ?: 1
            Button(
                onClick = {
                    onSave(
                        name,
                        category,
                        brand,
                        parsedPrice,
                        promoText.toLongOrNull(),
                        description,
                        sizeOrSpec,
                        color,
                        condition,
                        parsedStock,
                        photos
                    )
                },
                enabled = name.isNotBlank() && parsedPrice > 0L
            ) { Text("Publier (Modération)") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )

    pendingCropUri?.let { uri ->
        PhotoEditorDialog(
            sourceUri = uri,
            onDismiss = { pendingCropUri = null },
            onSaved = { savedFileUri ->
                photos = photos + savedFileUri
                pendingCropUri = null
            }
        )
    }
}

@Composable
private fun KpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
