// File: app/src/main/java/fr/eraglyn/kayoudex/ui/mineral/components/EntryItem.kt
package fr.eraglyn.kayoudex.ui.mineral.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CutState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EntryItem(
    entry: CollectionEntry,
    isFocused: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val cutStateLabel = when (entry.cutState) {
                    CutState.RAW -> "Brute"
                    CutState.CUT -> "Taillée"
                }

                Text(
                    text = "Couleur : ${entry.color?.takeIf { it.isNotBlank() } ?: "N/A"}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "État : $cutStateLabel" + if (entry.cutState == CutState.CUT) " (${entry.cutShape ?: "N/A"})" else "",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Forme : ${entry.cutShape?.takeIf { it.isNotBlank() } ?: "N/A"}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Provenance : ${entry.provenance?.takeIf { it.isNotBlank() } ?: "N/A"}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Ajouté le : ${entry.createdAt.asReadableDate()}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Modifier l'entrée"
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Supprimer l'entrée"
                    )
                }
            }
        }
    }
}

private fun Long.asReadableDate(): String {
    return try {
        val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        formatter.format(Date(this))
    } catch (_: Exception) {
        "N/A"
    }
}
