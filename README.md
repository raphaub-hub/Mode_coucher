# Mode coucher

Prototype Android 8+ avec un raccourci vers Mode coucher et une pause de 30 minutes déclenchée explicitement.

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

1. Ouvrir l’application et tester **Ouvrir Mode coucher**.
2. Dans **Pause 30 minutes**, toucher **Ouvrir les réglages d’accessibilité**, puis activer manuellement **Pause 30 min – Mode coucher**. Android affichera son avertissement générique sur les services d’accessibilité.
3. Revenir dans l’application et toucher **Mettre en pause 30 min**, ou ajouter la tuile **Pause 30 min** dans les réglages rapides.
4. Vérifier sur l’écran Digital Wellbeing que le mode est en pause ; il doit reprendre automatiquement après 30 minutes.
5. La tuile **Coucher** reste disponible pour ouvrir directement Mode coucher.

## Fonctionnement et confidentialité de la pause

La pause utilise un `AccessibilityService` parce qu’aucune commande publique documentée n’a été trouvée pour cliquer sur le bouton système. La configuration système limite les événements à `com.google.android.apps.wellbeing`. Le service ne consulte le contenu de la fenêtre qu’après une demande explicite et seulement si la fenêtre active appartient à ce package.

Une demande expire après 30 secondes. Le service recherche le libellé exact `Mettre en pause 30 min` dans la hiérarchie de la fenêtre, avec normalisation des espaces et espaces insécables. La demande explicite démarre elle-même les tentatives, qui sont renouvelées toutes les 500 ms afin de tenir compte du chargement de l’écran et de l’absence éventuelle d’événement d’accessibilité. Il vérifie que le nœud ou son parent cliquable est visible et activé, puis clique au maximum une fois. Les autres packages, les autres libellés et les nœuds protégés par une permission sont ignorés. Les nœuds invalidés pendant une transition sont ignorés sans faire planter le service. Seuls un identifiant de demande, son horodatage, un état technique et un diagnostic local sont conservés. Le diagnostic contient des métadonnées (package, classe, états des nœuds, nombre de nœuds et longueurs de texte), jamais le texte affiché ; aucune donnée n’est transmise.

L’activation du service doit être faite manuellement dans les réglages Android. L’application affiche cette divulgation avant l’activation. Ce prototype doit être testé sur l’appareil, car la hiérarchie d’accessibilité de Digital Wellbeing peut varier selon sa version.

## Destinations et autres limites

La tuile Coucher essaie dans l’ordre `WindDownEntryActivity` et `WindDownAutomaticZenRuleEntryActivity`, deux activités confirmées sur le realme GT7T de l’utilisateur, puis l’activité principale de Bien-être numérique, l’intent public `android.settings.DIGITAL_WELLBEING_SETTINGS` et l’icône de l’application. Si aucune activité exportée ne peut être ouverte, les paramètres généraux s’affichent.

La liste de diagnostic propose uniquement les activités exportées, activées et sans permission spéciale du package `com.google.android.apps.wellbeing`, filtrées sur des noms liés au sommeil ou à Bien-être numérique. Le diagnostic copie uniquement des informations techniques ; aucune donnée d’utilisation n’est collectée.

La pause ne désactive pas définitivement le mode coucher et ne propose pas encore l’option « jusqu’à la prochaine programmation ».
