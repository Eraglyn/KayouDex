package fr.eraglyn.kayoudex.ui.utils

/**
 * Utilitaires pour la manipulation de chaînes de caractères.
 *
 * Ce fichier centralise les fonctions de traitement des chaînes.
 *
 * ## Responsabilités
 * - Normalisation des chaînes (suppression d'accents)
 * - Formatage des chaînes pour la recherche
 *
 * ## Architecture
 * Utilitaires purs (fonctions sans état)
 * - Utilisés par : HomeScreen (recherche)
 */

/**
 * Normalise une chaîne de caractères en retirant les accents et en remplaçant ç par c.
 * Utilisé pour les recherches insensibles aux accents.
 *
 * Exemples :
 * - "éléphant" -> "elephant"
 * - "français" -> "francais"
 * - "Château" -> "Chateau"
 *
 * @param input La chaîne à normaliser
 * @return La chaîne normalisée sans accents
 */
fun normalizeString(input: String): String {
    return input
        .replace("é", "e", ignoreCase = true)
        .replace("è", "e", ignoreCase = true)
        .replace("ê", "e", ignoreCase = true)
        .replace("ë", "e", ignoreCase = true)
        .replace("à", "a", ignoreCase = true)
        .replace("â", "a", ignoreCase = true)
        .replace("ä", "a", ignoreCase = true)
        .replace("î", "i", ignoreCase = true)
        .replace("ï", "i", ignoreCase = true)
        .replace("ô", "o", ignoreCase = true)
        .replace("ö", "o", ignoreCase = true)
        .replace("ù", "u", ignoreCase = true)
        .replace("û", "u", ignoreCase = true)
        .replace("ü", "u", ignoreCase = true)
        .replace("ç", "c", ignoreCase = true)
        .replace("œ", "oe", ignoreCase = true)
        .replace("æ", "ae", ignoreCase = true)
}
