package fr.eraglyn.kayoudex.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.eraglyn.kayoudex.utils.capitalizeFirstLetter

/**
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * AddMineralDialog.kt - Dialog d'ajout d'un nouveau minéral
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Afficher un formulaire pour créer un nouveau minéral
 * - Gérer la sélection/création de famille
 * - Valider les entrées utilisateur
 * - Normaliser automatiquement les champs texte (capitalizeFirstLetter)
 * - Parser les nombres (dureté, indices optiques)
 *
 * ARCHITECTURE :
 * Composant UI réutilisable (Stateful Composable)
 * - Géré par : HomeScreen
 * - Appelle : HomeViewModel.addMineral() via callback onConfirm
 * - Utilise : StringUtils.capitalizeFirstLetter() pour normalisation
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * PIPELINE D'UTILISATION :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * 1. HomeScreen : showAddMineralDialog = true
 *    └─→ AddMineralDialog(visible = true)
 *
 * 2. Utilisateur remplit le formulaire
 *    ├─→ Champs String : normalisation automatique (capitalizeFirstLetter)
 *    ├─→ Champs numériques : texte libre (parsing à la validation)
 *    └─→ Famille : choix entre existante ou nouvelle
 *
 * 3. Utilisateur clique "Ajouter"
 *    ├─→ Validation des champs
 *    ├─→ Parsing des nombres
 *    ├─→ Si erreur : affichage message d'erreur
 *    └─→ Si OK : onConfirm(AddMineralForm)
 *        └─→ HomeViewModel.addMineral()
 *            └─→ Repository.addMineral()
 *                ├─→ Crée/réutilise la famille
 *                └─→ Crée le minéral
 *
 * 4. Dialog se ferme automatiquement
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * MODÈLE DE DONNÉES :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * AddMineralForm (data class) :
 * - name : String - Nom du minéral (ex: "Quartz")
 * - familyName : String - Nom de la famille (ex: "Silicates")
 * - crystalSystem : String - Système cristallin (ex: "Hexagonal")
 * - hardness : Double? - Dureté Mohs (optionnel, ex: 7.0)
 * - optical1 : Double? - Indice de réfraction min (optionnel)
 * - optical2 : Double? - Indice de réfraction max (optionnel)
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * FONCTIONNALITÉS :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * 1. DOUBLE MODE FAMILLE
 *    ─────────────────────
 *    - Mode "Famille existante" : Dropdown avec liste des familles
 *    - Mode "Nouvelle famille" : TextField pour créer une nouvelle famille
 *    - Toggle avec TextButton stylisés
 *
 * 2. NORMALISATION AUTOMATIQUE (capitalizeFirstLetter)
 *    ──────────────────────────────────────────────────
 *    - "quartz" → "Quartz"
 *    - "AMÉTHYSTE" → "Améthyste"
 *    - Appliqué sur : name, familyName (nouveau), crystalSystem
 *    - Évite les doublons ("Quartz" vs "quartz")
 *
 * 3. PARSING FLEXIBLE DES NOMBRES
 *    ─────────────────────────────
 *    - parseNullableDouble() :
 *      • Accepte virgule ou point : "7,5" → 7.5
 *      • Champ vide → null (optionnel)
 *      • Invalide → erreur de validation
 *
 * 4. VALIDATION COMPLÈTE
 *    ───────────────────
 *    Champs obligatoires :
 *    - name (nom du minéral)
 *    - familyName (famille existante ou nouvelle)
 *    - crystalSystem (système cristallin)
 *
 *    Champs optionnels :
 *    - hardness, optical1, optical2
 *    - Si remplis, doivent être des nombres valides
 *
 *    Messages d'erreur :
 *    - "Le nom est obligatoire."
 *    - "La famille est obligatoire."
 *    - "Le système cristallin est obligatoire."
 *    - "Dureté invalide."
 *    - "Indice optique 1 invalide."
 *    - "Indice optique 2 invalide."
 *
 * 5. DROPDOWN FAMILLE (ExposedDropdownMenuBox)
 *    ──────────────────────────────────────────
 *    - Affiche toutes les familles existantes
 *    - Si aucune famille : message d'aide pour créer une nouvelle
 *    - Compatible Material3 avec menuAnchor() (API dépréciée mais fonctionnelle)
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * ÉTAT LOCAL (remember) :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - name, newFamily, crystalSystem : Champs texte String
 * - hardnessText, optical1Text, optical2Text : Champs numériques (String avant parsing)
 * - familyModeCreate : Boolean (false = existante, true = nouvelle)
 * - selectedFamily : String (famille sélectionnée dans dropdown)
 * - familyExpanded : Boolean (état d'ouverture du dropdown)
 * - error : String? (message d'erreur de validation)
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * PROPS (Paramètres) :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - visible : Boolean - Affiche/cache le dialog
 * - existingFamilies : List<String> - Liste des familles existantes pour le dropdown
 * - onDismiss : () -> Unit - Callback appelé quand l'utilisateur annule
 * - onConfirm : (AddMineralForm) -> Unit - Callback appelé avec les données validées
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * UX/UI :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - AlertDialog Material3 avec titre, contenu scrollable, boutons
 * - OutlinedTextField pour tous les champs (cohérence visuelle)
 * - Labels avec * pour champs obligatoires
 * - Message d'erreur en rouge sous le formulaire
 * - Boutons "Annuler" / "Ajouter" (standard Material Design)
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * NOTE SUR menuAnchor() :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - L'API menuAnchor() est marquée @Deprecated dans Material3 récent
 * - Nouvelle API : menuAnchor(MenuAnchorType, enabled) pas encore stable
 * - Version actuelle fonctionne parfaitement, migration future à prévoir
 * - Warning non bloquant, code production-ready
 *
 * UTILISÉ PAR :
 * - HomeScreen (via state showAddMineralDialog)
 * ═══════════════════════════════════════════════════════════════════════════════════════
 */

data class AddMineralForm(
    val name: String,
    val familyName: String,
    val crystalSystem: String,
    val hardness: Double?,
    val optical1: Double?,
    val optical2: Double?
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

    var name by remember { mutableStateOf("") }
    var familyModeCreate by remember { mutableStateOf(false) } // false = choisir existante, true = créer nouvelle
    var selectedFamily by remember { mutableStateOf(existingFamilies.firstOrNull().orEmpty()) }
    var newFamily by remember { mutableStateOf("") }

    var crystalSystem by remember { mutableStateOf("") }
    var hardnessText by remember { mutableStateOf("") }
    var optical1Text by remember { mutableStateOf("") }
    var optical2Text by remember { mutableStateOf("") }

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
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

                error?.let {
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
                val trimmedName = name.trim()
                val trimmedCrystal = crystalSystem.trim()
                val family = effectiveFamily

                val hardness = parseNullableDouble(hardnessText)
                val optical1 = parseNullableDouble(optical1Text)
                val optical2 = parseNullableDouble(optical2Text)

                when {
                    trimmedName.isBlank() -> error = "Le nom est obligatoire."
                    family.isBlank() -> error = "La famille est obligatoire."
                    trimmedCrystal.isBlank() -> error = "Le système cristallin est obligatoire."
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
                                optical2 = optical2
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
