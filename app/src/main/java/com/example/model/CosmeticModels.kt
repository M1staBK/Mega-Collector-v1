package com.example.model

import androidx.compose.ui.graphics.Color

enum class ProfileFrameStyle {
    CLASSIC_RING,
    ROYAL_CROWN,
    OBSIDIAN_LIGHTNING,
    EXALTED_FLAME,
    MEGA_AURUM,
    CYBER_PRISM,
    WORLD_SOVEREIGN,
    MYTHIC_LATTICE
}

data class ProfileFrameItem(
    val id: String,
    val name: String,
    val description: String,
    val style: ProfileFrameStyle,
    val diamondCost: Int = 0,
    val achievementUnlockHint: String? = null,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    /** Optional holiday sticker (an emoji) drawn on the frame. */
    val emblem: String? = null
) {
    val isAchievementExclusive: Boolean get() = achievementUnlockHint != null
    val isFreeDefault: Boolean get() = diamondCost == 0 && !isAchievementExclusive
}

enum class BinderStyle {
    STUDIO_FROST,
    OBSIDIAN_PACK_EDITION,
    AURUM_GOLD,
    CRIMSON_VELVET,
    EMERALD_LEATHER,
    VOID_PRISM,
    WORLD_ARCHIVE
}

data class CardBinderDesign(
    val id: String,
    val name: String,
    val description: String,
    val style: BinderStyle,
    val diamondCost: Int = 0,
    val achievementUnlockHint: String? = null,
    val coverPrimary: Color,
    val coverSecondary: Color,
    val spineColor: Color,
    val trimGold: Color,
    val ringColor: Color,
    /** Optional holiday sticker (an emoji) drawn on the cover. */
    val emblem: String? = null
) {
    val isAchievementExclusive: Boolean get() = achievementUnlockHint != null
    val isFreeDefault: Boolean get() = diamondCost == 0 && !isAchievementExclusive
}

object CosmeticCatalog {
    const val DEFAULT_FRAME_ID = "frame_default"
    const val DEFAULT_BINDER_ID = "binder_default"

    val FRAMES: List<ProfileFrameItem> = listOf(
        ProfileFrameItem(
            id = DEFAULT_FRAME_ID,
            name = "Classic Crest",
            description = "Clean studio bezel matched to your active theme accent.",
            style = ProfileFrameStyle.CLASSIC_RING,
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF2557EB),
            glowColor = Color(0xFF93C5FD)
        ),
        ProfileFrameItem(
            id = "frame_royal_crown",
            name = "Gold Sovereign",
            description = "Brushed 24K arena filigree with corner crown crests.",
            style = ProfileFrameStyle.ROYAL_CROWN,
            diamondCost = 14,
            primaryColor = Color(0xFFFACC15),
            secondaryColor = Color(0xFFB45309),
            glowColor = Color(0xFFFEF08A)
        ),
        ProfileFrameItem(
            id = "frame_obsidian_bolt",
            name = "Pack Noir Lightning",
            description = "Obsidian forged bezel crackling with purple & gold shine.",
            style = ProfileFrameStyle.OBSIDIAN_LIGHTNING,
            diamondCost = 22,
            primaryColor = Color(0xFF9333EA),
            secondaryColor = Color(0xFF09070F),
            glowColor = Color(0xFFFACC15)
        ),
        ProfileFrameItem(
            id = "frame_exalted_rose",
            name = "Exalted Rose Wing",
            description = "Radiant rose-magenta wings inspired by Exalted Collector.",
            style = ProfileFrameStyle.EXALTED_FLAME,
            diamondCost = 18,
            primaryColor = Color(0xFFEC4899),
            secondaryColor = Color(0xFF9D174D),
            glowColor = Color(0xFFFBCFE8)
        ),
        ProfileFrameItem(
            id = "frame_cyber_prism",
            name = "Holo Prism Halo",
            description = "Refractive cyan-violet prism ring for Holo collectors.",
            style = ProfileFrameStyle.CYBER_PRISM,
            diamondCost = 28,
            primaryColor = Color(0xFF06B6D4),
            secondaryColor = Color(0xFF7C3AED),
            glowColor = Color(0xFFA5F3FC)
        ),
        ProfileFrameItem(
            id = "frame_mega_aurum",
            name = "Mega Yellow Flare",
            description = "Blazing Mega Collector gold-yellow starburst border.",
            style = ProfileFrameStyle.MEGA_AURUM,
            achievementUnlockHint = "Unlock via Hero Roster (15 Unique Heroes) achievement",
            primaryColor = Color(0xFFFACC15),
            secondaryColor = Color(0xFFEAB308),
            glowColor = Color(0xFFFFFBEB)
        ),
        ProfileFrameItem(
            id = "frame_mythic_lattice",
            name = "Mythic Starlight",
            description = "Geometric celestial diamond lattice border.",
            style = ProfileFrameStyle.MYTHIC_LATTICE,
            achievementUnlockHint = "Unlock via Dex Pathfinder (50 Unique Skins) achievement",
            primaryColor = Color(0xFFA855F7),
            secondaryColor = Color(0xFF38BDF8),
            glowColor = Color(0xFFFDE68A)
        ),
        ProfileFrameItem(
            id = "frame_world_sovereign",
            name = "World Collector Crown",
            description = "Crimson and molten gold insignia reserved for elite vaults.",
            style = ProfileFrameStyle.WORLD_SOVEREIGN,
            achievementUnlockHint = "Unlock via Legend Conqueror achievement",
            primaryColor = Color(0xFFDC2626),
            secondaryColor = Color(0xFFF59E0B),
            glowColor = Color(0xFFFEF08A)
        ),
        ProfileFrameItem(
            id = "frame_azure_halo",
            name = "Azure Halo",
            description = "Cool sky-blue ring with a soft white glow.",
            style = ProfileFrameStyle.CLASSIC_RING,
            diamondCost = 10,
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF1D4ED8),
            glowColor = Color(0xFFE0F2FE)
        ),
        ProfileFrameItem(
            id = "frame_rose_crest",
            name = "Rose Gold Crest",
            description = "Polished rose-gold filigree with corner crowns.",
            style = ProfileFrameStyle.ROYAL_CROWN,
            diamondCost = 16,
            primaryColor = Color(0xFFFB7185),
            secondaryColor = Color(0xFF9F1239),
            glowColor = Color(0xFFFFE4E6)
        ),
        ProfileFrameItem(
            id = "frame_emerald_flame",
            name = "Emerald Flame",
            description = "Living green flame wings around your portrait.",
            style = ProfileFrameStyle.EXALTED_FLAME,
            diamondCost = 18,
            primaryColor = Color(0xFF34D399),
            secondaryColor = Color(0xFF047857),
            glowColor = Color(0xFFD1FAE5)
        ),
        ProfileFrameItem(
            id = "frame_violet_prism",
            name = "Violet Prism",
            description = "Refractive violet and pink prism halo.",
            style = ProfileFrameStyle.CYBER_PRISM,
            diamondCost = 24,
            primaryColor = Color(0xFFA855F7),
            secondaryColor = Color(0xFFEC4899),
            glowColor = Color(0xFFF5D0FE)
        ),
        ProfileFrameItem(
            id = "frame_ember_bolt",
            name = "Ember Bolt",
            description = "Charred bezel with orange lightning.",
            style = ProfileFrameStyle.OBSIDIAN_LIGHTNING,
            diamondCost = 24,
            primaryColor = Color(0xFFF97316),
            secondaryColor = Color(0xFF1C0F08),
            glowColor = Color(0xFFFDBA74)
        ),
        ProfileFrameItem(
            id = "frame_h_christmas",
            name = "Candy Cane Wreath",
            description = "Red and evergreen wreath for the Christmas season.",
            style = ProfileFrameStyle.ROYAL_CROWN,
            diamondCost = 26,
            primaryColor = Color(0xFFDC2626),
            secondaryColor = Color(0xFF14532D),
            glowColor = Color(0xFFBBF7D0),
            emblem = "🎄"
        ),
        ProfileFrameItem(
            id = "frame_h_snow",
            name = "Frostbite Snowflake",
            description = "Icy blue frame with drifting snowflakes.",
            style = ProfileFrameStyle.CYBER_PRISM,
            diamondCost = 26,
            primaryColor = Color(0xFF38BDF8),
            secondaryColor = Color(0xFF0C4A6E),
            glowColor = Color(0xFFE0F2FE),
            emblem = "❄️"
        ),
        ProfileFrameItem(
            id = "frame_h_newyear",
            name = "Midnight Countdown",
            description = "Gold fireworks for New Year's Eve.",
            style = ProfileFrameStyle.MEGA_AURUM,
            diamondCost = 30,
            primaryColor = Color(0xFFFACC15),
            secondaryColor = Color(0xFF1E1B4B),
            glowColor = Color(0xFFFEF08A),
            emblem = "🎆"
        ),
        ProfileFrameItem(
            id = "frame_h_lunar",
            name = "Lantern Dragon",
            description = "Lunar New Year red and gold with glowing lanterns.",
            style = ProfileFrameStyle.EXALTED_FLAME,
            diamondCost = 30,
            primaryColor = Color(0xFFDC2626),
            secondaryColor = Color(0xFF7F1D1D),
            glowColor = Color(0xFFFDE047),
            emblem = "🏮"
        ),
        ProfileFrameItem(
            id = "frame_h_valentine",
            name = "Heartstring Halo",
            description = "Soft pink halo for Valentine's Day.",
            style = ProfileFrameStyle.CLASSIC_RING,
            diamondCost = 24,
            primaryColor = Color(0xFFEC4899),
            secondaryColor = Color(0xFF831843),
            glowColor = Color(0xFFFBCFE8),
            emblem = "💖"
        ),
        ProfileFrameItem(
            id = "frame_h_halloween",
            name = "Haunted Bolt",
            description = "Pumpkin orange lightning over a midnight purple.",
            style = ProfileFrameStyle.OBSIDIAN_LIGHTNING,
            diamondCost = 28,
            primaryColor = Color(0xFFF97316),
            secondaryColor = Color(0xFF2E1065),
            glowColor = Color(0xFFFDBA74),
            emblem = "🎃"
        ),
        ProfileFrameItem(
            id = "frame_h_easter",
            name = "Spring Bloom",
            description = "Pastel spring colours for Easter.",
            style = ProfileFrameStyle.CLASSIC_RING,
            diamondCost = 22,
            primaryColor = Color(0xFFC4B5FD),
            secondaryColor = Color(0xFF059669),
            glowColor = Color(0xFFFDF4FF),
            emblem = "🐣"
        ),
        ProfileFrameItem(
            id = "frame_h_eid",
            name = "Crescent Lantern",
            description = "Emerald and gold crescent for Eid.",
            style = ProfileFrameStyle.ROYAL_CROWN,
            diamondCost = 28,
            primaryColor = Color(0xFF10B981),
            secondaryColor = Color(0xFF064E3B),
            glowColor = Color(0xFFFDE68A),
            emblem = "🌙"
        ),
        ProfileFrameItem(
            id = "frame_h_diwali",
            name = "Diya Glow",
            description = "Warm amber glow for Diwali, the festival of lights.",
            style = ProfileFrameStyle.EXALTED_FLAME,
            diamondCost = 30,
            primaryColor = Color(0xFFF59E0B),
            secondaryColor = Color(0xFF7C2D12),
            glowColor = Color(0xFFFEF3C7),
            emblem = "🪔"
        ),
        ProfileFrameItem(
            id = "frame_h_holi",
            name = "Color Burst",
            description = "Magenta and cyan powder burst for Holi.",
            style = ProfileFrameStyle.CYBER_PRISM,
            diamondCost = 28,
            primaryColor = Color(0xFFD946EF),
            secondaryColor = Color(0xFF0891B2),
            glowColor = Color(0xFFFDE047),
            emblem = "🎨"
        ),
        ProfileFrameItem(
            id = "frame_h_bihu",
            name = "Muga Silk Bihu",
            description = "Muga gold and gamosa red for Bohag Bihu.",
            style = ProfileFrameStyle.MEGA_AURUM,
            diamondCost = 30,
            primaryColor = Color(0xFFEAB308),
            secondaryColor = Color(0xFF991B1B),
            glowColor = Color(0xFFFEF9C3),
            emblem = "🌾"
        ),
        ProfileFrameItem(
            id = "frame_h_harvest",
            name = "Harvest Moon",
            description = "Autumn orange for the harvest season.",
            style = ProfileFrameStyle.ROYAL_CROWN,
            diamondCost = 24,
            primaryColor = Color(0xFFEA580C),
            secondaryColor = Color(0xFF431407),
            glowColor = Color(0xFFFED7AA),
            emblem = "🍂"
        ),
        ProfileFrameItem(
            id = "frame_h_festive_master",
            name = "Festive Grand Master",
            description = "A rainbow-gold frame for people who love every holiday.",
            style = ProfileFrameStyle.WORLD_SOVEREIGN,
            achievementUnlockHint = "Earn the Festive Collector achievement",
            primaryColor = Color(0xFFF43F5E),
            secondaryColor = Color(0xFF14532D),
            glowColor = Color(0xFFFDE68A),
            emblem = "🎁"
        )
    )

    val BINDERS: List<CardBinderDesign> = listOf(
        CardBinderDesign(
            id = DEFAULT_BINDER_ID,
            name = "Classic Folio",
            description = "Clean navy folio with brass trim.",
            style = BinderStyle.STUDIO_FROST,
            coverPrimary = Color(0xFF28457F),
            coverSecondary = Color(0xFF15264A),
            spineColor = Color(0xFF101C3A),
            trimGold = Color(0xFFE2C98A),
            ringColor = Color(0xFFE2E8F0)
        ),
        CardBinderDesign(
            id = "binder_obsidian_pack",
            name = "Obsidian Pack Folio",
            description = "Matte black foil binder laced with violet lightning & gold trim.",
            style = BinderStyle.OBSIDIAN_PACK_EDITION,
            diamondCost = 18,
            coverPrimary = Color(0xFF140F22),
            coverSecondary = Color(0xFF07050C),
            spineColor = Color(0xFF2E1065),
            trimGold = Color(0xFFFACC15),
            ringColor = Color(0xFFFDE047)
        ),
        CardBinderDesign(
            id = "binder_aurum_gold",
            name = "Mega Yellow Vault",
            description = "Stitched gold-yellow tournament leather with metallic clasps.",
            style = BinderStyle.AURUM_GOLD,
            diamondCost = 26,
            coverPrimary = Color(0xFF854D0E),
            coverSecondary = Color(0xFF422006),
            spineColor = Color(0xFFCA8A04),
            trimGold = Color(0xFFFDE047),
            ringColor = Color(0xFFFEF08A)
        ),
        CardBinderDesign(
            id = "binder_crimson_velvet",
            name = "Imperial Crimson",
            description = "Deep ruby velvet sleeve folio with antique bronze hardware.",
            style = BinderStyle.CRIMSON_VELVET,
            diamondCost = 16,
            coverPrimary = Color(0xFF7F1D1D),
            coverSecondary = Color(0xFF3F0D12),
            spineColor = Color(0xFF991B1B),
            trimGold = Color(0xFFFBBF24),
            ringColor = Color(0xFFFDE68A)
        ),
        CardBinderDesign(
            id = "binder_emerald_leather",
            name = "Emerald Grimoire",
            description = "Forest emerald leather binder with silver runic spine.",
            style = BinderStyle.EMERALD_LEATHER,
            diamondCost = 24,
            coverPrimary = Color(0xFF065F46),
            coverSecondary = Color(0xFF022C22),
            spineColor = Color(0xFF047857),
            trimGold = Color(0xFF6EE7B7),
            ringColor = Color(0xFFD1FAE5)
        ),
        CardBinderDesign(
            id = "binder_void_prism",
            name = "Holo Prism Album",
            description = "Iridescent holographic weave engineered for Collector+ foils.",
            style = BinderStyle.VOID_PRISM,
            achievementUnlockHint = "Unlock via Holo Specialist achievement",
            coverPrimary = Color(0xFF3B0764),
            coverSecondary = Color(0xFF0F172A),
            spineColor = Color(0xFF7E22CE),
            trimGold = Color(0xFF38BDF8),
            ringColor = Color(0xFFF0ABFC)
        ),
        CardBinderDesign(
            id = "binder_world_archive",
            name = "Dex Sovereign Archive",
            description = "Royal museum-grade obsidian & gold binder for master collectors.",
            style = BinderStyle.WORLD_ARCHIVE,
            achievementUnlockHint = "Unlock via Dex Sovereign (150 Unique Skins) achievement",
            coverPrimary = Color(0xFF1A1205),
            coverSecondary = Color(0xFF09070B),
            spineColor = Color(0xFFD97706),
            trimGold = Color(0xFFFACC15),
            ringColor = Color(0xFFFFFBEB)
        ),
        CardBinderDesign(
            id = "binder_arctic",
            name = "Arctic Ledger",
            description = "Frosted teal folio with silver trim.",
            style = BinderStyle.STUDIO_FROST,
            diamondCost = 14,
            coverPrimary = Color(0xFF0F766E),
            coverSecondary = Color(0xFF134E4A),
            spineColor = Color(0xFF0B3B38),
            trimGold = Color(0xFFCFFAFE),
            ringColor = Color(0xFFE0F2FE)
        ),
        CardBinderDesign(
            id = "binder_rosewood",
            name = "Rosewood Album",
            description = "Warm rose leather with brass hardware.",
            style = BinderStyle.CRIMSON_VELVET,
            diamondCost = 18,
            coverPrimary = Color(0xFF9F1239),
            coverSecondary = Color(0xFF4C0519),
            spineColor = Color(0xFF7F1D35),
            trimGold = Color(0xFFFDE68A),
            ringColor = Color(0xFFFECDD3)
        ),
        CardBinderDesign(
            id = "binder_forest",
            name = "Forest Codex",
            description = "Deep green leather with a pale gold spine.",
            style = BinderStyle.EMERALD_LEATHER,
            diamondCost = 22,
            coverPrimary = Color(0xFF166534),
            coverSecondary = Color(0xFF052E16),
            spineColor = Color(0xFF14532D),
            trimGold = Color(0xFFFDE68A),
            ringColor = Color(0xFFDCFCE7)
        ),
        CardBinderDesign(
            id = "binder_slate",
            name = "Slate Archive",
            description = "Matte slate cover with silver foil.",
            style = BinderStyle.OBSIDIAN_PACK_EDITION,
            diamondCost = 20,
            coverPrimary = Color(0xFF334155),
            coverSecondary = Color(0xFF0F172A),
            spineColor = Color(0xFF1E293B),
            trimGold = Color(0xFFE2E8F0),
            ringColor = Color(0xFFF1F5F9)
        ),
        CardBinderDesign(
            id = "binder_sunset",
            name = "Sunset Vault",
            description = "Burnt-orange leather with polished brass.",
            style = BinderStyle.AURUM_GOLD,
            diamondCost = 26,
            coverPrimary = Color(0xFFC2410C),
            coverSecondary = Color(0xFF7C2D12),
            spineColor = Color(0xFF9A3412),
            trimGold = Color(0xFFFDE68A),
            ringColor = Color(0xFFFED7AA)
        ),
        CardBinderDesign(
            id = "binder_royal",
            name = "Royal Violet Folio",
            description = "Deep violet folio with pearl rings.",
            style = BinderStyle.VOID_PRISM,
            diamondCost = 30,
            coverPrimary = Color(0xFF5B21B6),
            coverSecondary = Color(0xFF2E1065),
            spineColor = Color(0xFF4C1D95),
            trimGold = Color(0xFFE9D5FF),
            ringColor = Color(0xFFF5F3FF)
        ),
        CardBinderDesign(
            id = "binder_h_christmas",
            name = "Evergreen Advent",
            description = "Pine green leather with red ribbon for Christmas.",
            style = BinderStyle.EMERALD_LEATHER,
            diamondCost = 28,
            coverPrimary = Color(0xFF166534),
            coverSecondary = Color(0xFF052E16),
            spineColor = Color(0xFF7F1D1D),
            trimGold = Color(0xFFFDE68A),
            ringColor = Color(0xFFFEE2E2),
            emblem = "🎄"
        ),
        CardBinderDesign(
            id = "binder_h_snow",
            name = "Frosted Glass Folio",
            description = "Pale ice-blue cover with silver snow trim.",
            style = BinderStyle.STUDIO_FROST,
            diamondCost = 26,
            coverPrimary = Color(0xFFDBEAFE),
            coverSecondary = Color(0xFF93C5FD),
            spineColor = Color(0xFF60A5FA),
            trimGold = Color(0xFFFFFFFF),
            ringColor = Color(0xFFE0F2FE),
            emblem = "❄️"
        ),
        CardBinderDesign(
            id = "binder_h_newyear",
            name = "Midnight Gala",
            description = "Midnight blue with gold confetti trim for New Year.",
            style = BinderStyle.AURUM_GOLD,
            diamondCost = 30,
            coverPrimary = Color(0xFF1E1B4B),
            coverSecondary = Color(0xFF0B1020),
            spineColor = Color(0xFF312E81),
            trimGold = Color(0xFFFDE047),
            ringColor = Color(0xFFFEF9C3),
            emblem = "🎆"
        ),
        CardBinderDesign(
            id = "binder_h_lunar",
            name = "Red Envelope",
            description = "Lucky red with gold lettering for Lunar New Year.",
            style = BinderStyle.CRIMSON_VELVET,
            diamondCost = 30,
            coverPrimary = Color(0xFFB91C1C),
            coverSecondary = Color(0xFF7F1D1D),
            spineColor = Color(0xFF991B1B),
            trimGold = Color(0xFFFACC15),
            ringColor = Color(0xFFFEF08A),
            emblem = "🧧"
        ),
        CardBinderDesign(
            id = "binder_h_valentine",
            name = "Rosewood Love Letters",
            description = "Rose-pink velvet for Valentine's Day.",
            style = BinderStyle.CRIMSON_VELVET,
            diamondCost = 26,
            coverPrimary = Color(0xFFEC4899),
            coverSecondary = Color(0xFF9D174D),
            spineColor = Color(0xFFBE185D),
            trimGold = Color(0xFFFBCFE8),
            ringColor = Color(0xFFFFE4E6),
            emblem = "💌"
        ),
        CardBinderDesign(
            id = "binder_h_halloween",
            name = "Haunted Grimoire",
            description = "Purple spellbook with pumpkin-orange trim.",
            style = BinderStyle.VOID_PRISM,
            diamondCost = 28,
            coverPrimary = Color(0xFF4C1D95),
            coverSecondary = Color(0xFF1C1033),
            spineColor = Color(0xFFF97316),
            trimGold = Color(0xFFFB923C),
            ringColor = Color(0xFFFED7AA),
            emblem = "🎃"
        ),
        CardBinderDesign(
            id = "binder_h_easter",
            name = "Pastel Garden",
            description = "Soft lilac and mint cover for spring.",
            style = BinderStyle.STUDIO_FROST,
            diamondCost = 24,
            coverPrimary = Color(0xFFF5D0FE),
            coverSecondary = Color(0xFFA7F3D0),
            spineColor = Color(0xFFC4B5FD),
            trimGold = Color(0xFFFFFFFF),
            ringColor = Color(0xFFFDF4FF),
            emblem = "🐣"
        ),
        CardBinderDesign(
            id = "binder_h_eid",
            name = "Emerald Crescent",
            description = "Deep emerald with a gold crescent for Eid.",
            style = BinderStyle.EMERALD_LEATHER,
            diamondCost = 28,
            coverPrimary = Color(0xFF065F46),
            coverSecondary = Color(0xFF022C22),
            spineColor = Color(0xFF047857),
            trimGold = Color(0xFFFDE68A),
            ringColor = Color(0xFFD1FAE5),
            emblem = "🌙"
        ),
        CardBinderDesign(
            id = "binder_h_diwali",
            name = "Festival of Lights",
            description = "Amber and brass cover for Diwali.",
            style = BinderStyle.AURUM_GOLD,
            diamondCost = 30,
            coverPrimary = Color(0xFFF59E0B),
            coverSecondary = Color(0xFF9A3412),
            spineColor = Color(0xFFB45309),
            trimGold = Color(0xFFFEF3C7),
            ringColor = Color(0xFFFFEDD5),
            emblem = "🪔"
        ),
        CardBinderDesign(
            id = "binder_h_holi",
            name = "Rainbow Powder",
            description = "Magenta and sky cover splashed for Holi.",
            style = BinderStyle.VOID_PRISM,
            diamondCost = 28,
            coverPrimary = Color(0xFFD946EF),
            coverSecondary = Color(0xFF0EA5E9),
            spineColor = Color(0xFF7C3AED),
            trimGold = Color(0xFFFDE047),
            ringColor = Color(0xFFFAE8FF),
            emblem = "🎨"
        ),
        CardBinderDesign(
            id = "binder_h_bihu",
            name = "Bihu Gamosa",
            description = "Cream cover with a red gamosa border for Bohag Bihu.",
            style = BinderStyle.AURUM_GOLD,
            diamondCost = 30,
            coverPrimary = Color(0xFFFEF3C7),
            coverSecondary = Color(0xFFDC2626),
            spineColor = Color(0xFF991B1B),
            trimGold = Color(0xFFB45309),
            ringColor = Color(0xFFFFFFFF),
            emblem = "🌾"
        ),
        CardBinderDesign(
            id = "binder_h_harvest",
            name = "Autumn Ledger",
            description = "Burnt orange leather for the harvest season.",
            style = BinderStyle.AURUM_GOLD,
            diamondCost = 24,
            coverPrimary = Color(0xFFC2410C),
            coverSecondary = Color(0xFF431407),
            spineColor = Color(0xFF7C2D12),
            trimGold = Color(0xFFFDBA74),
            ringColor = Color(0xFFFFEDD5),
            emblem = "🍂"
        ),
        CardBinderDesign(
            id = "binder_h_almanac",
            name = "Festival Almanac",
            description = "A year-round festival binder with a gold calendar spine.",
            style = BinderStyle.WORLD_ARCHIVE,
            achievementUnlockHint = "Earn the Holiday Hoarder achievement",
            coverPrimary = Color(0xFF7C2D12),
            coverSecondary = Color(0xFF1C1917),
            spineColor = Color(0xFFB45309),
            trimGold = Color(0xFFFDE68A),
            ringColor = Color(0xFFFFEDD5),
            emblem = "🎊"
        )
    )

    fun frameById(id: String?): ProfileFrameItem =
        FRAMES.firstOrNull { it.id == id } ?: FRAMES.first()

    fun binderById(id: String?): CardBinderDesign =
        BINDERS.firstOrNull { it.id == id } ?: BINDERS.first()
}
