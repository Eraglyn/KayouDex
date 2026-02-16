package fr.eraglyn.kayoudex.ui.utils

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import fr.eraglyn.kayoudex.ui.theme.CollectedFamilyDark
import fr.eraglyn.kayoudex.ui.theme.CollectedFamilyLight
import fr.eraglyn.kayoudex.ui.theme.CollectedMineralDark
import fr.eraglyn.kayoudex.ui.theme.CollectedMineralLight
import fr.eraglyn.kayoudex.ui.theme.MineralCardDark
import fr.eraglyn.kayoudex.ui.theme.MineralCardLight

/**
 * Utilitaires pour gérer les couleurs des cartes de l'application.
 *
 * Ce fichier centralise la logique de coloration des cartes (familles et minéraux)
 * selon leur état de collection et le thème (clair/sombre).
 *
 * ## Responsabilités
 * - Déterminer la couleur d'une carte de famille selon son état
 * - Déterminer la couleur d'une carte de minéral selon son état
 * - Gérer automatiquement le thème clair/sombre
 *
 * ## Architecture
 * Utilitaires UI (Composables purs)
 * - Utilisés par : HomeScreen, MineralDetailScreen
 * - Garantit la cohérence visuelle de la coloration
 *
 * ## Règles de coloration
 * - **Famille complète** (tous les minéraux collectés) : Couleur dorée/bronze spéciale
 * - **Famille incomplète** : Couleur par défaut (grise)
 * - **Minéral collecté** (au moins 1 spécimen) : Couleur dorée/bronze spéciale
 * - **Minéral non collecté** : Couleur par défaut (grise)
 */

/**
 * Détermine la couleur d'une carte de famille.
 *
 * @param isComplete True si tous les minéraux de la famille sont collectés
 * @return La couleur appropriée selon l'état et le thème
 */
@Composable
fun getFamilyCardColor(isComplete: Boolean): Color {
    val isDarkTheme = isSystemInDarkTheme()

    return when {
        isComplete -> if (isDarkTheme) CollectedFamilyDark else CollectedFamilyLight
        else -> if (isDarkTheme) MineralCardDark else MineralCardLight
    }
}

/**
 * Détermine la couleur d'une carte de minéral.
 *
 * @param isCollected True si le minéral a au moins un spécimen
 * @return La couleur appropriée selon l'état et le thème
 */
@Composable
fun getMineralCardColor(isCollected: Boolean): Color {
    val isDarkTheme = isSystemInDarkTheme()

    return when {
        isCollected -> if (isDarkTheme) CollectedMineralDark else CollectedMineralLight
        else -> if (isDarkTheme) MineralCardDark else MineralCardLight
    }
}

/**
 * Détermine la couleur d'une carte de groupe (utilisé pour les différents modes de tri).
 *
 * Un groupe est considéré complet quand tous ses minéraux ont au moins un spécimen.
 *
 * @param collectedCount Nombre de minéraux collectés dans le groupe
 * @param totalCount Nombre total de minéraux dans le groupe
 * @return La couleur appropriée selon l'état et le thème
 */
@Composable
fun getGroupCardColor(collectedCount: Int, totalCount: Int): Color {
    val isComplete = collectedCount == totalCount && totalCount > 0
    return getFamilyCardColor(isComplete)
}
