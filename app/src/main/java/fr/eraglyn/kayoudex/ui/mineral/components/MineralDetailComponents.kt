package fr.eraglyn.kayoudex.ui.mineral.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.ui.components.MineralPhotoWithBox

/**
 * Dialog affichant les détails complets d'un spécimen avec photo en grand format.
 *
 * Ce dialog est affiché lorsque l'utilisateur clique sur le cadre principal
 * dans [MineralDetailScreen]. Il présente :
 * - Nom du minéral et sa famille
 * - Photo agrandie (350x350dp)
 * - Caractéristiques minéralogiques
 * - Caractéristiques du spécimen
 *
 * @param mineral Minéral de référence
 * @param focusedEntry Spécimen à afficher en détail
 * @param onDismiss Callback appelé lors de la fermeture du dialog
 */
@Composable
fun MineralDetailDialog(
    mineral: Mineral,
    focusedEntry: CollectionEntry,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = mineral.name,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fermer"
                        )
                    }
                }
                Text(
                    text = "Famille : ${mineral.familyName}",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        },
        text = {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Photo en grand (carré)
                MineralPhotoWithBox(
                    photoUri = focusedEntry.photoUri,
                    size = 350.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                )

                Spacer(Modifier.height(4.dp))

                // Caractéristiques du minéral
                CharacteristicsSection(
                    title = "Caractéristiques du minéral"
                ) {
                    CharacteristicText("Système cristallin : ${mineral.crystalSystem}")
                    CharacteristicText("Dureté : ${mineral.hardness?.toString() ?: "N/A"}")
                    CharacteristicText("Indice optique min : ${mineral.opticalIndex1?.toString() ?: "N/A"}")
                    CharacteristicText("Indice optique max : ${mineral.opticalIndex2?.toString() ?: "N/A"}")
                    CharacteristicText("Biréfringence : ${mineral.birefringence}")
                    CharacteristicText("Couleur : ${focusedEntry.color ?: "N/A"}")
                    CharacteristicText(
                        "État : ${when (focusedEntry.cutState) {
                            CutState.CUT -> "Taillée"
                            CutState.RAW -> "Brute"
                        }}"
                    )
                    if (focusedEntry.cutState == CutState.CUT) {
                        CharacteristicText("Forme : ${focusedEntry.cutShape ?: "N/A"}")
                    }
                    CharacteristicText("Provenance : ${focusedEntry.provenance ?: "N/A"}")
                    CharacteristicText("Description : ${focusedEntry.description ?: "N/A"}")
                }

            }
        },
        confirmButton = {}
    )
}

/**
 * Alias pour utiliser le composant commun [MineralPhotoWithBox].
 *
 * Maintenu pour compatibilité avec les appels existants.
 *
 * @param photoUri URI de la photo
 * @param size Taille de la photo (carré)
 * @param cornerRadius Rayon des coins arrondis
 * @param modifier Modifier additionnel
 */
@Composable
fun MineralPhoto(
    photoUri: String?,
    size: Dp,
    cornerRadius: Dp,
    modifier: Modifier = Modifier
) {
    MineralPhotoWithBox(
        photoUri = photoUri,
        size = size,
        cornerRadius = cornerRadius,
        modifier = modifier
    )
}

/**
 * Section groupant un titre et une liste de caractéristiques.
 *
 * Utilisé pour afficher de manière cohérente les groupes de propriétés
 * (caractéristiques du minéral, du spécimen, etc.).
 *
 * @param title Titre de la section
 * @param content Contenu de la section (composables des caractéristiques)
 */
@Composable
fun CharacteristicsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        content()
    }
}

/**
 * Affiche une ligne de caractéristique avec un style uniforme et une icône appropriée.
 *
 * @param text Texte de la caractéristique (ex: "Couleur : Rose")
 */
/**
 * Affiche une ligne de caractéristique avec un style uniforme.
 *
 * @param text Texte de la caractéristique (ex: "Couleur : Rose")
 */
@Composable
fun CharacteristicText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium)
}
