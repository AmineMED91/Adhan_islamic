# Adhan Islamic

Application Android gratuite pour l'Algérie : horaires de prière, adhan à l'heure exacte, qibla, adhkar et Coran, sans connexion, en arabe et en français.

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
- `app/quran` : lecture du texte et de la dernière page lue.
- `app/wird` : portion quotidienne du Coran, doua et hadith du jour, wirds personnels, et leur avancement ; le rappel est dans `app/alarm`.
- `app/widget` : widgets de l'écran d'accueil.
- `app/ui` : écrans en Jetpack Compose.

## Son de l'adhan

Aucun enregistrement n'est livré pour l'instant : l'application joue la sonnerie d'alarme du téléphone, ou un fichier choisi par l'utilisateur. Pour en livrer un, déposer un fichier dont les droits de diffusion sont acquis sous `app/src/main/res/raw/adhan.ogg` (ou `.mp3`).

## Horaires

La règle de calcul a été déduite par comparaison avec le [calendrier 1448 du ministère des Affaires religieuses](https://marw.gov.dz/en/node/1501) ; elle est décrite dans `PrayerCalculator.kt`. L'application n'est pas officielle. Les coordonnées des villes viennent de [GeoNames](https://www.geonames.org) (CC BY 4.0).

## Adhkar

`app/src/main/assets/adhkar.json` contient les adhkar du matin, du soir et d'après la prière du recueil Hisn al-Muslim, avec leurs références de hadiths. Les textes viennent de la base livrée avec [react-native-prayer-times](https://www.npmjs.com/package/@shkomaghdid/react-native-prayer-times) (licence MIT, © 2026 shkomaghdid). Ils ont été comparés mot à mot à ceux de [morning-evening-adhkar-data](https://www.npmjs.com/package/@kazishariar/morning-evening-adhkar-data) et [hisnul-muslim-data](https://www.npmjs.com/package/@kazishariar/hisnul-muslim-data) ; seules des voyelles manquantes ou fautives ont été corrigées. Une relecture par une personne qualifiée reste à faire avant la publication.

## Wird quotidien

La doua du jour est un verset du Coran cité en entier depuis le texte de Tanzil ; la liste est dans `Wird.kt`. Le hadith du jour vient de `app/src/main/assets/hadiths.json`, produit par `tools/hadiths.py` à partir de [nawawi-40-hadith-data](https://www.npmjs.com/package/@kazishariar/nawawi-40-hadith-data) (Shariar Kazi, CC BY 4.0 ; ponctuation et mentions de source modifiées). Il contient 27 des Quarante hadiths d'an-Nawawi, tous rapportés par al-Boukhari ou Mouslim ; le recueil de chacun a été comparé à [sunnah.com](https://sunnah.com/nawawi40). Les textes doivent être relus par une personne qualifiée avant la publication.

## Coran

Lecture Hafs. `app/src/main/assets/quran-uthmani.txt` est le fichier du [projet Tanzil](https://tanzil.net) (Uthmani, version 1.1, CC BY 3.0), téléchargé le 24 décembre 2026 avec les signes de pause, de prosternation et de rub. Il ne doit jamais être modifié, et sa notice doit rester à la fin du fichier. Les nouvelles versions sont annoncées sur [tanzil.net/updates](https://tanzil.net/updates/).

Contrôle fait à l'ajout : les lettres des 6236 versets sont identiques à celles du texte Hafs du Complexe du Roi Fahd, et le découpage en 604 pages et 30 juz à celui de Tanzil.

`quran-index.json` (noms des sourates, pages, juz) vient de [quran-meta](https://www.npmjs.com/package/quran-meta) (MIT). La police est [Amiri Quran](https://github.com/aliftype/amiri) (OFL 1.1), complétée par `tools/number_marks.py` avec un caractère par numéro de verset. Leurs licences sont dans `app/src/main/assets/licenses`.
