# Mode coucher

Prototype Android 8+ ajoutant une tuile de réglages rapides qui tente d’ouvrir Bien-être numérique.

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

1. Ouvrir l’application et tester le bouton **Ouvrir Bien-être numérique**.
2. Dans **Directions à essayer**, toucher chaque activité pour identifier celle qui ouvre Mode coucher. Le nom technique du dernier essai reste affiché dans l’application.
3. Si nécessaire, toucher **Copier le diagnostic**, puis coller le texte dans la conversation.
4. Ouvrir les réglages rapides, toucher le crayon, puis ajouter la tuile **Coucher**.

## Limites du prototype

La liste propose uniquement les activités exportées, activées et sans permission spéciale du package `com.google.android.apps.wellbeing`, filtrées sur des noms liés au sommeil ou à Bien-être numérique. La tuile essaie l’activité principale connue, l’intent public `android.settings.DIGITAL_WELLBEING_SETTINGS` et l’icône de l’application. Si aucune activité exportée ne peut être ouverte, les paramètres généraux s’affichent.

Le diagnostic copie uniquement des informations techniques sur ce package et ses activités liées au sommeil ; aucune donnée d’utilisation n’est collectée. La tuile ne désactive pas encore le mode coucher et ne propose pas les options « temporairement » ou « jusqu’à la prochaine programmation ». L’accès direct à l’écran Mode coucher et son comportement sur le realme GT7T doivent être vérifiés sur l’appareil.
