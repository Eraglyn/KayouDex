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
 * - "Château" -> "chateau"
 *
 * @param input La chaîne à normaliser
 * @return La chaîne normalisée sans accents (en minuscules)
 */
fun normalizeString(input: String): String {
    return input.lowercase()
        .replace("é", "e")
        .replace("è", "e")
        .replace("ê", "e")
        .replace("ë", "e")
        .replace("à", "a")
        .replace("â", "a")
        .replace("ä", "a")
        .replace("î", "i")
        .replace("ï", "i")
        .replace("ô", "o")
        .replace("ö", "o")
        .replace("ù", "u")
        .replace("û", "u")
        .replace("ü", "u")
        .replace("ç", "c")
        .replace("œ", "oe")
        .replace("æ", "ae")
}
