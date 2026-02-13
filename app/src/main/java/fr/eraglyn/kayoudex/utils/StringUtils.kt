package fr.eraglyn.kayoudex.utils

/**
 * Normalise une chaîne de caractères en mettant la première lettre en majuscule
 * et le reste en minuscules.
 *
 * Gère correctement les caractères accentués (é, è, à, etc.).
 * Utilisé pour normaliser les noms de minéraux et de familles afin d'éviter les doublons de casse.
 *
 * @receiver La chaîne à normaliser
 * @return La chaîne normalisée
 *
 * @sample
 * ```
 * "quartz".capitalizeFirstLetter()      // "Quartz"
 * "AMÉTHYSTE".capitalizeFirstLetter()   // "Améthyste"
 * "calcite".capitalizeFirstLetter()     // "Calcite"
 * "".capitalizeFirstLetter()            // ""
 * ```
 */
fun String.capitalizeFirstLetter(): String {
    return this.lowercase().replaceFirstChar {
        if (it.isLowerCase()) it.titlecase() else it.toString()
    }
}
