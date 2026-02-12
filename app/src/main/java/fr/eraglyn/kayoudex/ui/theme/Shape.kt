package fr.eraglyn.kayoudex.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Formes personnalisées inspirées des cristaux et roches.
 * Les coins coupés évoquent les facettes des cristaux taillés.
 */
val CaveShapes = Shapes(
    // Petits éléments : coins légèrement coupés (style cristal)
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),

    // Éléments moyens : mix arrondi et coupé (style géode)
    medium = RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 12.dp,
        bottomStart = 12.dp,
        bottomEnd = 4.dp
    ),

    // Grands éléments : coins plus prononcés
    large = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),

    // Extra large : arrondi naturel (style galet)
    extraLarge = RoundedCornerShape(24.dp)
)
