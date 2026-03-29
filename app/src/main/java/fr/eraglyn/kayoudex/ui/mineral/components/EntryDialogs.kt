// File: app/src/main/java/fr/eraglyn/kayoudex/ui/mineral/components/EntryDialogs.kt
package fr.eraglyn.kayoudex.ui.mineral.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.utils.PhotoManager

@Composable
fun AddEntryDialog(
    mineralId: Long,
    onDismiss: () -> Unit,
    onConfirm: (CollectionEntryCreate) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp


    var color by remember { mutableStateOf("") }
    var cutState by remember { mutableStateOf(CutState.RAW) }
    var cutShape by remember { mutableStateOf("") }
    var provenance by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var tempSelectedUri by remember { mutableStateOf<Uri?>(null) }

    var formError by remember { mutableStateOf<String?>(null) }

    // Si on repasse en RAW, on vide la forme automatiquement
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
        modifier = Modifier.fillMaxWidth(0.9f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        text = {
            // Layout adaptatif : colonnes multiples si assez d'espace
            val shouldUseMultiColumn = screenWidth > 600.dp

            if (shouldUseMultiColumn) {
                // Layout 2 colonnes
                Row(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Colonne 1 : Couleur, État, Forme
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EntryFormFields(
                            color = color,
                            onColorChange = { color = it },
                            cutState = cutState,
                            onCutStateChange = { cutState = it },
                            cutShape = cutShape,
                            onCutShapeChange = { cutShape = it },
                            provenance = "",
                            onProvenanceChange = {},
                            description = "",
                            onDescriptionChange = {}
                        )
                    }

                    // Colonne 2 : Photo, Provenance, Description, Erreurs
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EntryPhotoSection(
                            photoUri = photoUri,
                            tempSelectedUri = tempSelectedUri,
                            onSelectPhoto = {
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
                            onDeletePhoto = {
                                photoUri?.let { PhotoManager.deletePhoto(it) }
                                photoUri = null
                                tempSelectedUri = null
                            }
                        )

                        formError?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                // Layout simple colonne (compact)
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EntryFormFields(
                        color = color,
                        onColorChange = { color = it },
                        cutState = cutState,
                        onCutStateChange = { cutState = it },
                        cutShape = cutShape,
                        onCutShapeChange = { cutShape = it },
                        provenance = provenance,
                        onProvenanceChange = { provenance = it },
                        description = description,
                        onDescriptionChange = { description = it }
                    )

                    EntryPhotoSection(
                        photoUri = photoUri,
                        tempSelectedUri = tempSelectedUri,
                        onSelectPhoto = {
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
                        onDeletePhoto = {
                            photoUri?.let { PhotoManager.deletePhoto(it) }
                            photoUri = null
                            tempSelectedUri = null
                        }
                    )

                    formError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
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
                            provenance = provenance.trim().ifBlank { null },
                            description = description.trim().ifBlank { null }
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
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp


    var color by remember { mutableStateOf(entry.color.orEmpty()) }
    var cutState by remember { mutableStateOf(entry.cutState) }
    var cutShape by remember { mutableStateOf(entry.cutShape.orEmpty()) }
    var provenance by remember { mutableStateOf(entry.provenance.orEmpty()) }
    var description by remember { mutableStateOf(entry.description.orEmpty()) }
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
        modifier = Modifier.fillMaxWidth(0.9f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        text = {
            // Layout adaptatif : colonnes multiples si assez d'espace
            val shouldUseMultiColumn = screenWidth > 600.dp

            if (shouldUseMultiColumn) {
                // Layout 2 colonnes
                Row(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Colonne 1 : champs texte
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EntryFormFields(
                            color = color,
                            onColorChange = { color = it },
                            cutState = cutState,
                            onCutStateChange = { cutState = it },
                            cutShape = cutShape,
                            onCutShapeChange = { cutShape = it },
                            provenance = provenance,
                            onProvenanceChange = { provenance = it },
                            description = description,
                            onDescriptionChange = { description = it }
                        )
                    }

                    // Colonne 2 : photo et erreurs
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EntryPhotoSection(
                            photoUri = photoUri,
                            tempSelectedUri = tempSelectedUri,
                            onSelectPhoto = {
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
                            onDeletePhoto = {
                                if (photoUri != originalPhotoUri) {
                                    photoUri?.let { PhotoManager.deletePhoto(it) }
                                }
                                photoUri = null
                                tempSelectedUri = null
                            }
                        )

                        formError?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
                // Layout simple colonne (compact)
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EntryFormFields(
                        color = color,
                        onColorChange = { color = it },
                        cutState = cutState,
                        onCutStateChange = { cutState = it },
                        cutShape = cutShape,
                        onCutShapeChange = { cutShape = it },
                        provenance = provenance,
                        onProvenanceChange = { provenance = it },
                        description = description,
                        onDescriptionChange = { description = it }
                    )

                    EntryPhotoSection(
                        photoUri = photoUri,
                        tempSelectedUri = tempSelectedUri,
                        onSelectPhoto = {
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
                        onDeletePhoto = {
                            if (photoUri != originalPhotoUri) {
                                photoUri?.let { PhotoManager.deletePhoto(it) }
                            }
                            photoUri = null
                            tempSelectedUri = null
                        }
                    )

                    formError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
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
                            provenance = provenance.trim().ifBlank { null },
                            description = description.trim().ifBlank { null }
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
internal fun CutStateSelector(
    selected: CutState,
    onSelected: (CutState) -> Unit
) {
    Column {
        Text("État")
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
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
                    .weight(1f)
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
}

private fun validateEntry(cutState: CutState, cutShape: String): String? {
    return if (cutState == CutState.CUT && cutShape.isBlank()) {
        "La forme est obligatoire pour une pierre taillée."
    } else {
        null
    }
}
