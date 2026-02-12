package fr.eraglyn.kayoudex.ui.theme

import androidx.compose.ui.graphics.Color

// Palette thème Caverne / Minéraux

// Tons de pierre et roche (gris chauds)
val StoneGray = Color(0xFF8B8680)        // Gris pierre
val SlateGray = Color(0xFF6B7280)        // Gris ardoise
val GraniteGray = Color(0xFF4A4A4A)      // Gris granit foncé
val CaveBlack = Color(0xFF1C1917)        // Noir caverne profonde

// Tons terreux et ambrés
val AmberCrystal = Color(0xFFD4A574)     // Ambre / Citrine
val RustyOchre = Color(0xFFB8860B)       // Ocre rouille
val EarthBrown = Color(0xFF8B7355)       // Brun terreux
val SandStone = Color(0xFFD2B48C)        // Grès / Sable

// Accents cristallins
val AmethystPurple = Color(0xFF9966CC)   // Améthyste
val QuartzRose = Color(0xFFE8B4B8)       // Quartz rose
val EmeraldGreen = Color(0xFF50C878)     // Émeraude
val SapphireBlue = Color(0xFF0F52BA)     // Saphir

// Surfaces
val CaveSurface = Color(0xFFF5F0EB)      // Surface claire (parchemin)
val CaveSurfaceDark = Color(0xFF2D2926)  // Surface sombre
val ParchmentLight = Color(0xFFFAF6F1)   // Fond clair parchemin

// Couleurs d'état de collection
val CollectedMineralLight = Color(0xFFC9A35A)    // Or légèrement plus foncé (minéral collecté - light)
val CollectedMineralDark = Color(0xFF4A3B1F)     // Bronze très foncé (minéral collecté - dark)
val CollectedFamilyLight = Color(0xFFD4AF37)     // Or minéral plus clair (famille complète - light)
val CollectedFamilyDark = Color(0xFF6B5628)      // Bronze foncé plus clair (famille complète - dark)
val UncollectedLight = CaveSurface              // Surface par défaut (non collecté - light)
val UncollectedDark = CaveSurfaceDark           // Surface par défaut (non collecté - dark)

// Couleurs pour différencier les cadres minéraux des familles
val MineralCardLight = Color(0xFFEFEBE6)        // Beige pierre légèrement plus foncé que la surface
val MineralCardDark = Color(0xFF3A3632)         // Gris chaud plus clair que la surface sombre


// Couleurs du thème clair
val md_theme_light_primary = AmberCrystal
val md_theme_light_onPrimary = CaveBlack
val md_theme_light_primaryContainer = Color(0xFFFFE4C4)  // Bisque
val md_theme_light_onPrimaryContainer = Color(0xFF3D2914)
val md_theme_light_secondary = EarthBrown
val md_theme_light_onSecondary = Color.White
val md_theme_light_secondaryContainer = Color(0xFFE8DDD4)
val md_theme_light_onSecondaryContainer = Color(0xFF2D2419)
val md_theme_light_tertiary = AmethystPurple
val md_theme_light_onTertiary = Color.White
val md_theme_light_background = ParchmentLight
val md_theme_light_onBackground = CaveBlack
val md_theme_light_surface = CaveSurface
val md_theme_light_onSurface = CaveBlack
val md_theme_light_surfaceVariant = Color(0xFFE7E0D9)
val md_theme_light_onSurfaceVariant = GraniteGray
val md_theme_light_outline = StoneGray
val md_theme_light_error = Color(0xFFBA1A1A)
val md_theme_light_onError = Color.White

// Couleurs du thème sombre
val md_theme_dark_primary = AmberCrystal
val md_theme_dark_onPrimary = Color(0xFF3D2914)
val md_theme_dark_primaryContainer = Color(0xFF5C4023)
val md_theme_dark_onPrimaryContainer = Color(0xFFFFE4C4)
val md_theme_dark_secondary = SandStone
val md_theme_dark_onSecondary = CaveBlack
val md_theme_dark_secondaryContainer = Color(0xFF4A3F35)
val md_theme_dark_onSecondaryContainer = Color(0xFFE8DDD4)
val md_theme_dark_tertiary = Color(0xFFCDB4DB)  // Améthyste clair
val md_theme_dark_onTertiary = Color(0xFF3D2845)
val md_theme_dark_background = CaveBlack
val md_theme_dark_onBackground = Color(0xFFE7E0D9)
val md_theme_dark_surface = CaveSurfaceDark
val md_theme_dark_onSurface = Color(0xFFE7E0D9)
val md_theme_dark_surfaceVariant = Color(0xFF49454F)
val md_theme_dark_onSurfaceVariant = Color(0xFFCAC4BD)
val md_theme_dark_outline = StoneGray
val md_theme_dark_error = Color(0xFFFFB4AB)
val md_theme_dark_onError = Color(0xFF690005)
