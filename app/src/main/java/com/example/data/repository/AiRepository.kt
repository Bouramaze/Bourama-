package com.example.data.repository

import com.example.data.local.ProductEntity
import com.example.domain.model.ProductCategory
import kotlinx.coroutines.delay

data class AiListingSuggestion(
    val improvedDescription: String,
    val promoTip: String,
    val suggestedTags: List<String>,
    val isSampleMode: Boolean = true
)

data class AiVisualSearchResult(
    val summary: String,
    val matchedProducts: List<ProductEntity>,
    val isSampleMode: Boolean = true
)

data class AiInsightsResult(
    val headline: String,
    val bullets: List<String>,
    val isSampleMode: Boolean = true
)

interface AiRepository {
    suspend fun generateProductListingSuggestion(
        name: String,
        category: ProductCategory,
        rawNotes: String
    ): AiListingSuggestion

    suspend fun analyzeShopInsights(
        shopName: String,
        productCount: Int,
        completedOrders: Int,
        lowStockCount: Int
    ): AiInsightsResult

    suspend fun visualSearchMatch(
        imageUri: String?,
        availableProducts: List<ProductEntity>
    ): AiVisualSearchResult

    suspend fun analyzeAdminAnomalies(
        pendingSellers: Int,
        pendingProducts: Int,
        disputesCount: Int,
        expiredReservations: Int
    ): AiInsightsResult
}

/**
 * Sample placeholder AI implementation used when Firebase AI Logic is not enabled.
 * All outputs are clearly labeled as sample previews with an in-app notice.
 */
class SampleAiRepository : AiRepository {
    override suspend fun generateProductListingSuggestion(
        name: String,
        category: ProductCategory,
        rawNotes: String
    ): AiListingSuggestion {
        delay(350)
        val cleanName = name.ifBlank { "Article BƐNKAN" }
        val notesHint = if (rawNotes.isNotBlank()) " Points clés : $rawNotes." else ""
        return AiListingSuggestion(
            improvedDescription = "[Exemple IA] Découvrez $cleanName dans la catégorie ${category.label}. Finition soignée et authenticité contrôlée, disponible avec vérification en main propre avant règlement à la réception.$notesHint",
            promoTip = "[Exemple IA] Proposez une offre de lancement -10% pendant 48h et mettez en avant la disponibilité immédiate à Bamako.",
            suggestedTags = listOf(category.label, "Mali", "Qualité vérifiée", "Paiement à la réception")
        )
    }

    override suspend fun analyzeShopInsights(
        shopName: String,
        productCount: Int,
        completedOrders: Int,
        lowStockCount: Int
    ): AiInsightsResult {
        delay(300)
        return AiInsightsResult(
            headline = "[Exemple IA] Synthèse commerciale — $shopName",
            bullets = listOf(
                "Catalogue actif : $productCount article(s) suivis avec $completedOrders vente(s) finalisée(s).",
                if (lowStockCount > 0) "$lowStockCount produit(s) ont un stock critique (< 3 unités) : pensez à réapprovisionner." else "Vos niveaux de stock sont sains sur l'ensemble de la boutique.",
                "Astuce confiance : répondez aux réservations 24h sous 2 heures pour maximiser votre taux d'acceptation."
            )
        )
    }

    override suspend fun visualSearchMatch(
        imageUri: String?,
        availableProducts: List<ProductEntity>
    ): AiVisualSearchResult {
        delay(450)
        val ranked = availableProducts
            .sortedByDescending { it.popularityScore }
            .take(3)
        return AiVisualSearchResult(
            summary = "[Exemple IA] Correspondances visuelles d'aperçu sélectionnées parmi le catalogue BƐNKAN (${ranked.size} articles suggérés).",
            matchedProducts = ranked
        )
    }

    override suspend fun analyzeAdminAnomalies(
        pendingSellers: Int,
        pendingProducts: Int,
        disputesCount: Int,
        expiredReservations: Int
    ): AiInsightsResult {
        delay(300)
        return AiInsightsResult(
            headline = "[Exemple IA] Veille de modération & sécurité",
            bullets = listOf(
                "$pendingSellers demande(s) vendeur et $pendingProducts produit(s) attendent votre décision administrative.",
                if (disputesCount > 0) "Priorité haute : $disputesCount litige(s) ouvert(s) nécessitent un arbitrage humain." else "Aucun litige critique ouvert actuellement.",
                "$expiredReservations réservation(s) expirée(s) enregistrée(s) : le déblocage automatique de stock protège la disponibilité."
            )
        )
    }
}
