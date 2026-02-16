package fr.eraglyn.kayoudex.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.eraglyn.kayoudex.R

/**
 * Composants UI réutilisables à travers l'application.
 *
 * Ce fichier contient les composants Jetpack Compose qui sont utilisés
 * dans plusieurs écrans pour garantir une cohérence visuelle et réduire
 * la duplication de code.
 *
 * ## Responsabilités
 * - TopAppBar avec logo géode centralisé
 * - Dialogs d'erreur standardisés
 * - Autres composants UI communs
 *
 * ## Architecture
 * Composants UI réutilisables (Stateless Composables)
 * - Utilisés par : Tous les écrans de l'application
 * - Garantit la cohérence visuelle de l'application
 */

/**
 * TopAppBar centralisée avec le logo géode de KayouDex.
 *
 * Ce composant affiche une barre d'application Material3 avec :
 * - Le logo de l'application (géode) à gauche
 * - Le titre "KayouDex" centré
 * - Le logo de l'application (géode) à droite
 * - Actions optionnelles à droite (settings, retour, etc.)
 *
 * @param navigationIcon Icône de navigation (généralement retour)
 * @param onNavigationClick Action au clic sur l'icône de navigation
 * @param actions Actions additionnelles (settings, etc.)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KayouDexTopAppBar(
    navigationIcon: ImageVector? = null,
    onNavigationClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    CenterAlignedTopAppBar(
        title = {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.geode_icon),
                    contentDescription = "Icône géode",
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "KayouDex",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Spacer(Modifier.size(8.dp))
                Image(
                    painter = painterResource(id = R.drawable.geode_icon),
                    contentDescription = "Icône géode",
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        navigationIcon = {
            if (navigationIcon != null && onNavigationClick != null) {
                IconButton(onClick = onNavigationClick) {
                    Icon(
                        imageVector = navigationIcon,
                        contentDescription = "Navigation",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

/**
 * Dialog d'erreur standardisé pour l'application.
 *
 * Affiche un AlertDialog Material3 avec un message d'erreur.
 * Utilisé de manière cohérente dans tous les écrans.
 *
 * @param errorMessage Message d'erreur à afficher (null = pas d'erreur)
 * @param onDismiss Callback appelé quand l'utilisateur ferme le dialog
 */
@Composable
fun ErrorDialog(
    errorMessage: String?,
    onDismiss: () -> Unit
) {
    errorMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Erreur") },
            text = { Text(msg) },
            confirmButton = {
                Button(onClick = onDismiss) {
                    Text("OK")
                }
            }
        )
    }
}

/**
 * Dialog de confirmation standardisé pour les actions destructives.
 *
 * @param visible Afficher ou masquer le dialog
 * @param title Titre du dialog
 * @param message Message de confirmation
 * @param confirmButtonText Texte du bouton de confirmation
 * @param onConfirm Action à effectuer si l'utilisateur confirme
 * @param onDismiss Action à effectuer si l'utilisateur annule
 */
@Composable
fun ConfirmationDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmButtonText: String = "Confirmer",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (visible) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                Button(onClick = onConfirm) {
                    Text(confirmButtonText)
                }
            },
            dismissButton = {
                Button(onClick = onDismiss) {
                    Text("Annuler")
                }
            }
        )
    }
}
