# Third-party notices

Il codice originale è sotto licenza MIT (`LICENSE`). I contenuti di terzi restano sotto le loro licenze.

| Componente | Dove | Licenza | Fonte (URL) | Attribuzione / condizioni |
|---|---|---|---|---|
| osmdroid 6.1.20 | `app/build.gradle` (dipendenza, non inclusa) | Apache 2.0 | https://github.com/osmdroid/osmdroid | Avviso di licenza se si distribuisce l'APK |
| Tile Esri World Imagery | **rimosse dal repo** (erano in `app/src/test/resources/tiles/`, solo test/screenshot) | Termini Esri: vietato ridistribuire i tile di base; vietata la raccolta sistematica | https://esri.com/content/dam/arcgisonline/docs/tou_summary.pdf · https://arcgis.com/home/termsofuse.html | Attribuzione "© Esri, Maxar, Earthstar Geographics". Il test ScreenshotTest richiede tile locali che ogni utente deve procurarsi in modo lecito (non forniti) |
| Screenshot con mappa Esri | `docs/screenshots/outdoor.png`, `docs/confronto/outdoor.png`, `docs/figure-tesi/outdoor-mappa.png` | Immagini che includono mappa Esri World Imagery; mostrano contenuto cartografico di terzi soggetto ai termini Esri | stesso URL Esri | Attribuzione esplicita in `README.md` (`© Esri, Maxar, Earthstar Geographics`) e in `OutdoorActivity.java` |
| JUnit 4.13.2, Robolectric 4.18.1, androidx.test | `app/build.gradle` (test, non inclusi) | EPL 1.0 / MIT / Apache 2.0 | https://junit.org/junit4/license.html · https://github.com/robolectric/robolectric · https://developer.android.com | — |
| Gradle wrapper | `gradle/wrapper/` | Apache 2.0 | https://github.com/gradle/gradle/blob/master/LICENSE | — |
| Figure della tesi triennale | `docs/figure-tesi/`, `docs/confronto/` | Opera dell'autore (Luigi); possibili diritti dell'università — **da confermare** | — | — |
| Foto sala `foto_tag*.jpg`, `indoor2.jpg` | `app/src/main/res/drawable-nodpi/` | Derivate dalla Figura 15 della tesi (inpainting, `tools/make_room_photos.py`); stesso regime delle figure della tesi | — | — |
