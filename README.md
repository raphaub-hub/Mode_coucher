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
2. Toucher **Copier le diagnostic**, puis coller le texte dans la conversation pour identifier les activités exposées par l’appareil.
3. Ouvrir les réglages rapides, toucher le crayon, puis ajouter la tuile **Coucher**.
4. Toucher la tuile pour ouvrir les réglages.

## Limites du prototype

La tuile essaie successivement l’activité principale connue de `com.google.android.apps.wellbeing`, l’intent public `android.settings.DIGITAL_WELLBEING_SETTINGS` et l’icône de l’application. Si aucune activité exportée ne peut être ouverte, les paramètres généraux s’affichent. Le diagnostic copie uniquement des informations techniques sur ce package et ses activités liées au sommeil ; aucune donnée d’utilisation n’est collectée.

La tuile ne désactive pas encore le mode coucher et ne propose pas les options « temporairement » ou « jusqu’à la prochaine programmation ». L’accès direct à l’écran Mode coucher et son comportement sur le realme GT7T doivent être vérifiés sur l’appareil.
