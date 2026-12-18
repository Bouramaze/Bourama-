package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.BenkanDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.BenkanRepository
import com.example.data.repository.SampleAiRepository
import com.example.domain.model.AppTab
import com.example.domain.model.UserRole
import com.example.ui.components.formatDateShort
import com.example.ui.screens.*
import com.example.ui.state.BenkanUiState
import com.example.ui.state.BenkanViewModel
import com.example.ui.theme.BenkanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BenkanViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = BenkanDatabase.getInstance(app)
                        BenkanViewModel(
                            repository = BenkanRepository(db.dao()),
                            aiRepository = SampleAiRepository(),
                            prefs = SessionPreferences(app)
                        )
                    }
                }
            )
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            BenkanTheme(darkTheme = state.darkTheme) {
                BenkanAppShell(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun BenkanAppShell(
    state: BenkanUiState,
    viewModel: BenkanViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showNotifications by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    // Predictive/consistent Back handling for custom tab state navigation
    BackHandler(enabled = state.activeTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab = tab, selected = selected, cartCount = state.cartCount) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab = tab, selected = selected, cartCount = state.cartCount) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (state.activeTab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            onSelectCity = viewModel::setSelectedCity,
                            onOpenSearch = { viewModel.selectTab(AppTab.EXPLORE) },
                            onSelectCategory = viewModel::openExploreWithCategory,
                            onOpenProduct = viewModel::openProductDetail,
                            onOpenShop = viewModel::openShopDetail,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToCart = { viewModel.addToCart(it, 1) },
                            onOpenCart = { viewModel.selectTab(AppTab.ORDERS) },
                            onOpenNotifications = {
                                viewModel.markNotificationsRead()
                                showNotifications = true
                            },
                            onVisualSearchPhoto = viewModel::runVisualSearch
                        )

                        AppTab.EXPLORE -> ExploreScreen(
                            state = state,
                            onUpdateFilters = viewModel::updateFilters,
                            onResetFilters = viewModel::resetFilters,
                            onVisualSearchPhoto = viewModel::runVisualSearch,
                            onOpenProduct = viewModel::openProductDetail,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToCart = { viewModel.addToCart(it, 1) }
                        )

                        AppTab.ORDERS -> OrdersCartScreen(
                            state = state,
                            onUpdateCartQty = viewModel::updateCartQuantity,
                            onRemoveCartItem = viewModel::removeCartItem,
                            onCheckout = viewModel::checkoutCart,
                            onTransitionOrder = viewModel::transitionOrderStatus,
                            onSendOrderMessage = viewModel::sendOrderMessage,
                            onSubmitReview = viewModel::submitReview,
                            onOpenProduct = viewModel::openProductDetail,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToCart = { viewModel.addToCart(it, 1) }
                        )

                        AppTab.SELLER -> SellerScreen(
                            state = state,
                            onSubmitApplication = viewModel::submitSellerApplication,
                            onSaveShop = viewModel::saveShopSettings,
                            onSaveProduct = viewModel::saveSellerProduct,
                            onTransitionOrder = viewModel::transitionOrderStatus,
                            onSendOrderMessage = viewModel::sendOrderMessage,
                            onGenerateAiListing = viewModel::generateAiListingSuggestion,
                            onClearAiListing = viewModel::clearAiListingSuggestion,
                            onGenerateAiShopInsights = viewModel::generateAiShopInsights
                        )

                        AppTab.ACCOUNT -> AccountAdminScreen(
                            state = state,
                            onSwitchUser = viewModel::switchUser,
                            onSaveProfile = viewModel::registerOrUpdateProfile,
                            onToggleDarkTheme = viewModel::toggleDarkTheme,
                            onOpenNotifications = {
                                viewModel.markNotificationsRead()
                                showNotifications = true
                            },
                            onOpenOrders = { viewModel.selectTab(AppTab.ORDERS) },
                            onUnlockAdmin = viewModel::unlockAdminWithDecoder,
                            onLockAdmin = viewModel::lockAdmin,
                            onReviewSeller = viewModel::reviewSellerApplication,
                            onModerateProduct = viewModel::moderateProduct,
                            onToggleUserSuspension = viewModel::toggleUserSuspension,
                            onResolveDispute = viewModel::transitionOrderStatus,
                            onUpdateReservationHours = viewModel::updateReservationWindowHours,
                            onForceExpireReservations = viewModel::forceExpirePendingReservations,
                            onVerifyAuditChain = viewModel::verifyAuditChain,
                            onGenerateAdminAiInsights = viewModel::generateAdminAiInsights
                        )
                    }
                }
            }
        }
    }

    // Product Detail Modal
    state.selectedProductForDetail?.let { product ->
        val shop = state.shops.firstOrNull { it.id == product.shopId }
        val reviews = state.reviews.filter { it.productId == product.id }
        ProductDetailDialog(
            product = product,
            shop = shop,
            reviews = reviews,
            isFavorite = product.id in state.favoriteProductIds,
            reservationHours = state.platformConfig.reservationWindowHours,
            onDismiss = { viewModel.openProductDetail(null) },
            onToggleFavorite = { viewModel.toggleFavorite(product.id) },
            onAddToCart = { qty -> viewModel.addToCart(product.id, qty) },
            onOpenShop = { shopId ->
                viewModel.openProductDetail(null)
                viewModel.openShopDetail(shopId)
            }
        )
    }

    // Shop Detail Modal
    state.selectedShopForDetail?.let { shop ->
        val shopProducts = state.approvedProducts.filter { it.shopId == shop.id }
        ShopDetailDialog(
            shop = shop,
            products = shopProducts,
            onDismiss = { viewModel.openShopDetail(null) },
            onOpenProduct = { pid -> viewModel.openProductDetail(pid) }
        )
    }

    // Notifications Modal
    if (showNotifications) {
        val uid = state.currentUser?.id ?: ""
        val visibleNotifs = state.notifications.filter {
            it.targetUserId == uid || (state.isAdminUnlocked && it.targetRole == UserRole.ADMIN.name)
        }
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            title = { Text("Notifications (${visibleNotifs.size})") },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (visibleNotifs.isEmpty()) {
                        item { Text("Aucune notification pour le moment.", style = MaterialTheme.typography.bodySmall) }
                    } else {
                        items(visibleNotifs, key = { it.id }) { n ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(n.title, style = MaterialTheme.typography.labelLarge)
                                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                                    Text(formatDateShort(n.createdAt), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotifications = false }) { Text("Fermer") }
            }
        )
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean, cartCount: Int) {
    val icon = when (tab) {
        AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        AppTab.EXPLORE -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
        AppTab.ORDERS -> if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag
        AppTab.SELLER -> if (selected) Icons.Filled.Storefront else Icons.Outlined.Storefront
        AppTab.ACCOUNT -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
    }
    if (tab == AppTab.ORDERS && cartCount > 0) {
        BadgedBox(badge = { Badge { Text("$cartCount") } }) {
            Icon(icon, contentDescription = tab.label)
        }
    } else {
        Icon(icon, contentDescription = tab.label)
    }
}
