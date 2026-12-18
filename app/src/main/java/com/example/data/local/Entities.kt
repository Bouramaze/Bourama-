package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.DeliveryMethod
import com.example.domain.model.ModerationStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.ProductCategory
import com.example.domain.model.ProductCondition
import com.example.domain.model.SellerApprovalStatus
import com.example.domain.model.UserRole

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val firstName: String,
    val lastName: String,
    val emailOrPhone: String,
    val country: String = "Mali",
    val city: String = "Bamako",
    val role: String = UserRole.CLIENT.name,
    val isSuspended: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val fullName: String get() = "$firstName $lastName".trim()
}

@Entity(tableName = "seller_applications")
data class SellerApplicationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val fullName: String,
    val phone: String,
    val email: String,
    val city: String,
    val shopName: String,
    val activityDescription: String,
    val documentRef: String,
    val status: String = SellerApprovalStatus.EN_ATTENTE.name,
    val adminNote: String = "",
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)

@Entity(tableName = "shops")
data class ShopEntity(
    @PrimaryKey val id: String,
    val ownerUserId: String,
    val name: String,
    val description: String,
    val city: String,
    val country: String = "Mali",
    val hours: String = "08h30 - 19h30",
    val salesConditions: String = "Vérification du produit possible avant paiement.",
    val logoRef: String = "drawable:img_cat_fashion",
    val coverRef: String = "drawable:img_shop_cover",
    val isApproved: Boolean = true,
    val isSuspended: Boolean = false,
    val ratingAvg: Double = 4.8,
    val reviewCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val shopId: String,
    val sellerUserId: String,
    val name: String,
    val category: String = ProductCategory.VETEMENTS.name,
    val brand: String,
    val priceFcfa: Long,
    val promoPriceFcfa: Long? = null,
    val description: String,
    val sizeOrSpec: String,
    val color: String,
    val condition: String = ProductCondition.NEUF.name,
    val city: String = "Bamako",
    val totalStock: Int,
    val reservedStock: Int = 0,
    val photoRefs: String,
    val moderationStatus: String = ModerationStatus.APPROUVE.name,
    val popularityScore: Int = 10,
    val ratingAvg: Double = 4.7,
    val reviewCount: Int = 0,
    val isFeatured: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val availableStock: Int get() = (totalStock - reservedStock).coerceAtLeast(0)
    val effectivePrice: Long get() = promoPriceFcfa ?: priceFcfa
    val photoList: List<String> get() = photoRefs.split("|").filter { it.isNotBlank() }
    val primaryPhoto: String get() = photoList.firstOrNull() ?: "drawable:img_cat_fashion"
}

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val productId: String,
    val quantity: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val productId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val buyerUserId: String,
    val buyerName: String,
    val sellerUserId: String,
    val shopId: String,
    val shopName: String,
    val productId: String,
    val productName: String,
    val productPhotoRef: String,
    val quantity: Int,
    val unitPriceFcfa: Long,
    val totalFcfa: Long,
    val status: String = OrderStatus.EN_ATTENTE.name,
    val paymentMethod: String = PaymentMethod.PAIEMENT_APRES_VERIF.name,
    val deliveryMethod: String = DeliveryMethod.LIVRAISON_VENDEUR.name,
    val deliveryAddress: String,
    val reservationExpiresAt: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val disputeReason: String = ""
)

@Entity(tableName = "order_messages")
data class OrderMessageEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val senderUserId: String,
    val senderName: String,
    val senderRole: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val shopId: String,
    val orderId: String,
    val authorUserId: String,
    val authorName: String,
    val rating: Int,
    val comment: String,
    val isReported: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val targetUserId: String,
    val targetRole: String,
    val title: String,
    val body: String,
    val category: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorId: String,
    val actorLabel: String,
    val actionType: String,
    val targetType: String,
    val targetId: String,
    val details: String,
    val timestamp: Long,
    val previousHash: String,
    val entryHash: String
)

@Entity(tableName = "platform_config")
data class PlatformConfigEntity(
    @PrimaryKey val id: Int = 1,
    val reservationWindowHours: Int = 24,
    val commissionPercent: Int = 0,
    val supportedCities: String = "Bamako|Sikasso|Ségou|Kayes|Mopti|Dakar|Abidjan"
)
