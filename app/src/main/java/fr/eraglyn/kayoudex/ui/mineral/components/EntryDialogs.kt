// File: app/src/main/java/fr/eraglyn/kayoudex/ui/mineral/components/EntryDialogs.kt
package fr.eraglyn.kayoudex.ui.mineral.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.CutState

@Composable
fun AddEntryDialog(
    mineralId: Long,
    onDismiss: () -> Unit,
    onConfirm: (CollectionEntryCreate) -> Unit
) {
    var color by remember { mutableStateOf("") }
    var cutState by remember { mutableStateOf(CutState.RAW) }
    var cutShape by remember { mutableStateOf("") }
    var fantasyNotch by remember { mutableStateOf(false) }
    var photoUri by remember { mutableStateOf("") }

    var formError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter une entrée") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Couleur") },
                    singleLine = true
                )

                CutStateSelector(
                    selected = cutState,
                    onSelected = { cutState = it }
                )

                OutlinedTextField(
                    value = cutShape,
                    onValueChange = { cutShape = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Forme (si taillée)") },
                    singleLine = true,
                    enabled = cutState == CutState.CUT
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Entaille fantaisie", modifier = Modifier.weight(1f))
                    Switch(
                        checked = fantasyNotch,
                        onCheckedChange = { fantasyNotch = it }
                    )
                }

                OutlinedTextField(
                    value = photoUri,
                    onValueChange = { photoUri = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Photo URI (optionnel)") },
                    singleLine = true
                )

                formError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                formError = validateEntry(cutState, cutShape)
                if (formError == null) {
                    onConfirm(
                        CollectionEntryCreate(
                            mineralId = mineralId,
                            photoUri = photoUri.trim().ifBlank { null },
                            color = color.trim().ifBlank { null },
                            cutState = cutState,
                            cutShape = cutShape.trim().ifBlank { null },
                            fantasyNotch = fantasyNotch
                        )
                    )
                }
            }) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
fun EditEntryDialog(
    entry: CollectionEntry,
    onDismiss: () -> Unit,
    onConfirm: (CollectionEntry) -> Unit
) {
    var color by remember { mutableStateOf(entry.color.orEmpty()) }
    var cutState by remember { mutableStateOf(entry.cutState) }
    var cutShape by remember { mutableStateOf(entry.cutShape.orEmpty()) }
    var fantasyNotch by remember { mutableStateOf(entry.fantasyNotch) }
    var photoUri by remember { mutableStateOf(entry.photoUri.orEmpty()) }

    var formError by remember { mutableStateOf<String?>(null) }

    // Si on repasse en RAW, on peut vider la forme automatiquement
    LaunchedEffect(cutState) {
        if (cutState == CutState.RAW) cutShape = ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier l'entrée") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Couleur") },
                    singleLine = true
                )

                CutStateSelector(
                    selected = cutState,
                    onSelected = { cutState = it }
                )

                OutlinedTextField(
                    value = cutShape,
                    onValueChange = { cutShape = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Forme (si taillée)") },
                    singleLine = true,
                    enabled = cutState == CutState.CUT
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Entaille fantaisie", modifier = Modifier.weight(1f))
                    Switch(
                        checked = fantasyNotch,
                        onCheckedChange = { fantasyNotch = it }
                    )
                }

                OutlinedTextField(
                    value = photoUri,
                    onValueChange = { photoUri = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Photo URI (optionnel)") },
                    singleLine = true
                )

                formError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                formError = validateEntry(cutState, cutShape)
                if (formError == null) {
                    onConfirm(
                        entry.copy(
                            photoUri = photoUri.trim().ifBlank { null },
                            color = color.trim().ifBlank { null },
                            cutState = cutState,
                            cutShape = cutShape.trim().ifBlank { null },
                            fantasyNotch = fantasyNotch
                        )
                    )
                }
            }) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}

@Composable
private fun CutStateSelector(
    selected: CutState,
    onSelected: (CutState) -> Unit
) {
    Column {
        Text("État")
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = selected == CutState.RAW,
                    onClick = { onSelected(CutState.RAW) }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected == CutState.RAW,
                onClick = { onSelected(CutState.RAW) }
            )
            Text("Brute")
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(
                    selected = selected == CutState.CUT,
                    onClick = { onSelected(CutState.CUT) }
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected == CutState.CUT,
                onClick = { onSelected(CutState.CUT) }
            )
            Text("Taillée")
        }
    }
}

private fun validateEntry(cutState: CutState, cutShape: String): String? {
    return if (cutState == CutState.CUT && cutShape.isBlank()) {
        "La forme est obligatoire pour une pierre taillée."
    } else {
        null
    }
}
