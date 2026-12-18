package com.example.ui.state

import com.example.data.local.*
import com.example.data.repository.AiInsightsResult
import com.example.data.repository.AiListingSuggestion
import com.example.data.repository.AiVisualSearchResult
import com.example.domain.model.*

data class SearchFilters(
    val query: String = "",
    val category: ProductCategory? = null,
    val condition: ProductCondition? = null,
    val maxPriceFcfa: Long? = null,
    val sizeQuery: String = "",
    val colorQuery: String = "",
    val brandQuery: String = "",
    val inStockOnly: Boolean = false,
    val sortOption: SortOption = SortOption.POPULAR
)

data class BenkanUiState(
    val isLoading: Boolean = true,
    val activeTab: AppTab = AppTab.HOME,
    val darkTheme: Boolean = false,
    val selectedCity: String = "Toutes les villes",
    val currentUser: UserEntity? = null,
    val allUsers: List<UserEntity> = emptyList(),
    val shops: List<ShopEntity> = emptyList(),
    val allProducts: List<ProductEntity> = emptyList(),
    val approvedProducts: List<ProductEntity> = emptyList(),
    val filteredExploreProducts: List<ProductEntity> = emptyList(),
    val searchFilters: SearchFilters = SearchFilters(),
    val cartItems: List<CartItemEntity> = emptyList(),
    val favoriteProductIds: Set<String> = emptySet(),
    val orders: List<OrderEntity> = emptyList(),
    val messages: List<OrderMessageEntity> = emptyList(),
    val reviews: List<ReviewEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val sellerApplications: List<SellerApplicationEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val platformConfig: PlatformConfigEntity = PlatformConfigEntity(),
    val isAdminUnlocked: Boolean = false,
    val auditIntegrityStatus: Pair<Boolean, Int>? = null,
    val isAiLoading: Boolean = false,
    val aiListingSuggestion: AiListingSuggestion? = null,
    val aiShopInsights: AiInsightsResult? = null,
    val aiVisualSearchResult: AiVisualSearchResult? = null,
    val aiAdminInsights: AiInsightsResult? = null,
    val selectedProductForDetail: ProductEntity? = null,
    val selectedShopForDetail: ShopEntity? = null,
    val snackbarMessage: String? = null
) {
    val cartCount: Int get() = cartItems.sumOf { it.quantity }

    val unreadNotificationCount: Int
        get() {
            val uid = currentUser?.id ?: return 0
            return notifications.count {
                !it.isRead && (it.targetUserId == uid || (isAdminUnlocked && it.targetRole == UserRole.ADMIN.name))
            }
        }

    val currentUserApplication: SellerApplicationEntity?
        get() = sellerApplications.firstOrNull { it.userId == currentUser?.id }

    val currentUserShop: ShopEntity?
        get() = shops.firstOrNull { it.ownerUserId == currentUser?.id }

    val sellerApprovalStatus: SellerApprovalStatus
        get() {
            val shop = currentUserShop
            if (shop != null) {
                return when {
                    shop.isSuspended -> SellerApprovalStatus.SUSPENDU
                    shop.isApproved -> SellerApprovalStatus.APPROUVE
                    else -> SellerApprovalStatus.EN_ATTENTE
                }
            }
            val app = currentUserApplication ?: return SellerApprovalStatus.AUCUNE
            return SellerApprovalStatus.entries.firstOrNull { it.name == app.status }
                ?: SellerApprovalStatus.EN_ATTENTE
        }
}
