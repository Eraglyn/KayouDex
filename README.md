# KayouDex

Application Android de gestion de collection de minéraux développée en Kotlin avec Jetpack Compose.

## Présentation

KayouDex est une application permettant de gérer une collection personnelle de minéraux. Elle combine un référentiel de minéraux avec leurs caractéristiques minéralogiques et le suivi des spécimens physiques possédés.

### Concept

L'application s'inspire du concept du Pokédex : un catalogue complet de minéraux où l'utilisateur peut enregistrer les pierres qu'il possède réellement. Chaque minéral peut avoir plusieurs spécimens dans la collection, chacun avec ses propres caractéristiques et sa photo.

## Fonctionnalités actuelles

### Gestion du référentiel
- Ajout de minéraux avec leurs propriétés (système cristallin, dureté, indices optiques)
- Organisation par familles minéralogiques (Silicates, Carbonates, etc.)
- Création automatique de nouvelles familles
- Suppression de minéraux avec cascade sur les spécimens

### Gestion de la collection
- Ajout de spécimens pour chaque minéral
- Photos des spécimens (choix depuis la galerie)
- Caractéristiques individuelles :
  - Couleur
  - État (brut ou taillé)
  - Forme de taille (si taillé)
  - Provenance géographique
  - Description libre du spécimen
- Modification et suppression de spécimens
- Système de focus pour visualiser un spécimen particulier

### Interface utilisateur

#### Écran d'accueil
- Statistiques globales (minéraux collectés / total, nombre de familles)
- Recherche en temps réel (par nom, famille, système cristallin, biréfringence)
- Recherche insensible aux accents et à la casse
- Tri personnalisé :
  - Par famille (défaut)
  - Par dureté
  - Par indice optique
  - Par biréfringence
  - Par système cristallin
  - Par statut de collection
- Liste organisée en accordéon dépliable
- Indicateurs visuels de collection (couleurs différentes selon l'état)
- Compteur de spécimens par minéral
- Photo du premier spécimen pour chaque minéral collecté
- Mode suppression pour gérer les minéraux
- Interface responsive (liste/grille selon l'appareil)

#### Écran de détail
- Informations complètes sur le minéral
- Liste de tous les spécimens possédés
- Système de focus sur un spécimen
- Photo et caractéristiques du spécimen en focus
- Vue agrandie cliquable (dialog avec photo en grand format)
- Ajout, modification et suppression de spécimens
- Interface responsive master-detail en mode paysage/tablette

#### Écran des paramètres
- Configuration de la qualité de compression des photos
- Visualisation de l'espace disque utilisé
- Statistiques détaillées de la collection
- Réinitialisation de la base avec données par défaut
- Suppression complète de la base de données
- Relance du tutoriel interactif à tout moment
- Informations sur la version et les crédits

### Fonctionnalités techniques
- Persistance locale avec Room (SQLite)
- Stockage securise des photos en interne
- Mise a jour reactive de l'interface (Flow)
- Validation des saisies
- Normalisation automatique des champs texte
- Theme adapte au contexte (mode clair/sombre)
- Tutoriel interactif au premier lancement
- Configuration initiale des preferences photo
- Preferences utilisateur avec DataStore
- Interface responsive (Compact/Medium/Expanded)
- Adaptation automatique portrait/paysage

## Fonctionnalités à venir

### Court terme
- Export de la collection (JSON/CSV)
- Import de données
- Partage de spécimens

### Long terme
- Synchronisation cloud
- Support multi-langues
- Thèmes personnalisables
- Widget pour l'écran d'accueil

## Technologies utilisées

- **Kotlin 2.0.21** : Langage de développement
- **Jetpack Compose** : Framework UI moderne et déclaratif
- **Material Design 3** : Design system Google
- **Room** : Base de données SQLite
- **Coroutines & Flow** : Programmation asynchrone et réactive
- **Coil** : Chargement et cache d'images
- **Navigation Compose** : Navigation entre écrans

## Installation

### Prérequis
- Android Studio Hedgehog (2023.1.1) ou supérieur
- JDK 17
- Android SDK 34
- Appareil Android 7.0 (API 24) minimum

### Étapes
1. Cloner le dépôt
2. Ouvrir le projet dans Android Studio
3. Synchroniser Gradle
4. Compiler et lancer sur émulateur ou appareil physique

## Utilisation

### Premiere utilisation
Au premier lancement de l'application, un tutoriel interactif guide l'utilisateur a travers les fonctionnalites principales :
1. Presentation de l'application
2. Gestion de la collection (ajout/suppression de specimens)
3. Organisation et recherche de mineraux
4. Parametres de l'application
5. Configuration de la qualite de compression des photos

Cette configuration peut etre modifiee a tout moment dans les Parametres.

### Ajouter un mineral
1. Sur l'écran d'accueil, appuyer sur le bouton "+"
2. Remplir les informations (nom, famille, système cristallin, etc.)
3. La famille peut être choisie parmi les existantes ou créée à la volée
4. Valider

### Ajouter un spécimen
1. Appuyer sur un minéral dans la liste
2. Sur l'écran de détail, appuyer sur "+" dans "Spécimens de collection"
3. Choisir une photo (optionnel) depuis la galerie
4. Remplir les caractéristiques du spécimen
5. Valider

### Voir les détails d'un spécimen
1. Sur l'écran de détail d'un minéral, cliquer sur un spécimen dans la liste
2. Le spécimen passe en focus et s'affiche en haut
3. Cliquer sur le cadre pour ouvrir une vue agrandie avec toutes les informations

### Organiser par familles
1. Sur l'écran d'accueil, cliquer sur une famille
2. La liste des minéraux de cette famille se déplie
3. Les familles complètes (tous les minéraux collectés) sont colorées différemment

## Règles de gestion

- Un minéral appartient à une seule famille
- Un minéral peut avoir 0 à N spécimens dans la collection
- Un minéral est considéré "collecté" dès qu'il possède au moins un spécimen
- Une pierre taillée doit obligatoirement avoir une forme définie
- Les photos sont stockées en interne et supprimées automatiquement avec le spécimen
- Les noms sont normalisés (première lettre majuscule) pour éviter les doublons

## Architecture

L'application suit les principes de Clean Architecture avec une séparation en trois couches :
- **UI** : Écrans Compose et ViewModels
- **Domain** : Modèles métier et interfaces Repository
- **Data** : Implémentation Repository et base de données Room

Pour plus de détails techniques, consulter ARCHITECTURE.md.

## Tests

L'application dispose d'une suite de tests complète couvrant les différentes couches :

### Tests unitaires (JVM)
- **ViewModels** : Tests de la logique métier et des états UI
- **Repository** : Tests avec mocks des DAOs
- **Utilitaires** : Tests des fonctions helper

### Tests instrumentés (Android)
- **DAOs Room** : Tests d'intégration avec la base de données
- **UI Compose** : Tests d'interface utilisateur
- **Tests end-to-end** : Parcours utilisateur complets

### Lancer les tests

```bash
# Tests unitaires (rapides)
./gradlew test

# Tests instrumentés (nécessite émulateur/device)
./gradlew connectedAndroidTest

# Tous les tests
./gradlew test connectedAndroidTest
```

Pour plus de détails sur les tests, consulter TESTING.md.

## Contribution

Projet personnel en développement actif.

## Licence

Projet personnel - Tous droits réservés

## Auteur

Développé par Eraglyn

## Version

Version actuelle : 1.0  
Dernière mise à jour : 16 février 2026

## Captures d'écran

L'application s'adapte automatiquement à tous les formats :
- Interface portrait : liste verticale optimisée
- Interface paysage : grille 2 colonnes + layout master-detail
- Interface tablette : grille 3 colonnes + layout master-detail étendu
