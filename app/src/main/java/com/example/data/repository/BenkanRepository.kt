package com.example.data.repository

import com.example.data.local.*
import com.example.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class BenkanRepository(private val dao: BenkanDao) {

    val users: Flow<List<UserEntity>> = dao.observeAllUsers()
    val sellerApplications: Flow<List<SellerApplicationEntity>> = dao.observeSellerApplications()
    val shops: Flow<List<ShopEntity>> = dao.observeShops()
    val products: Flow<List<ProductEntity>> = dao.observeAllProducts()
    val orders: Flow<List<OrderEntity>> = dao.observeAllOrders()
    val messages: Flow<List<OrderMessageEntity>> = dao.observeAllMessages()
    val reviews: Flow<List<ReviewEntity>> = dao.observeAllReviews()
    val notifications: Flow<List<NotificationEntity>> = dao.observeAllNotifications()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogsDesc()
    val platformConfig: Flow<PlatformConfigEntity> = dao.observePlatformConfig().map {
        it ?: PlatformConfigEntity()
    }

    fun observeCart(userId: String): Flow<List<CartItemEntity>> = dao.observeCart(userId)
    fun observeFavorites(userId: String): Flow<List<FavoriteEntity>> = dao.observeFavorites(userId)

    suspend fun ensureSeeded() {
        SeedData.populateIfEmpty(dao)
        expireOverdueReservations()
    }

    suspend fun registerOrUpdateUser(
        existingId: String?,
        firstName: String,
        lastName: String,
        emailOrPhone: String,
        country: String,
        city: String
    ): Result<UserEntity> = runCatching {
        require(firstName.isNotBlank() && lastName.isNotBlank()) { "Nom et prénom requis." }
        require(emailOrPhone.isNotBlank()) { "Téléphone ou e-mail requis." }
        val existing = existingId?.let { dao.getUserById(it) }
        val user = UserEntity(
            id = existing?.id ?: "user_${UUID.randomUUID().toString().take(8)}",
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            emailOrPhone = emailOrPhone.trim(),
            country = country.trim().ifBlank { "Mali" },
            city = city.trim().ifBlank { "Bamako" },
            role = existing?.role ?: UserRole.CLIENT.name,
            isSuspended = existing?.isSuspended ?: false,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        dao.upsertUser(user)
        user
    }

    suspend fun toggleFavorite(userId: String, productId: String) {
        val existing = dao.getFavorite(userId, productId)
        if (existing != null) {
            dao.deleteFavorite(existing.id)
        } else {
            dao.upsertFavorite(
                FavoriteEntity(
                    id = "fav_${userId}_$productId",
                    userId = userId,
                    productId = productId
                )
            )
        }
    }

    suspend fun addToCart(userId: String, productId: String, quantity: Int = 1): Result<Unit> = runCatching {
        val product = dao.getProductById(productId) ?: error("Produit introuvable")
        require(product.moderationStatus == ModerationStatus.APPROUVE.name) {
            "Ce produit n'est pas encore publié."
        }
        val existing = dao.getCartItem(userId, productId)
        val newQty = (existing?.quantity ?: 0) + quantity
        require(newQty <= product.availableStock) {
            "Stock disponible insuffisant (${product.availableStock} restant(s))."
        }
        dao.upsertCartItem(
            CartItemEntity(
                id = existing?.id ?: "cart_${userId}_$productId",
                userId = userId,
                productId = productId,
                quantity = newQty
            )
        )
    }

    suspend fun updateCartQuantity(cartItemId: String, productId: String, newQuantity: Int): Result<Unit> = runCatching {
        if (newQuantity <= 0) {
            dao.deleteCartItem(cartItemId)
            return@runCatching
        }
        val product = dao.getProductById(productId) ?: error("Produit introuvable")
        require(newQuantity <= product.availableStock) {
            "Stock maximal disponible : ${product.availableStock}"
        }
        val current = dao.getCartItem(
            userId = cartItemId.substringAfter("cart_").substringBeforeLast("_$productId"),
            productId = productId
        )
        if (current != null) {
            dao.upsertCartItem(current.copy(quantity = newQuantity))
        }
    }

    suspend fun removeCartItem(cartItemId: String) {
        dao.deleteCartItem(cartItemId)
    }

    /**
     * Places 24h-reserved orders from the user's cart.
     * Enforces stock protection against double reservations.
     */
    suspend fun checkoutCart(
        buyer: UserEntity,
        paymentMethod: PaymentMethod,
        deliveryMethod: DeliveryMethod,
        deliveryAddress: String
    ): Result<List<OrderEntity>> = runCatching {
        require(!buyer.isSuspended) { "Votre compte est actuellement suspendu." }
        require(deliveryAddress.isNotBlank()) { "Veuillez indiquer une adresse ou point de retrait." }
        val cart = dao.getCartList(buyer.id)
        require(cart.isNotEmpty()) { "Votre panier est vide." }

        val config = dao.getPlatformConfig() ?: PlatformConfigEntity()
        val windowMs = config.reservationWindowHours.coerceAtLeast(1) * 3_600_000L
        val now = System.currentTimeMillis()
        val createdOrders = mutableListOf<OrderEntity>()

        for (item in cart) {
            val product = dao.getProductById(item.productId) ?: error("Produit supprimé")
            val shop = dao.getShopById(product.shopId) ?: error("Boutique introuvable")
            require(!shop.isSuspended && shop.isApproved) { "Boutique ${shop.name} indisponible." }
            require(product.availableStock >= item.quantity) {
                "Stock insuffisant pour ${product.name} (${product.availableStock} disponible(s))."
            }

            // Temporarily reserve stock for 24h
            dao.upsertProduct(
                product.copy(
                    reservedStock = product.reservedStock + item.quantity,
                    popularityScore = product.popularityScore + 2
                )
            )

            val order = OrderEntity(
                id = "CMD-${UUID.randomUUID().toString().take(6).uppercase()}",
                buyerUserId = buyer.id,
                buyerName = buyer.fullName,
                sellerUserId = product.sellerUserId,
                shopId = shop.id,
                shopName = shop.name,
                productId = product.id,
                productName = product.name,
                productPhotoRef = product.primaryPhoto,
                quantity = item.quantity,
                unitPriceFcfa = product.effectivePrice,
                totalFcfa = product.effectivePrice * item.quantity,
                status = OrderStatus.EN_ATTENTE.name,
                paymentMethod = paymentMethod.name,
                deliveryMethod = deliveryMethod.name,
                deliveryAddress = deliveryAddress.trim(),
                reservationExpiresAt = now + windowMs,
                createdAt = now,
                updatedAt = now
            )
            dao.upsertOrder(order)
            createdOrders.add(order)

            dao.upsertNotification(
                NotificationEntity(
                    id = "notif_${UUID.randomUUID().toString().take(8)}",
                    targetUserId = product.sellerUserId,
                    targetRole = UserRole.SELLER.name,
                    title = "Nouvelle réservation (${config.reservationWindowHours}h)",
                    body = "${buyer.fullName} a commandé ${item.quantity}x ${product.name}. Répondez avant expiration.",
                    category = "COMMANDE"
                )
            )
            dao.upsertNotification(
                NotificationEntity(
                    id = "notif_${UUID.randomUUID().toString().take(8)}",
                    targetUserId = buyer.id,
                    targetRole = UserRole.CLIENT.name,
                    title = "Commande enregistrée",
                    body = "${order.id} : ${product.name} réservé pour ${config.reservationWindowHours}h.",
                    category = "COMMANDE"
                )
            )
        }
        dao.clearCart(buyer.id)
        createdOrders
    }

    /**
     * Releases stock for any EN_ATTENTE orders whose 24h window has elapsed.
     */
    suspend fun expireOverdueReservations(forceExpireAllPending: Boolean = false): Int {
        val now = System.currentTimeMillis()
        val overdue = if (forceExpireAllPending) {
            dao.getExpiredPendingOrders(Long.MAX_VALUE)
        } else {
            dao.getExpiredPendingOrders(now)
        }
        if (overdue.isEmpty()) return 0

        for (order in overdue) {
            val product = dao.getProductById(order.productId)
            if (product != null) {
                dao.upsertProduct(
                    product.copy(reservedStock = (product.reservedStock - order.quantity).coerceAtLeast(0))
                )
            }
            dao.upsertOrder(
                order.copy(
                    status = OrderStatus.EXPIREE.name,
                    updatedAt = now
                )
            )
            dao.upsertNotification(
                NotificationEntity(
                    id = "notif_${UUID.randomUUID().toString().take(8)}",
                    targetUserId = order.buyerUserId,
                    targetRole = UserRole.CLIENT.name,
                    title = "Réservation expirée",
                    body = "La commande ${order.id} a expiré sans réponse du vendeur. Le stock a été libéré.",
                    category = "EXPIRATION"
                )
            )
            appendAuditEvent(
                actorId = "RESERVATION_TIMER",
                actorLabel = "Moteur Réservation 24h",
                actionType = "RESERVATION_EXPIRED",
                targetType = "ORDER",
                targetId = order.id,
                details = "Expiration automatique après délai et libération de ${order.quantity} unité(s)."
            )
        }
        return overdue.size
    }

    /**
     * Enforces controlled Order State Machine transitions & stock accounting.
     */
    suspend fun transitionOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        actorId: String,
        actorLabel: String,
        disputeReason: String = ""
    ): Result<Unit> = runCatching {
        val order = dao.getOrderById(orderId) ?: error("Commande introuvable")
        val current = OrderStatus.entries.firstOrNull { it.name == order.status } ?: OrderStatus.EN_ATTENTE
        val allowed = when (current) {
            OrderStatus.EN_ATTENTE -> setOf(OrderStatus.ACCEPTEE, OrderStatus.REFUSEE, OrderStatus.EXPIREE, OrderStatus.ANNULEE, OrderStatus.LITIGE)
            OrderStatus.ACCEPTEE -> setOf(OrderStatus.EN_PREPARATION, OrderStatus.ANNULEE, OrderStatus.LITIGE)
            OrderStatus.EN_PREPARATION -> setOf(OrderStatus.PRETE, OrderStatus.LITIGE)
            OrderStatus.PRETE -> setOf(OrderStatus.EN_LIVRAISON, OrderStatus.LIVREE, OrderStatus.LITIGE)
            OrderStatus.EN_LIVRAISON -> setOf(OrderStatus.LIVREE, OrderStatus.LITIGE)
            OrderStatus.LITIGE -> setOf(OrderStatus.ANNULEE, OrderStatus.LIVREE)
            OrderStatus.REFUSEE, OrderStatus.EXPIREE, OrderStatus.LIVREE, OrderStatus.ANNULEE -> emptySet()
        }
        require(newStatus in allowed || actorId == "OWNER_ADMIN") {
            "Transition non autorisée : ${current.label} -> ${newStatus.label}"
        }

        val product = dao.getProductById(order.productId)
        if (product != null) {
            when (newStatus) {
                OrderStatus.REFUSEE, OrderStatus.EXPIREE, OrderStatus.ANNULEE -> {
                    if (current in setOf(OrderStatus.EN_ATTENTE, OrderStatus.ACCEPTEE, OrderStatus.EN_PREPARATION, OrderStatus.LITIGE)) {
                        dao.upsertProduct(
                            product.copy(reservedStock = (product.reservedStock - order.quantity).coerceAtLeast(0))
                        )
                    }
                }
                OrderStatus.LIVREE -> {
                    dao.upsertProduct(
                        product.copy(
                            totalStock = (product.totalStock - order.quantity).coerceAtLeast(0),
                            reservedStock = (product.reservedStock - order.quantity).coerceAtLeast(0),
                            popularityScore = product.popularityScore + 5
                        )
                    )
                }
                else -> Unit
            }
        }

        dao.upsertOrder(
            order.copy(
                status = newStatus.name,
                updatedAt = System.currentTimeMillis(),
                disputeReason = if (disputeReason.isNotBlank()) disputeReason else order.disputeReason
            )
        )

        dao.upsertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                targetUserId = order.buyerUserId,
                targetRole = UserRole.CLIENT.name,
                title = "Commande ${order.id} : ${newStatus.label}",
                body = "${order.productName} est maintenant au statut « ${newStatus.label} ».",
                category = "COMMANDE"
            )
        )

        if (newStatus == OrderStatus.LITIGE) {
            dao.upsertNotification(
                NotificationEntity(
                    id = "notif_${UUID.randomUUID().toString().take(8)}",
                    targetUserId = "ADMIN",
                    targetRole = UserRole.ADMIN.name,
                    title = "Litige signalé (${order.id})",
                    body = disputeReason.ifBlank { "Problème signalé par le client." },
                    category = "LITIGE"
                )
            )
        }

        if (newStatus == OrderStatus.LITIGE || actorId == "OWNER_ADMIN") {
            appendAuditEvent(
                actorId = actorId,
                actorLabel = actorLabel,
                actionType = "ORDER_${newStatus.name}",
                targetType = "ORDER",
                targetId = order.id,
                details = disputeReason.ifBlank { "Transition vers ${newStatus.label}" }
            )
        }
    }

    suspend fun sendOrderMessage(
        orderId: String,
        sender: UserEntity,
        body: String
    ): Result<Unit> = runCatching {
        require(body.isNotBlank()) { "Le message ne peut pas être vide." }
        val order = dao.getOrderById(orderId) ?: error("Commande introuvable")
        dao.insertMessage(
            OrderMessageEntity(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                orderId = orderId,
                senderUserId = sender.id,
                senderName = sender.fullName,
                senderRole = if (sender.id == order.sellerUserId) UserRole.SELLER.name else UserRole.CLIENT.name,
                body = body.trim()
            )
        )
        val recipientId = if (sender.id == order.sellerUserId) order.buyerUserId else order.sellerUserId
        val recipientRole = if (sender.id == order.sellerUserId) UserRole.CLIENT.name else UserRole.SELLER.name
        dao.upsertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                targetUserId = recipientId,
                targetRole = recipientRole,
                title = "Nouveau message (${order.id})",
                body = "${sender.firstName} : ${body.trim().take(60)}",
                category = "MESSAGE"
            )
        )
    }

    suspend fun submitReview(
        order: OrderEntity,
        author: UserEntity,
        rating: Int,
        comment: String
    ): Result<Unit> = runCatching {
        require(rating in 1..5) { "Note invalide." }
        require(comment.isNotBlank()) { "Ajoutez un bref commentaire." }
        val review = ReviewEntity(
            id = "rev_${UUID.randomUUID().toString().take(8)}",
            productId = order.productId,
            shopId = order.shopId,
            orderId = order.id,
            authorUserId = author.id,
            authorName = author.fullName,
            rating = rating,
            comment = comment.trim()
        )
        dao.upsertReview(review)
        val product = dao.getProductById(order.productId)
        if (product != null) {
            val newCount = product.reviewCount + 1
            val newAvg = ((product.ratingAvg * product.reviewCount) + rating) / newCount
            dao.upsertProduct(product.copy(ratingAvg = newAvg, reviewCount = newCount))
        }
    }

    // Seller Onboarding & Shop Management
    suspend fun submitSellerApplication(
        user: UserEntity,
        phone: String,
        email: String,
        city: String,
        shopName: String,
        activityDescription: String,
        documentRef: String
    ): Result<Unit> = runCatching {
        require(shopName.isNotBlank() && activityDescription.isNotBlank()) {
            "Nom de boutique et description requis."
        }
        val app = SellerApplicationEntity(
            id = "app_${user.id}",
            userId = user.id,
            fullName = user.fullName,
            phone = phone.trim(),
            email = email.trim(),
            city = city.trim(),
            shopName = shopName.trim(),
            activityDescription = activityDescription.trim(),
            documentRef = documentRef.trim().ifBlank { "CNI-EN-ATTENTE" },
            status = SellerApprovalStatus.EN_ATTENTE.name
        )
        dao.upsertSellerApplication(app)
        dao.upsertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                targetUserId = "ADMIN",
                targetRole = UserRole.ADMIN.name,
                title = "Nouvelle demande vendeur",
                body = "${user.fullName} souhaite ouvrir « $shopName » à $city.",
                category = "ADMIN"
            )
        )
    }

    suspend fun saveShopSettings(shop: ShopEntity): Result<Unit> = runCatching {
        require(shop.name.isNotBlank()) { "Le nom de la boutique est obligatoire." }
        dao.upsertShop(shop)
    }

    suspend fun saveSellerProduct(
        existingId: String?,
        shop: ShopEntity,
        sellerUserId: String,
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
    ): Result<ProductEntity> = runCatching {
        require(shop.isApproved && !shop.isSuspended) {
            "Votre boutique doit être approuvée et active pour publier."
        }
        require(name.isNotBlank()) { "Nom du produit requis." }
        require(priceFcfa > 0) { "Prix invalide." }
        require(totalStock >= 0) { "Stock invalide." }
        val existing = existingId?.let { dao.getProductById(it) }
        val finalPhotos = photoRefs.ifEmpty { listOf("drawable:img_cat_fashion") }
        val product = ProductEntity(
            id = existing?.id ?: "prod_${UUID.randomUUID().toString().take(8)}",
            shopId = shop.id,
            sellerUserId = sellerUserId,
            name = name.trim(),
            category = category.name,
            brand = brand.trim().ifBlank { shop.name },
            priceFcfa = priceFcfa,
            promoPriceFcfa = promoPriceFcfa?.takeIf { it in 1 until priceFcfa },
            description = description.trim(),
            sizeOrSpec = sizeOrSpec.trim().ifBlank { "Standard" },
            color = color.trim().ifBlank { "Multicolore" },
            condition = condition.name,
            city = shop.city,
            totalStock = totalStock,
            reservedStock = existing?.reservedStock ?: 0,
            photoRefs = finalPhotos.joinToString("|"),
            moderationStatus = ModerationStatus.EN_ATTENTE.name,
            popularityScore = existing?.popularityScore ?: 15,
            ratingAvg = existing?.ratingAvg ?: 4.8,
            reviewCount = existing?.reviewCount ?: 0,
            isFeatured = existing?.isFeatured ?: false,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        dao.upsertProduct(product)
        dao.upsertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                targetUserId = "ADMIN",
                targetRole = UserRole.ADMIN.name,
                title = "Produit à modérer",
                body = "${shop.name} a soumis « ${product.name} » pour validation.",
                category = "MODERATION"
            )
        )
        product
    }

    // Admin Control Center Operations (Owner-only)
    suspend fun reviewSellerApplication(
        app: SellerApplicationEntity,
        newStatus: SellerApprovalStatus,
        note: String
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        dao.upsertSellerApplication(
            app.copy(status = newStatus.name, adminNote = note, reviewedAt = now)
        )
        val user = dao.getUserById(app.userId)
        val existingShop = dao.getShopByOwner(app.userId)
        if (newStatus == SellerApprovalStatus.APPROUVE) {
            if (user != null) dao.upsertUser(user.copy(role = UserRole.SELLER.name))
            if (existingShop == null) {
                dao.upsertShop(
                    ShopEntity(
                        id = "shop_${app.userId}",
                        ownerUserId = app.userId,
                        name = app.shopName,
                        description = app.activityDescription,
                        city = app.city,
                        isApproved = true,
                        isSuspended = false
                    )
                )
            } else {
                dao.upsertShop(existingShop.copy(isApproved = true, isSuspended = false))
            }
        } else if (newStatus == SellerApprovalStatus.SUSPENDU && existingShop != null) {
            dao.upsertShop(existingShop.copy(isSuspended = true))
        }

        dao.upsertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                targetUserId = app.userId,
                targetRole = UserRole.SELLER.name,
                title = "Décision boutique : ${newStatus.label}",
                body = note.ifBlank { "Votre demande pour ${app.shopName} est maintenant : ${newStatus.label}." },
                category = "ADMIN"
            )
        )

        appendAuditEvent(
            actorId = "OWNER_ADMIN",
            actorLabel = "Super Admin Propriétaire",
            actionType = "SELLER_${newStatus.name}",
            targetType = "SELLER_APP",
            targetId = app.id,
            details = "${app.shopName} (${app.fullName}) -> ${newStatus.label}. $note"
        )
    }

    suspend fun moderateProduct(
        product: ProductEntity,
        newStatus: ModerationStatus,
        reason: String = ""
    ): Result<Unit> = runCatching {
        dao.upsertProduct(product.copy(moderationStatus = newStatus.name))
        dao.upsertNotification(
            NotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                targetUserId = product.sellerUserId,
                targetRole = UserRole.SELLER.name,
                title = "Modération produit : ${newStatus.label}",
                body = "« ${product.name} » est désormais ${newStatus.label}. ${reason}".trim(),
                category = "MODERATION"
            )
        )
        appendAuditEvent(
            actorId = "OWNER_ADMIN",
            actorLabel = "Super Admin Propriétaire",
            actionType = "PRODUCT_${newStatus.name}",
            targetType = "PRODUCT",
            targetId = product.id,
            details = "${product.name} -> ${newStatus.label}. $reason"
        )
    }

    suspend fun toggleUserSuspension(user: UserEntity): Result<Unit> = runCatching {
        val next = !user.isSuspended
        dao.setUserSuspended(user.id, next)
        appendAuditEvent(
            actorId = "OWNER_ADMIN",
            actorLabel = "Super Admin Propriétaire",
            actionType = if (next) "USER_SUSPENDED" else "USER_REACTIVATED",
            targetType = "USER",
            targetId = user.id,
            details = "${user.fullName} (${user.emailOrPhone})"
        )
    }

    suspend fun updateReservationWindowHours(hours: Int): Result<Unit> = runCatching {
        require(hours in 1..168) { "Durée comprise entre 1h et 168h." }
        val current = dao.getPlatformConfig() ?: PlatformConfigEntity()
        dao.upsertPlatformConfig(current.copy(reservationWindowHours = hours))
        appendAuditEvent(
            actorId = "OWNER_ADMIN",
            actorLabel = "Super Admin Propriétaire",
            actionType = "CONFIG_RESERVATION_WINDOW",
            targetType = "PLATFORM_CONFIG",
            targetId = "1",
            details = "Délai de réservation configuré à ${hours}h."
        )
    }

    suspend fun markNotificationsRead(userId: String, role: String) {
        dao.markNotificationsRead(userId, role)
    }

    suspend fun appendAuditEvent(
        actorId: String,
        actorLabel: String,
        actionType: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        val latest = dao.getLatestAuditLog()
        val prevHash = latest?.entryHash ?: SecurityHelper.GENESIS_HASH
        val ts = System.currentTimeMillis()
        val entryHash = SecurityHelper.computeAuditHash(
            previousHash = prevHash,
            actorId = actorId,
            actionType = actionType,
            targetType = targetType,
            targetId = targetId,
            timestamp = ts,
            details = details
        )
        dao.appendAuditLog(
            AuditLogEntity(
                actorId = actorId,
                actorLabel = actorLabel,
                actionType = actionType,
                targetType = targetType,
                targetId = targetId,
                details = details,
                timestamp = ts,
                previousHash = prevHash,
                entryHash = entryHash
            )
        )
    }

    suspend fun verifyAuditChainIntegrity(): Pair<Boolean, Int> {
        val logs = dao.getAllAuditLogsAsc()
        var expectedPrev = SecurityHelper.GENESIS_HASH
        for (entry in logs) {
            if (entry.previousHash != expectedPrev) return false to logs.size
            val recomputed = SecurityHelper.computeAuditHash(
                previousHash = entry.previousHash,
                actorId = entry.actorId,
                actionType = entry.actionType,
                targetType = entry.targetType,
                targetId = entry.targetId,
                timestamp = entry.timestamp,
                details = entry.details
            )
            if (recomputed != entry.entryHash) return false to logs.size
            expectedPrev = entry.entryHash
        }
        return true to logs.size
    }
}
