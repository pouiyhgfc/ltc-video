# Techniek: LTC Video

Kotlin en Jetpack Compose. De app is Engels, code en uitleg zijn Nederlands.

## Opbouw
- `app/`: de app zelf, pakket en app-id `nl.ltc.video`. Die id nooit veranderen, anders is het voor Android een andere app.
- `deel/`: kleuren, letters, knoppen, mappenkeuze, toegang, prullenbak en leesgeheugen. Dezelfde map staat ook in de andere LTC-apps (ltc-video, ltc-music, ltc-pdf, ltc-signature, ltc-books). Verbeter je hier iets algemeens, zet het dan ook daar.

## Bouwen
JDK 21 en `ANDROID_HOME` met `platforms;android-37.0` en `build-tools;36.0.0`.
- `./gradlew testDebugUnitTest` voor de tests, `./gradlew :app:assembleRelease` voor de app.
- `-Pproef` bouwt ook voor een nagebootste telefoon (x86_64).
- Nieuwe versie: `versionCode` en `versionName` in `app/build.gradle.kts` ophogen.

## Ondertekenen
De sleutel staat nooit in de repo. Alleen met deze sleutel gaat een nieuwe versie over de oude heen.
- `LTC_SLEUTEL`: het volledige pad naar het sleutelbestand (`.p12`).
- `LTC_SLEUTEL_WACHTWOORD`: het wachtwoord.
Zonder `LTC_SLEUTEL` wordt de standaardsleutel van Android gebruikt, alleen om te proberen.
Controle: `apksigner verify --print-certs app-release.apk`; de SHA-256 van het certificaat begint met `b83e300d`.

## Nieuwe versie uitbrengen
De README is de korte pagina met de download, `docs/guide.md` de uitgebreide uitleg.
De downloadknop wijst naar `LTC-Video.apk` op de branch `download`. Die branch bevat alleen de app, zodat `main` klein blijft.
Ondertekende app bouwen, op `download` het bestand vervangen, en op `main` versie en grootte in `docs/download.svg` bijwerken.

## Om te weten
- De versie van Media3 moet gelijk blijven aan die van nextlib.
- Losse ondertitel: één item vervangen in de speler werkt niet (Media3 ziet dezelfde video en slaat de ondertitel over), daarom gaat de hele rij opnieuw.
- `TextureView` in plaats van `SurfaceView`, net als in LTC Galerij.
- Mappen: `MapKeuze` bewaart per map aan of uit; de langste passende map wint. Standaard alleen `Download/`.
- Bekend: kijkplekken horen bij het nummer dat Android aan een video geeft. Leest de telefoon zijn media opnieuw in (nieuwe telefoon), dan kan een plek bij een andere video terechtkomen.
- Bekend: kies je op Android 14 of nieuwer alleen een paar video's in plaats van alles, dan toont de app alleen die, zonder uitleg.
