# Techniek: LTC Video

Kotlin en Jetpack Compose. De app is Engels, code en uitleg zijn Nederlands.

## Opbouw
- `app/`: de app zelf, pakket en app-id `nl.ltc.video`. Die id nooit veranderen, anders is het voor Android een andere app.
- `deel/`: kleuren, letters, knoppen, mappenkeuze, toegang, prullenbak, leesgeheugen en updates. Dezelfde map staat ook in de andere LTC-apps (ltc-video, ltc-music, ltc-pdf, ltc-signature, ltc-books). Verbeter je hier iets algemeens, zet het dan ook daar.

## Bouwen
JDK 21 en `ANDROID_HOME` met `platforms;android-37.0` en `build-tools;36.0.0`.
- `./gradlew testDebugUnitTest` voor de tests, `./gradlew :app:assembleRelease` voor de app.
- `-Pproef` bouwt ook voor een nagebootste telefoon (x86_64).

## Ondertekenen
De sleutel staat nooit in de repo. Alleen met deze sleutel gaat een nieuwe versie over de oude heen.
- `LTC_SLEUTEL`: het volledige pad naar het sleutelbestand (`.p12`).
- `LTC_SLEUTEL_WACHTWOORD`: het wachtwoord.
Zonder `LTC_SLEUTEL` wordt de standaardsleutel van Android gebruikt, alleen om te proberen.
Controle: `apksigner verify --print-certs app-release.apk`; de SHA-256 van het certificaat begint met `b83e300d`.

## Nieuwe versie uitbrengen
De README is de korte pagina met de download, `docs/guide.md` de uitgebreide uitleg.
1. `versionCode` en `versionName` ophogen in `app/build.gradle.kts`, en in `docs/nieuw.txt` zetten wat er nieuw is (Engels, kort: dit zien mensen in de app).
2. Naar `main`. GitHub bouwt, test en speelt een update na (workflow Proef).
3. `hulp/uitgeven.py` in `pouiyhgfc/ltc-website` haalt die app op, ondertekent hem en zet hem op de branch `uitgave`. De workflow Uitgave maakt er een release van met `update.txt`.

Zonder `update.txt` bij de nieuwste release zien mensen de update niet. Maak een release dus nooit met de hand.

## Updates vanuit de app
Code in `deel/`: `Uitgave.kt` (lezen van `update.txt`), `Updates.kt` (kijken, downloaden, nakijken) en `UpdateScherm.kt`.
- Kijkt bij het openen, hooguit één keer per dag, naar `releases/latest/download/update.txt`. Niet via de API van GitHub: die staat maar 60 vragen per uur per internetadres toe.
- Het adres staat als `ltc.updates` in het manifest van de app. De rechten en de FileProvider komen uit `deel/`.
- Installeren gaat via het gewone scherm van Android. Dat geeft na afloop een knop om de app te openen; een stille installatie sluit de app zonder iets te zeggen.
- Zet Android het recht om te installeren aan, dan kan hij de app afsluiten. Daarom blijft de download staan en gaat het daarna meteen verder.
- `hulp/update_proef.py` speelt alles na: geen update, kapotte download, andere sleutel, later, en echt bijwerken.

## Om te weten
- De versie van Media3 moet gelijk blijven aan die van nextlib.
- Losse ondertitel: één item vervangen in de speler werkt niet (Media3 ziet dezelfde video en slaat de ondertitel over), daarom gaat de hele rij opnieuw.
- `TextureView` in plaats van `SurfaceView`, net als in LTC Galerij.
- Mappen: `MapKeuze` bewaart per map aan of uit; de langste passende map wint. Standaard alleen `Download/`.
- Bekend: kijkplekken horen bij het nummer dat Android aan een video geeft. Leest de telefoon zijn media opnieuw in (nieuwe telefoon), dan kan een plek bij een andere video terechtkomen.
- Bekend: kies je op Android 14 of nieuwer alleen een paar video's in plaats van alles, dan toont de app alleen die, zonder uitleg.
