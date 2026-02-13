package fr.eraglyn.kayoudex.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fr.eraglyn.kayoudex.R

/**
 * Affiche une photo de minéral avec fallback automatique sur l'image par défaut.
 *
 * Ce composant gère automatiquement les cas où l'URI est null, vide ou invalide,
 * en affichant l'image par défaut (R.drawable.inconnu).
 *
 * Utilise Coil pour le chargement asynchrone et le cache des images.
 *
 * @param photoUri URI de la photo à afficher (peut être null)
 * @param modifier Modifier additionnel à appliquer au composant
 * @param size Taille du composant (carré)
 * @param cornerRadius Rayon des coins arrondis
 * @param contentScale Échelle du contenu (Crop par défaut pour remplir l'espace)
 *
 * @see MineralPhotoWithBox Pour une version centrée dans un Box
 */
@Composable
fun MineralPhotoDisplay(
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    cornerRadius: Dp = 8.dp,
    contentScale: ContentScale = ContentScale.Crop
) {
    val defaultPainter = painterResource(id = R.drawable.inconnu)

    if (!photoUri.isNullOrBlank()) {
        AsyncImage(
            model = photoUri,
            contentDescription = "Photo du minéral",
            placeholder = defaultPainter,
            error = defaultPainter,
            fallback = defaultPainter,
            contentScale = contentScale,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
        )
    } else {
        Image(
            painter = defaultPainter,
            contentDescription = "Aucune photo",
            contentScale = contentScale,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
        )
    }
}

/**
 * Affiche une photo de minéral centrée dans un Box.
 *
 * Variante de [MineralPhotoDisplay] avec un conteneur Box pour centrer la photo.
 * Utilisé principalement dans les dialogs où la photo doit être centrée dans un espace plus grand.
 *
 * @param photoUri URI de la photo à afficher (peut être null)
 * @param modifier Modifier additionnel à appliquer au Box conteneur
 * @param size Taille de la photo (carré)
 * @param cornerRadius Rayon des coins arrondis
 *
 * @see MineralPhotoDisplay Pour la version simple sans Box
 */
@Composable
fun MineralPhotoWithBox(
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp,
    cornerRadius: Dp = 12.dp
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        MineralPhotoDisplay(
            photoUri = photoUri,
            size = size,
            cornerRadius = cornerRadius
        )
    }
}
