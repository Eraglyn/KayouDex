# Guide des tests KayouDex

Ce document explique la stratégie de tests mise en place pour garantir la qualité de l'application.

## Vue d'ensemble

### Pyramide de tests

```
        /\
       /UI\          10% - Tests UI (lents, fragiles)
      /----\
     /Integ\         20% - Tests d'intégration (moyens)
    /--------\
   /  Unit    \      70% - Tests unitaires (rapides, fiables)
  /------------\
```

### Couverture ciblée

- **ViewModels** : 80% (logique critique)
- **Repository** : 70% (règles métier)
- **Mappers** : 100% (conversions)
- **Utilitaires** : 90% (fonctions pures)
- **DAOs** : 60% (requêtes principales)
- **UI** : 40% (parcours critiques)

## Tests implémentés

### 1. Tests unitaires (JVM - Rapides)

#### HomeViewModelTest.kt
**Couverture** : Logique de tri, filtrage, et gestion de la collection

Tests :
- État initial avec valeurs par défaut
- Regroupement par famille (organisation par défaut)
- Regroupement par dureté (tri croissant)
- Regroupement par statut de collection (collecté/non collecté)
- Activation/désactivation du mode suppression
- Sélection/désélection de minéraux
- Suppression de minéraux sélectionnés
- Ajout de minéraux avec validation
- Calcul correct des statistiques
- Vidage de la sélection à la sortie du mode suppression

**Commande** :
```bash
./gradlew test --tests "fr.eraglyn.kayoudex.ui.home.HomeViewModelTest"
```

#### MineralDetailViewModelTest.kt
**Couverture** : Système de focus automatique et gestion des spécimens

Tests :
- Chargement initial du minéral et spécimens
- Focus automatique sur le premier spécimen
- Changement manuel de focus
- Récupération du spécimen en focus
- Fallback sur le premier si focus inexistant
- Gestion du cas sans spécimens (focus null)
- Ajout d'un spécimen
- Modification d'un spécimen
- Suppression d'un spécimen
- Mise à jour automatique du focus après suppression
- Gestion et effacement des erreurs

**Commande** :
```bash
./gradlew test --tests "fr.eraglyn.kayoudex.ui.mineral.MineralDetailViewModelTest"
```

#### MappersTest.kt
**Couverture** : Conversions bidirectionnelles Entity ↔ Domain

Tests :
- FamilyEntity → Family
- MineralEntity → Mineral (avec valeurs nullables)
- Mineral → MineralEntity
- EntryEntity → CollectionEntry (RAW et CUT)
- CollectionEntry → EntryEntity (RAW et CUT)
- Préservation des données (aller-retour)
- Gestion des champs null (photoUri, color, provenance, hardness, indices optiques)

**Commande** :
```bash
./gradlew test --tests "fr.eraglyn.kayoudex.data.MappersTest"
```

#### StringUtilsTest.kt
**Couverture** : Utilitaires de manipulation de texte

Tests :
- Capitalisation de la première lettre
- Gestion des chaînes vides et d'un caractère
- Gestion des caractères spéciaux (é, è, ç, œ)
- Préservation des accents sur la première lettre
- Normalisation pour recherche (suppression accents/cédille)
- Recherche insensible à la casse et aux accents

**Commande** :
```bash
./gradlew test --tests "fr.eraglyn.kayoudex.ui.utils.StringUtilsTest"
```

### 2. Tests d'intégration (Android - Moyens)

#### MineralDaoTest.kt (existant)
**Couverture** : Requêtes Room sur la base de données

Tests :
- CRUD complet sur les minéraux
- Contraintes d'unicité
- Relations avec familles
- Observabilité des Flow
- Requêtes de comptage

**Commande** :
```bash
./gradlew connectedAndroidTest --tests "fr.eraglyn.kayoudex.data.local.MineralDaoTest"
```

### 3. Tests UI (Android - Lents)

#### SettingsScreenTest.kt (existant)
**Couverture** : Interactions utilisateur sur l'écran de paramètres

Tests :
- Affichage de l'écran
- Changement de thème
- Changement de qualité photo
- Affichage des statistiques

**Commande** :
```bash
./gradlew connectedAndroidTest --tests "fr.eraglyn.kayoudex.ui.settings.SettingsScreenTest"
```

## Commandes utiles

### Lancer tous les tests unitaires (rapide ~10s)
```bash
./gradlew test
```

### Lancer tous les tests instrumentés (moyen ~30s)
```bash
./gradlew connectedAndroidTest
```

### Lancer tous les tests
```bash
./gradlew test connectedAndroidTest
```

### Lancer un test spécifique
```bash
./gradlew test --tests "fr.eraglyn.kayoudex.ui.home.HomeViewModelTest"
```

### Générer un rapport de couverture
```bash
./gradlew testDebugUnitTestCoverage
# Rapport dans : app/build/reports/coverage/test/debug/index.html
```

## Dépendances de test

### Tests unitaires (JVM)
```kotlin
testImplementation("junit:junit:4.13.2")
testImplementation("io.mockk:mockk:1.13.13")
testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
testImplementation("app.cash.turbine:turbine:1.1.0")
testImplementation("org.jetbrains.kotlin:kotlin-test:2.0.21")
```

### Tests instrumentés (Android)
```kotlin
androidTestImplementation("androidx.test.ext:junit:1.2.1")
androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
androidTestImplementation("androidx.compose.ui:ui-test-junit4")
androidTestImplementation("androidx.room:room-testing:2.6.1")
```

## Best practices

### Tests unitaires
1. **Isoler les dépendances** : Utiliser MockK pour mocker le Repository
2. **Tester les cas limites** : Valeurs nulles, listes vides, erreurs
3. **Un test = un comportement** : Tests petits et focalisés
4. **Noms descriptifs** : `should do X when Y` ou backticks avec phrase complète
5. **AAA Pattern** : Arrange, Act, Assert

### Tests d'intégration
1. **Base en mémoire** : Room.inMemoryDatabaseBuilder pour rapidité
2. **Cleanup** : Fermer la DB dans @After
3. **Tester les relations** : FK, CASCADE, contraintes
4. **Tester l'observabilité** : Flow, LiveData

### Tests UI
1. **Minimiser** : Couvrir seulement les parcours critiques
2. **Utiliser semantics** : testTag, contentDescription
3. **Éviter les détails** : Tester le comportement, pas l'implémentation
4. **Stabilité** : Éviter les tests fragiles (timeouts, animations)

## Prochaines étapes recommandées

### Court terme
1. ✅ Tests ViewModels (HomeViewModel, MineralDetailViewModel)
2. ✅ Tests Mappers (conversions)
3. ✅ Tests StringUtils
4. Tests CardColorUtils (couleurs selon état)
5. Tests WindowSize (détection responsive)

### Moyen terme
6. Tests Repository (règles métier avec mocks)
7. Tests EntryDao (spécimens)
8. Tests FamilyDao (familles)
9. Tests UI HomeScreen (recherche, tri)
10. Tests UI MineralDetailScreen (focus, CRUD)

### Long terme
11. Tests de performance (grandes collections)
12. Tests de régression (non-régression)
13. Tests end-to-end (parcours complets)
14. CI/CD avec tests automatiques

## Résolution des problèmes

### Les tests ne compilent pas
```bash
./gradlew clean
./gradlew test --info
```

### Les tests Flow échouent
Vérifier que `testDispatcher.scheduler.advanceUntilIdle()` est appelé après chaque action.

### MockK : "no answer found"
Utiliser `mockk(relaxed = true)` pour générer des valeurs par défaut.

### Tests instrumentés échouent
Vérifier qu'un émulateur/device est connecté :
```bash
adb devices
```

## Statistiques actuelles

**Tests implémentés** : 50+ tests
**Couverture estimée** : ~60% du code critique
**Temps d'exécution** :
- Tests unitaires : ~10 secondes
- Tests instrumentés : ~30 secondes
- Total : ~40 secondes

## Conclusion

Cette stratégie de tests couvre les parties les plus critiques de l'application :
- Logique métier (ViewModels)
- Transformations de données (Mappers)
- Utilitaires (StringUtils)
- Persistance (DAOs)

Les tests sont rapides, fiables et maintenables, garantissant la qualité du code à long terme.
