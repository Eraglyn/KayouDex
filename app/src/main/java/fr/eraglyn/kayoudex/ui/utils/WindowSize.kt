package fr.eraglyn.kayoudex.ui.utils

import android.content.res.Configuration
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Fichier: WindowSize.kt
 * Rôle: Gestion de la responsivité de l'interface selon la taille de l'écran
 *
 * Pipeline:
 * 1. WindowSizeClass fourni par l'Activity
 * 2. Configuration (orientation) fournie par le système
 * 3. Classification en Compact/Medium/Expanded
 * 4. Utilisé par les écrans pour adapter leur layout
 *
 * Classifications:
 * - Compact: Téléphone en portrait (< 600dp ET portrait)
 * - Medium: Téléphone en paysage OU petite tablette (< 600dp en paysage OU 600-840dp)
 * - Expanded: Tablette ou grand écran (> 840dp)
 */

/**
 * Énumération des types de dispositifs basée sur la largeur de l'écran.
 *
 * Utilisé pour adapter le layout de manière sémantique plutôt que de
 * vérifier directement WindowWidthSizeClass partout dans le code.
 */
enum class DeviceType {
    /** Téléphone en portrait - Layout vertical simple */
    COMPACT,

    /** Téléphone en paysage / Petite tablette - Layout amélioré */
    MEDIUM,

    /** Tablette / Grand écran - Layout master-detail */
    EXPANDED
}

/**
 * Extension pour convertir WindowSizeClass en DeviceType.
 *
 * Prend en compte à la fois la largeur de l'écran ET l'orientation
 * pour une détection plus précise, notamment pour les téléphones en paysage.
 *
 * @param configuration Configuration du système pour obtenir l'orientation
 * @return Type de dispositif basé sur la largeur et l'orientation
 */
fun WindowSizeClass.toDeviceType(configuration: Configuration): DeviceType {
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    return when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> {
            // Un téléphone en mode paysage, même avec largeur < 600dp, doit être traité comme Medium
            if (isLandscape) DeviceType.MEDIUM else DeviceType.COMPACT
        }
        WindowWidthSizeClass.Medium -> DeviceType.MEDIUM
        WindowWidthSizeClass.Expanded -> DeviceType.EXPANDED
        else -> if (isLandscape) DeviceType.MEDIUM else DeviceType.COMPACT
    }
}

/**
 * Fonction Composable helper pour convertir WindowSizeClass en DeviceType
 * en utilisant automatiquement la configuration locale.
 *
 * @receiver WindowSizeClass La classe de taille de fenêtre
 * @return Type de dispositif adapté
 */
@Composable
fun WindowSizeClass.toDeviceType(): DeviceType {
    val configuration = LocalConfiguration.current
    return remember(widthSizeClass, configuration.orientation) {
        toDeviceType(configuration)
    }
}

