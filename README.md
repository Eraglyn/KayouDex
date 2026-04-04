# KayouDex

Application Android de gestion de collection de minéraux, développée en Kotlin avec Jetpack Compose.

## Présentation

KayouDex permet de gérer une collection personnelle de minéraux à la manière d’un Pokédex :
- un **référentiel** de minéraux avec leurs propriétés minéralogiques ;
- une **collection** de spécimens réellement possédés ;
- une **interface responsive** adaptée au téléphone, au paysage et aux tablettes.

Chaque minéral peut avoir zéro, un ou plusieurs spécimens, chacun avec ses propres informations et éventuellement sa photo.

---

## Fonctionnalités principales

### Référentiel de minéraux
- Ajout de minéraux avec leurs propriétés :
  - famille
  - système cristallin
  - dureté
  - indices optiques
  - biréfringence
- Création automatique des familles si elles n’existent pas encore
- Suppression d’un minéral avec nettoyage cohérent de ses données associées

### Gestion de collection
- Ajout de spécimens à un minéral
- Modification et suppression de spécimens
- Gestion optionnelle d’une photo par spécimen
- Caractéristiques individuelles par spécimen :
  - couleur
  - état brut / taillé
  - forme de taille
  - provenance
  - description

### Interface utilisateur
- Recherche en temps réel
- Tri et organisation des minéraux
- Affichage du nombre de spécimens par minéral
- Affichage de la première photo disponible pour un minéral collecté
- Système de focus sur un spécimen dans l’écran de détail
- Interface adaptée selon la taille et l’orientation de l’écran

### Paramètres
- Réglage de la qualité de compression des photos
- Affichage de statistiques globales
- Relance du tutoriel
- Réinitialisation de la base avec les données par défaut
- Suppression complète des données locales

---

## Premier lancement

Au premier démarrage, l’application initialise automatiquement sa base locale à partir du jeu de données par défaut embarqué dans l’application.

Cette initialisation est conçue pour être :
- **faite une seule fois** lors d’une base vide ;
- **non destructive** lors des lancements suivants ;
- **cohérente** avec les opérations de réinitialisation demandées depuis les paramètres.

L’application affiche également un tutoriel lors de la première utilisation.

---

## Fonctionnement des données

KayouDex fonctionne en local :

- les données sont stockées dans une base **Room / SQLite** ;
- les préférences utilisateur sont stockées avec **DataStore** ;
- les photos sont copiées dans le stockage interne privé de l’application.

Conséquences :
- les données restent disponibles hors ligne ;
- les photos ne dépendent pas de la galerie une fois importées ;
- la suppression d’un spécimen ou d’un minéral supprime aussi les photos locales associées lorsque c’est nécessaire.

---

## Règles de gestion

- Un minéral appartient à une seule famille.
- Un minéral peut avoir de 0 à N spécimens.
- Un minéral est considéré comme collecté s’il possède au moins un spécimen.
- Une pierre taillée doit avoir une forme renseignée.
- Les noms sont normalisés pour limiter les doublons liés à la casse ou aux espaces.
- Les données par défaut ne sont pas réinjectées à chaque lancement : elles servent uniquement à initialiser ou réinitialiser la base.

---

## Technologies utilisées

- **Kotlin**
- **Jetpack Compose**
- **Material 3**
- **Room**
- **Coroutines / Flow**
- **DataStore Preferences**
- **Coil**

---

## Installation

### Prérequis
- Android Studio
- JDK 17
- Android SDK compatible avec le projet

### Étapes
1. Cloner le dépôt
2. Ouvrir le projet dans Android Studio
3. Synchroniser Gradle
4. Compiler et lancer sur un émulateur ou un appareil Android

---

## Utilisation

### Ajouter un minéral
1. Ouvrir l’écran d’accueil
2. Appuyer sur le bouton d’ajout
3. Renseigner les informations du minéral
4. Valider

### Ajouter un spécimen
1. Ouvrir la fiche d’un minéral
2. Appuyer sur le bouton d’ajout de spécimen
3. Sélectionner éventuellement une photo
4. Renseigner les informations du spécimen
5. Valider

### Modifier ou supprimer un spécimen
1. Ouvrir la fiche du minéral
2. Sélectionner le spécimen concerné
3. Utiliser l’action de modification ou de suppression

### Réinitialiser les données par défaut
1. Ouvrir les paramètres
2. Choisir la réinitialisation de la base
3. Confirmer

Cette opération supprime les données courantes puis recharge le jeu de données embarqué.

---

## Tests

### Tests unitaires
```bash
./gradlew test
```

### Tests instrumentés
```bash
./gradlew connectedAndroidTest
```

### Tous les tests
```bash
./gradlew test connectedAndroidTest
```

---

## Limites actuelles

- Pas de synchronisation cloud
- Pas encore d’import/export utilisateur complet
- Les données restent locales à l’appareil

---

## Feuille de route

### Court terme
- Export des données
- Import contrôlé
- Amélioration des tests

### Plus long terme
- Synchronisation cloud
- Sauvegarde/restauration applicative maîtrisée
- Personnalisation avancée de l’interface

---

## Auteur

Projet développé par Eraglyn.
