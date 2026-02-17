package fr.eraglyn.kayoudex.ui.tutorial

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.eraglyn.kayoudex.R
import fr.eraglyn.kayoudex.ServiceLocator
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.ui.settings.PhotoQuality
import fr.eraglyn.kayoudex.ui.utils.DeviceType
import fr.eraglyn.kayoudex.ui.utils.toDeviceType

/**
 * Dialog de tutoriel pour la première utilisation de l'application.
 *
 * Affiche un tutoriel interactif expliquant les fonctionnalités principales,
 * puis demande à l'utilisateur de configurer ses préférences de photos.
 *
 * ## Responsabilités
 * - Guider l'utilisateur lors de la première utilisation
 * - Expliquer les fonctionnalités principales
 * - Permettre la configuration initiale des préférences photos
 * - S'adapter à la taille de l'écran (responsive)
 *
 * ## Architecture
 * Fait partie de la couche PRESENTATION (Compose UI)
 * - Dépend de : [SettingsDataStore], [PhotoQuality]
 * - Appelé par : HomeRoute (fonction composable de l'écran d'accueil)
 *
 * ## Pipeline
 * 1. Affiche les pages de tutoriel (5 pages)
 * 2. Affiche la page de configuration des préférences photos
 * 3. Enregistre les préférences et marque le tutoriel comme complété
 *
 * @param windowSizeClass Classe de taille de fenêtre pour l'adaptation responsive
 * @param onDismiss Callback appelé lorsque le tutoriel est terminé
 * @param onPhotoQualitySelected Callback appelé avec la qualité photo sélectionnée
 *
 * @see SettingsDataStore
 * @see PhotoQuality
 */
@Composable
fun TutorialDialog(
    windowSizeClass: WindowSizeClass,
    onDismiss: () -> Unit,
    onPhotoQualitySelected: (Int) -> Unit
) {
    val context = LocalContext.current
    val settingsDataStore = ServiceLocator.provideSettingsDataStore(context)
    val currentPhotoQuality by settingsDataStore.photoQuality.collectAsState(initial = SettingsDataStore.QUALITY_MEDIUM)

    // Récupérer explicitement la configuration pour forcer la recomposition lors du changement d'orientation
    val configuration = LocalConfiguration.current
    val deviceType = remember(windowSizeClass.widthSizeClass, configuration.orientation) {
        windowSizeClass.toDeviceType(configuration)
    }

    var currentPage by remember { mutableIntStateOf(0) }
    var selectedQuality by remember(currentPhotoQuality) { mutableIntStateOf(currentPhotoQuality) }

    // Adapter la largeur maximale selon le type d'appareil
    val maxWidth = when (deviceType) {
        DeviceType.COMPACT -> 600.dp   // Téléphone portrait : utilise presque toute la largeur
        DeviceType.MEDIUM -> 900.dp    // Téléphone paysage / petite tablette : beaucoup plus large
        DeviceType.EXPANDED -> 1100.dp // Tablette / grand écran : très large pour profiter de l'espace
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = maxWidth),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (currentPage) {
                        0 -> "Bienvenue dans"
                        1 -> "Afficher les minéraux"
                        2 -> "Organiser vos minéraux"
                        3 -> "Gérer vos spécimens"
                        4 -> "Personnaliser l'application"
                        else -> "Configuration initiale"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fermer",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (currentPage) {
                    0 -> WelcomePage()
                    1 -> DatabaseManagementPage(deviceType)
                    2 -> OrganizationPage(deviceType)
                    3 -> SpecimenManagementPage(deviceType)
                    4 -> CustomizationPage(deviceType)
                    5 -> PhotoQualityPage(
                        selectedQuality = selectedQuality,
                        onQualitySelected = { selectedQuality = it }
                    )
                }

                // Indicateur de page
                if (currentPage < 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(5) { index ->
                            Text(
                                text = "●",
                                color = if (index == currentPage)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (index < 4) {
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (currentPage < 5) {
                        currentPage++
                    } else {
                        // Sauvegarder la qualité et terminer
                        onPhotoQualitySelected(selectedQuality)
                        onDismiss()
                    }
                }
            ) {
                Text(
                    when (currentPage) {
                        5 -> "Terminer"
                        else -> "Suivant"
                    }
                )
            }
        },
        dismissButton = if (currentPage > 0 && currentPage < 5) {
            {
                TextButton(onClick = { currentPage-- }) {
                    Text("Précédent")
                }
            }
        } else null
    )
}

/**
 * Page d'accueil du tutoriel.
 */
@Composable
private fun WelcomePage() {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Titre avec icônes géode comme dans la TopBar
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.geode_icon),
                contentDescription = "Icône géode",
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.size(12.dp))
            Text(
                text = "KayouDex",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.size(12.dp))
            Image(
                painter = painterResource(id = R.drawable.geode_icon),
                contentDescription = "Icône géode",
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "KayouDex est l'outil idéal pour gérer votre collection de minéraux et de pierres précieuses.",
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            text = "Ce tutoriel va vous guider à travers les fonctionnalités principales de l'application.",
            style = MaterialTheme.typography.bodyMedium
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Text(
                text = "L'application est préinitialisée avec une collection de minéraux que vous pouvez compléter à votre guise. Vous pouvez ajouter vos propres spécimens pour chaque minéral.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

/**
 * Page expliquant la gestion de la base de données de minéraux.
 */
@Composable
private fun DatabaseManagementPage(deviceType: DeviceType) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Accédez à une base de données extensible de minéraux et roches en tout genre.",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        ResponsiveLayout(
            deviceType = deviceType,
            leftContent = {
                Text(
                    text = "Ajoutez de nouveaux minéraux :",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                TutorialItem(
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = "Cliquez sur le bouton '+' dans l'écran d'accueil pour ajouter un nouveau minéral avec ses propriétés : nom, famille, système cristallin, dureté, indices optiques, etc."
                )
            },
            rightContent = {
                Text(
                    text = "Gérez vos minéraux :",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                TutorialItem(
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    text = "Modifiez les caractéristiques d'un minéral avec le bouton d'édition"
                )

                TutorialItem(
                    icon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    text = "Activez le mode suppression pour retirer des minéraux de la base"
                )
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Text(
                text = "Attention : La suppression d'un minéral supprime également tous ses spécimens associés.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

/**
 * Page expliquant l'organisation des minéraux.
 */
@Composable
private fun OrganizationPage(deviceType: DeviceType) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Consultez vos spécimens :",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Cliquez sur un minéral pour accéder à sa page détaillée avec tous vos spécimens collectés",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 16.dp)
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        ResponsiveLayout(
            deviceType = deviceType,
            leftContent = {
                Text(
                    text = "Triez votre collection :",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                TutorialItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    text = "Utilisez les filtres pour trier par : Famille, Dureté, Indice optique, Biréfringence, Système cristallin, ou Statut de collection"
                )
            },
            rightContent = {
                Text(
                    text = "Recherchez rapidement :",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                TutorialItem(
                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                    text = "La barre de recherche vous permet de trouver un minéral par son nom, famille, système cristallin ou biréfringence"
                )
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            )
        ) {
            Text(
                text = "Info : Les cadres des minéraux et familles changent de couleur quand vous collectez des spécimens.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

/**
 * Page expliquant la gestion des spécimens.
 */
@Composable
private fun SpecimenManagementPage(deviceType: DeviceType) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Une fois sur la page d'un minéral :",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        ResponsiveLayout(
            deviceType = deviceType,
            leftContent = {
                Text(
                    text = "Ajoutez vos spécimens :",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                TutorialItem(
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = "Cliquez sur le bouton '+' pour ajouter un nouveau spécimen. Prenez une photo ou sélectionnez-en une depuis votre galerie, puis renseignez les caractéristiques : couleur, état (brut/taillé), forme, provenance..."
                )
            },
            rightContent = {
                Text(
                    text = "Gérez vos spécimens :",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                TutorialItem(
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    text = "Modifiez un spécimen existant en cliquant sur le bouton d'édition"
                )

                TutorialItem(
                    icon = { Icon(Icons.Default.Delete, contentDescription = null) },
                    text = "Supprimez un spécimen avec le bouton de suppression"
                )
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Text(
                text = "Astuce : Vous pouvez cliquer sur le cadre en haut ou sur un spécimen dans votre liste pour afficher ses détails en plus gros.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

/**
 * Page expliquant la personnalisation.
 */
@Composable
private fun CustomizationPage(deviceType: DeviceType) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Paramètres de l'application :",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        TutorialItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            text = "Accès aux paramètres depuis l'icône rouage dans la barre supérieure"
        )

        Text(
            text = "Dans les paramètres, vous pouvez :",
            style = MaterialTheme.typography.bodyMedium
        )

        Column(
            modifier = Modifier.padding(start = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("• Modifier la qualité de compression des photos", style = MaterialTheme.typography.bodyMedium)
            Text("• Voir l'espace disque utilisé", style = MaterialTheme.typography.bodyMedium)
            Text("• Consulter les statistiques de votre collection", style = MaterialTheme.typography.bodyMedium)
            Text("• Réinitialiser ou vider la base de données", style = MaterialTheme.typography.bodyMedium)
            Text("• Relancer le tutoriel à tout moment", style = MaterialTheme.typography.bodyMedium)
            Text("• Voir la version de l'application", style = MaterialTheme.typography.bodyMedium)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Text(
                text = "Attention : La réinitialisation supprime tous vos spécimens mais recharge les minéraux par défaut.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

/**
 * Page de configuration de la qualité photo.
 */
@Composable
private fun PhotoQualityPage(
    selectedQuality: Int,
    onQualitySelected: (Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Configurez la qualité des photos :",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Choisissez la qualité de compression pour les photos de vos spécimens. Un taux plus élevé offre une meilleure qualité mais utilise plus d'espace de stockage.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        PhotoQualityOption(
            label = "Faible (60%)",
            description = "Économise l'espace de stockage",
            quality = SettingsDataStore.QUALITY_LOW,
            currentQuality = selectedQuality,
            onSelect = { onQualitySelected(SettingsDataStore.QUALITY_LOW) }
        )

        PhotoQualityOption(
            label = "Moyenne (80%)",
            description = "Équilibre entre qualité et espace (recommandé)",
            quality = SettingsDataStore.QUALITY_MEDIUM,
            currentQuality = selectedQuality,
            onSelect = { onQualitySelected(SettingsDataStore.QUALITY_MEDIUM) }
        )

        PhotoQualityOption(
            label = "Haute (95%)",
            description = "Meilleure qualité, utilise plus d'espace",
            quality = SettingsDataStore.QUALITY_HIGH,
            currentQuality = selectedQuality,
            onSelect = { onQualitySelected(SettingsDataStore.QUALITY_HIGH) }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Text(
                text = "Vous pourrez modifier ce paramètre à tout moment dans les Paramètres.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

/**
 * Item de tutoriel avec icône et texte.
 */
@Composable
private fun TutorialItem(
    icon: @Composable () -> Unit,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Composable helper pour créer une disposition responsive.
 * En mode Compact, affiche en colonne simple.
 * En mode Medium/Expanded, affiche en 2 colonnes.
 */
@Composable
private fun ResponsiveLayout(
    deviceType: DeviceType,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit
) {
    when (deviceType) {
        DeviceType.COMPACT -> {
            // Mode portrait : tout en colonne
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                leftContent()
                rightContent()
            }
        }
        DeviceType.MEDIUM, DeviceType.EXPANDED -> {
            // Mode paysage/tablette : disposition en 2 colonnes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    leftContent()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rightContent()
                }
            }
        }
    }
}

/**
 * Option de sélection de qualité photo.
 */
@Composable
private fun PhotoQualityOption(
    label: String,
    description: String,
    quality: Int,
    currentQuality: Int,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = currentQuality == quality,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
