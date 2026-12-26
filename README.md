# Mode coucher

Prototype Android 8+ ajoutant une tuile de réglages rapides qui tente d’ouvrir directement Mode coucher.

## Compilation

Prérequis : JDK 17 et SDK Android 35.

```bash
./gradlew assembleDebug
./gradlew lintDebug
```

L’APK de débogage est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

## Installation et utilisation

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

1. Ouvrir l’application et tester le bouton **Ouvrir Mode coucher**.
2. Ouvrir les réglages rapides, toucher le crayon, puis ajouter la tuile **Coucher** et la tester.
3. Si le raccourci ne fonctionne pas, utiliser **Directions à essayer** et **Copier le diagnostic** pour identifier les activités disponibles sur l’appareil.

## Destinations et limites du prototype

La tuile essaie dans l’ordre `WindDownEntryActivity` et `WindDownAutomaticZenRuleEntryActivity`, deux activités confirmées sur le realme GT7T de l’utilisateur, puis l’activité principale de Bien-être numérique, l’intent public `android.settings.DIGITAL_WELLBEING_SETTINGS` et l’icône de l’application. Si aucune activité exportée ne peut être ouverte, les paramètres généraux s’affichent.

La liste de diagnostic propose uniquement les activités exportées, activées et sans permission spéciale du package `com.google.android.apps.wellbeing`, filtrées sur des noms liés au sommeil ou à Bien-être numérique. Le diagnostic copie uniquement des informations techniques ; aucune donnée d’utilisation n’est collectée.

La tuile ne désactive pas encore le mode coucher et ne propose pas les options « temporairement » ou « jusqu’à la prochaine programmation ». Son ouverture directe de Mode coucher doit être validée sur l’appareil.
