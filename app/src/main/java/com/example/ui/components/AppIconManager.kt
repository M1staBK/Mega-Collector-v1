package com.example.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Color
import com.example.R

/** The home-screen icons the player can pick (each one is an <activity-alias> in the manifest). */
enum class AppIconVariant(
    val id: String,
    val label: String,
    val aliasClassName: String,
    val foregroundRes: Int,
    val backgroundColor: Color,
    val backgroundRes: Int? = null,
    val isHoliday: Boolean = false
) {
    OBSIDIAN("obsidian", "Obsidian", "com.example.AppIconObsidian", R.drawable.ic_alt_obsidian_fg, Color(0xFF150A26)),
    RUBY("ruby", "Ruby", "com.example.AppIconRuby", R.drawable.ic_alt_ruby_fg, Color(0xFF26090F), R.drawable.ic_alt_ruby_back),
    EMERALD("emerald", "Emerald", "com.example.AppIconEmerald", R.drawable.ic_alt_emerald_fg, Color(0xFF07210F), R.drawable.ic_alt_emerald_back),
    OCEAN("ocean", "Ocean", "com.example.AppIconOcean", R.drawable.ic_alt_ocean_fg, Color(0xFF07192A), R.drawable.ic_alt_ocean_back),
    FROST("frost", "Frost", "com.example.AppIconFrost", R.drawable.ic_alt_frost_fg, Color(0xFF0B1624), R.drawable.ic_alt_frost_back),
    MONO("mono", "Mono", "com.example.AppIconMono", R.drawable.ic_alt_mono_fg, Color(0xFF101010), R.drawable.ic_alt_mono_back),
    CHRISTMAS("christmas", "Christmas", "com.example.AppIconChristmas", R.drawable.ic_alt_christmas_fg, Color(0xFF1F0B0B), R.drawable.ic_alt_christmas_back, true),
    NEWYEAR("newyear", "New Year", "com.example.AppIconNewYear", R.drawable.ic_alt_newyear_fg, Color(0xFF0B1020), R.drawable.ic_alt_newyear_back, true),
    LUNAR("lunar", "Lunar New Year", "com.example.AppIconLunar", R.drawable.ic_alt_lunar_fg, Color(0xFF2A0A0A), R.drawable.ic_alt_lunar_back, true),
    VALENTINE("valentine", "Valentine", "com.example.AppIconValentine", R.drawable.ic_alt_valentine_fg, Color(0xFF2A0A1C), R.drawable.ic_alt_valentine_back, true),
    HALLOWEEN("halloween", "Halloween", "com.example.AppIconHalloween", R.drawable.ic_alt_halloween_fg, Color(0xFF1A0E05), R.drawable.ic_alt_halloween_back, true),
    EASTER("easter", "Easter", "com.example.AppIconEaster", R.drawable.ic_alt_easter_fg, Color(0xFF241A33), R.drawable.ic_alt_easter_back, true),
    EID("eid", "Eid", "com.example.AppIconEid", R.drawable.ic_alt_eid_fg, Color(0xFF07210F), R.drawable.ic_alt_eid_back, true),
    DIWALI("diwali", "Diwali", "com.example.AppIconDiwali", R.drawable.ic_alt_diwali_fg, Color(0xFF24100A), R.drawable.ic_alt_diwali_back, true),
    HOLI("holi", "Holi", "com.example.AppIconHoli", R.drawable.ic_alt_holi_fg, Color(0xFF14142A), R.drawable.ic_alt_holi_back, true),
    BIHU("bihu", "Bihu", "com.example.AppIconBihu", R.drawable.ic_alt_bihu_fg, Color(0xFF241A05), R.drawable.ic_alt_bihu_back, true),
    HARVEST("harvest", "Harvest", "com.example.AppIconHarvest", R.drawable.ic_alt_harvest_fg, Color(0xFF1F0D08), R.drawable.ic_alt_harvest_back, true);

    companion object {
        val DEFAULT = OBSIDIAN
    }
}

object AppIconManager {

    private fun component(context: Context, variant: AppIconVariant) =
        ComponentName(context.packageName, variant.aliasClassName)

    /** The icon that is on the home screen now. */
    fun current(context: Context): AppIconVariant {
        val pm = context.packageManager
        return AppIconVariant.entries.firstOrNull { variant ->
            when (pm.getComponentEnabledSetting(component(context, variant))) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> variant == AppIconVariant.DEFAULT
                else -> false
            }
        } ?: AppIconVariant.DEFAULT
    }

    /** Switches the home-screen icon. The new one is switched on first, so there is always a launcher entry. */
    fun apply(context: Context, variant: AppIconVariant): Boolean = runCatching {
        val pm = context.packageManager
        pm.setComponentEnabledSetting(
            component(context, variant),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        AppIconVariant.entries.filter { it != variant }.forEach { other ->
            pm.setComponentEnabledSetting(
                component(context, other),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }.isSuccess
}
