# Adhan Islamic

Application Android gratuite pour l'Algérie : horaires de prière, adhan à l'heure exacte, qibla et adhkar, sans connexion, en arabe et en français.

## Compiler

Il faut un JDK 17 ou plus récent et le SDK Android 36 (Android Studio l'installe).

```sh
./gradlew :app:assembleDebug        # APK dans app/build/outputs/apk/debug
./gradlew :core:test :app:testDebugUnitTest :app:lintDebug   # tests et analyse
```

## Organisation

- `core` : calcul des horaires, direction de la qibla, date hégirienne et wilayas, sans dépendance à Android.
- `app/alarm` : alarme de la prochaine prière, lecture de l'adhan et notifications.
- `app/qibla` : boussole du téléphone.
- `app/adhkar` : textes et compteurs des adhkar.
- `app/ui` : écrans en Jetpack Compose.

## Son de l'adhan

Aucun enregistrement n'est livré pour l'instant : l'application joue la sonnerie d'alarme du téléphone, ou un fichier choisi par l'utilisateur. Pour en livrer un, déposer un fichier dont les droits de diffusion sont acquis sous `app/src/main/res/raw/adhan.ogg` (ou `.mp3`).

## Horaires

La règle de calcul a été déduite par comparaison avec le [calendrier 1448 du ministère des Affaires religieuses](https://marw.gov.dz/en/node/1501) ; elle est décrite dans `PrayerCalculator.kt`. L'application n'est pas officielle. Les coordonnées des villes viennent de [GeoNames](https://www.geonames.org) (CC BY 4.0).

## Adhkar

`app/src/main/assets/adhkar.json` contient les adhkar du matin, du soir et d'après la prière du recueil Hisn al-Muslim, avec leurs références de hadiths. Les textes viennent de la base livrée avec [react-native-prayer-times](https://www.npmjs.com/package/@shkomaghdid/react-native-prayer-times) (licence MIT, © 2026 shkomaghdid). Ils ont été comparés mot à mot à ceux de [morning-evening-adhkar-data](https://www.npmjs.com/package/@kazishariar/morning-evening-adhkar-data) et [hisnul-muslim-data](https://www.npmjs.com/package/@kazishariar/hisnul-muslim-data) ; seules des voyelles manquantes ou fautives ont été corrigées. Une relecture par une personne qualifiée reste à faire avant la publication.
