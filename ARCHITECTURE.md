# Architecture technique de KayouDex

Documentation technique de l’architecture de KayouDex.

## Objectif

KayouDex est une application Android de gestion de collection de minéraux.
L’objectif de l’architecture est de garder :

- une séparation claire entre UI, logique métier et persistance ;
- une base locale initialisée de manière sûre ;
- des responsabilités bien isolées ;
- une maintenance simple et progressive.

---

## Principes architecturaux

L’application suit une architecture inspirée de :

- **Clean Architecture**
- **MVVM**
- **Repository Pattern**
- **Reactive Programming** avec `Flow`

### Principes retenus
- séparation en couches ;
- dépendances orientées vers les abstractions ;
- état UI dérivé des données observées ;
- centralisation de l’accès aux dépendances ;
- initialisation explicite et non destructive de la base.

---

## Vue globale

```text
┌─────────────────────────────────────┐
│ UI                                 │
│ Compose + ViewModels + Navigation   │
└─────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────┐
│ DOMAIN                             │
│ Models + Repository interface       │
└─────────────────────────────────────┘
                  ↓
┌─────────────────────────────────────┐
│ DATA                               │
│ Repository impl + Room + DataStore │
└─────────────────────────────────────┘
```

---

## Structure des packages

```text
fr.eraglyn.kayoudex/
├── MainActivity.kt
├── KayouDexApplication.kt
├── ServiceLocator.kt
│
├── data/
│   ├── KayouRepositoryImpl.kt
│   ├── Mappers.kt
│   ├── preferences/
│   │   └── SettingsDataStore.kt
│   └── local/
│       ├── KayouDexDatabase.kt
│       ├── Entities.kt
│       └── Dao.kt
│
├── domain/
│   ├── Model.kt
│   └── KayouRepository.kt
│
├── ui/
│   ├── AppNavigation.kt
│   ├── home/
│   ├── mineral/
│   ├── settings/
│   ├── theme/
│   └── utils/
│
└── utils/
    └── PhotoManager.kt
```

---

## Rôle des composants racine

### `KayouDexApplication.kt`
Point d’entrée applicatif.

Responsabilités :
- démarrer le bootstrap applicatif ;
- ouvrir la base Room au bon moment ;
- déclencher l’initialisation des données par défaut si la base est vide ;
- synchroniser l’état logique d’initialisation avec `SettingsDataStore`.

Point important :
- l’initialisation de la base ne doit plus être pilotée par `MainActivity`.

### `MainActivity.kt`
Point d’entrée UI uniquement.

Responsabilités :
- démarrer l’activité ;
- calculer la `WindowSizeClass` ;
- poser l’arbre Compose ;
- lancer la navigation.

Point important :
- aucune logique de bootstrap de base de données ne doit rester ici.

### `ServiceLocator.kt`
Fournisseur léger de dépendances.

Responsabilités :
- fournir un singleton de `KayouRepository` ;
- fournir un singleton de `SettingsDataStore` ;
- garantir l’usage du `applicationContext` ;
- centraliser la création des dépendances sans framework DI externe.

---

## Couche Domain

La couche Domain contient les objets métier et les contrats.

### `Model.kt`
Contient notamment :
- `Family`
- `Mineral`
- `CollectionEntry`
- `CutState`
- `MineralCreate`
- `CollectionEntryCreate`

Propriétés :
- indépendants d’Android ;
- indépendants de Room ;
- faciles à tester.

### `KayouRepository.kt`
Interface de référence pour l’accès aux données.

Types de méthodes :
- observations réactives via `Flow`
- lectures ponctuelles via `suspend`
- écritures via `suspend`

Le reste de l’application dépend de cette interface, pas de l’implémentation.

---

## Couche Data

La couche Data contient la persistance, les préférences et l’implémentation du repository.

### `KayouDexDatabase.kt`
Base Room principale.

Responsabilités :
- exposer les DAOs ;
- construire l’instance singleton de la base ;
- fournir un point unique d’accès à la base ;
- fournir les fonctions de chargement des données par défaut.

### Stratégie d’initialisation de la base

La stratégie cible est la suivante :

1. ouvrir la base via un singleton ;
2. tester l’état réel des tables métier ;
3. charger le JSON par défaut uniquement si la base est vide ;
4. empêcher les imports concurrents ;
5. ne pas réinjecter les données lors des lancements ultérieurs ;
6. garder la réinitialisation comme action explicite.

### Contraintes importantes
- pas de logique d’initialisation répartie entre plusieurs composants ;
- pas de callback Room implicite qui recharge les données en arrière-plan sans contrôle ;
- pas de recréation destructive silencieuse de la base pour le fonctionnement normal.

### `Entities.kt`
Définit les tables Room :
- `FamilyEntity`
- `MineralEntity`
- `EntryEntity`

Contraintes recommandées :
- unicité sur les noms ;
- clés étrangères cohérentes ;
- index sur les colonnes de jointure ;
- cascade là où elle est voulue au niveau SQL.

### `Dao.kt`
Définit les accès SQL typés.

Exemples :
- observation des familles ;
- observation des minéraux ;
- comptages ;
- accès aux entrées par minéral ;
- suppression globale ;
- requêtes de support pour statistiques et photos.

### `Mappers.kt`
Convertit :
- `Entity -> Domain`
- `Domain -> Entity`

But :
- empêcher la couche UI de dépendre du schéma de persistance ;
- isoler les changements de modèle de données.

---

## `SettingsDataStore.kt`

Stockage des préférences utilisateur.

Responsabilités :
- qualité photo ;
- état du tutoriel ;
- drapeau logique d’initialisation des données par défaut.

Le drapeau d’initialisation n’est pas la source de vérité principale à lui seul :
- l’état réel de la base reste déterminant ;
- le flag sert surtout à garder une cohérence logique et à resynchroniser le cycle de vie applicatif.

---

## `KayouRepositoryImpl.kt`

Implémentation concrète du repository.

Responsabilités :
- orchestrer les appels aux DAOs ;
- appliquer les règles métier ;
- convertir les entités ;
- gérer les suppressions cohérentes des photos ;
- maintenir la cohérence entre les resets de base et `SettingsDataStore`.

### Règles métier typiques
- normalisation des noms ;
- famille créée automatiquement si absente ;
- forme obligatoire pour une pierre taillée ;
- suppression des photos locales associées lors des suppressions métier.

### Gestion de la réinitialisation
Deux opérations doivent être distinguées :

#### `clearDatabase()`
- vide les tables ;
- supprime les photos locales associées ;
- remet à zéro le drapeau logique d’initialisation.

#### `resetDatabaseWithDefaults()`
- vide les données courantes ;
- recharge le JSON par défaut ;
- remet le drapeau logique à l’état initialisé.

---

## Couche UI

La couche UI utilise Compose + ViewModels.

### Organisation
- `home/` : écran principal, liste, recherche, tri, statistiques
- `mineral/` : détail d’un minéral et gestion des spécimens
- `settings/` : préférences, stats, opérations de maintenance
- `theme/` : thème Material 3
- `utils/` : helpers UI

### Pattern MVVM
Chaque écran suit globalement :

- **Screen** : rendu Compose
- **ViewModel** : logique de présentation
- **UiState** : état dérivé et observable

---

## Flux de données

### Lecture
```text
Room / DataStore
    ↓
DAO / Preferences
    ↓
Repository
    ↓
ViewModel
    ↓
StateFlow / collectAsState
    ↓
UI Compose
```

### Écriture
```text
UI
    ↓
ViewModel
    ↓
Repository
    ↓
DAO / DataStore / PhotoManager
    ↓
mise à jour automatique via Flow
```

---

## Gestion des photos

### `PhotoManager.kt`
Responsabilités :
- copier une photo depuis la galerie vers le stockage interne ;
- vérifier l’existence d’une photo ;
- supprimer un fichier photo local.

Principe :
- les photos utilisées par l’application sont internalisées ;
- elles ne doivent pas dépendre durablement d’une URI externe volatile ;
- leur suppression doit suivre la suppression métier correspondante.

---

## Initialisation et sécurité des données

### Objectif
Garantir :
- une base créée proprement ;
- une initialisation par données par défaut uniquement si nécessaire ;
- aucune modification automatique aux lancements ultérieurs ;
- une réinitialisation seulement via action explicite.

### Risques à éviter
- double initialisation (Application + Activity) ;
- import concurrent ;
- réinjection du JSON à chaque lancement ;
- incohérence entre état réel de la base et flag logique ;
- comportement non maîtrisé après reset.

### Politique de sauvegarde
Si l’application repose sur une base locale initialisée de manière contrôlée, la politique de backup/restauration doit être décidée explicitement.
Dans la version sécurisée, le comportement doit être cohérent avec la stratégie de bootstrap retenue.

---

## Tests recommandés

### Unit tests
- `Mappers`
- `SettingsDataStore`
- logique métier de `KayouRepositoryImpl`
- ViewModels

### Tests d’intégration
- DAOs Room
- cycle `clearDatabase()` / `resetDatabaseWithDefaults()`
- bootstrap sur base vide
- absence de réimport sur base non vide

### Tests UI
- parcours principaux ;
- affichage des listes ;
- ajout / modification / suppression ;
- relance tutoriel ;
- écran paramètres.

---

## Évolutions possibles

### Court terme
- finaliser la stratégie de bootstrap ;
- améliorer la couverture de tests ;
- documenter précisément les migrations de schéma.

### Moyen terme
- ajout d’un système d’import/export ;
- meilleure gestion des erreurs techniques ;
- éventuelle introduction d’une DI plus robuste.

### Long terme
- synchronisation distante ;
- architecture multi-module ;
- stratégie offline-first plus complète.

---

## Résumé

La version cible de KayouDex repose sur une idée simple :

- `Application` pilote le bootstrap global ;
- `MainActivity` reste une entrée UI pure ;
- `KayouDexDatabase` centralise l’accès à Room et le chargement des données par défaut ;
- `SettingsDataStore` garde l’état logique annexe ;
- `KayouRepositoryImpl` maintient la cohérence métier, y compris lors des resets ;
- l’initialisation ne doit être ni implicite, ni répartie, ni destructive.
