package com.example.domain.model

enum class AppTab(val label: String) {
    HOME("Accueil"),
    EXPLORE("Explorer"),
    ORDERS("Commandes"),
    SELLER("Vendeur"),
    ACCOUNT("Compte")
}

enum class ProductCategory(val label: String, val filterSpecLabel: String) {
    VETEMENTS("Vêtements", "Taille"),
    CHAUSSURES("Chaussures", "Pointure"),
    MONTRES("Montres", "Mouvement / Boîtier"),
    BIJOUX("Bijoux", "Matière / Taille"),
    BESOINS_FEMININS("Besoins féminins", "Type / Format")
}

enum class ProductCondition(val label: String) {
    NEUF("Neuf"),
    ARTISANAL("Fait main / Artisanal"),
    TRES_BON_ETAT("Très bon état")
}

enum class ModerationStatus(val label: String) {
    EN_ATTENTE("En attente"),
    APPROUVE("Approuvé"),
    REFUSE("Refusé"),
    SUSPENDU("Suspendu")
}

enum class SellerApprovalStatus(val label: String) {
    AUCUNE("Aucune demande"),
    EN_ATTENTE("En attente de validation"),
    APPROUVE("Vendeur approuvé"),
    REFUSE("Demande refusée"),
    SUSPENDU("Boutique suspendue")
}

enum class OrderStatus(val label: String) {
    EN_ATTENTE("En attente"),
    ACCEPTEE("Acceptée"),
    REFUSEE("Refusée"),
    EXPIREE("Expirée"),
    EN_PREPARATION("En préparation"),
    PRETE("Prête"),
    EN_LIVRAISON("En livraison"),
    LIVREE("Livrée"),
    ANNULEE("Annulée"),
    LITIGE("Litige")
}

enum class PaymentMethod(val label: String, val subtitle: String) {
    ESPECES_RECEPTION("Espèces à la réception", "Payez après remise en main propre"),
    PAIEMENT_APRES_VERIF("Paiement après vérification", "Contrôlez l'article avant de régler"),
    MOBILE_MONEY("Orange Money / Moov Money", "Règlement mobile sécurisé à la livraison")
}

enum class DeliveryMethod(val label: String) {
    RETRAIT_BOUTIQUE("Retrait chez le vendeur"),
    LIVRAISON_VENDEUR("Livraison par le vendeur"),
    PARTENAIRE_BENKAN("Livraison partenaire BƐNKAN")
}

enum class SortOption(val label: String) {
    POPULAR("Plus populaires"),
    NEWEST("Nouveautés"),
    PRICE_ASC("Moins cher"),
    PRICE_DESC("Plus cher"),
    TOP_RATED("Mieux notés")
}

enum class UserRole(val label: String) {
    CLIENT("Client"),
    SELLER("Vendeur"),
    ADMIN("Administrateur")
}
