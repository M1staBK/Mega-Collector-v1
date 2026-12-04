package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.data.local.PlayerWalletState

enum class BadgeIconStyle {
    STAR_PACK,
    DEX_CROWN,
    EPIC_GEM,
    MYTHIC_WINGS,
    MISPRINT_SPARK,
    FORGE_ANVIL,
    TRADE_HANDS,
    QUIZ_SCROLL,
    WHEEL_FORTUNE,
    STREAK_FLAME,
    VAULT_CHEST,
    COLLECTOR_TROPHY,
    FESTIVE_GIFT,
    ROSTER_GROUP,
    STYLE_PALETTE,
    ROLE_SHIELD,
    CARD_STACK,
    WORLD_GLOBE,
    SAVINGS_COIN,
    MEDAL,
    LOYALTY_TAG,
    WINTER_TREE
}

data class AchievementBadgeDefinition(
    val id: String,
    val title: String,
    val description: String,
    val targetCount: Int,
    val accentColor: Color,
    val iconStyle: BadgeIconStyle,
    val rewardCoins: Int = 0,
    val rewardDiamonds: Int = 0,
    val rewardFrameId: String? = null,
    val rewardBinderId: String? = null,
    val rewardThemeId: String? = null,
    val rewardSummaryText: String = ""
) {
    val hasReward: Boolean
        get() = rewardCoins > 0 ||
            rewardDiamonds > 0 ||
            rewardFrameId != null ||
            rewardBinderId != null ||
            rewardThemeId != null
}

data class AchievementBadgeUi(
    val definition: AchievementBadgeDefinition,
    val currentProgress: Int,
    val isUnlocked: Boolean,
    val isPinned: Boolean,
    val isClaimed: Boolean = false
) {
    val canClaim: Boolean
        get() = isUnlocked && !isClaimed && definition.hasReward

    val progressFraction: Float
        get() = (currentProgress.toFloat() / definition.targetCount.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
}

object AchievementCatalog {
    const val MAX_PINNED_BADGES = 3

    val ALL: List<AchievementBadgeDefinition> = listOf(
        AchievementBadgeDefinition(
            id = "badge_first_rip",
            title = "First Rip",
            description = "Open your first Booster Pack",
            targetCount = 1,
            accentColor = Color(0xFF38BDF8),
            iconStyle = BadgeIconStyle.STAR_PACK,
            rewardCoins = 75,
            rewardSummaryText = "+75 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge_starter_5",
            title = "Rising Collector",
            description = "Collect 5 unique skins in your Vault",
            targetCount = 5,
            accentColor = Color(0xFF10B981),
            iconStyle = BadgeIconStyle.VAULT_CHEST,
            rewardCoins = 120,
            rewardDiamonds = 4,
            rewardSummaryText = "+120 Coins • +4 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_hero_roster_15",
            title = "Hero Roster",
            description = "Collect skins across 15 different MLBB Heroes",
            targetCount = 15,
            accentColor = Color(0xFFFACC15),
            iconStyle = BadgeIconStyle.COLLECTOR_TROPHY,
            rewardCoins = 150,
            rewardFrameId = "frame_mega_aurum",
            rewardSummaryText = "Mega Yellow Flare Frame + 150 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge_vault_25",
            title = "Vault Architect",
            description = "Collect 25 unique skins",
            targetCount = 25,
            accentColor = Color(0xFFF59E0B),
            iconStyle = BadgeIconStyle.DEX_CROWN,
            rewardDiamonds = 10,
            rewardThemeId = "CELESTIAL_GOLD",
            rewardSummaryText = "Celestial Aurum Theme + 10 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_vault_50",
            title = "Dex Pathfinder",
            description = "Collect 50 unique skins",
            targetCount = 50,
            accentColor = Color(0xFF10B981),
            iconStyle = BadgeIconStyle.VAULT_CHEST,
            rewardDiamonds = 15,
            rewardFrameId = "frame_mythic_lattice",
            rewardSummaryText = "Mythic Starlight Frame + 15 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_dex_master",
            title = "Dex Sovereign",
            description = "Collect 150 unique skins",
            targetCount = 150,
            accentColor = Color(0xFFF59E0B),
            iconStyle = BadgeIconStyle.DEX_CROWN,
            rewardDiamonds = 30,
            rewardBinderId = "binder_world_archive",
            rewardSummaryText = "Dex Sovereign Binder + 30 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_epic_hunter",
            title = "Epic Seeker",
            description = "Pull an Epic+ rarity card",
            targetCount = 1,
            accentColor = Color(0xFF8B5CF6),
            iconStyle = BadgeIconStyle.EPIC_GEM,
            rewardCoins = 100,
            rewardSummaryText = "+100 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge_mythic_owner",
            title = "Mythic Royalty",
            description = "Own a Collector or Legend skin",
            targetCount = 1,
            accentColor = Color(0xFFE54D67),
            iconStyle = BadgeIconStyle.MYTHIC_WINGS,
            rewardDiamonds = 12,
            rewardThemeId = "MYTHIC_PRISM",
            rewardSummaryText = "Mythic Prism Theme + 12 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_holo_collector",
            title = "Holo Specialist",
            description = "Collect 1 Holographic Collector+ card",
            targetCount = 1,
            accentColor = Color(0xFF06B6D4),
            iconStyle = BadgeIconStyle.MISPRINT_SPARK,
            rewardBinderId = "binder_void_prism",
            rewardDiamonds = 8,
            rewardSummaryText = "Holo Prism Album + 8 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_legend_conqueror",
            title = "Legend Conqueror",
            description = "Collect a Legend tier skin",
            targetCount = 1,
            accentColor = Color(0xFFDC2626),
            iconStyle = BadgeIconStyle.DEX_CROWN,
            rewardFrameId = "frame_world_sovereign",
            rewardDiamonds = 25,
            rewardSummaryText = "World Collector Crown Frame + 25 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_pack_maniac",
            title = "Pack Ripper",
            description = "Open 25 Booster Packs",
            targetCount = 25,
            accentColor = Color(0xFF818CF8),
            iconStyle = BadgeIconStyle.COLLECTOR_TROPHY,
            rewardCoins = 250,
            rewardDiamonds = 6,
            rewardSummaryText = "+250 Coins • +6 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_anomaly_1of1",
            title = "1/1 Anomaly",
            description = "Discover a 1-of-1 Misprint card",
            targetCount = 1,
            accentColor = Color(0xFFC084FC),
            iconStyle = BadgeIconStyle.MISPRINT_SPARK,
            rewardDiamonds = 35,
            rewardCoins = 500,
            rewardSummaryText = "+500 Coins • +35 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_forge_smith",
            title = "Master Forger",
            description = "Recycle 15 cards in the Forge",
            targetCount = 15,
            accentColor = Color(0xFFD97706),
            iconStyle = BadgeIconStyle.FORGE_ANVIL,
            rewardCoins = 180,
            rewardSummaryText = "+180 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge_bazaar_broker",
            title = "Bazaar Broker",
            description = "Complete 3 Collector Trades",
            targetCount = 3,
            accentColor = Color(0xFF0EA5E9),
            iconStyle = BadgeIconStyle.TRADE_HANDS,
            rewardDiamonds = 10,
            rewardSummaryText = "+10 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_trivia_ace",
            title = "Lore Scholar",
            description = "Complete 2 Hourly Quizzes",
            targetCount = 2,
            accentColor = Color(0xFF6366F1),
            iconStyle = BadgeIconStyle.QUIZ_SCROLL,
            rewardDiamonds = 8,
            rewardSummaryText = "+8 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_streak_3",
            title = "Dedicated Fan",
            description = "Reach a 3-day Daily Streak",
            targetCount = 3,
            accentColor = Color(0xFFEF4444),
            iconStyle = BadgeIconStyle.STREAK_FLAME,
            rewardCoins = 150,
            rewardDiamonds = 5,
            rewardSummaryText = "+150 Coins • +5 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_pack_10",
            title = "Pack Apprentice",
            description = "Open 10 Booster Packs",
            targetCount = 10,
            accentColor = Color(0xFF38BDF8),
            iconStyle = BadgeIconStyle.STAR_PACK,
            rewardCoins = 120,
            rewardSummaryText = "+120 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge2_pack_50",
            title = "Pack Veteran",
            description = "Open 50 Booster Packs",
            targetCount = 50,
            accentColor = Color(0xFF0EA5E9),
            iconStyle = BadgeIconStyle.STAR_PACK,
            rewardCoins = 400,
            rewardDiamonds = 8,
            rewardSummaryText = "+400 Coins • +8 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_pack_100",
            title = "Pack Legend",
            description = "Open 100 Booster Packs",
            targetCount = 100,
            accentColor = Color(0xFF6366F1),
            iconStyle = BadgeIconStyle.MEDAL,
            rewardCoins = 800,
            rewardDiamonds = 20,
            rewardSummaryText = "+800 Coins • +20 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_pack_250",
            title = "Pack Overlord",
            description = "Open 250 Booster Packs",
            targetCount = 250,
            accentColor = Color(0xFFA855F7),
            iconStyle = BadgeIconStyle.MEDAL,
            rewardCoins = 1500,
            rewardDiamonds = 40,
            rewardSummaryText = "+1500 Coins • +40 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_vault_10",
            title = "Pocket Collector",
            description = "Collect 10 unique skins",
            targetCount = 10,
            accentColor = Color(0xFF22C55E),
            iconStyle = BadgeIconStyle.VAULT_CHEST,
            rewardCoins = 100,
            rewardSummaryText = "+100 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge2_vault_75",
            title = "Vault Keeper",
            description = "Collect 75 unique skins",
            targetCount = 75,
            accentColor = Color(0xFF14B8A6),
            iconStyle = BadgeIconStyle.VAULT_CHEST,
            rewardDiamonds = 12,
            rewardSummaryText = "+12 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_vault_100",
            title = "Century Club",
            description = "Collect 100 unique skins",
            targetCount = 100,
            accentColor = Color(0xFF0D9488),
            iconStyle = BadgeIconStyle.DEX_CROWN,
            rewardCoins = 300,
            rewardDiamonds = 18,
            rewardSummaryText = "+300 Coins • +18 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_vault_250",
            title = "Dex Titan",
            description = "Collect 250 unique skins",
            targetCount = 250,
            accentColor = Color(0xFFF59E0B),
            iconStyle = BadgeIconStyle.DEX_CROWN,
            rewardDiamonds = 40,
            rewardSummaryText = "+40 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_vault_400",
            title = "Dex Deity",
            description = "Collect 400 unique skins",
            targetCount = 400,
            accentColor = Color(0xFFEAB308),
            iconStyle = BadgeIconStyle.DEX_CROWN,
            rewardDiamonds = 60,
            rewardSummaryText = "+60 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_roster_30",
            title = "Roster Captain",
            description = "Own skins from 30 different heroes",
            targetCount = 30,
            accentColor = Color(0xFF3B82F6),
            iconStyle = BadgeIconStyle.ROSTER_GROUP,
            rewardDiamonds = 12,
            rewardSummaryText = "+12 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_roster_60",
            title = "Roster Commander",
            description = "Own skins from 60 different heroes",
            targetCount = 60,
            accentColor = Color(0xFF2563EB),
            iconStyle = BadgeIconStyle.ROSTER_GROUP,
            rewardDiamonds = 25,
            rewardSummaryText = "+25 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_epic_10",
            title = "Epic Hoarder",
            description = "Own 10 Epic or higher cards",
            targetCount = 10,
            accentColor = Color(0xFFA855F7),
            iconStyle = BadgeIconStyle.EPIC_GEM,
            rewardDiamonds = 10,
            rewardSummaryText = "+10 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_epic_30",
            title = "Epic Tycoon",
            description = "Own 30 Epic or higher cards",
            targetCount = 30,
            accentColor = Color(0xFF9333EA),
            iconStyle = BadgeIconStyle.EPIC_GEM,
            rewardDiamonds = 20,
            rewardSummaryText = "+20 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_collector_3",
            title = "Collector's Eye",
            description = "Own 3 Collector or Legend cards",
            targetCount = 3,
            accentColor = Color(0xFFF97316),
            iconStyle = BadgeIconStyle.MYTHIC_WINGS,
            rewardDiamonds = 15,
            rewardSummaryText = "+15 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_legend_3",
            title = "Legend Triple",
            description = "Own 3 Legend cards",
            targetCount = 3,
            accentColor = Color(0xFFEF4444),
            iconStyle = BadgeIconStyle.COLLECTOR_TROPHY,
            rewardDiamonds = 30,
            rewardSummaryText = "+30 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_spectrum",
            title = "Full Spectrum",
            description = "Own at least one card of every rarity",
            targetCount = 7,
            accentColor = Color(0xFFEC4899),
            iconStyle = BadgeIconStyle.LOYALTY_TAG,
            rewardCoins = 300,
            rewardDiamonds = 25,
            rewardSummaryText = "+300 Coins • +25 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_holo_5",
            title = "Holo Hoarder",
            description = "Own 5 Holographic cards",
            targetCount = 5,
            accentColor = Color(0xFF06B6D4),
            iconStyle = BadgeIconStyle.MYTHIC_WINGS,
            rewardDiamonds = 20,
            rewardSummaryText = "+20 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_misprint_3",
            title = "Anomaly Hunter",
            description = "Own 3 Misprint cards",
            targetCount = 3,
            accentColor = Color(0xFFF43F5E),
            iconStyle = BadgeIconStyle.MISPRINT_SPARK,
            rewardDiamonds = 40,
            rewardSummaryText = "+40 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_roles_6",
            title = "Every Role",
            description = "Own cards from all 6 roles",
            targetCount = 6,
            accentColor = Color(0xFF64748B),
            iconStyle = BadgeIconStyle.ROLE_SHIELD,
            rewardDiamonds = 15,
            rewardSummaryText = "+15 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_cards_100",
            title = "Card Hoarder",
            description = "Hold 100 cards in total",
            targetCount = 100,
            accentColor = Color(0xFF84CC16),
            iconStyle = BadgeIconStyle.CARD_STACK,
            rewardCoins = 300,
            rewardSummaryText = "+300 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge2_forge_50",
            title = "Forge Titan",
            description = "Recycle 50 cards in the Forge",
            targetCount = 50,
            accentColor = Color(0xFFF97316),
            iconStyle = BadgeIconStyle.FORGE_ANVIL,
            rewardCoins = 500,
            rewardDiamonds = 8,
            rewardSummaryText = "+500 Coins • +8 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_forge_150",
            title = "Forge God",
            description = "Recycle 150 cards in the Forge",
            targetCount = 150,
            accentColor = Color(0xFFEA580C),
            iconStyle = BadgeIconStyle.FORGE_ANVIL,
            rewardDiamonds = 20,
            rewardSummaryText = "+20 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_trade_10",
            title = "Market Mover",
            description = "Complete 10 trades",
            targetCount = 10,
            accentColor = Color(0xFF10B981),
            iconStyle = BadgeIconStyle.TRADE_HANDS,
            rewardDiamonds = 15,
            rewardSummaryText = "+15 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_trade_25",
            title = "Trade Tycoon",
            description = "Complete 25 trades",
            targetCount = 25,
            accentColor = Color(0xFF059669),
            iconStyle = BadgeIconStyle.TRADE_HANDS,
            rewardDiamonds = 30,
            rewardSummaryText = "+30 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_quiz_10",
            title = "Lore Keeper",
            description = "Finish 10 quizzes",
            targetCount = 10,
            accentColor = Color(0xFF8B5CF6),
            iconStyle = BadgeIconStyle.QUIZ_SCROLL,
            rewardDiamonds = 10,
            rewardSummaryText = "+10 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_quiz_30",
            title = "Lore Master",
            description = "Finish 30 quizzes",
            targetCount = 30,
            accentColor = Color(0xFF7C3AED),
            iconStyle = BadgeIconStyle.QUIZ_SCROLL,
            rewardDiamonds = 25,
            rewardSummaryText = "+25 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge_lucky_wheel",
            title = "Lucky Spinner",
            description = "Spin the Prize Wheel 5 times",
            targetCount = 5,
            accentColor = Color(0xFFF59E0B),
            iconStyle = BadgeIconStyle.WHEEL_FORTUNE,
            rewardCoins = 100,
            rewardSummaryText = "+100 Coins"
        ),
        AchievementBadgeDefinition(
            id = "badge2_wheel_25",
            title = "Wheel Whisperer",
            description = "Spin the Prize Wheel 25 times",
            targetCount = 25,
            accentColor = Color(0xFFD97706),
            iconStyle = BadgeIconStyle.WHEEL_FORTUNE,
            rewardDiamonds = 10,
            rewardSummaryText = "+10 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_wheel_100",
            title = "Fortune's Favorite",
            description = "Spin the Prize Wheel 100 times",
            targetCount = 100,
            accentColor = Color(0xFFB45309),
            iconStyle = BadgeIconStyle.WHEEL_FORTUNE,
            rewardDiamonds = 30,
            rewardSummaryText = "+30 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_streak_7",
            title = "Weekly Warrior",
            description = "Reach a 7-day login streak",
            targetCount = 7,
            accentColor = Color(0xFFF97316),
            iconStyle = BadgeIconStyle.STREAK_FLAME,
            rewardCoins = 300,
            rewardDiamonds = 8,
            rewardSummaryText = "+300 Coins • +8 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_streak_14",
            title = "Fortnight Fan",
            description = "Reach a 14-day login streak",
            targetCount = 14,
            accentColor = Color(0xFFEA580C),
            iconStyle = BadgeIconStyle.STREAK_FLAME,
            rewardDiamonds = 15,
            rewardSummaryText = "+15 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_streak_30",
            title = "Monthly Master",
            description = "Reach a 30-day login streak",
            targetCount = 30,
            accentColor = Color(0xFFDC2626),
            iconStyle = BadgeIconStyle.STREAK_FLAME,
            rewardDiamonds = 40,
            rewardThemeId = "BIHU_MUGA",
            rewardSummaryText = "+40 Diamonds • Bihu Muga theme"
        ),
        AchievementBadgeDefinition(
            id = "badge2_stylist_5",
            title = "Stylist",
            description = "Own 5 profile frames",
            targetCount = 5,
            accentColor = Color(0xFFEC4899),
            iconStyle = BadgeIconStyle.STYLE_PALETTE,
            rewardDiamonds = 8,
            rewardSummaryText = "+8 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_stylist_10",
            title = "Fashion Icon",
            description = "Own 10 profile frames",
            targetCount = 10,
            accentColor = Color(0xFFDB2777),
            iconStyle = BadgeIconStyle.STYLE_PALETTE,
            rewardDiamonds = 20,
            rewardSummaryText = "+20 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_binders_4",
            title = "Bookworm",
            description = "Own 4 binder designs",
            targetCount = 4,
            accentColor = Color(0xFF0EA5E9),
            iconStyle = BadgeIconStyle.WORLD_GLOBE,
            rewardDiamonds = 8,
            rewardSummaryText = "+8 Diamonds"
        ),
        AchievementBadgeDefinition(
            id = "badge2_festive_3",
            title = "Festive Collector",
            description = "Own 3 holiday frames or binders",
            targetCount = 3,
            accentColor = Color(0xFFF43F5E),
            iconStyle = BadgeIconStyle.FESTIVE_GIFT,
            rewardCoins = 200,
            rewardDiamonds = 10,
            rewardFrameId = "frame_h_festive_master",
            rewardSummaryText = "+200 Coins • +10 Diamonds • Festive Grand Master frame"
        ),
        AchievementBadgeDefinition(
            id = "badge2_festive_10",
            title = "Holiday Hoarder",
            description = "Own 10 holiday frames or binders",
            targetCount = 10,
            accentColor = Color(0xFFF59E0B),
            iconStyle = BadgeIconStyle.WINTER_TREE,
            rewardDiamonds = 30,
            rewardBinderId = "binder_h_almanac",
            rewardSummaryText = "+30 Diamonds • Festival Almanac binder"
        )

    )

    fun byId(id: String): AchievementBadgeDefinition? = ALL.firstOrNull { it.id == id }

    fun evaluate(
        wallet: PlayerWalletState,
        ownedCards: List<OwnedCard>
    ): List<AchievementBadgeUi> {
        val uniqueSkins = ownedCards.map { it.catalogId }.distinct().size
        val uniqueHeroes = ownedCards.map { it.heroName.lowercase() }.distinct().size
        val epicPlusCount = ownedCards.count { it.rarity.tierRank >= SkinRarity.EPIC.tierRank }
        val mythicCount = ownedCards.count { it.rarity.tierRank >= SkinRarity.COLLECTOR.tierRank }
        val holoCount = ownedCards.count { it.isHolographicEdition }
        val legendCount = ownedCards.count { it.rarity == SkinRarity.LEGEND }
        val misprintCount = ownedCards.count { it.isMisprint }
        val totalCards = ownedCards.size
        val rarityVariety = ownedCards.map { it.rarity }.distinct().size
        val knownRoles = setOf("tank", "fighter", "assassin", "mage", "marksman", "support")
        val roleVariety = ownedCards
            .flatMap { card -> card.role.lowercase().split('/', ',', '&', ' ').map { it.trim() } }
            .filter { it in knownRoles }
            .distinct()
            .size
        val framesOwned = wallet.unlockedFrameIds.size
        val bindersOwned = wallet.unlockedBinderIds.size
        val holidayCosmetics = wallet.unlockedFrameIds.count { it.startsWith("frame_h_") } +
            wallet.unlockedBinderIds.count { it.startsWith("binder_h_") }

        return ALL.map { def ->
            val progress = when (def.id) {
                "badge_first_rip", "badge_pack_maniac" -> wallet.totalPacksOpened
                "badge_starter_5", "badge_vault_25", "badge_vault_50", "badge_dex_master" -> uniqueSkins
                "badge_hero_roster_15" -> uniqueHeroes
                "badge_epic_hunter" -> epicPlusCount
                "badge_mythic_owner" -> mythicCount
                "badge_holo_collector" -> holoCount
                "badge_legend_conqueror" -> legendCount
                "badge_anomaly_1of1" -> misprintCount
                "badge_forge_smith" -> wallet.totalCardsRecycledLifetime
                "badge_bazaar_broker" -> maxOf(wallet.totalTradesCompleted, wallet.communityTradesDone)
                "badge_trivia_ace" -> wallet.totalQuizzesCompleted
                "badge_lucky_wheel" -> wallet.totalWheelSpins
                "badge_streak_3", "badge2_streak_7", "badge2_streak_14", "badge2_streak_30" -> wallet.dailyStreakCount
                "badge2_pack_10", "badge2_pack_50", "badge2_pack_100", "badge2_pack_250" -> wallet.totalPacksOpened
                "badge2_vault_10", "badge2_vault_75", "badge2_vault_100", "badge2_vault_250", "badge2_vault_400" -> uniqueSkins
                "badge2_roster_30", "badge2_roster_60" -> uniqueHeroes
                "badge2_epic_10", "badge2_epic_30" -> epicPlusCount
                "badge2_collector_3" -> mythicCount
                "badge2_legend_3" -> legendCount
                "badge2_spectrum" -> rarityVariety
                "badge2_holo_5" -> holoCount
                "badge2_misprint_3" -> misprintCount
                "badge2_roles_6" -> roleVariety
                "badge2_cards_100" -> totalCards
                "badge2_forge_50", "badge2_forge_150" -> wallet.totalCardsRecycledLifetime
                "badge2_trade_10", "badge2_trade_25" -> maxOf(wallet.totalTradesCompleted, wallet.communityTradesDone)
                "badge2_quiz_10", "badge2_quiz_30" -> wallet.totalQuizzesCompleted
                "badge2_wheel_25", "badge2_wheel_100" -> wallet.totalWheelSpins
                "badge2_stylist_5", "badge2_stylist_10" -> framesOwned
                "badge2_binders_4" -> bindersOwned
                "badge2_festive_3", "badge2_festive_10" -> holidayCosmetics
                else -> 0
            }
            val unlocked = progress >= def.targetCount
            AchievementBadgeUi(
                definition = def,
                currentProgress = progress,
                isUnlocked = unlocked,
                isPinned = unlocked && def.id in wallet.pinnedBadgeIds,
                isClaimed = def.id in wallet.claimedAchievementIds
            )
        }
    }
}
