package fr.eraglyn.kayoudex.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Dimensions standardisées pour l'application KayouDex.
 *
 * Centralise toutes les valeurs de dimensions (tailles, espacements, coins arrondis)
 * pour garantir la cohérence visuelle et faciliter les modifications globales.
 *
 * ## Utilisation
 * ```kotlin
 * import fr.eraglyn.kayoudex.ui.theme.AppDimensions
 *
 * Image(
 *     modifier = Modifier.size(AppDimensions.photoSizeMedium)
 * )
 * ```
 */
object AppDimensions {
    // Tailles de photos
    val photoSizeSmall = 64.dp
    val photoSizeMedium = 80.dp
    val photoSizeLarge = 120.dp

    // Taille icônes
    val iconSizeSmall = 24.dp
    val iconSizeMedium = 32.dp
    val iconSizeLarge = 48.dp

    // Coins arrondis
    val cornerRadiusSmall = 8.dp
    val cornerRadiusMedium = 12.dp
    val cornerRadiusLarge = 16.dp
}

/**
 * Espacements standardisés pour l'application.
 *
 * Définit les espacements cohérents à utiliser entre les éléments.
 */
object AppSpacing {
    val tiny = 2.dp
    val small = 4.dp
    val medium = 8.dp
    val large = 12.dp
    val extraLarge = 16.dp
    val huge = 24.dp
}

/**
 * Paddings standardisés pour l'application.
 */
object AppPadding {
    val small = 8.dp
    val medium = 12.dp
    val standard = 16.dp
    val large = 20.dp
    val extraLarge = 24.dp
}
