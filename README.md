# Mode coucher

Prototype Android 8+ ajoutant une tuile de réglages rapides qui ouvre les paramètres du mode coucher.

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

1. Ouvrir l’application et tester le bouton **Ouvrir les réglages**.
2. Ouvrir les réglages rapides, toucher le crayon, puis ajouter la tuile **Coucher**.
3. Toucher la tuile pour ouvrir les réglages.

## Limites du prototype

La tuile utilise l’intent Android public `android.settings.DIGITAL_WELLBEING_SETTINGS`. Si ColorOS ne le reconnaît pas, les paramètres généraux s’ouvrent à la place. Elle ne désactive pas encore le mode coucher et ne propose pas les options « temporairement » ou « jusqu’à la prochaine programmation ». Le comportement sur le realme GT7T doit être vérifié sur l’appareil.
