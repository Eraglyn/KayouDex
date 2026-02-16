package fr.eraglyn.kayoudex.ui.mineral.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fr.eraglyn.kayoudex.ui.theme.getDefaultMineralImage

/**
 * Composant réutilisable pour la section photo dans les dialogs d'entrée.
 *
 * Gère l'affichage de la photo actuelle et les boutons pour ajouter/supprimer.
 * Utilise automatiquement l'image par défaut adaptée au thème (light/dark mode).
 *
 * @param photoUri URI de la photo actuelle (null si aucune)
 * @param tempSelectedUri URI temporaire pour la prévisualisation
 * @param onSelectPhoto Callback quand l'utilisateur veut sélectionner une photo
 * @param onDeletePhoto Callback quand l'utilisateur veut supprimer la photo
 */
@Composable
fun EntryPhotoSection(
    photoUri: String?,
    tempSelectedUri: Uri?,
    onSelectPhoto: () -> Unit,
    onDeletePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultImage = getDefaultMineralImage()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Photo", style = MaterialTheme.typography.labelMedium)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Prévisualisation de la photo
            if (photoUri != null) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Photo sélectionnée",
                    placeholder = defaultImage,
                    error = defaultImage,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else if (tempSelectedUri != null) {
                AsyncImage(
                    model = tempSelectedUri,
                    contentDescription = "Photo sélectionnée",
                    placeholder = defaultImage,
                    error = defaultImage,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painter = defaultImage,
                    contentDescription = "Pas de photo",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }

            // Boutons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onSelectPhoto,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Choisir")
                }

                if (photoUri != null) {
                    OutlinedButton(
                        onClick = onDeletePhoto,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Supprimer")
                    }
                }
            }
        }
    }
}
