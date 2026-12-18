package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.*
import com.example.domain.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BenkanViewModel(
    private val repository: BenkanRepository,
    private val aiRepository: AiRepository,
    private val prefs: SessionPreferences
) : ViewModel() {

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    private val _filters = MutableStateFlow(SearchFilters())
    private val _isAdminUnlocked = MutableStateFlow(false)
    private val _auditIntegrity = MutableStateFlow<Pair<Boolean, Int>?>(null)
    private val _isAiLoading = MutableStateFlow(false)
    private val _aiListingSuggestion = MutableStateFlow<AiListingSuggestion?>(null)
    private val _aiShopInsights = MutableStateFlow<AiInsightsResult?>(null)
    private val _aiVisualResult = MutableStateFlow<AiVisualSearchResult?>(null)
    private val _aiAdminInsights = MutableStateFlow<AiInsightsResult?>(null)
    private val _selectedProductId = MutableStateFlow<String?>(null)
    private val _selectedShopId = MutableStateFlow<String?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val activeUserIdFlow = prefs.activeUserIdFlow
    private val cartFlow = activeUserIdFlow.flatMapLatest { uid -> repository.observeCart(uid) }
    private val favFlow = activeUserIdFlow.flatMapLatest { uid -> repository.observeFavorites(uid) }

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Periodic 24h reservation expiration check
            while (true) {
                delay(60_000L)
                repository.expireOverdueReservations()
            }
        }
    }

    private data class CoreBundle(
        val users: List<UserEntity>,
        val apps: List<SellerApplicationEntity>,
        val shops: List<ShopEntity>,
        val products: List<ProductEntity>,
        val orders: List<OrderEntity>,
        val messages: List<OrderMessageEntity>,
        val reviews: List<ReviewEntity>,
        val notifications: List<NotificationEntity>,
        val auditLogs: List<AuditLogEntity>,
        val config: PlatformConfigEntity
    )

    private val coreFlow: Flow<CoreBundle> = combine(
        combine(
            repository.users,
            repository.sellerApplications,
            repository.shops,
            repository.products,
            repository.orders
        ) { u, a, s, p, o -> listOf(u, a, s, p, o) },
        combine(
            repository.messages,
            repository.reviews,
            repository.notifications,
            repository.auditLogs,
            repository.platformConfig
        ) { m, r, n, l, c -> listOf(m, r, n, l, c) }
    ) { first, second ->
        @Suppress("UNCHECKED_CAST")
        CoreBundle(
            users = first[0] as List<UserEntity>,
            apps = first[1] as List<SellerApplicationEntity>,
            shops = first[2] as List<ShopEntity>,
            products = first[3] as List<ProductEntity>,
            orders = first[4] as List<OrderEntity>,
            messages = second[0] as List<OrderMessageEntity>,
            reviews = second[1] as List<ReviewEntity>,
            notifications = second[2] as List<NotificationEntity>,
            auditLogs = second[3] as List<AuditLogEntity>,
            config = second[4] as PlatformConfigEntity
        )
    }

    private val sessionFlow = combine(
        activeUserIdFlow,
        prefs.selectedCityFlow,
        prefs.darkThemeFlow,
        cartFlow,
        favFlow
    ) { uid, city, dark, cart, favs ->
        listOf(uid, city, dark, cart, favs)
    }

    private val uiOverlayFlow = combine(
        combine(_activeTab, _filters, _isAdminUnlocked, _auditIntegrity, _isAiLoading) { t, f, adm, aud, ai ->
            listOf(t, f, adm, aud, ai)
        },
        combine(_aiListingSuggestion, _aiShopInsights, _aiVisualResult, _aiAdminInsights, _snackbarMessage) { l, s, v, a, sn ->
            listOf(l, s, v, a, sn)
        },
        combine(_selectedProductId, _selectedShopId) { pid, sid -> pid to sid }
    ) { g1, g2, sel -> Triple(g1, g2, sel) }

    val uiState: StateFlow<BenkanUiState> = combine(
        coreFlow,
        sessionFlow,
        uiOverlayFlow
    ) { core, session, overlay ->
        @Suppress("UNCHECKED_CAST")
        val activeUid = session[0] as String
        val selectedCity = session[1] as String
        val darkTheme = session[2] as Boolean
        @Suppress("UNCHECKED_CAST")
        val cart = session[3] as List<CartItemEntity>
        @Suppress("UNCHECKED_CAST")
        val favs = session[4] as List<FavoriteEntity>

        val g1 = overlay.first
        val g2 = overlay.second
        val (selPid, selSid) = overlay.third

        val activeTab = g1[0] as AppTab
        val filters = g1[1] as SearchFilters
        val isAdmin = g1[2] as Boolean
        @Suppress("UNCHECKED_CAST")
        val auditIntegrity = g1[3] as Pair<Boolean, Int>?
        val isAiLoading = g1[4] as Boolean

        val aiListing = g2[0] as AiListingSuggestion?
        val aiShop = g2[1] as AiInsightsResult?
        val aiVisual = g2[2] as AiVisualSearchResult?
        val aiAdmin = g2[3] as AiInsightsResult?
        val snackbar = g2[4] as String?

        val currentUser = core.users.firstOrNull { it.id == activeUid } ?: core.users.firstOrNull()
        val approvedShopsIds = core.shops.filter { it.isApproved && !it.isSuspended }.map { it.id }.toSet()
        val approvedProducts = core.products.filter {
            it.moderationStatus == ModerationStatus.APPROUVE.name && it.shopId in approvedShopsIds
        }
        val filtered = applyFilters(approvedProducts, selectedCity, filters)

        BenkanUiState(
            isLoading = false,
            activeTab = activeTab,
            darkTheme = darkTheme,
            selectedCity = selectedCity,
            currentUser = currentUser,
            allUsers = core.users,
            shops = core.shops,
            allProducts = core.products,
            approvedProducts = approvedProducts,
            filteredExploreProducts = filtered,
            searchFilters = filters,
            cartItems = cart,
            favoriteProductIds = favs.map { it.productId }.toSet(),
            orders = core.orders,
            messages = core.messages,
            reviews = core.reviews,
            notifications = core.notifications,
            sellerApplications = core.apps,
            auditLogs = core.auditLogs,
            platformConfig = core.config,
            isAdminUnlocked = isAdmin,
            auditIntegrityStatus = auditIntegrity,
            isAiLoading = isAiLoading,
            aiListingSuggestion = aiListing,
            aiShopInsights = aiShop,
            aiVisualSearchResult = aiVisual,
            aiAdminInsights = aiAdmin,
            selectedProductForDetail = core.products.firstOrNull { it.id == selPid },
            selectedShopForDetail = core.shops.firstOrNull { it.id == selSid },
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BenkanUiState()
    )

    private fun applyFilters(
        products: List<ProductEntity>,
        globalCity: String,
        f: SearchFilters
    ): List<ProductEntity> {
        val q = f.query.trim().lowercase()
        val sizeQ = f.sizeQuery.trim().lowercase()
        val colorQ = f.colorQuery.trim().lowercase()
        val brandQ = f.brandQuery.trim().lowercase()

        val matching = products.filter { p ->
            val cityMatch = globalCity == "Toutes les villes" || p.city.equals(globalCity, ignoreCase = true)
            val queryMatch = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.brand.lowercase().contains(q) ||
                p.description.lowercase().contains(q)
            val catMatch = f.category == null || p.category == f.category.name
            val condMatch = f.condition == null || p.condition == f.condition.name
            val priceMatch = f.maxPriceFcfa == null || p.effectivePrice <= f.maxPriceFcfa
            val sizeMatch = sizeQ.isEmpty() || p.sizeOrSpec.lowercase().contains(sizeQ)
            val colorMatch = colorQ.isEmpty() || p.color.lowercase().contains(colorQ)
            val brandMatch = brandQ.isEmpty() || p.brand.lowercase().contains(brandQ)
            val stockMatch = !f.inStockOnly || p.availableStock > 0
            cityMatch && queryMatch && catMatch && condMatch && priceMatch && sizeMatch && colorMatch && brandMatch && stockMatch
        }

        return when (f.sortOption) {
            SortOption.PRICE_ASC -> matching.sortedBy { it.effectivePrice }
            SortOption.PRICE_DESC -> matching.sortedByDescending { it.effectivePrice }
            SortOption.NEWEST -> matching.sortedByDescending { it.createdAt }
            SortOption.POPULAR -> matching.sortedByDescending { it.popularityScore }
            SortOption.TOP_RATED -> matching.sortedByDescending { it.ratingAvg }
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openExploreWithCategory(category: ProductCategory?) {
        _filters.update { it.copy(category = category) }
        _activeTab.value = AppTab.EXPLORE
    }

    fun openExploreWithQuery(query: String) {
        _filters.update { it.copy(query = query) }
        _activeTab.value = AppTab.EXPLORE
    }

    fun updateFilters(transform: (SearchFilters) -> SearchFilters) {
        _filters.update(transform)
    }

    fun resetFilters() {
        _filters.value = SearchFilters()
        _aiVisualResult.value = null
    }

    fun setSelectedCity(city: String) {
        viewModelScope.launch { prefs.setSelectedCity(city) }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch { prefs.setDarkTheme(!uiState.value.darkTheme) }
    }

    fun switchUser(userId: String) {
        viewModelScope.launch {
            prefs.setActiveUserId(userId)
            _snackbarMessage.value = "Profil actif changé"
        }
    }

    fun registerOrUpdateProfile(
        existingId: String?,
        firstName: String,
        lastName: String,
        emailOrPhone: String,
        country: String,
        city: String
    ) {
        viewModelScope.launch {
            repository.registerOrUpdateUser(existingId, firstName, lastName, emailOrPhone, country, city)
                .onSuccess { user ->
                    prefs.setActiveUserId(user.id)
                    _snackbarMessage.value = if (existingId == null) "Compte créé : ${user.fullName}" else "Profil mis à jour"
                }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun openProductDetail(productId: String?) {
        _selectedProductId.value = productId
    }

    fun openShopDetail(shopId: String?) {
        _selectedShopId.value = shopId
    }

    fun toggleFavorite(productId: String) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch { repository.toggleFavorite(uid, productId) }
    }

    fun addToCart(productId: String, quantity: Int = 1) {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch {
            repository.addToCart(uid, productId, quantity)
                .onSuccess { _snackbarMessage.value = "Ajouté au panier" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun updateCartQuantity(cartItemId: String, productId: String, newQuantity: Int) {
        viewModelScope.launch {
            repository.updateCartQuantity(cartItemId, productId, newQuantity)
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun removeCartItem(cartItemId: String) {
        viewModelScope.launch { repository.removeCartItem(cartItemId) }
    }

    fun checkoutCart(
        paymentMethod: PaymentMethod,
        deliveryMethod: DeliveryMethod,
        deliveryAddress: String
    ) {
        val buyer = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.checkoutCart(buyer, paymentMethod, deliveryMethod, deliveryAddress)
                .onSuccess { orders ->
                    _snackbarMessage.value = "${orders.size} commande(s) réservée(s) pour ${uiState.value.platformConfig.reservationWindowHours}h"
                    _activeTab.value = AppTab.ORDERS
                }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun transitionOrderStatus(orderId: String, newStatus: OrderStatus, disputeReason: String = "") {
        val user = uiState.value.currentUser ?: return
        val isOwnerAdmin = uiState.value.isAdminUnlocked && _activeTab.value == AppTab.ACCOUNT
        viewModelScope.launch {
            repository.transitionOrderStatus(
                orderId = orderId,
                newStatus = newStatus,
                actorId = if (isOwnerAdmin) "OWNER_ADMIN" else user.id,
                actorLabel = if (isOwnerAdmin) "Super Admin Propriétaire" else user.fullName,
                disputeReason = disputeReason
            ).onSuccess {
                _snackbarMessage.value = "Commande mise à jour : ${newStatus.label}"
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    fun sendOrderMessage(orderId: String, body: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.sendOrderMessage(orderId, user, body)
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun submitReview(order: OrderEntity, rating: Int, comment: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.submitReview(order, user, rating, comment)
                .onSuccess { _snackbarMessage.value = "Merci pour votre avis !" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    // Seller actions
    fun submitSellerApplication(
        phone: String,
        email: String,
        city: String,
        shopName: String,
        activityDescription: String,
        documentRef: String
    ) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repository.submitSellerApplication(user, phone, email, city, shopName, activityDescription, documentRef)
                .onSuccess { _snackbarMessage.value = "Demande envoyée pour validation administrative" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun saveShopSettings(shop: ShopEntity) {
        viewModelScope.launch {
            repository.saveShopSettings(shop)
                .onSuccess { _snackbarMessage.value = "Boutique mise à jour" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun saveSellerProduct(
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
    ) {
        val user = uiState.value.currentUser ?: return
        val shop = uiState.value.currentUserShop ?: return
        viewModelScope.launch {
            repository.saveSellerProduct(
                existingId = existingId,
                shop = shop,
                sellerUserId = user.id,
                name = name,
                category = category,
                brand = brand,
                priceFcfa = priceFcfa,
                promoPriceFcfa = promoPriceFcfa,
                description = description,
                sizeOrSpec = sizeOrSpec,
                color = color,
                condition = condition,
                totalStock = totalStock,
                photoRefs = photoRefs
            ).onSuccess {
                _snackbarMessage.value = "Produit enregistré et soumis à modération"
            }.onFailure {
                _snackbarMessage.value = it.message
            }
        }
    }

    // AI features (routed through AiRepository)
    fun generateAiListingSuggestion(name: String, category: ProductCategory, rawNotes: String) {
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiListingSuggestion.value = aiRepository.generateProductListingSuggestion(name, category, rawNotes)
            _isAiLoading.value = false
        }
    }

    fun clearAiListingSuggestion() {
        _aiListingSuggestion.value = null
    }

    fun generateAiShopInsights(shopName: String, productCount: Int, completedOrders: Int, lowStockCount: Int) {
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiShopInsights.value = aiRepository.analyzeShopInsights(shopName, productCount, completedOrders, lowStockCount)
            _isAiLoading.value = false
        }
    }

    fun runVisualSearch(imageUri: String?) {
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiVisualResult.value = aiRepository.visualSearchMatch(imageUri, uiState.value.approvedProducts)
            _isAiLoading.value = false
            _activeTab.value = AppTab.EXPLORE
        }
    }

    fun generateAdminAiInsights() {
        val s = uiState.value
        val pendingSellers = s.sellerApplications.count { it.status == SellerApprovalStatus.EN_ATTENTE.name }
        val pendingProducts = s.allProducts.count { it.moderationStatus == ModerationStatus.EN_ATTENTE.name }
        val disputes = s.orders.count { it.status == OrderStatus.LITIGE.name }
        val expired = s.orders.count { it.status == OrderStatus.EXPIREE.name }
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiAdminInsights.value = aiRepository.analyzeAdminAnomalies(pendingSellers, pendingProducts, disputes, expired)
            _isAiLoading.value = false
        }
    }

    // Owner Admin Control Center (Secret Decoder Gate)
    fun unlockAdminWithDecoder(code: String): Boolean {
        val ok = SecurityHelper.verifyAdminDecoder(code)
        if (ok) {
            _isAdminUnlocked.value = true
            viewModelScope.launch {
                repository.appendAuditEvent(
                    actorId = "OWNER_ADMIN",
                    actorLabel = "Super Admin Propriétaire",
                    actionType = "ADMIN_CONTROL_UNLOCKED",
                    targetType = "ADMIN_CONSOLE",
                    targetId = "BENKAN_ROOT",
                    details = "Déverrouillage du contrôle total propriétaire via décodeur secret."
                )
            }
            _snackbarMessage.value = "Contrôle total Administrateur activé"
        } else {
            viewModelScope.launch {
                repository.appendAuditEvent(
                    actorId = uiState.value.currentUser?.id ?: "UNKNOWN",
                    actorLabel = uiState.value.currentUser?.fullName ?: "Inconnu",
                    actionType = "ADMIN_UNLOCK_FAILED",
                    targetType = "ADMIN_CONSOLE",
                    targetId = "BENKAN_ROOT",
                    details = "Tentative de déverrouillage administrateur avec code invalide."
                )
            }
            _snackbarMessage.value = "Décodeur secret invalide. Accès refusé."
        }
        return ok
    }

    fun lockAdmin() {
        _isAdminUnlocked.value = false
        _snackbarMessage.value = "Console Administrateur verrouillée"
    }

    fun reviewSellerApplication(app: SellerApplicationEntity, newStatus: SellerApprovalStatus, note: String) {
        if (!uiState.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.reviewSellerApplication(app, newStatus, note)
                .onSuccess { _snackbarMessage.value = "Vendeur : ${newStatus.label}" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun moderateProduct(product: ProductEntity, status: ModerationStatus, reason: String = "") {
        if (!uiState.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.moderateProduct(product, status, reason)
                .onSuccess { _snackbarMessage.value = "Produit : ${status.label}" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun toggleUserSuspension(user: UserEntity) {
        if (!uiState.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.toggleUserSuspension(user)
                .onSuccess { _snackbarMessage.value = if (!user.isSuspended) "Compte suspendu" else "Compte réactivé" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun updateReservationWindowHours(hours: Int) {
        if (!uiState.value.isAdminUnlocked) return
        viewModelScope.launch {
            repository.updateReservationWindowHours(hours)
                .onSuccess { _snackbarMessage.value = "Délai réservation mis à jour : ${hours}h" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun forceExpirePendingReservations() {
        if (!uiState.value.isAdminUnlocked) return
        viewModelScope.launch {
            val count = repository.expireOverdueReservations(forceExpireAllPending = true)
            _snackbarMessage.value = "$count réservation(s) expirée(s) et stock libéré"
        }
    }

    fun verifyAuditChain() {
        viewModelScope.launch {
            _auditIntegrity.value = repository.verifyAuditChainIntegrity()
        }
    }

    fun markNotificationsRead() {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val role = if (uiState.value.isAdminUnlocked) UserRole.ADMIN.name else user.role
            repository.markNotificationsRead(user.id, role)
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }
}
