package com.example.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "apnirasoi_appearance_prefs"
)

enum class ThemeMode(val label: String, val subtitle: String) {
    LIGHT("Warm Cream", "Sunlit parchment light theme"),
    DARK("Espresso Dark", "Cozy hearth dark theme"),
    SYSTEM("System Auto", "Matches device appearance");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class ThemePalette(
    val label: String,
    val subtitle: String,
    val primaryLight: Color,
    val primaryDark: Color,
    val secondaryLight: Color,
    val secondaryDark: Color,
    val tertiaryLight: Color,
    val tertiaryDark: Color
) {
    TERRACOTTA(
        label = "Terracotta Clay",
        subtitle = "Signature Saffron & Curry Green",
        primaryLight = EmberSaffronDark,
        primaryDark = EmberSaffronLight,
        secondaryLight = HerbEmeraldDark,
        secondaryDark = Color(0xFF56B87E),
        tertiaryLight = Color(0xFFA97100),
        tertiaryDark = Color(0xFFF2BE42)
    ),
    ROYAL_HALDI(
        label = "Royal Haldi",
        subtitle = "Turmeric Gold & Deep Tulsi",
        primaryLight = Color(0xFFB37400),
        primaryDark = Color(0xFFF5BF42),
        secondaryLight = Color(0xFF1F6B43),
        secondaryDark = Color(0xFF5FC68E),
        tertiaryLight = EmberSaffronDark,
        tertiaryDark = EmberSaffronLight
    ),
    TULSI_LEAF(
        label = "Tulsi Leaf",
        subtitle = "Fresh Herb Green & Warm Spice",
        primaryLight = Color(0xFF1E6F46),
        primaryDark = Color(0xFF57C48B),
        secondaryLight = EmberSaffronDark,
        secondaryDark = EmberSaffronLight,
        tertiaryLight = Color(0xFF9C6B00),
        tertiaryDark = Color(0xFFF0C050)
    ),
    INDIGO_POTTERY(
        label = "Indigo Pottery",
        subtitle = "Artisan Jaipur Blue & Saffron",
        primaryLight = Color(0xFF215B8C),
        primaryDark = Color(0xFF6BB2EB),
        secondaryLight = EmberSaffronDark,
        secondaryDark = EmberSaffronLight,
        tertiaryLight = HerbEmeraldDark,
        tertiaryDark = Color(0xFF56B87E)
    ),
    KASHMIRI_CHILI(
        label = "Kashmiri Spice",
        subtitle = "Rich Crimson & Golden Turmeric",
        primaryLight = Color(0xFFB42E20),
        primaryDark = Color(0xFFF27D72),
        secondaryLight = Color(0xFFA97100),
        secondaryDark = Color(0xFFF2BE42),
        tertiaryLight = HerbEmeraldDark,
        tertiaryDark = Color(0xFF56B87E)
    );

    companion object {
        fun fromRaw(raw: String?): ThemePalette =
            entries.firstOrNull { it.name == raw } ?: TERRACOTTA
    }
}

enum class AppFontOption(val label: String, val subtitle: String, val sampleTag: String) {
    MODERN_SPICE("Modern Spice", "Space Grotesk + Plus Jakarta Sans", "Clean & Balanced"),
    HERITAGE_SERIF("Heritage Editorial", "Playfair Display + Plus Jakarta Sans", "Cookbook Elegance"),
    WARM_ROUNDED("Warm Rounded", "Nunito across headings & body", "Soft & Friendly"),
    CLASSIC_BOOK("Classic Read", "Merriweather serif typography", "Easy Long Reading"),
    KITCHEN_MONO("Kitchen Mono", "JetBrains Mono precision style", "KDS & Data Crisp");

    companion object {
        fun fromRaw(raw: String?): AppFontOption =
            entries.firstOrNull { it.name == raw } ?: MODERN_SPICE
    }
}

enum class FontColorOption(
    val label: String,
    val swatchLight: Color,
    val swatchDark: Color,
    val onSurfaceLight: Color,
    val onSurfaceVariantLight: Color,
    val onSurfaceDark: Color,
    val onSurfaceVariantDark: Color
) {
    DEFAULT_ESPRESSO(
        label = "Espresso Ink",
        swatchLight = CharcoalInk,
        swatchDark = CrispOffWhite,
        onSurfaceLight = CharcoalInk,
        onSurfaceVariantLight = SlateInkMuted,
        onSurfaceDark = CrispOffWhite,
        onSurfaceVariantDark = MutedSteel
    ),
    HIGH_CONTRAST(
        label = "Pure Contrast",
        swatchLight = Color(0xFF111111),
        swatchDark = Color(0xFFFFFFFF),
        onSurfaceLight = Color(0xFF111111),
        onSurfaceVariantLight = Color(0xFF424242),
        onSurfaceDark = Color(0xFFFFFFFF),
        onSurfaceVariantDark = Color(0xFFD6D6D6)
    ),
    WARM_COCOA(
        label = "Warm Cocoa",
        swatchLight = Color(0xFF4A2511),
        swatchDark = Color(0xFFFFE5CC),
        onSurfaceLight = Color(0xFF4A2511),
        onSurfaceVariantLight = Color(0xFF7D4E32),
        onSurfaceDark = Color(0xFFFFE5CC),
        onSurfaceVariantDark = Color(0xFFD9B89B)
    ),
    ROYAL_INDIGO(
        label = "Royal Indigo",
        swatchLight = Color(0xFF17324D),
        swatchDark = Color(0xFFD9ECFF),
        onSurfaceLight = Color(0xFF17324D),
        onSurfaceVariantLight = Color(0xFF466582),
        onSurfaceDark = Color(0xFFD9ECFF),
        onSurfaceVariantDark = Color(0xFFA7C6E6)
    ),
    FOREST_TULSI(
        label = "Forest Tulsi",
        swatchLight = Color(0xFF133A25),
        swatchDark = Color(0xFFD8F7E5),
        onSurfaceLight = Color(0xFF133A25),
        onSurfaceVariantLight = Color(0xFF3E6B52),
        onSurfaceDark = Color(0xFFD8F7E5),
        onSurfaceVariantDark = Color(0xFFA2D6B8)
    ),
    SPICE_TERRACOTTA(
        label = "Clay Spice",
        swatchLight = Color(0xFF6B240C),
        swatchDark = Color(0xFFFFD8C4),
        onSurfaceLight = Color(0xFF6B240C),
        onSurfaceVariantLight = Color(0xFF964A2F),
        onSurfaceDark = Color(0xFFFFD8C4),
        onSurfaceVariantDark = Color(0xFFE0B29B)
    );

    companion object {
        fun fromRaw(raw: String?): FontColorOption =
            entries.firstOrNull { it.name == raw } ?: DEFAULT_ESPRESSO
    }
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val palette: ThemePalette = ThemePalette.TERRACOTTA,
    val fontOption: AppFontOption = AppFontOption.MODERN_SPICE,
    val fontScale: Float = 1.0f,
    val fontColor: FontColorOption = FontColorOption.DEFAULT_ESPRESSO
)

class AppearancePreferencesStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val FONT_COLOR = stringPreferencesKey("font_color")
    }

    val settingsFlow: Flow<AppearanceSettings> = context.appearanceDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppearanceSettings(
                themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
                palette = ThemePalette.fromRaw(prefs[Keys.THEME_PALETTE]),
                fontOption = AppFontOption.fromRaw(prefs[Keys.FONT_OPTION]),
                fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.30f),
                fontColor = FontColorOption.fromRaw(prefs[Keys.FONT_COLOR])
            )
        }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.appearanceDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updatePalette(palette: ThemePalette) {
        context.appearanceDataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun updateFontOption(option: AppFontOption) {
        context.appearanceDataStore.edit { it[Keys.FONT_OPTION] = option.name }
    }

    suspend fun updateFontScale(scale: Float) {
        context.appearanceDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    }

    suspend fun updateFontColor(color: FontColorOption) {
        context.appearanceDataStore.edit { it[Keys.FONT_COLOR] = color.name }
    }

    suspend fun resetToDefaults() {
        context.appearanceDataStore.edit { it.clear() }
    }
}
