# Localizzazione Ibrida / Hybrid Localization

Android app – bachelor thesis *"Un sistema di tracking ibrido"*
Ingegneria Elettronica e Informatica, A.A. 2012/13.

---

## 🇮🇹 Italiano

### Abstract
Tesi triennale su un sistema di **tracking ibrido** per smartphone Android. All'aperto la posizione viene dal GPS (con il supporto di Wi‑Fi e rete cellulare); al chiuso, dove il GPS non basta, da un **lettore RFID attivo collegato via Bluetooth** che legge tag posizionati nelle stanze. Il telefono invia periodicamente coordinate o ID del tag a un server remoto, che li inoltra a un framework di monitoraggio. Sul display l'utente vede la propria posizione su **mappa satellitare** (outdoor) oppure sulla **foto della stanza** corrispondente al tag letto (indoor).

Questo repository contiene il codice Android dell'app della tesi: menu, modalità outdoor e indoor, invio delle posizioni al server.

### Il problema
Il GPS perde precisione dentro gli edifici, e le tecnologie indoor non coprono l'esterno. Un sistema di monitoraggio che segue una persona (o un oggetto) lungo un percorso che attraversa porte e corridoi ha bisogno di *un solo client* che scelga da solo la sorgente giusta e pubblichi un flusso di posizioni coerente verso un unico punto di raccolta.

### Architettura ibrida outdoor/indoor
```
 ┌────────────────────────── Android ───────────────────────────┐
 │ MenuActivity ──► OutdoorActivity ─ LocationManager (GPS/rete) │
 │      │      └──► IndoorActivity ─ RfidReader (Bluetooth SPP)  │──┐
 │      └─ Client (Service, timer di invio)                      │  │  TCP
 └───────────────────────────────────────────────────────────────┘  ├──► server di tracciamento
                                                                    │    (host/porta configurabili)
 lettore RFID attivo ──RFCOMM/SPP──► ID tag ──► foto stanza ────────┘    └► framework di monitoraggio
```
- **Outdoor** – mappa satellitare con cursore di posizione; due checkbox centrano la vista sull'*università* o sulla *posizione* corrente; un avviso invita ad attivare il GPS se è spento. Nell'area di prova l'app propone il passaggio alla modalità indoor.
- **Indoor** – il lettore RFID (Bluetooth seriale, UUID `00001101-0000-1000-8000-00805F9B34FB`) emette gli ID dei tag; a ogni tag corrisponde la foto della sala con il cursore già impresso.
- **Service in background** – invia a intervalli configurabili (3–10 s) `gps:<lat> <lng>` oppure `rfid:<id>`.
- **Protocollo** testuale in stile chat su TCP: `/user <nick>`, `/quit`, `/list`, `/msg <testo>`.

### Flusso di utilizzo
1. **Menu** → *Connetti* (socket verso il server) → *Login* con username.
2. Scelta della frequenza di invio con i due NumberPicker (GPS e RFID).
3. **Outdoor** o **Indoor**: il Service invia la posizione a intervalli fissi.
4. *Logout* / *Disconnetti*.

### Stack
Java 17 · Android SDK 36 (minSdk 21) · osmdroid 6.1.20 (tile Esri World Imagery) · Bluetooth classico RFCOMM/SPP · Gradle (AGP 9) · JUnit 4 + Robolectric (test del parser RFID e generazione degli screenshot).

### Screenshot: figure della tesi (sinistra) e app (destra)
Per ogni schermata, a sinistra la figura della tesi, a destra la schermata dell'app.

**Menu (Fig. 9)**
![Menu: tesi e app](docs/confronto/menu.png)

**Outdoor (Fig. 11)** – mappa satellitare dell'area di prova
![Outdoor: tesi e app](docs/confronto/outdoor.png)

**Indoor (Fig. 15)** – lettura del tag 5
![Indoor: tesi e app](docs/confronto/indoor.png)

Singoli screenshot dell'app: [`docs/screenshots/`](docs/screenshots). Altre figure della tesi: [`docs/figure-tesi/`](docs/figure-tesi).
Mappa: © Esri, Maxar, Earthstar Geographics.

### Build ed esecuzione
```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties   # percorso del tuo Android SDK
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # test del parser RFID + rigenerazione di docs/screenshots/
```
Al primo avvio: *Impostazioni* (menu ⋮) → host/porta del server (default `server.example.org:20000`, da sostituire con il proprio) e scelta del lettore RFID Bluetooth (scansione, abbinamento e connessione dall'app; da Android 12 servono i permessi runtime `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`).

### Licenza
MIT per il codice originale – vedi [LICENSE](LICENSE). Contenuti di terzi (osmdroid, mappe Esri, ecc.) sotto le rispettive licenze: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). I tile Esri non sono inclusi nel repo.

---

## 🇬🇧 English

### Abstract
Bachelor thesis on a **hybrid tracking system** for Android smartphones. Outdoors the position comes from GPS (assisted by Wi‑Fi and cellular network); indoors, where GPS falls short, from an **active RFID reader connected over Bluetooth** that reads tags placed in the rooms. The phone periodically sends coordinates or tag IDs to a remote server, which forwards them to a monitoring framework. On screen the user sees their position on a **satellite map** (outdoor) or on the **photo of the room** matching the tag just read (indoor).

This repository contains the Android code of the thesis app: menu, outdoor and indoor modes, and position reporting to the server.

### Problem
GPS degrades inside buildings, while indoor technologies don't cover the outdoors. Following a person or object through doors and corridors requires *one* client that picks the right source by itself and publishes a consistent stream of positions to a single collection point.

### Hybrid outdoor/indoor architecture
See the diagram above. **Outdoor**: satellite map, position cursor, UNIVERSITA/POSIZIONE checkboxes, GPS-off warning, and an offer to switch to indoor mode inside the test area. **Indoor**: tag IDs arrive from the Bluetooth SPP reader and each one maps to a room photo. A background **Service** sends `gps:<lat> <lng>` or `rfid:<id>` every 3–10 s over a chat-like TCP text protocol (`/user`, `/quit`, `/list`, `/msg`) to a server with configurable host/port.

### Flow
Menu → Connect → Login → choose send frequency → Outdoor or Indoor → periodic position messages → Logout.

### Stack
Java 17 · Android SDK 36 (minSdk 21) · osmdroid 6.1.20 (Esri World Imagery tiles) · classic Bluetooth RFCOMM/SPP · Gradle (AGP 9) · JUnit 4 + Robolectric (RFID parser tests and screenshot generation).

### Screenshots: thesis figures (left) and app (right)
See the three side-by-side images above (menu, outdoor satellite map, indoor tag 5). Map © Esri, Maxar, Earthstar Geographics.

### Build & run
```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # RFID parser tests + regenerates docs/screenshots/
```
In *Settings* set the tracking server host/port (default `server.example.org:20000`, replace with yours) and pick the Bluetooth RFID reader (scan, pair, connect from within the app; Android 12+ needs the runtime permissions `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`).

### License
MIT for original code – see [LICENSE](LICENSE). Third-party content (osmdroid, Esri maps, etc.) under its own license: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Esri tiles are not included in the repo.
