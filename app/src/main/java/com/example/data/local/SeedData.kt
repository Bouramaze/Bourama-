package com.example.data.local

import com.example.data.repository.SecurityHelper
import com.example.domain.model.DeliveryMethod
import com.example.domain.model.ModerationStatus
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.ProductCategory
import com.example.domain.model.ProductCondition
import com.example.domain.model.SellerApprovalStatus
import com.example.domain.model.UserRole

object SeedData {
    const val DEFAULT_CLIENT_ID = "user_aminata"
    const val DEFAULT_SELLER_ID = "user_ibrahim"
    const val PENDING_SELLER_ID = "user_mariam"

    suspend fun populateIfEmpty(dao: BenkanDao) {
        if (dao.getPlatformConfig() != null) return

        val now = System.currentTimeMillis()
        dao.upsertPlatformConfig(PlatformConfigEntity(id = 1, reservationWindowHours = 24, commissionPercent = 0))

        // Users
        val users = listOf(
            UserEntity(
                id = DEFAULT_CLIENT_ID,
                firstName = "Aminata",
                lastName = "Traoré",
                emailOrPhone = "+223 76 42 18 90",
                country = "Mali",
                city = "Bamako",
                role = UserRole.CLIENT.name,
                createdAt = now - 86_400_000L * 10
            ),
            UserEntity(
                id = DEFAULT_SELLER_ID,
                firstName = "Ibrahim",
                lastName = "Keïta",
                emailOrPhone = "ibrahim@atelierbamako.ml",
                country = "Mali",
                city = "Bamako",
                role = UserRole.SELLER.name,
                createdAt = now - 86_400_000L * 15
            ),
            UserEntity(
                id = "user_fatoumata",
                firstName = "Fatoumata",
                lastName = "Coulibaly",
                emailOrPhone = "+223 66 89 14 22",
                country = "Mali",
                city = "Ségou",
                role = UserRole.SELLER.name,
                createdAt = now - 86_400_000L * 12
            ),
            UserEntity(
                id = PENDING_SELLER_ID,
                firstName = "Mariam",
                lastName = "Diallo",
                emailOrPhone = "+223 79 11 33 05",
                country = "Mali",
                city = "Sikasso",
                role = UserRole.CLIENT.name,
                createdAt = now - 86_400_000L * 2
            )
        )
        users.forEach { dao.upsertUser(it) }

        // Seller Applications
        dao.upsertSellerApplication(
            SellerApplicationEntity(
                id = "app_ibrahim",
                userId = DEFAULT_SELLER_ID,
                fullName = "Ibrahim Keïta",
                phone = "+223 76 10 20 30",
                email = "ibrahim@atelierbamako.ml",
                city = "Bamako",
                shopName = "Atelier Badalabougou",
                activityDescription = "Prêt-à-porter Bogolan contemporain, chaussures cuir et montres sélectionnées.",
                documentRef = "NINA-ML-2026-8841",
                status = SellerApprovalStatus.APPROUVE.name,
                adminNote = "Identité et boutique vérifiées sur place à Bamako.",
                submittedAt = now - 86_400_000L * 14,
                reviewedAt = now - 86_400_000L * 13
            )
        )
        dao.upsertSellerApplication(
            SellerApplicationEntity(
                id = "app_fatoumata",
                userId = "user_fatoumata",
                fullName = "Fatoumata Coulibaly",
                phone = "+223 66 89 14 22",
                email = "fatou@segouor.ml",
                city = "Ségou",
                shopName = "Ségou Élégance & Bijoux",
                activityDescription = "Bijoux artisanaux filigrane, montres et besoins féminins soignés.",
                documentRef = "RC-SEG-2026-412",
                status = SellerApprovalStatus.APPROUVE.name,
                adminNote = "Vendeuse certifiée Ségou.",
                submittedAt = now - 86_400_000L * 11,
                reviewedAt = now - 86_400_000L * 10
            )
        )
        dao.upsertSellerApplication(
            SellerApplicationEntity(
                id = "app_mariam",
                userId = PENDING_SELLER_ID,
                fullName = "Mariam Diallo",
                phone = "+223 79 11 33 05",
                email = "mariam.diallo@sikasso.ml",
                city = "Sikasso",
                shopName = "Kénédougou Mode",
                activityDescription = "Vente de robes de cérémonie, sandales brodées et accessoires féminins.",
                documentRef = "CNI-ML-2026-9932",
                status = SellerApprovalStatus.EN_ATTENTE.name,
                submittedAt = now - 3_600_000L * 5
            )
        )

        // Shops
        dao.upsertShop(
            ShopEntity(
                id = "shop_badala",
                ownerUserId = DEFAULT_SELLER_ID,
                name = "Atelier Badalabougou",
                description = "Mode malienne moderne, chaussures en cuir véritable et montres de prestige à Bamako.",
                city = "Bamako",
                country = "Mali",
                hours = "08h30 - 20h00",
                salesConditions = "Contrôle qualité à la réception. Échange possible sous 48h si non porté.",
                logoRef = "drawable:img_cat_fashion",
                coverRef = "drawable:img_shop_cover",
                isApproved = true,
                ratingAvg = 4.9,
                reviewCount = 28
            )
        )
        dao.upsertShop(
            ShopEntity(
                id = "shop_segou",
                ownerUserId = "user_fatoumata",
                name = "Ségou Élégance & Bijoux",
                description = "Joaillerie artisanale du fleuve Niger, montres raffinées et essentiels féminins.",
                city = "Ségou",
                country = "Mali",
                hours = "09h00 - 19h00",
                salesConditions = "Paiement en espèces ou Mobile Money après vérification en personne.",
                logoRef = "drawable:img_cat_watches_jewelry",
                coverRef = "drawable:img_hero_bamako",
                isApproved = true,
                ratingAvg = 4.8,
                reviewCount = 19
            )
        )

        // Products across all 5 launch categories
        val products = listOf(
            ProductEntity(
                id = "prod_1",
                shopId = "shop_badala",
                sellerUserId = DEFAULT_SELLER_ID,
                name = "Chemise Bogolan Indigo Royal",
                category = ProductCategory.VETEMENTS.name,
                brand = "Atelier Badalabougou",
                priceFcfa = 22500,
                promoPriceFcfa = 18500,
                description = "Chemise taillée dans un coton tissé main teinté à l'indigo naturel et motifs Bogolan géométriques. Coupe moderne respirante adaptée au climat sahélien.",
                sizeOrSpec = "M, L, XL",
                color = "Indigo & Terre",
                condition = ProductCondition.ARTISANAL.name,
                city = "Bamako",
                totalStock = 6,
                reservedStock = 1,
                photoRefs = "drawable:img_cat_fashion|drawable:img_hero_bamako",
                moderationStatus = ModerationStatus.APPROUVE.name,
                popularityScore = 95,
                ratingAvg = 4.9,
                reviewCount = 14,
                isFeatured = true,
                createdAt = now - 86_400_000L * 4
            ),
            ProductEntity(
                id = "prod_2",
                shopId = "shop_badala",
                sellerUserId = DEFAULT_SELLER_ID,
                name = "Baskets Cuir Sahel Runner",
                category = ProductCategory.CHAUSSURES.name,
                brand = "SahelCraft",
                priceFcfa = 34000,
                promoPriceFcfa = null,
                description = "Baskets basses en cuir souple couleur cognac avec semelle cousue robuste. Finition soignée pour un port quotidien à Bamako.",
                sizeOrSpec = "40, 41, 42, 43, 44",
                color = "Cognac / Blanc",
                condition = ProductCondition.NEUF.name,
                city = "Bamako",
                totalStock = 4,
                reservedStock = 0,
                photoRefs = "drawable:img_cat_fashion|drawable:img_shop_cover",
                moderationStatus = ModerationStatus.APPROUVE.name,
                popularityScore = 92,
                ratingAvg = 4.8,
                reviewCount = 11,
                isFeatured = true,
                createdAt = now - 86_400_000L * 3
            ),
            ProductEntity(
                id = "prod_3",
                shopId = "shop_segou",
                sellerUserId = "user_fatoumata",
                name = "Montre Chronographe Niger Or",
                category = ProductCategory.MONTRES.name,
                brand = "Kora Horlogerie",
                priceFcfa = 48000,
                promoPriceFcfa = 42000,
                description = "Boîtier doré brossé, cadran bleu nuit minimaliste et bracelet en cuir pleine fleur. Étanche 3 ATM, garantie 12 mois.",
                sizeOrSpec = "40mm Quartz Saphir",
                color = "Or & Bleu Nuit",
                condition = ProductCondition.NEUF.name,
                city = "Ségou",
                totalStock = 5,
                reservedStock = 0,
                photoRefs = "drawable:img_cat_watches_jewelry",
                moderationStatus = ModerationStatus.APPROUVE.name,
                popularityScore = 98,
                ratingAvg = 4.9,
                reviewCount = 18,
                isFeatured = true,
                createdAt = now - 86_400_000L * 2
            ),
            ProductEntity(
                id = "prod_4",
                shopId = "shop_segou",
                sellerUserId = "user_fatoumata",
                name = "Bracelet & Bague Filigrane d'Or",
                category = ProductCategory.BIJOUX.name,
                brand = "Orfèvres de Ségou",
                priceFcfa = 29000,
                promoPriceFcfa = null,
                description = "Parure artisanale ciselée à la main selon le savoir-faire traditionnel malien. Finition plaqué or 18K haute tenue.",
                sizeOrSpec = "Ajustable (16-19cm)",
                color = "Or jaune",
                condition = ProductCondition.ARTISANAL.name,
                city = "Ségou",
                totalStock = 3,
                reservedStock = 0,
                photoRefs = "drawable:img_cat_watches_jewelry",
                moderationStatus = ModerationStatus.APPROUVE.name,
                popularityScore = 88,
                ratingAvg = 5.0,
                reviewCount = 9,
                isFeatured = true,
                createdAt = now - 86_400_000L * 5
            ),
            ProductEntity(
                id = "prod_5",
                shopId = "shop_badala",
                sellerUserId = DEFAULT_SELLER_ID,
                name = "Sac Cabas Cuir & Soin Karité",
                category = ProductCategory.BESOINS_FEMININS.name,
                brand = "Djenné Maison",
                priceFcfa = 27500,
                promoPriceFcfa = 24000,
                description = "Ensemble féminin comprenant un sac structuré en cuir brun tanné végétal et une trousse beauté aux essentiels naturels.",
                sizeOrSpec = "Format 32x24cm",
                color = "Chocolat",
                condition = ProductCondition.NEUF.name,
                city = "Bamako",
                totalStock = 2,
                reservedStock = 0,
                photoRefs = "drawable:img_cat_fashion|drawable:img_shop_cover",
                moderationStatus = ModerationStatus.APPROUVE.name,
                popularityScore = 85,
                ratingAvg = 4.7,
                reviewCount = 7,
                isFeatured = false,
                createdAt = now - 3_600_000L * 14
            ),
            ProductEntity(
                id = "prod_6",
                shopId = "shop_badala",
                sellerUserId = DEFAULT_SELLER_ID,
                name = "Robe Bazin Damassé Cérémonie",
                category = ProductCategory.VETEMENTS.name,
                brand = "Atelier Badalabougou",
                priceFcfa = 55000,
                promoPriceFcfa = null,
                description = "Robe bazin riche brodée main avec motif géométrique doré. En attente de vérification finale des photos par l'administration.",
                sizeOrSpec = "S, M, L",
                color = "Émeraude & Or",
                condition = ProductCondition.ARTISANAL.name,
                city = "Bamako",
                totalStock = 3,
                reservedStock = 0,
                photoRefs = "drawable:img_hero_bamako",
                moderationStatus = ModerationStatus.EN_ATTENTE.name,
                popularityScore = 40,
                ratingAvg = 4.8,
                reviewCount = 0,
                isFeatured = false,
                createdAt = now - 3_600_000L * 2
            )
        )
        dao.upsertProducts(products)

        // Seed 1 active 24h Reservation Order for Aminata
        val sampleOrderId = "CMD-2026-1042"
        dao.upsertOrder(
            OrderEntity(
                id = sampleOrderId,
                buyerUserId = DEFAULT_CLIENT_ID,
                buyerName = "Aminata Traoré",
                sellerUserId = DEFAULT_SELLER_ID,
                shopId = "shop_badala",
                shopName = "Atelier Badalabougou",
                productId = "prod_1",
                productName = "Chemise Bogolan Indigo Royal",
                productPhotoRef = "drawable:img_cat_fashion",
                quantity = 1,
                unitPriceFcfa = 18500,
                totalFcfa = 18500,
                status = OrderStatus.EN_ATTENTE.name,
                paymentMethod = PaymentMethod.PAIEMENT_APRES_VERIF.name,
                deliveryMethod = DeliveryMethod.LIVRAISON_VENDEUR.name,
                deliveryAddress = "ACI 2000, Rue 311, Bamako",
                reservationExpiresAt = now + 22 * 3_600_000L,
                createdAt = now - 2 * 3_600_000L,
                updatedAt = now - 2 * 3_600_000L
            )
        )

        // Seed internal order chat messages
        dao.insertMessage(
            OrderMessageEntity(
                id = "msg_1",
                orderId = sampleOrderId,
                senderUserId = DEFAULT_CLIENT_ID,
                senderName = "Aminata Traoré",
                senderRole = UserRole.CLIENT.name,
                body = "Bonjour Ibrahim, je souhaite la taille L s'il vous plaît. Livraison possible vers ACI 2000 aujourd'hui ?",
                createdAt = now - 3_600_000L
            )
        )
        dao.insertMessage(
            OrderMessageEntity(
                id = "msg_2",
                orderId = sampleOrderId,
                senderUserId = DEFAULT_SELLER_ID,
                senderName = "Ibrahim Keïta",
                senderRole = UserRole.SELLER.name,
                body = "Bonjour Aminata ! La taille L est bien disponible et réservée pour vous. Je valide la commande dans un instant.",
                createdAt = now - 1_800_000L
            )
        )

        // Reviews
        dao.upsertReview(
            ReviewEntity(
                id = "rev_1",
                productId = "prod_1",
                shopId = "shop_badala",
                orderId = "CMD-2026-0988",
                authorUserId = DEFAULT_CLIENT_ID,
                authorName = "Aminata Traoré",
                rating = 5,
                comment = "Tissu magnifique et coupe impeccable. J'ai pu vérifier la chemise avant de payer à la livraison.",
                createdAt = now - 86_400_000L * 2
            )
        )

        // Notifications
        dao.upsertNotification(
            NotificationEntity(
                id = "notif_1",
                targetUserId = DEFAULT_CLIENT_ID,
                targetRole = UserRole.CLIENT.name,
                title = "Réservation active (24h)",
                body = "Votre réservation pour Chemise Bogolan Indigo Royal attend la confirmation d'Atelier Badalabougou.",
                category = "RESERVATION",
                createdAt = now - 3_600_000L
            )
        )
        dao.upsertNotification(
            NotificationEntity(
                id = "notif_2",
                targetUserId = DEFAULT_SELLER_ID,
                targetRole = UserRole.SELLER.name,
                title = "Nouvelle réservation reçue",
                body = "Aminata Traoré a réservé 1x Chemise Bogolan Indigo Royal. Répondez sous 24h.",
                category = "COMMANDE",
                createdAt = now - 3_600_000L
            )
        )
        dao.upsertNotification(
            NotificationEntity(
                id = "notif_admin_1",
                targetUserId = "ADMIN",
                targetRole = UserRole.ADMIN.name,
                title = "Nouvelle demande vendeur",
                body = "Mariam Diallo (Kénédougou Mode, Sikasso) demande la validation de sa boutique.",
                category = "MODERATION",
                createdAt = now - 3_600_000L * 5
            )
        )

        // Cryptographic Audit Log (Genesis + Initial Seed Event)
        val ts1 = now - 86_400_000L * 15
        val hash1 = SecurityHelper.computeAuditHash(
            previousHash = SecurityHelper.GENESIS_HASH,
            actorId = "SYSTEM_INIT",
            actionType = "MIGRATION_019_AUDIT_INIT",
            targetType = "PLATFORM",
            targetId = "BENKAN_MALI",
            timestamp = ts1,
            details = "Initialisation du moteur de journalisation cryptographique immuable BƐNKAN."
        )
        dao.appendAuditLog(
            AuditLogEntity(
                actorId = "SYSTEM_INIT",
                actorLabel = "Système BƐNKAN",
                actionType = "MIGRATION_019_AUDIT_INIT",
                targetType = "PLATFORM",
                targetId = "BENKAN_MALI",
                details = "Initialisation du moteur de journalisation cryptographique immuable BƐNKAN.",
                timestamp = ts1,
                previousHash = SecurityHelper.GENESIS_HASH,
                entryHash = hash1
            )
        )

        val ts2 = now - 86_400_000L * 13
        val hash2 = SecurityHelper.computeAuditHash(
            previousHash = hash1,
            actorId = "OWNER_ADMIN",
            actionType = "SELLER_APPROVED",
            targetType = "SELLER_APP",
            targetId = "app_ibrahim",
            timestamp = ts2,
            details = "Validation boutique Atelier Badalabougou (Bamako, Mali)."
        )
        dao.appendAuditLog(
            AuditLogEntity(
                actorId = "OWNER_ADMIN",
                actorLabel = "Super Admin Propriétaire",
                actionType = "SELLER_APPROVED",
                targetType = "SELLER_APP",
                targetId = "app_ibrahim",
                details = "Validation boutique Atelier Badalabougou (Bamako, Mali).",
                timestamp = ts2,
                previousHash = hash1,
                entryHash = hash2
            )
        )
    }
}
