package fr.eraglyn.kayoudex.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.painter.Painter
import fr.eraglyn.kayoudex.R

/**
 * Utilitaires pour gérer les ressources en fonction du thème (clair/sombre).
 *
 * Ce fichier centralise la logique de sélection des ressources qui varient
 * selon le mode d'affichage de l'appareil.
 */

/**
 * Retourne l'image par défaut "inconnu" adaptée au thème actuel.
 *
 * Cette fonction sélectionne automatiquement entre :
 * - `inconnu_lightmode.png` en mode clair
 * - `inconnu_darkmode.png` en mode sombre
 *
 * Utilisée comme fallback dans tous les composants d'affichage de photos
 * pour garantir une cohérence visuelle avec le thème de l'application.
 *
 * @return Painter de l'image par défaut selon le thème
 *
 * @see MineralPhotoDisplay
 * @see MineralPhotoWithBox
 */
@Composable
fun getDefaultMineralImage(): Painter {
    return if (isSystemInDarkTheme()) {
        painterResource(id = R.drawable.inconnu_darkmode)
    } else {
        painterResource(id = R.drawable.inconnu_lightmode)
    }
}
