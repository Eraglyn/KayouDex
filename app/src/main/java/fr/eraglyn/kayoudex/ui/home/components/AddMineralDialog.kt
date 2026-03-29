package fr.eraglyn.kayoudex.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import fr.eraglyn.kayoudex.utils.capitalizeFirstLetter

/**
 * Dialog d'ajout d'un nouveau minéral.
 *
 * Ce composable affiche un formulaire permettant de créer un nouveau minéral avec :
 * - Double mode famille (existante ou nouvelle)
 * - Normalisation automatique des champs texte (capitalizeFirstLetter)
 * - Validation complète des entrées
 * - Parsing flexible des nombres (virgule ou point acceptés)
 *
 * ## Responsabilités
 * - Afficher un formulaire pour créer un nouveau minéral
 * - Gérer la sélection/création de famille
 * - Valider les entrées utilisateur
 * - Normaliser automatiquement les champs texte
 * - Parser les nombres (dureté, indices optiques)
 *
 * ## Architecture
 * Composant UI réutilisable (Stateful Composable)
 * - Géré par : [HomeScreen]
 * - Appelle : [HomeViewModel.addMineral] via callback onConfirm
 * - Utilise : [capitalizeFirstLetter] pour normalisation
 *
 * ## Pipeline d'utilisation
 * 1. HomeScreen : `showAddMineralDialog = true`
 * 2. Utilisateur remplit le formulaire
 *    - Champs String : normalisation automatique
 *    - Champs numériques : parsing à la validation
 *    - Famille : choix entre existante ou nouvelle
 * 3. Utilisateur clique "Ajouter"
 *    - Validation des champs
 *    - Parsing des nombres
 *    - Si erreur : affichage message d'erreur
 *    - Si OK : `onConfirm(AddMineralForm)` → HomeViewModel → Repository
 * 4. Dialog se ferme automatiquement
 *
 * ## Fonctionnalités principales
 *
 * ### Double mode famille
 * - Mode "Famille existante" : Dropdown avec liste des familles
 * - Mode "Nouvelle famille" : TextField pour créer une nouvelle famille
 * - Toggle avec TextButton stylisés
 *
 * ### Normalisation automatique
 * - "quartz" → "Quartz"
 * - "AMÉTHYSTE" → "Améthyste"
 * - Appliqué sur : name, familyName, crystalSystem
 * - Évite les doublons ("Quartz" vs "quartz")
 *
 * ### Parsing flexible des nombres
 * - `parseNullableDouble()` accepte virgule ou point : "7,5" → 7.5
 * - Champ vide → null (optionnel)
 * - Invalide → erreur de validation
 *
 * ### Validation complète
 * Champs obligatoires : name, familyName, crystalSystem
 * Champs optionnels : hardness, optical1, optical2
 *
 * @param visible Affiche/cache le dialog
 * @param existingFamilies Liste des familles existantes pour le dropdown
 * @param onDismiss Callback appelé quand l'utilisateur annule
 * @param onConfirm Callback appelé avec les données validées
 *
 * @see AddMineralForm
 * @see HomeScreen
 * @see HomeViewModel
 */

/**
 * Modèle de données pour le formulaire d'ajout de minéral.
 *
 * @property name Nom du minéral (ex: "Quartz")
 * @property familyName Nom de la famille (ex: "Silicates")
 * @property crystalSystem Système cristallin (ex: "Hexagonal")
 * @property hardness Dureté Mohs (optionnel, ex: 7.0)
 * @property optical1 Indice de réfraction min (optionnel)
 * @property optical2 Indice de réfraction max (optionnel)
 * @property birefringence Biréfringence (ex: "Isotrope", "Anisotrope", "Opaque")
 */
data class AddMineralForm(
    val name: String,
    val familyName: String,
    val crystalSystem: String,
    val hardness: Double?,
    val optical1: Double?,
    val optical2: Double?,
    val birefringence: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMineralDialog(
    visible: Boolean,
    existingFamilies: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (AddMineralForm) -> Unit
) {
    if (!visible) return

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    var name by remember { mutableStateOf("") }
    var familyModeCreate by remember { mutableStateOf(false) } // false = choisir existante, true = créer nouvelle
    var selectedFamily by remember { mutableStateOf(existingFamilies.firstOrNull().orEmpty()) }
    var newFamily by remember { mutableStateOf("") }

    var crystalSystem by remember { mutableStateOf("") }
    var hardnessText by remember { mutableStateOf("") }
    var optical1Text by remember { mutableStateOf("") }
    var optical2Text by remember { mutableStateOf("") }
    var birefringence by remember { mutableStateOf("") }

    var familyExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun parseNullableDouble(raw: String): Double? {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isBlank()) return null
        return cleaned.toDoubleOrNull()
    }

    val effectiveFamily = if (familyModeCreate) newFamily.trim() else selectedFamily.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter un minéral") },
        modifier = Modifier.fillMaxWidth(0.9f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        text = {
            val shouldUseMultiColumn = screenWidth > 600.dp

            if (shouldUseMultiColumn) {
                // Layout 2 colonnes
                Row(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Colonne 1: Nom et Famille
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.capitalizeFirstLetter() },
                            label = { Text("Nom *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { familyModeCreate = false }) {
                                Text(
                                    text = "Famille existante",
                                    color = if (!familyModeCreate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(onClick = { familyModeCreate = true }) {
                                Text(
                                    text = "Nouvelle famille",
                                    color = if (familyModeCreate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (!familyModeCreate) {
                            ExposedDropdownMenuBox(
                                expanded = familyExpanded,
                                onExpandedChange = { familyExpanded = !familyExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedFamily,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Famille *") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = familyExpanded)
                                    },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                )

                                ExposedDropdownMenu(
                                    expanded = familyExpanded,
                                    onDismissRequest = { familyExpanded = false }
                                ) {
                                    existingFamilies.forEach { family ->
                                        DropdownMenuItem(
                                            text = { Text(family) },
                                            onClick = {
                                                selectedFamily = family
                                                familyExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (existingFamilies.isEmpty()) {
                                Text(
                                    "Aucune famille existante. Passe en mode \"Nouvelle famille\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = newFamily,
                                onValueChange = { newFamily = it.capitalizeFirstLetter() },
                                label = { Text("Nouvelle famille *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Colonne 2: Caractéristiques
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = crystalSystem,
                            onValueChange = { crystalSystem = it.capitalizeFirstLetter() },
                            label = { Text("Système cristallin *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = hardnessText,
                            onValueChange = { hardnessText = it },
                            label = { Text("Dureté (optionnel)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = optical1Text,
                            onValueChange = { optical1Text = it },
                            label = { Text("Indice optique 1 (optionnel)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = optical2Text,
                            onValueChange = { optical2Text = it },
                            label = { Text("Indice optique 2 (optionnel)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = birefringence,
                            onValueChange = { birefringence = it.capitalizeFirstLetter() },
                            label = { Text("Biréfringence *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        error?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.capitalizeFirstLetter() },
                    label = { Text("Nom *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { familyModeCreate = false }) {
                        Text(
                            text = "Famille existante",
                            color = if (!familyModeCreate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(onClick = { familyModeCreate = true }) {
                        Text(
                            text = "Nouvelle famille",
                            color = if (familyModeCreate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!familyModeCreate) {
                    ExposedDropdownMenuBox(
                        expanded = familyExpanded,
                        onExpandedChange = { familyExpanded = !familyExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedFamily,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Famille *") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = familyExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = familyExpanded,
                            onDismissRequest = { familyExpanded = false }
                        ) {
                            existingFamilies.forEach { family ->
                                DropdownMenuItem(
                                    text = { Text(family) },
                                    onClick = {
                                        selectedFamily = family
                                        familyExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (existingFamilies.isEmpty()) {
                        Text(
                            "Aucune famille existante. Passe en mode “Nouvelle famille”.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = newFamily,
                        onValueChange = { newFamily = it.capitalizeFirstLetter() },
                        label = { Text("Nouvelle famille *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = crystalSystem,
                    onValueChange = { crystalSystem = it.capitalizeFirstLetter() },
                    label = { Text("Système cristallin *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = hardnessText,
                    onValueChange = { hardnessText = it },
                    label = { Text("Dureté (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = optical1Text,
                    onValueChange = { optical1Text = it },
                    label = { Text("Indice optique 1 (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = optical2Text,
                    onValueChange = { optical2Text = it },
                    label = { Text("Indice optique 2 (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = birefringence,
                    onValueChange = { birefringence = it.capitalizeFirstLetter() },
                    label = { Text("Biréfringence *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                error?.let {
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
                val trimmedName = name.trim()
                val trimmedCrystal = crystalSystem.trim()
                val trimmedBirefringence = birefringence.trim()
                val family = effectiveFamily.trim()

                val hardness = parseNullableDouble(hardnessText)
                val optical1 = parseNullableDouble(optical1Text)
                val optical2 = parseNullableDouble(optical2Text)

                when {
                    trimmedName.isBlank() -> error = "Le nom est obligatoire."
                    family.isBlank() -> error = "La famille est obligatoire."
                    trimmedCrystal.isBlank() -> error = "Le système cristallin est obligatoire."
                    trimmedBirefringence.isBlank() -> error = "La biréfringence est obligatoire."
                    hardnessText.isNotBlank() && hardness == null ->
                        error = "Dureté invalide."
                    optical1Text.isNotBlank() && optical1 == null ->
                        error = "Indice optique 1 invalide."
                    optical2Text.isNotBlank() && optical2 == null ->
                        error = "Indice optique 2 invalide."
                    else -> {
                        error = null
                        onConfirm(
                            AddMineralForm(
                                name = trimmedName,
                                familyName = family,
                                crystalSystem = trimmedCrystal,
                                hardness = hardness,
                                optical1 = optical1,
                                optical2 = optical2,
                                birefringence = trimmedBirefringence
                            )
                        )
                    }
                }
            }) {
                Text("Ajouter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
