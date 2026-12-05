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
    SPECTRUM("spectrum", "Spectrum", "com.example.AppIconSpectrum", R.drawable.ic_alt_spectrum_fg, Color(0xFF101010), R.drawable.ic_alt_spectrum_back),
    NIGHTPRISM("nightprism", "Night Prism", "com.example.AppIconNightPrism", R.drawable.ic_alt_nightprism_fg, Color(0xFF101010), R.drawable.ic_alt_nightprism_back),
    COLORWAVE("colorwave", "Color Wave", "com.example.AppIconColorWave", R.drawable.ic_alt_colorwave_fg, Color(0xFF101010), R.drawable.ic_alt_colorwave_back),
    TWILIGHT("twilight", "Twilight", "com.example.AppIconTwilight", R.drawable.ic_alt_twilight_fg, Color(0xFF101010), R.drawable.ic_alt_twilight_back),
    GOTH("goth", "Goth", "com.example.AppIconGoth", R.drawable.ic_alt_goth_fg, Color(0xFF101010), R.drawable.ic_alt_goth_back),
    CHARCOAL("charcoal", "Charcoal", "com.example.AppIconCharcoal", R.drawable.ic_alt_charcoal_fg, Color(0xFF101010), R.drawable.ic_alt_charcoal_back),
    CERAMIC("ceramic", "Ceramic", "com.example.AppIconCeramic", R.drawable.ic_alt_ceramic_fg, Color(0xFF101010), R.drawable.ic_alt_ceramic_back),
    PASTEL("pastel", "Pastel", "com.example.AppIconPastel", R.drawable.ic_alt_pastel_fg, Color(0xFF101010), R.drawable.ic_alt_pastel_back),
    CAMO("camo", "Camo", "com.example.AppIconCamo", R.drawable.ic_alt_camo_fg, Color(0xFF101010), R.drawable.ic_alt_camo_back),
    SUNSET("sunset", "Sunset Drive", "com.example.AppIconSunset", R.drawable.ic_alt_sunset_fg, Color(0xFF101010), R.drawable.ic_alt_sunset_back),
    CHROME("chrome", "Chrome Galaxy", "com.example.AppIconChrome", R.drawable.ic_alt_chrome_fg, Color(0xFF101010), R.drawable.ic_alt_chrome_back),
    NEON("neon", "Neon Arena", "com.example.AppIconNeon", R.drawable.ic_alt_neon_fg, Color(0xFF101010), R.drawable.ic_alt_neon_back),
    CIRCUIT("circuit", "Circuit", "com.example.AppIconCircuit", R.drawable.ic_alt_circuit_fg, Color(0xFF101010), R.drawable.ic_alt_circuit_back),
    INFERNO("inferno", "Inferno", "com.example.AppIconInferno", R.drawable.ic_alt_inferno_fg, Color(0xFF101010), R.drawable.ic_alt_inferno_back),
    BURST("burst", "Burst", "com.example.AppIconBurst", R.drawable.ic_alt_burst_fg, Color(0xFF101010), R.drawable.ic_alt_burst_back),
    BLUEPRINT("blueprint", "Blueprint", "com.example.AppIconBlueprint", R.drawable.ic_alt_blueprint_fg, Color(0xFF101010), R.drawable.ic_alt_blueprint_back),
    PIXEL("pixel", "Pixel Quest", "com.example.AppIconPixel", R.drawable.ic_alt_pixel_fg, Color(0xFF101010), R.drawable.ic_alt_pixel_back),
    SAKURA("sakura", "Sakura", "com.example.AppIconSakura", R.drawable.ic_alt_sakura_fg, Color(0xFF101010), R.drawable.ic_alt_sakura_back),
    RUBY("ruby", "Ruby", "com.example.AppIconRuby", R.drawable.ic_alt_ruby_fg, Color(0xFF101010), R.drawable.ic_alt_ruby_back),
    EMERALD("emerald", "Emerald", "com.example.AppIconEmerald", R.drawable.ic_alt_emerald_fg, Color(0xFF101010), R.drawable.ic_alt_emerald_back),
    OCEAN("ocean", "Ocean", "com.example.AppIconOcean", R.drawable.ic_alt_ocean_fg, Color(0xFF101010), R.drawable.ic_alt_ocean_back),
    FROST("frost", "Frost", "com.example.AppIconFrost", R.drawable.ic_alt_frost_fg, Color(0xFF101010), R.drawable.ic_alt_frost_back),
    MONO("mono", "Mono", "com.example.AppIconMono", R.drawable.ic_alt_mono_fg, Color(0xFF101010), R.drawable.ic_alt_mono_back),
    CHRISTMAS("christmas", "Christmas", "com.example.AppIconChristmas", R.drawable.ic_alt_christmas_fg, Color(0xFF101010), R.drawable.ic_alt_christmas_back, true),
    NEWYEAR("newyear", "New Year", "com.example.AppIconNewYear", R.drawable.ic_alt_newyear_fg, Color(0xFF101010), R.drawable.ic_alt_newyear_back, true),
    LUNAR("lunar", "Lunar New Year", "com.example.AppIconLunar", R.drawable.ic_alt_lunar_fg, Color(0xFF101010), R.drawable.ic_alt_lunar_back, true),
    VALENTINE("valentine", "Valentine", "com.example.AppIconValentine", R.drawable.ic_alt_valentine_fg, Color(0xFF101010), R.drawable.ic_alt_valentine_back, true),
    HALLOWEEN("halloween", "Halloween", "com.example.AppIconHalloween", R.drawable.ic_alt_halloween_fg, Color(0xFF101010), R.drawable.ic_alt_halloween_back, true),
    EASTER("easter", "Easter", "com.example.AppIconEaster", R.drawable.ic_alt_easter_fg, Color(0xFF101010), R.drawable.ic_alt_easter_back, true),
    EID("eid", "Eid", "com.example.AppIconEid", R.drawable.ic_alt_eid_fg, Color(0xFF101010), R.drawable.ic_alt_eid_back, true),
    DIWALI("diwali", "Diwali", "com.example.AppIconDiwali", R.drawable.ic_alt_diwali_fg, Color(0xFF101010), R.drawable.ic_alt_diwali_back, true),
    HOLI("holi", "Holi", "com.example.AppIconHoli", R.drawable.ic_alt_holi_fg, Color(0xFF101010), R.drawable.ic_alt_holi_back, true),
    BIHU("bihu", "Bihu", "com.example.AppIconBihu", R.drawable.ic_alt_bihu_fg, Color(0xFF101010), R.drawable.ic_alt_bihu_back, true),
    HARVEST("harvest", "Harvest", "com.example.AppIconHarvest", R.drawable.ic_alt_harvest_fg, Color(0xFF101010), R.drawable.ic_alt_harvest_back, true);

    companion object {
        val DEFAULT = OBSIDIAN
    }
}

object AppIconManager {

    /** The holiday whose (fixed) date comes up next, with the number of days to go (0 = today). */
    fun featuredHoliday(): Pair<AppIconVariant, Int> {
        val dates = listOf(
            AppIconVariant.CHRISTMAS to (11 to 25),
            AppIconVariant.NEWYEAR to (0 to 1),
            AppIconVariant.VALENTINE to (1 to 14),
            AppIconVariant.BIHU to (3 to 14),
            AppIconVariant.HALLOWEEN to (9 to 31),
            AppIconVariant.HARVEST to (10 to 26)
        )
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        return dates.map { (variant, md) ->
            val target = (today.clone() as java.util.Calendar).apply {
                set(java.util.Calendar.MONTH, md.first)
                set(java.util.Calendar.DAY_OF_MONTH, md.second)
                if (before(today)) add(java.util.Calendar.YEAR, 1)
            }
            variant to ((target.timeInMillis - today.timeInMillis) / 86_400_000L).toInt()
        }.minByOrNull { it.second } ?: (AppIconVariant.CHRISTMAS to 0)
    }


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
