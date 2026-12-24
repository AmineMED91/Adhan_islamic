# Adhan Islamic

Application Android gratuite pour l'Algérie : horaires de prière et adhan à l'heure exacte, sans connexion, en arabe et en français.

## Compiler

Il faut un JDK 17 ou plus récent et le SDK Android 36 (Android Studio l'installe).

```sh
./gradlew :app:assembleDebug        # APK dans app/build/outputs/apk/debug
./gradlew test :app:lintDebug       # tests et analyse
```

## Organisation

- `core` : calcul des horaires, date hégirienne et wilayas, sans dépendance à Android.
- `app/alarm` : alarme de la prochaine prière, lecture de l'adhan et notifications.
- `app/ui` : écrans en Jetpack Compose.

## Son de l'adhan

Aucun enregistrement n'est livré pour l'instant : l'application joue la sonnerie d'alarme du téléphone, ou un fichier choisi par l'utilisateur. Pour en livrer un, déposer un fichier dont les droits de diffusion sont acquis sous `app/src/main/res/raw/adhan.ogg` (ou `.mp3`).

## Horaires

La règle de calcul a été déduite par comparaison avec le [calendrier 1448 du ministère des Affaires religieuses](https://marw.gov.dz/en/node/1501) ; elle est décrite dans `PrayerCalculator.kt`. L'application n'est pas officielle. Les coordonnées des villes viennent de [GeoNames](https://www.geonames.org) (CC BY 4.0).
