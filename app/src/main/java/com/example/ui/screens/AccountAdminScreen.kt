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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.data.local.SellerApplicationEntity
import com.example.data.local.UserEntity
import com.example.domain.model.*
import com.example.ui.components.*
import com.example.ui.state.BenkanUiState
import com.example.ui.theme.SahelEmerald
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun AccountAdminScreen(
    state: BenkanUiState,
    onSwitchUser: (String) -> Unit,
    onSaveProfile: (String?, String, String, String, String, String) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOrders: () -> Unit,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onReviewSeller: (SellerApplicationEntity, SellerApprovalStatus, String) -> Unit,
    onModerateProduct: (ProductEntity, ModerationStatus, String) -> Unit,
    onToggleUserSuspension: (UserEntity) -> Unit,
    onResolveDispute: (String, OrderStatus, String) -> Unit,
    onUpdateReservationHours: (Int) -> Unit,
    onForceExpireReservations: () -> Unit,
    onVerifyAuditChain: () -> Unit,
    onGenerateAdminAiInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showProfileDialog by remember { mutableStateOf<Boolean?>(null) } // true=edit, false=create
    var showDecoderDialog by remember { mutableStateOf(false) }

    if (state.isAdminUnlocked) {
        AdminControlCenter(
            state = state,
            onLockAdmin = onLockAdmin,
            onReviewSeller = onReviewSeller,
            onModerateProduct = onModerateProduct,
            onToggleUserSuspension = onToggleUserSuspension,
            onResolveDispute = onResolveDispute,
            onUpdateReservationHours = onUpdateReservationHours,
            onForceExpireReservations = onForceExpireReservations,
            onVerifyAuditChain = onVerifyAuditChain,
            onGenerateAdminAiInsights = onGenerateAdminAiInsights,
            modifier = modifier
        )
        return
    }

    val user = state.currentUser

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Mon Compte BƐNKAN", style = MaterialTheme.typography.headlineMedium)
        }

        // Active Client Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = user?.firstName?.take(1)?.uppercase() ?: "B",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user?.fullName ?: "Visiteur", style = MaterialTheme.typography.titleMedium)
                            Text(user?.emailOrPhone.orEmpty(), style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${user?.city ?: "Bamako"}, ${user?.country ?: "Mali"} • ${state.sellerApprovalStatus.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Modifier profil")
                        }
                        FilledTonalButton(
                            onClick = { showProfileDialog = false },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Créer compte")
                        }
                    }
                }
            }
        }

        // Account Switcher (Demo Multi-Actor Experience: Client / Approved Seller / Pending Seller)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Changer de profil actif", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Testez l'expérience Client, Vendeur approuvé ou Vendeur en attente sur la même plateforme.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    state.allUsers.forEach { u ->
                        val selected = u.id == user?.id
                        OutlinedCard(
                            onClick = { onSwitchUser(u.id) },
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text("${u.city} • ${u.emailOrPhone}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (u.isSuspended) {
                                    StatusBadge("Suspendu", StatusDanger)
                                } else if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Actif", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Client Dashboard Shortcuts & Preferences
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    ListItem(
                        headlineContent = { Text("Mes commandes & réservations 24h") },
                        leadingContent = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                        trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
                        modifier = Modifier.heightIn(min = 56.dp),
                        supportingContent = { Text("Suivre vos achats, messages et litiges") }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = onOpenOrders, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Ouvrir commandes")
                        }
                        OutlinedButton(onClick = onOpenNotifications, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Notifications (${state.unreadNotificationCount})")
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DarkMode, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Text("Apparence sombre", style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(checked = state.darkTheme, onCheckedChange = { onToggleDarkTheme() })
                    }
                }
            }
        }

        // Owner-Only Admin Control Gate (Section 12 + Secret Decoder)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SahelEmerald.copy(alpha = 0.1f),
                border = BorderStroke(1.5.dp, SahelEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = SahelEmerald)
                        Spacer(Modifier.width(10.dp))
                        Text("Administration & Contrôle Total", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Accès strictement réservé au propriétaire unique de BƐNKAN. Déverrouillez avec votre décodeur secret pour superviser vendeurs, produits, litiges et le journal d'audit cryptographique.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = { showDecoderDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SahelEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("open_admin_decoder_button")
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Déverrouiller le contrôle total")
                    }
                }
            }
        }
    }

    showProfileDialog?.let { isEditing ->
        ProfileEditDialog(
            initialUser = if (isEditing) user else null,
            onDismiss = { showProfileDialog = null },
            onSave = { fn, ln, contact, country, city ->
                onSaveProfile(if (isEditing) user?.id else null, fn, ln, contact, country, city)
                showProfileDialog = null
            }
        )
    }

    if (showDecoderDialog) {
        AdminDecoderDialog(
            onDismiss = { showDecoderDialog = false },
            onSubmit = { code ->
                val ok = onUnlockAdmin(code)
                if (ok) showDecoderDialog = false
                ok
            }
        )
    }
}

@Composable
private fun AdminControlCenter(
    state: BenkanUiState,
    onLockAdmin: () -> Unit,
    onReviewSeller: (SellerApplicationEntity, SellerApprovalStatus, String) -> Unit,
    onModerateProduct: (ProductEntity, ModerationStatus, String) -> Unit,
    onToggleUserSuspension: (UserEntity) -> Unit,
    onResolveDispute: (String, OrderStatus, String) -> Unit,
    onUpdateReservationHours: (Int) -> Unit,
    onForceExpireReservations: () -> Unit,
    onVerifyAuditChain: () -> Unit,
    onGenerateAdminAiInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    var adminTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        // Owner Header Banner
        Surface(
            color = SahelEmerald,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONTRÔLE TOTAL PROPRIÉTAIRE",
                        style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "Centre d'Administration BƐNKAN",
                        style = MaterialTheme.typography.titleMedium,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                }
                OutlinedButton(
                    onClick = onLockAdmin,
                    border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = androidx.compose.ui.graphics.Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verrouiller")
                }
            }
        }

        ScrollableTabRow(selectedTabIndex = adminTab, edgePadding = 12.dp) {
            Tab(selected = adminTab == 0, onClick = { adminTab = 0 }, text = { Text("Tableau") })
            Tab(selected = adminTab == 1, onClick = { adminTab = 1 }, text = { Text("Vendeurs (${state.sellerApplications.size})") })
            Tab(selected = adminTab == 2, onClick = { adminTab = 2 }, text = { Text("Produits (${state.allProducts.size})") })
            Tab(selected = adminTab == 3, onClick = { adminTab = 3 }, text = { Text("Comptes & Litiges") })
            Tab(selected = adminTab == 4, onClick = { adminTab = 4 }, text = { Text("Audit (${state.auditLogs.size})") })
        }

        when (adminTab) {
            0 -> {
                // Admin Overview + Config + AI Anomaly Assistant
                val pendingSellers = state.sellerApplications.count { it.status == SellerApprovalStatus.EN_ATTENTE.name }
                val pendingProducts = state.allProducts.count { it.moderationStatus == ModerationStatus.EN_ATTENTE.name }
                val disputes = state.orders.count { it.status == OrderStatus.LITIGE.name }
                val totalRevenue = state.orders.filter { it.status == OrderStatus.LIVREE.name }.sumOf { it.totalFcfa }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatBox("Utilisateurs", "${state.allUsers.size}", Modifier.weight(1f))
                            AdminStatBox("Boutiques", "${state.shops.size}", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatBox("Vendeurs en attente", "$pendingSellers", Modifier.weight(1f))
                            AdminStatBox("Produits à modérer", "$pendingProducts", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminStatBox("Commandes", "${state.orders.size}", Modifier.weight(1f))
                            AdminStatBox("Litiges ouverts", "$disputes", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        AdminStatBox("Volume ventes livrées", formatFcfa(totalRevenue), Modifier.fillMaxWidth())
                    }

                    // Configurable 24h Reservation Window (Section 6.3)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Règle de réservation (${state.platformConfig.reservationWindowHours}h)", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(12, 24, 48).forEach { hrs ->
                                        FilterChip(
                                            selected = state.platformConfig.reservationWindowHours == hrs,
                                            onClick = { onUpdateReservationHours(hrs) },
                                            label = { Text("${hrs}h") }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onForceExpireReservations,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Expirer les réservations en attente & libérer stock")
                                }
                            }
                        }
                    }

                    // AI Admin Assistant (Section 13.5)
                    item {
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
                                    Text("Assistance IA Administrative", style = MaterialTheme.typography.titleSmall)
                                    FilledTonalButton(
                                        onClick = onGenerateAdminAiInsights,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Analyser") }
                                }
                                AiFirebaseNoticeBanner()
                                state.aiAdminInsights?.let { insights ->
                                    Text(insights.headline, style = MaterialTheme.typography.titleSmall)
                                    insights.bullets.forEach { b ->
                                        Text("• $b", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Seller Management (Section 12.2)
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.sellerApplications, key = { it.id }) { app ->
                        val st = SellerApprovalStatus.entries.firstOrNull { it.name == app.status } ?: SellerApprovalStatus.EN_ATTENTE
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(app.shopName, style = MaterialTheme.typography.titleSmall)
                                    StatusBadge(
                                        label = st.label,
                                        color = when (st) {
                                            SellerApprovalStatus.APPROUVE -> StatusSuccess
                                            SellerApprovalStatus.EN_ATTENTE -> StatusWarning
                                            else -> StatusDanger
                                        }
                                    )
                                }
                                Text("${app.fullName} • ${app.city} • ${app.phone}", style = MaterialTheme.typography.bodySmall)
                                Text("Pièce : ${app.documentRef}", style = MaterialTheme.typography.labelSmall)
                                Text(app.activityDescription, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onReviewSeller(app, SellerApprovalStatus.APPROUVE, "Approuvé par le propriétaire.") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Approuver") }
                                    OutlinedButton(
                                        onClick = { onReviewSeller(app, SellerApprovalStatus.REFUSE, "Dossier incomplet.") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Refuser") }
                                    OutlinedButton(
                                        onClick = { onReviewSeller(app, SellerApprovalStatus.SUSPENDU, "Boutique suspendue.") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Suspendre", color = StatusDanger) }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Product Moderation (Section 12.3)
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.allProducts, key = { it.id }) { prod ->
                        val st = ModerationStatus.entries.firstOrNull { it.name == prod.moderationStatus } ?: ModerationStatus.EN_ATTENTE
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadge(st.label, moderationStatusColor(st))
                                }
                                Text("${formatFcfa(prod.effectivePrice)} • ${prod.city} • Stock ${prod.totalStock}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onModerateProduct(prod, ModerationStatus.APPROUVE, "Conforme aux règles BƐNKAN.") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Approuver") }
                                    OutlinedButton(
                                        onClick = { onModerateProduct(prod, ModerationStatus.REFUSE, "Photos ou description non conformes.") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Refuser") }
                                    OutlinedButton(
                                        onClick = { onModerateProduct(prod, ModerationStatus.SUSPENDU, "Suspendu par modération.") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Suspendre", color = StatusDanger) }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // Users & Order Disputes (Section 12.4 & 12.5)
                val disputeOrders = state.orders.filter { it.status == OrderStatus.LITIGE.name }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Litiges commandes (${disputeOrders.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (disputeOrders.isEmpty()) {
                        item {
                            Text("Aucun litige à arbitrer actuellement.", style = MaterialTheme.typography.bodySmall)
                        }
                    } else {
                        items(disputeOrders, key = { it.id }) { order ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StatusDanger.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("${order.id} • ${order.productName}", style = MaterialTheme.typography.titleSmall)
                                    Text("Motif : ${order.disputeReason}", style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onResolveDispute(order.id, OrderStatus.ANNULEE, "Litige clos : annulation & libération stock.") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Annuler / Rembourser") }
                                        OutlinedButton(
                                            onClick = { onResolveDispute(order.id, OrderStatus.LIVREE, "Litige résolu en faveur de la livraison.") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) { Text("Valider livraison") }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Comptes utilisateurs (${state.allUsers.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(state.allUsers, key = { it.id }) { u ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text("${u.emailOrPhone} • ${u.city}", style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(
                                    onClick = { onToggleUserSuspension(u) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (u.isSuspended) "Réactiver" else "Suspendre", color = if (u.isSuspended) StatusSuccess else StatusDanger)
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                // Cryptographic Audit Log (Section 12.6)
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Journal d'audit immuable (Migration 019)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Chaque action sensible est chaînée cryptographiquement (SHA-256) sans possibilité de modification ou suppression.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = onVerifyAuditChain,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("verify_audit_chain_button")
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Vérifier l'intégrité de la chaîne")
                                }
                                state.auditIntegrityStatus?.let { (valid, count) ->
                                    StatusBadge(
                                        label = if (valid) "CHAÎNE INTÈGRE ($count entrées vérifiées)" else "ALERTE : RUPTURE DE CHAÎNE",
                                        color = if (valid) StatusSuccess else StatusDanger
                                    )
                                }
                            }
                        }
                    }

                    items(state.auditLogs, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(log.actionType, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(formatDateShort(log.timestamp), style = MaterialTheme.typography.labelSmall)
                                }
                                Text("${log.actorLabel} • Cible : ${log.targetId}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(log.details, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "prev:${log.previousHash.take(10)}… -> hash:${log.entryHash.take(14)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDecoderDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Boolean
) {
    var code by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Décodeur secret propriétaire") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Saisissez le code secret administrateur pour prendre le contrôle total de la plateforme BƐNKAN.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        showError = false
                    },
                    label = { Text("Décodeur secret") },
                    singleLine = true,
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(if (reveal) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Afficher")
                        }
                    },
                    isError = showError,
                    modifier = Modifier.fillMaxWidth().testTag("admin_decoder_input")
                )
                if (showError) {
                    Text(
                        "Code invalide. Accès administrateur refusé.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ok = onSubmit(code)
                    if (!ok) showError = true
                },
                enabled = code.isNotBlank(),
                modifier = Modifier.testTag("admin_unlock_confirm")
            ) { Text("Déverrouiller") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
private fun ProfileEditDialog(
    initialUser: UserEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var firstName by remember { mutableStateOf(initialUser?.firstName.orEmpty()) }
    var lastName by remember { mutableStateOf(initialUser?.lastName.orEmpty()) }
    var emailOrPhone by remember { mutableStateOf(initialUser?.emailOrPhone.orEmpty()) }
    var country by remember { mutableStateOf(initialUser?.country ?: "Mali") }
    var city by remember { mutableStateOf(initialUser?.city ?: "Bamako") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialUser == null) "Créer un compte BƐNKAN" else "Modifier mon profil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("Prénom") }, singleLine = true)
                OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Nom") }, singleLine = true)
                OutlinedTextField(value = emailOrPhone, onValueChange = { emailOrPhone = it }, label = { Text("Téléphone ou e-mail") }, singleLine = true)
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Pays") }, singleLine = true)
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Ville") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(firstName, lastName, emailOrPhone, country, city) },
                enabled = firstName.isNotBlank() && lastName.isNotBlank() && emailOrPhone.isNotBlank()
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun AdminStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
