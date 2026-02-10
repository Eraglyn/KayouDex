# KayouDex — Cahier des charges 

## 1) Présentation

**Nom :** KayouDex
**Plateforme :** Android (Kotlin)
**But :** gérer une collection de minéraux (référentiel + spécimens possédés), avec une interface ressemblant à un Pokédex.

---

## 2) Objectifs principaux

* Référencer des minéraux (nom, famille, caractéristiques).
* Ajouter des entrées de collection (photos + attributs du spécimen).
* Suivre la progression (collectés / total).
* Naviguer facilement entre :

  * Accueil
  * Détail d’un minéral
  * Paramètres

---

## 3) Périmètre MVP

### 3.1 Référentiel

* Ajouter un minéral (famille existante ou nouvelle).
* Supprimer un minéral.

### 3.2 Collection

* Ajouter plusieurs entrées pour un minéral.
* Voir les entrées d’un minéral.
* Mettre une entrée en focus.

### 3.3 Navigation

* Accueil avec stats.
* Familles dépliables.
* Focus d’un minéral.
* Accès à la page détail.

---

## 4) Écrans

## 4.1 Accueil

* Titre de l’app.
* Compteurs :

  * minéraux collectés / total
  * nombre de familles
* Actions :

  * ajouter minéral
  * supprimer minéral
  * paramètres

### Aperçu minéral (focus)

* Si minéral en focus : image + caractéristiques.
* Si non collecté : image “?”.
* Si aucun focus : placeholder.

### Liste familles (accordéon)

* Cliquer une famille → affiche ses minéraux.
* Pour chaque minéral :

  * nom
  * famille
  * nombre d’entrées
  * statut visuel collecté / non collecté
  * état focus (style visuel)
  * bouton vers page détail

> Couleurs collecté/non collecté à définir plus tard.

---

## 4.2 Détail minéral

### Haut

* Nom, famille, caractéristiques.
* Photo de l’entrée en focus.
* Nombre total d’entrées.

### Bas

* Liste des entrées.
* Sélection d’une entrée → mise à jour du focus en haut.

---

## 4.3 Paramètres

* TODO: Paramètres à définir.

---

## 5) Modèle de données

## FamilleMinerale

* `id`
* `nom` (unique)

## Mineral

* `id`
* `nom` (unique)
* `familleId`
* `systemeCristallin`
* `durete`
* `indiceOptique1`
* `indiceOptique2` (nullable, afficher N/A)

## EntreeCollection

* `id`
* `mineralId`
* `photoUri` (nullable)
* `couleur`
* `etat` (`RAW` ou `CUT`)
* `forme` (obligatoire si `CUT`)
* `fantaisie` (bool ou texte court)
* `dateAjout`

---

## 6) Règles métier

1. Un minéral appartient à une seule famille.
2. Une famille contient plusieurs minéraux.
3. Un minéral a 0..n entrées.
4. Un minéral est “collecté” si au moins une entrée existe.
5. `indiceOptique2` est optionnel (N/A si absent).
6. Si `etat = CUT`, `forme` obligatoire.
7. Suppression minéral : à trancher entre

   * cascade des entrées
   * blocage si entrées existantes.
8. Normaliser les noms (trim + minuscule) pour éviter doublons.

---

## 7) Exigences non fonctionnelles

* Architecture claire, sans duplication.
* UI fluide (listes, images).
* Validation des saisies.
* Gestion d’erreurs lisible.
* Persistance locale fiable.
* Interface cohérente et accessible.

---

## 8) Choix techniques

* Kotlin
* Jetpack Compose
* MVVM
* Room
* Coroutines + Flow
* Navigation Compose
* Hilt
* Coil
* Tests : JUnit, MockK, Turbine, Compose UI Test

---

## 9) Architecture simplifiée (compromis)

Objectif : **moins de fichiers**, tout en gardant une séparation propre.

```text
fr.eraglyn.kayoudex
├── app/
│   ├── MainActivity.kt
│   ├── AppNavigation.kt
│   └── AppModule.kt
├── common/
│   ├── AppError.kt
│   └── Result.kt
├── data/
│   ├── local/
│   │   ├── KayouDexDatabase.kt
│   │   ├── Dao.kt                 // FamilyDao + MineralDao + EntryDao dans un même fichier si petits
│   │   └── Entities.kt            // FamilyEntity + MineralEntity + EntryEntity
│   ├── repository/
│   │   └── KayouRepositoryImpl.kt
│   └── mapper/
│       └── Mappers.kt
├── domain/
│   ├── Model.kt                   // Family + Mineral + Entry
│   ├── KayouRepository.kt
│   └── KayouUseCases.kt           // use cases regroupés au début
└── ui/
    ├── theme/
    ├── components/
    ├── home/
    │   ├── HomeScreen.kt
    │   └── HomeViewModel.kt
    ├── mineral/
    │   ├── MineralDetailScreen.kt
    │   └── MineralDetailViewModel.kt
    └── settings/
        ├── SettingsScreen.kt
        └── SettingsViewModel.kt
```

### Règle de simplification

* Regrouper plusieurs classes dans un fichier **tant qu’il reste lisible**.
* Scinder un fichier seulement s’il devient trop long ou confus.

Repères pratiques :

* > 250–300 lignes : envisager split.
* Si plusieurs responsabilités mélangées : split.
* Sinon : garder groupé.

---

## 10) Critères d’acceptation MVP

1. Accueil : stats + familles dépliables + aperçu focus.
2. Ajout minéral avec famille existante ou nouvelle.
3. Statut visuel collecté/non collecté correct.
4. Focus minéral met à jour l’aperçu.
5. Accès page détail depuis un minéral.
6. En détail, sélection d’entrée met à jour photo + infos.
7. Règles de validation respectées.
8. Données persistées après redémarrage app.

---

## 11) Évolutions futures

* Recherche/filtre.
* Import référentiel complet (JSON/CSV/API).
* Export collection.
* Synchronisation cloud.
* Statistiques avancées.
* Multi-langue.

---

## 12) Glossaire

* **Minéral** : fiche de référence.
* **Entrée** : spécimen possédé.
* **Collecté** : minéral avec au moins une entrée.
* **Focus** : élément sélectionné pour aperçu détaillé.

---

Si tu veux, je peux te faire maintenant une **version “README final prêt à coller” ultra compacte (1 page)**, et une **version “dev” plus détaillée** pour ton repo.

