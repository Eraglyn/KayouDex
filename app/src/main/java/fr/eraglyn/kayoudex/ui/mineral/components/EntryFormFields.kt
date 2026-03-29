package fr.eraglyn.kayoudex.ui.mineral.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.utils.capitalizeFirstLetter

/**
 * Composant réutilisable pour les champs du formulaire d'entrée.
 *
 * Utilisé à la fois dans AddEntryDialog et EditEntryDialog pour éviter la duplication.
 *
 * @param color Valeur du champ couleur
 * @param onColorChange Callback quand la couleur change
 * @param cutState État de taille (RAW/CUT)
 * @param onCutStateChange Callback quand l'état change
 * @param cutShape Forme de la taille
 * @param onCutShapeChange Callback quand la forme change
 * @param provenance Provenance de la pierre
 * @param onProvenanceChange Callback quand la provenance change
 * @param description Description de la pierre
 * @param onDescriptionChange Callback quand la description change
 */
@Composable
fun EntryFormFields(
    color: String,
    onColorChange: (String) -> Unit,
    cutState: CutState,
    onCutStateChange: (CutState) -> Unit,
    cutShape: String,
    onCutShapeChange: (String) -> Unit,
    provenance: String,
    onProvenanceChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = color,
            onValueChange = { onColorChange(it.capitalizeFirstLetter()) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Couleur") },
            singleLine = true
        )

        CutStateSelector(
            selected = cutState,
            onSelected = onCutStateChange
        )

        OutlinedTextField(
            value = cutShape,
            onValueChange = { onCutShapeChange(it.capitalizeFirstLetter()) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Forme (si taillée)") },
            singleLine = true,
            enabled = cutState == CutState.CUT
        )

        OutlinedTextField(
            value = provenance,
            onValueChange = { onProvenanceChange(it.capitalizeFirstLetter()) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Provenance") },
            singleLine = true
        )

        OutlinedTextField(
            value = description,
            onValueChange = { onDescriptionChange(it.capitalizeFirstLetter()) },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            label = { Text("Description") },
            singleLine = false,
            maxLines = 4
        )
    }
}
