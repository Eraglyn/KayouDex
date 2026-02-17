# Architecture technique de KayouDex

Documentation technique détaillée de l'architecture et de la structure du projet.

## Vue d'ensemble

KayouDex est construite selon les principes de **Clean Architecture**, garantissant une séparation claire des responsabilités et une maintenabilité à long terme.

### Principes architecturaux

- **Séparation en couches** : UI, Domain, Data
- **Inversion de dépendances** : Les couches supérieures ne dépendent pas des détails d'implémentation
- **MVVM** : Model-View-ViewModel pour la couche présentation
- **Reactive Programming** : Utilisation de Flow pour les flux de données réactifs
- **Single Responsibility** : Chaque composant a une responsabilité unique

## Structure des couches

```
┌─────────────────────────────────┐
│         UI LAYER                │
│  (Compose + ViewModels)         │
└─────────────────────────────────┘
              ↓ ↑
┌─────────────────────────────────┐
│       DOMAIN LAYER              │
│  (Models + Repository Interface)│
└─────────────────────────────────┘
              ↓ ↑
┌─────────────────────────────────┐
│        DATA LAYER               │
│  (Repository Impl + Room DB)    │
└─────────────────────────────────┘
```

## Structure des packages

```
fr.eraglyn.kayoudex/
├── MainActivity.kt                  # Point d'entrée
├── KayouDexApplication.kt          # Application class
├── ServiceLocator.kt               # Injection de dépendances
│
├── data/                           # COUCHE DATA
│   ├── KayouRepositoryImpl.kt      # Implémentation du Repository
│   ├── Mappers.kt                  # Conversions Entity ↔ Domain
│   └── local/
│       ├── KayouDexDatabase.kt     # Configuration Room
│       ├── Entities.kt             # Tables SQL
│       └── Dao.kt                  # Requêtes SQL (Data Access Objects)
│
├── domain/                         # COUCHE DOMAIN
│   ├── Model.kt                    # Modèles métier
│   └── KayouRepository.kt          # Interface Repository
│
├── ui/                             # COUCHE UI
│   ├── AppNavigation.kt            # Navigation Compose
│   ├── components/                 # Composants réutilisables
│   │   └── MineralPhotoDisplay.kt  # Affichage photos
│   ├── home/
│   │   ├── HomeScreen.kt           # Écran d'accueil
│   │   ├── HomeViewModel.kt        # ViewModel d'accueil
│   │   └── components/
│   │       ├── AddMineralDialog.kt
│   │       ├── ConfirmDeleteDialog.kt
│   │       └── ResponsiveMineralList.kt  # Liste/Grille adaptative
│   ├── mineral/                    # Module détails minéral
│   │   ├── MineralDetailScreen.kt  # Écran détail (responsive)
│   │   ├── MineralDetailViewModel.kt
│   │   └── components/
│   │       ├── EntryItem.kt        # Card spécimen
│   │       ├── EntryDialogs.kt     # Add/Edit dialogs
│   │       ├── EntryFormFields.kt  # Champs formulaire
│   │       ├── EntryPhotoSection.kt # Sélection photo
│   │       ├── MineralDetailComponents.kt # Dialog agrandi, sections
│   │       └── ResponsiveMineralDetail.kt # Layout adaptatif
│   ├── settings/                   # Module paramètres
│   │   ├── SettingsScreen.kt       # Écran paramètres
│   │   └── SettingsViewModel.kt    # ViewModel préférences + stats
│   ├── theme/                      # Thème et styles
│   │   ├── Theme.kt                # Thème Material3 adaptatif
│   │   ├── Color.kt                # Palette améthyste/bronze
│   │   ├── Type.kt                 # Typographie
│   │   ├── Shape.kt                # Formes cristal/géode
│   │   ├── Dimensions.kt           # Dimensions standardisées
│   │   └── ThemeUtils.kt           # Utilitaires thème
│   └── utils/                      # Utilitaires UI
│       ├── CardColorUtils.kt       # Couleurs selon état collection
│       ├── StringUtils.kt          # Normalisation texte + accents
│       └── WindowSize.kt           # Détection responsive + orientation
│
└── utils/                          # UTILITAIRES GLOBAUX
    └── PhotoManager.kt             # Gestion fichiers photos
```

---

## Couche Domain (Modèles métier)

### Fichiers

#### Model.kt
Définit les modèles de domaine indépendants du framework.

**Entités principales :**
- `Family` : Famille de minéraux (ex: Silicates)
- `Mineral` : Minéral avec ses caractéristiques
- `CollectionEntry` : Spécimen physique dans la collection
- `CutState` : Enum (RAW, CUT)

**DTOs (Data Transfer Objects) :**
- `MineralCreate` : Création d'un minéral
- `CollectionEntryCreate` : Ajout d'un spécimen

**Responsabilités :**
- Représentation métier pure
- Aucune dépendance à Android ou Room
- Facilement testable

#### KayouRepository.kt
Interface définissant le contrat d'accès aux données.

**Méthodes principales :**

**Observations réactives (Flow) :**
- `observeFamilies()` : Liste des familles
- `observeMinerals()` : Liste des minéraux
- `observeEntriesByMineral()` : Spécimens d'un minéral
- `observeCollectedMineralIds()` : IDs des minéraux collectés
- `observeEntryCountByMineralId()` : Comptage par minéral
- `observeFirstPhotoUriByMineralId()` : Première photo par minéral

**Lectures ponctuelles (suspend) :**
- `getMineralById()`
- `getEntryById()`
- `countEntriesForMineral()`

**Écritures (suspend) :**
- `addMineral()` : Crée un minéral
- `deleteMineral()` : Supprime un minéral
- `addEntry()` : Ajoute un spécimen
- `updateEntry()` : Modifie un spécimen
- `deleteEntry()` : Supprime un spécimen (+ photo)

---

## Couche Data (Persistance)

### Fichiers

#### Entities.kt
Définit les tables SQL via Room.

**Tables :**

**FamilyEntity (families)**
- `id` : PK auto-générée
- `name` : UNIQUE, NOCASE

**MineralEntity (minerals)**
- `id` : PK auto-générée
- `name` : UNIQUE, NOCASE
- `family_id` : FK vers families (RESTRICT)
- `crystal_system`, `hardness`, `optical_index_1`, `optical_index_2`

**EntryEntity (collection_entries)**
- `id` : PK auto-générée
- `mineral_id` : FK vers minerals (CASCADE)
- `photo_uri`, `color`, `cut_state`, `cut_shape`, `provenance`, `created_at`

**Contraintes :**
- UNIQUE sur les noms (évite doublons)
- FK RESTRICT sur families (protection)
- FK CASCADE sur minerals (suppression automatique des entrées)
- Index pour optimiser les requêtes

#### Dao.kt
Requêtes SQL typées via Room.

**FamilyDao :**
- `observeFamilies()` : Flow de toutes les familles
- `getByName()` : Recherche par nom
- `insert()`, `insertIgnore()`

**MineralDao :**
- `observeMinerals()` : Flow de tous les minéraux
- `observeMineralsByFamily()` : Filtre par famille
- `getById()`, `insert()`, `deleteById()`, `deleteAll()`

**EntryDao :**
- `observeEntriesByMineral()` : Flow des entrées d'un minéral
- `observeCollectedMineralCount()` : Nombre de minéraux collectés
- `observeEntryCountByMineral()` : GROUP BY optimisé
- `observeFirstPhotoCreatedAtByMineral()` : Batch loading photos
- `insert()`, `update()`, `deleteById()`

**Optimisations :**
- Requêtes groupées (GROUP BY) au lieu de N requêtes
- Index sur les FK et colonnes fréquemment requêtées
- Batch loading pour les photos

#### Mappers.kt
Conversions entre Entities (DB) et Domain Models.

**Fonctions :**
- `FamilyEntity.toDomain()` → `Family`
- `MineralEntity.toDomain()` → `Mineral`
- `EntryEntity.toDomain()` → `CollectionEntry`
- `Mineral.toEntity()` → `MineralEntity`
- `CollectionEntry.toEntity()` → `EntryEntity`

**Rôle :**
- Isoler la DB du Domain
- Permettre l'évolution indépendante des deux couches

#### KayouRepositoryImpl.kt
Implémentation du Repository.

**Responsabilités :**
- Orchestrer les appels aux DAOs
- Appliquer les règles métier
- Convertir Entity ↔ Domain via Mappers
- Gérer les Flow combinés

**Règles métier implémentées :**
- Validation : cutState CUT → cutShape obligatoire
- Normalisation : première lettre majuscule
- Création automatique de familles
- Suppression cascade des photos

**Optimisations :**
- `combine()` pour fusionner plusieurs Flow
- `distinctUntilChanged()` pour éviter émissions inutiles
- Batch loading des photos (2 requêtes au lieu de N)

#### KayouDexDatabase.kt
Configuration de la base de données Room.

**Responsabilités :**
- Singleton thread-safe
- Version de la DB et migrations
- Fourniture des DAOs

---

## Couche UI (Présentation)

### Architecture MVVM

Chaque écran suit le pattern MVVM :
- **Screen** : Composable Jetpack Compose (View)
- **ViewModel** : Logique de présentation, gestion d'état
- **UiState** : Data class représentant l'état UI

### ViewModels

#### HomeViewModel.kt
Gère l'écran d'accueil.

**État (HomeUiState) :**
- Liste des familles et minéraux
- Statistiques (collectés/total)
- Photos et compteurs
- Mode suppression, sélection

**Sources de données :**
- Combine 6 Flow du Repository en un seul StateFlow
- Pipeline réactif complexe avec chaînage

**Actions :**
- `addMineral()`, `deleteMineral()`, `deleteAllMinerals()`
- `toggleDeleteMode()`, `toggleSelection()`
- `setFocused()`

#### MineralDetailViewModel.kt
Gère l'écran de détail d'un minéral.

**État (MineralDetailUiState) :**
- Infos du minéral
- Liste des spécimens
- Spécimen en focus
- `focusedEntry` : Propriété computed

**Gestion automatique du focus :**
- Premier spécimen par défaut
- Maintien du focus si toujours présent
- Bascule sur premier restant si suppression

**Actions :**
- `addEntry()`, `updateEntry()`, `deleteEntry()`
- `setFocusedEntry()`

### Screens

#### HomeScreen.kt
Écran d'accueil avec liste des minéraux.

**Composants principaux :**
- TopAppBar avec actions
- Statistiques
- Liste par familles (accordéon)
- MineralRow pour chaque minéral

**Features :**
- Mode suppression
- Accordéon familles
- Indicateurs visuels collection
- Navigation vers détail

#### MineralDetailScreen.kt
Écran de détail d'un minéral.

**Sections :**
- Informations minéral + famille
- Photo du spécimen en focus
- Caractéristiques du spécimen
- Liste des spécimens (EntryItem)

**Interactions :**
- Click sur cadre → dialog agrandi
- Click sur spécimen → change focus
- Ajout/modification/suppression spécimens

### Composants réutilisables

#### ui/components/MineralPhotoDisplay.kt
Affichage photos avec fallback.

**Variantes :**
- `MineralPhotoDisplay` : Photo simple
- `MineralPhotoWithBox` : Photo centrée dans Box

**Utilisation :**
- HomeScreen (liste minéraux)
- MineralDetailScreen (photo focus)
- Dialog agrandi

#### ui/mineral/components/MineralDetailComponents.kt
Composants pour l'écran de détail.

**Composants :**
- `MineralDetailDialog` : Dialog agrandi complet
- `CharacteristicsSection` : Section de caractéristiques
- `CharacteristicText` : Ligne de caractéristique

#### ui/mineral/components/EntryDialogs.kt
Dialogs pour gérer les spécimens.

**Dialogs :**
- `AddEntryDialog` : Ajout spécimen
- `EditEntryDialog` : Modification spécimen

**Features :**
- Sélection photo galerie
- Validation formulaire
- Normalisation champs

#### ui/mineral/components/EntryItem.kt
Élément de liste pour un spécimen.

**Affichage :**
- Caractéristiques principales
- Boutons édition/suppression

---

## Utilitaires

### PhotoManager.kt
Gestion des photos.

**Fonctions :**
- `copyPhotoToInternalStorage()` : Copie depuis galerie
- `deletePhoto()` : Supprime du stockage interne
- `photoExists()` : Vérifie existence

**Stockage :**
- Répertoire : `files/mineral_photos/`
- Nomenclature : `mineral_<timestamp>.<ext>`
- Privé à l'application
- Supprimé à la désinstallation

### StringUtils.kt
Extensions String.

**Fonction :**
- `capitalizeFirstLetter()` : Normalise les saisies
  - "quartz" → "Quartz"
  - "AMÉTHYSTE" → "Améthyste"

**Utilisation :**
- Formulaires (onValueChange)
- Évite doublons de casse

---

## Flux de données

### Lecture (Reactive)

```
Room DB
  ↓ (DAO Query)
Flow<List<Entity>>
  ↓ (Mapper.toDomain)
Flow<List<DomainModel>>
  ↓ (Repository combine)
Flow réactif composé
  ↓ (ViewModel transformation)
StateFlow<UiState>
  ↓ (Composable collectAsState)
UI mise à jour automatiquement
```

### Écriture (Suspend)

```
UI (Button click)
  ↓
ViewModel action
  ↓
Repository (validation + règles métier)
  ↓ (Mapper.toEntity)
Entity
  ↓ (DAO insert/update/delete)
Room DB
  ↓ (Flow observé)
UI réagit automatiquement
```

---

## Patterns et optimisations

### Patterns utilisés

- **MVVM** : Séparation présentation/logique
- **Repository Pattern** : Abstraction source de données
- **Mapper Pattern** : Isolation couches
- **Service Locator** : Injection dépendances simplifiée
- **State Hoisting** : État géré au niveau parent

### Optimisations

**Base de données :**
- Index sur FK et colonnes fréquentes
- GROUP BY au lieu de N requêtes
- Batch loading (photos)

**UI :**
- `WhileSubscribed(5000)` : Arrêt Flow après 5s inactivité
- `distinctUntilChanged()` : Évite réémissions inutiles
- Composants stateless quand possible
- Recomposition minimale

**Mémoire :**
- Photos en cache (Coil)
- StateFlow au lieu de multiple LiveData
- Coroutines pour async

---

## Gestion d'erreurs

- `runCatching { }` sur toutes opérations Repository
- `onFailure { errorFlow.value = message }`
- AlertDialog pour afficher erreurs utilisateur
- Logs pour debugging

---

## Stratégie de tests

### Vue d'ensemble

L'application suit une stratégie de tests pyramidale :
- **70% Tests unitaires** (JVM, rapides) : Logique métier, transformations, utilitaires
- **20% Tests d'intégration** (Android, moyens) : DAOs, Repository, DataStore
- **10% Tests UI** (Android, lents) : Parcours utilisateur critiques

### Tests prioritaires implémentés

#### 1. Tests unitaires (JVM)

**HomeViewModel** - Tests critiques de la logique de tri et filtrage
- Groupement par famille (défaut)
- Groupement par dureté (tri croissant)
- Groupement par statut de collection
- Mode suppression et sélection multiple
- Calcul des statistiques

**MineralDetailViewModel** - Tests du système de focus
- Gestion automatique du focus (premier par défaut)
- Maintien du focus après mise à jour
- Changement de focus utilisateur
- Suppression du spécimen en focus

**Mappers** - Tests des conversions Entity ↔ Domain
- Conversion Family, Mineral, Entry (toutes directions)
- Gestion des valeurs nullables
- Préservation des données

**StringUtils** - Tests des utilitaires texte
- Capitalisation (première lettre)
- Normalisation des accents pour recherche
- Cases limites (chaînes vides, spéciaux)

**CardColorUtils** - Tests des couleurs selon état
- Couleur minéral collecté vs non collecté
- Couleur famille complète vs partielle vs vide
- Adaptation thème clair/sombre

#### 2. Tests d'intégration (Android)

**MineralDao** - Tests Room avec base en mémoire
- CRUD complet (Create, Read, Update, Delete)
- Requêtes complexes (JOIN, GROUP BY)
- Contraintes d'unicité
- Cascade de suppression
- Observabilité des Flow

**EntryDao** - Tests des spécimens
- Ajout/modification/suppression
- Comptage par minéral
- Ordre par date de création
- Batch loading des photos

**KayouRepositoryImpl** - Tests du Repository complet
- Règles métier (validation, normalisation)
- Création automatique de familles
- Suppression cascade des photos
- Combinaison de Flow

#### 3. Tests UI (Compose)

**HomeScreen** - Tests des interactions principales
- Affichage de la liste des minéraux
- Recherche en temps réel
- Changement de mode de tri
- Mode suppression et sélection
- Navigation vers détail

**MineralDetailScreen** - Tests du système de focus
- Affichage des spécimens
- Changement de focus
- Ajout d'un spécimen
- Modification d'un spécimen

**SettingsScreen** - Tests des paramètres
- Changement de thème
- Changement de qualité photo
- Affichage des statistiques

### Tests à exécuter

```bash
# Tests unitaires uniquement (rapides, ~10s)
./gradlew test

# Tests instrumentés uniquement (moyens, ~30s)
./gradlew connectedAndroidTest

# Tous les tests
./gradlew test connectedAndroidTest

# Test d'un module spécifique
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

### Couverture ciblée

**Objectif minimum :**
- ViewModels : 80% (logique critique)
- Repository : 70% (règles métier)
- DAOs : 60% (requêtes principales)
- Utilitaires : 90% (fonctions pures)
- UI : 40% (parcours critiques)

**Parties non testées (acceptables) :**
- Composables stateless simples (affichage pur)
- Entities Room (définitions)
- Theme et Colors (constants)
- ServiceLocator (DI simple)

---

## Tests (à implémenter)

### Tests unitaires recommandés

**Domain :**
- Validation des modèles
- Logique métier

**Data :**
- Mappers (Entity ↔ Domain)
- Repository rules (validation, normalisation)

**ViewModel :**
- Transformations d'état
- Actions utilisateur
- Flow combinés

### Tests UI recommandés

- Navigation entre écrans
- Interactions utilisateur
- Affichage des données

---

## Dépendances

### Build
- Kotlin 2.0.21
- Gradle 8.6
- AGP (Android Gradle Plugin) 8.6.0
- KSP (Kotlin Symbol Processing) 2.0.21-1.0.27

### Jetpack Core
- Compose BOM 2024.12.01
- Material3 (incluant WindowSizeClass)
- Room 2.6.1 (Runtime, KTX, Compiler)
- Navigation Compose 2.8.5
- Lifecycle ViewModel Compose 2.8.7
- Lifecycle Runtime Compose 2.8.7
- DataStore Preferences 1.1.1

### Autres bibliothèques
- Coil Compose 2.7.0 (chargement images)
- Coroutines Android 1.9.0
- Gson 2.11.0 (parsing JSON)

### Tests
- JUnit 4.13.2
- MockK 1.13.13 (mocking Kotlin)
- Turbine 1.1.0 (tests Flow)
- Coroutines Test 1.9.0
- AndroidX JUnit 1.2.1
- Espresso Core 3.6.1
- Room Testing 2.6.1

---

## Évolutions architecturales futures

### Court terme
- Compléter la suite de tests automatisés
- Améliorer la gestion d'erreurs (types d'erreurs spécifiques)
- Ajouter des logs structurés

### Moyen terme
- Migration vers Hilt pour injection de dépendances
- Ajout de Use Cases dans la couche Domain (intermédiaires entre ViewModel et Repository)
- Paging 3 pour optimiser les grandes listes
- WorkManager pour tâches en arrière-plan (backup, nettoyage)

### Long terme
- Architecture multi-module (feature modules)
- Synchronisation cloud (Firebase/Supabase)
- Clean Architecture encore plus stricte (séparation totale des couches)
- Cache local avec stratégie offline-first

---

**Version :** 1.0  
**Dernière mise à jour :** 16 février 2026  
**Auteur :** Eraglyn
