package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.data.local.OrderMessageEntity
import com.example.domain.model.DeliveryMethod
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.ui.components.*
import com.example.ui.state.BenkanUiState
import com.example.ui.theme.MaliGold
import com.example.ui.theme.SahelEmerald
import com.example.ui.theme.StatusDanger

@Composable
fun OrdersCartScreen(
    state: BenkanUiState,
    onUpdateCartQty: (String, String, Int) -> Unit,
    onRemoveCartItem: (String) -> Unit,
    onCheckout: (PaymentMethod, DeliveryMethod, String) -> Unit,
    onTransitionOrder: (String, OrderStatus, String) -> Unit,
    onSendOrderMessage: (String, String) -> Unit,
    onSubmitReview: (OrderEntity, Int, String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember { mutableIntStateOf(if (state.cartItems.isNotEmpty()) 0 else 1) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var chatOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var disputeOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var reviewOrder by remember { mutableStateOf<OrderEntity?>(null) }

    val currentUid = state.currentUser?.id ?: ""
    val myOrders = remember(state.orders, currentUid) {
        state.orders.filter { it.buyerUserId == currentUid }
    }
    val favoriteProducts = remember(state.approvedProducts, state.favoriteProductIds) {
        state.approvedProducts.filter { it.id in state.favoriteProductIds }
    }

    val cartProductsMap = remember(state.allProducts) {
        state.allProducts.associateBy { it.id }
    }
    val cartTotal = state.cartItems.sumOf { item ->
        (cartProductsMap[item.productId]?.effectivePrice ?: 0L) * item.quantity
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Segmented Tabs
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedSegment == 0,
                onClick = { selectedSegment = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3)
            ) {
                Text("Panier (${state.cartCount})")
            }
            SegmentedButton(
                selected = selectedSegment == 1,
                onClick = { selectedSegment = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3)
            ) {
                Text("Commandes (${myOrders.size})")
            }
            SegmentedButton(
                selected = selectedSegment == 2,
                onClick = { selectedSegment = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3)
            ) {
                Text("Favoris (${favoriteProducts.size})")
            }
        }

        when (selectedSegment) {
            0 -> {
                // CART TAB
                if (state.cartItems.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.ShoppingCart,
                            title = "Votre panier est vide",
                            subtitle = "Ajoutez des articles pour préparer votre réservation 24h sans paiement anticipé obligatoire."
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.cartItems, key = { it.id }) { cartItem ->
                            val product = cartProductsMap[cartItem.productId]
                            if (product != null) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BenkanPhoto(
                                            photoRef = product.primaryPhoto,
                                            contentDescription = product.name,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = formatFcfa(product.effectivePrice),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Disponible : ${product.availableStock}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onUpdateCartQty(cartItem.id, product.id, cartItem.quantity - 1) }
                                                ) {
                                                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Diminuer")
                                                }
                                                Text("${cartItem.quantity}", style = MaterialTheme.typography.titleSmall)
                                                IconButton(
                                                    onClick = { onUpdateCartQty(cartItem.id, product.id, cartItem.quantity + 1) }
                                                ) {
                                                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Augmenter")
                                                }
                                            }
                                        }
                                        IconButton(onClick = { onRemoveCartItem(cartItem.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Supprimer", tint = StatusDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        tonalElevation = 4.dp,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total estimé", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = formatFcfa(cartTotal),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Règle BƐNKAN : aucun paiement forcé avant d'avoir vu le produit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { showCheckoutDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("checkout_button")
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Réserver et commander (${state.platformConfig.reservationWindowHours}h)")
                            }
                        }
                    }
                }
            }

            1 -> {
                // ORDERS & 24H RESERVATIONS TAB
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (myOrders.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.ReceiptLong,
                                title = "Aucune commande en cours",
                                subtitle = "Vos réservations 24h et livraisons apparaîtront ici."
                            )
                        }
                    } else {
                        items(myOrders, key = { it.id }) { order ->
                            val status = OrderStatus.entries.firstOrNull { it.name == order.status } ?: OrderStatus.EN_ATTENTE
                            val msgCount = state.messages.count { it.orderId == order.id }
                            OrderCard(
                                order = order,
                                status = status,
                                msgCount = msgCount,
                                onOpenChat = { chatOrder = order },
                                onCancel = { onTransitionOrder(order.id, OrderStatus.ANNULEE, "Annulée par le client") },
                                onConfirmDelivery = { onTransitionOrder(order.id, OrderStatus.LIVREE, "") },
                                onReportDispute = { disputeOrder = order },
                                onLeaveReview = { reviewOrder = order }
                            )
                        }
                    }
                }
            }

            2 -> {
                // FAVORITES TAB
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (favoriteProducts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.FavoriteBorder,
                                title = "Aucun favori enregistré",
                                subtitle = "Touchez le cœur sur un article pour le retrouver facilement."
                            )
                        }
                    } else {
                        items(favoriteProducts.chunked(2)) { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { product ->
                                    ProductCard(
                                        product = product,
                                        isFavorite = true,
                                        onToggleFavorite = { onToggleFavorite(product.id) },
                                        onClick = { onOpenProduct(product.id) },
                                        onQuickAddToCart = { onAddToCart(product.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutDialog) {
        CheckoutDialog(
            totalFcfa = cartTotal,
            reservationHours = state.platformConfig.reservationWindowHours,
            defaultAddress = "${state.currentUser?.city ?: "Bamako"}, Mali",
            onDismiss = { showCheckoutDialog = false },
            onConfirm = { payment, delivery, address ->
                showCheckoutDialog = false
                onCheckout(payment, delivery, address)
            }
        )
    }

    chatOrder?.let { order ->
        val thread = state.messages.filter { it.orderId == order.id }
        OrderChatDialog(
            order = order,
            messages = thread,
            currentUserId = currentUid,
            onDismiss = { chatOrder = null },
            onSend = { text -> onSendOrderMessage(order.id, text) }
        )
    }

    disputeOrder?.let { order ->
        DisputeDialog(
            order = order,
            onDismiss = { disputeOrder = null },
            onSubmit = { reason ->
                onTransitionOrder(order.id, OrderStatus.LITIGE, reason)
                disputeOrder = null
            }
        )
    }

    reviewOrder?.let { order ->
        ReviewDialog(
            order = order,
            onDismiss = { reviewOrder = null },
            onSubmit = { rating, comment ->
                onSubmitReview(order, rating, comment)
                reviewOrder = null
            }
        )
    }
}

@Composable
private fun OrderCard(
    order: OrderEntity,
    status: OrderStatus,
    msgCount: Int,
    onOpenChat: () -> Unit,
    onCancel: () -> Unit,
    onConfirmDelivery: () -> Unit,
    onReportDispute: () -> Unit,
    onLeaveReview: () -> Unit
) {
    val paymentLabel = PaymentMethod.entries.firstOrNull { it.name == order.paymentMethod }?.label ?: order.paymentMethod
    val deliveryLabel = DeliveryMethod.entries.firstOrNull { it.name == order.deliveryMethod }?.label ?: order.deliveryMethod

    Surface(
        shape = RoundedCornerShape(18.dp),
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
                Text("${order.id} • ${order.shopName}", style = MaterialTheme.typography.labelLarge)
                StatusBadge(label = status.label, color = orderStatusColor(status))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                BenkanPhoto(
                    photoRef = order.productPhotoRef,
                    contentDescription = order.productName,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.productName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${order.quantity} x ${formatFcfa(order.unitPriceFcfa)} = ${formatFcfa(order.totalFcfa)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$paymentLabel • $deliveryLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (status == OrderStatus.EN_ATTENTE) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.HourglassBottom, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Réservation 24h : ${formatRemainingCountdown(order.reservationExpiresAt)} pour réponse du vendeur",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (order.disputeReason.isNotBlank()) {
                Text(
                    text = "Litige : ${order.disputeReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusDanger
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChat,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Messages ($msgCount)")
                }

                when (status) {
                    OrderStatus.EN_ATTENTE, OrderStatus.ACCEPTEE -> {
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Annuler") }
                    }
                    OrderStatus.PRETE, OrderStatus.EN_LIVRAISON -> {
                        Button(
                            onClick = onConfirmDelivery,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Reçu & vérifié") }
                    }
                    OrderStatus.LIVREE -> {
                        Button(
                            onClick = onLeaveReview,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Noter") }
                    }
                    else -> Unit
                }
            }

            if (status in setOf(OrderStatus.ACCEPTEE, OrderStatus.EN_PREPARATION, OrderStatus.PRETE, OrderStatus.EN_LIVRAISON, OrderStatus.LIVREE)) {
                TextButton(
                    onClick = onReportDispute,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ReportProblem, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Signaler un problème / litige", color = StatusDanger)
                }
            }
        }
    }
}

@Composable
private fun CheckoutDialog(
    totalFcfa: Long,
    reservationHours: Int,
    defaultAddress: String,
    onDismiss: () -> Unit,
    onConfirm: (PaymentMethod, DeliveryMethod, String) -> Unit
) {
    var payment by remember { mutableStateOf(PaymentMethod.PAIEMENT_APRES_VERIF) }
    var delivery by remember { mutableStateOf(DeliveryMethod.LIVRAISON_VENDEUR) }
    var address by remember { mutableStateOf(defaultAddress) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finaliser la réservation ($reservationHours h)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = SahelEmerald.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Protection BƐNKAN : vous n'êtes pas obligé de payer avant d'avoir inspecté le produit en personne.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text("Mode de paiement", style = MaterialTheme.typography.labelLarge)
                PaymentMethod.entries.forEach { method ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(selected = payment == method, onClick = { payment = method })
                        Column {
                            Text(method.label, style = MaterialTheme.typography.bodyMedium)
                            Text(method.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text("Livraison / Retrait", style = MaterialTheme.typography.labelLarge)
                DeliveryMethod.entries.forEach { dm ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = delivery == dm, onClick = { delivery = dm })
                        Text(dm.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Quartier / Adresse au Mali") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Total à régler à la réception : ${formatFcfa(totalFcfa)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(payment, delivery, address) },
                enabled = address.isNotBlank(),
                modifier = Modifier.testTag("confirm_checkout_button")
            ) { Text("Confirmer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
fun OrderChatDialog(
    order: OrderEntity,
    messages: List<OrderMessageEntity>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Messagerie BƐNKAN • ${order.id}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Échange direct sécurisé au sujet de ${order.productName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Text(
                                "Aucun message. Demandez la taille, la couleur ou le lieu de remise.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            val isMine = msg.senderUserId == currentUserId
                            Surface(
                                color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${msg.senderName} (${msg.senderRole}) • ${formatDateShort(msg.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Votre message...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSend(draft)
                    draft = ""
                },
                enabled = draft.isNotBlank()
            ) { Text("Envoyer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        }
    )
}

@Composable
private fun DisputeDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Signaler un litige (${order.id})") },
        text = {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Décrivez le problème constaté") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(reason) },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
            ) { Text("Ouvrir litige") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun ReviewDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Évaluer ${order.shopName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "$star étoiles",
                                tint = MaliGold
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Votre avis sur le produit et le vendeur") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(rating, comment) }, enabled = comment.isNotBlank()) {
                Text("Publier l'avis")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}
