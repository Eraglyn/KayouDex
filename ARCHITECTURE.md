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
│   │       └── ConfirmDeleteDialog.kt
│   ├── mineral/
│   │   ├── MineralDetailScreen.kt  # Écran de détail
│   │   ├── MineralDetailViewModel.kt
│   │   └── components/
│   │       ├── EntryItem.kt
│   │       ├── EntryDialogs.kt
│   │       └── MineralDetailComponents.kt
│   ├── settings/
│   │   └── SettingsScreen.kt
│   └── theme/
│       ├── Theme.kt
│       ├── Color.kt
│       ├── Type.kt
│       └── Shape.kt
│
└── utils/                          # UTILITAIRES
    ├── PhotoManager.kt             # Gestion fichiers photos
    └── StringUtils.kt              # Extensions String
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
- AGP 8.6.0

### Jetpack

- Compose BOM 2024.12.01
- Room 2.6.1
- Navigation Compose 2.8.5
- Lifecycle ViewModel Compose 2.8.7

### Autres

- Coil 2.7.0 (images)
- Coroutines 1.9.0

---

## Conventions de code

### Nomenclature

- **Entities** : `FamilyEntity`, `MineralEntity`
- **Domain Models** : `Family`, `Mineral`
- **ViewModels** : `HomeViewModel`, `MineralDetailViewModel`
- **Screens** : `HomeScreen`, `MineralDetailScreen`
- **Composables** : PascalCase

### Organisation

- Un fichier par responsabilité principale
- Composables réutilisables dans `/components`
- Extensions dans `/utils`

### Commentaires

- Chaque fichier a un bloc explicatif
- Sections délimitées
- Cas complexes documentés

---

## Évolutions architecturales futures

### Court terme

- Tests automatisés
- Amélioration gestion d'erreurs

### Moyen terme

- Migration vers Hilt (DI)
- Use Cases (Domain layer)
- Paging 3 (grandes listes)

### Long terme

- Multi-module
- Synchronisation cloud
- Clean Architecture stricte

---

**Version :** 1.0  
**Dernière mise à jour :** 13 février 2026  
**Auteur :** Eraglyn
