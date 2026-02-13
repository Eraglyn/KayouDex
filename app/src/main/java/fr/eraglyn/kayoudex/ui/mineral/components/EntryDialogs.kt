// File: app/src/main/java/fr/eraglyn/kayoudex/ui/mineral/components/EntryDialogs.kt
package fr.eraglyn.kayoudex.ui.mineral.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import fr.eraglyn.kayoudex.R
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.utils.PhotoManager
import fr.eraglyn.kayoudex.utils.capitalizeFirstLetter

@Composable
fun AddEntryDialog(
    mineralId: Long,
    onDismiss: () -> Unit,
    onConfirm: (CollectionEntryCreate) -> Unit
) {
    val context = LocalContext.current

    var color by remember { mutableStateOf("") }
    var cutState by remember { mutableStateOf(CutState.RAW) }
    var cutShape by remember { mutableStateOf("") }
    var provenance by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var tempSelectedUri by remember { mutableStateOf<Uri?>(null) }

    var formError by remember { mutableStateOf<String?>(null) }

    // Demande de permission pour accéder aux photos
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            formError = "Permission refusée pour accéder aux photos"
        }
    }

    // Sélecteur de photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Copier la photo dans le stockage interne
            val internalPath = PhotoManager.copyPhotoToInternalStorage(context, it)
            if (internalPath != null) {
                photoUri = internalPath
                tempSelectedUri = it
                formError = null
            } else {
                formError = "Erreur lors de la copie de la photo"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter une entrée") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it.capitalizeFirstLetter() },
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
                    onValueChange = { cutShape = it.capitalizeFirstLetter() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Forme (si taillée)") },
                    singleLine = true,
                    enabled = cutState == CutState.CUT
                )

                OutlinedTextField(
                    value = provenance,
                    onValueChange = { provenance = it.capitalizeFirstLetter() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Provenance") },
                    singleLine = true
                )

                // Section photo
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
                            placeholder = painterResource(R.drawable.inconnu),
                            error = painterResource(R.drawable.inconnu),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.inconnu),
                            contentDescription = "Aucune photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                // Vérifier la permission
                                when {
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        permission
                                    ) == PackageManager.PERMISSION_GRANTED -> {
                                        photoPickerLauncher.launch("image/*")
                                    }
                                    else -> {
                                        permissionLauncher.launch(permission)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Choisir une photo")
                        }

                        if (photoUri != null) {
                            OutlinedButton(
                                onClick = {
                                    // Supprimer la photo temporaire
                                    photoUri?.let { PhotoManager.deletePhoto(it) }
                                    photoUri = null
                                    tempSelectedUri = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Supprimer")
                            }
                        }
                    }
                }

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
                            photoUri = photoUri,
                            color = color.trim().ifBlank { null },
                            cutState = cutState,
                            cutShape = cutShape.trim().ifBlank { null },
                            provenance = provenance.trim().ifBlank { null }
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
    val context = LocalContext.current

    var color by remember { mutableStateOf(entry.color.orEmpty()) }
    var cutState by remember { mutableStateOf(entry.cutState) }
    var cutShape by remember { mutableStateOf(entry.cutShape.orEmpty()) }
    var provenance by remember { mutableStateOf(entry.provenance.orEmpty()) }
    var photoUri by remember { mutableStateOf<String?>(entry.photoUri) }
    var tempSelectedUri by remember { mutableStateOf<Uri?>(null) }
    val originalPhotoUri = remember { entry.photoUri }

    var formError by remember { mutableStateOf<String?>(null) }

    // Si on repasse en RAW, on peut vider la forme automatiquement
    LaunchedEffect(cutState) {
        if (cutState == CutState.RAW) cutShape = ""
    }

    // Demande de permission pour accéder aux photos
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            formError = "Permission refusée pour accéder aux photos"
        }
    }

    // Sélecteur de photo
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Supprimer l'ancienne photo si elle a changé
            if (photoUri != null && photoUri != originalPhotoUri) {
                PhotoManager.deletePhoto(photoUri)
            }

            // Copier la nouvelle photo
            val internalPath = PhotoManager.copyPhotoToInternalStorage(context, it)
            if (internalPath != null) {
                photoUri = internalPath
                tempSelectedUri = it
                formError = null
            } else {
                formError = "Erreur lors de la copie de la photo"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier l'entrée") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = color,
                    onValueChange = { color = it.capitalizeFirstLetter() },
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
                    onValueChange = { cutShape = it.capitalizeFirstLetter() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Forme (si taillée)") },
                    singleLine = true,
                    enabled = cutState == CutState.CUT
                )

                OutlinedTextField(
                    value = provenance,
                    onValueChange = { provenance = it.capitalizeFirstLetter() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Provenance") },
                    singleLine = true
                )

                // Section photo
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
                            placeholder = painterResource(R.drawable.inconnu),
                            error = painterResource(R.drawable.inconnu),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.inconnu),
                            contentDescription = "Aucune photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                // Vérifier la permission
                                when {
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        permission
                                    ) == PackageManager.PERMISSION_GRANTED -> {
                                        photoPickerLauncher.launch("image/*")
                                    }
                                    else -> {
                                        permissionLauncher.launch(permission)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Choisir une photo")
                        }

                        if (photoUri != null) {
                            OutlinedButton(
                                onClick = {
                                    // Supprimer la photo si ce n'est pas l'originale
                                    if (photoUri != originalPhotoUri) {
                                        photoUri?.let { PhotoManager.deletePhoto(it) }
                                    }
                                    photoUri = null
                                    tempSelectedUri = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Supprimer")
                            }
                        }
                    }
                }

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
                    // Supprimer l'ancienne photo si elle a changé
                    if (originalPhotoUri != null && photoUri != originalPhotoUri) {
                        PhotoManager.deletePhoto(originalPhotoUri)
                    }

                    onConfirm(
                        entry.copy(
                            photoUri = photoUri,
                            color = color.trim().ifBlank { null },
                            cutState = cutState,
                            cutShape = cutShape.trim().ifBlank { null },
                            provenance = provenance.trim().ifBlank { null }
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
