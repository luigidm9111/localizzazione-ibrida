# Localizzazione Ibrida / Hybrid Localization

Android app – bachelor thesis *"Un sistema di tracking ibrido"*
Ingegneria Elettronica e Informatica, A.A. 2012/13.

---

## 🇮🇹 Italiano

### Abstract
Tesi triennale su un sistema di **tracking ibrido** per smartphone Android. All'aperto la posizione viene dal GPS (con il supporto di Wi‑Fi e rete cellulare); al chiuso, dove il GPS non basta, da un **lettore RFID attivo collegato via Bluetooth** che legge tag posizionati nelle stanze. Il telefono invia periodicamente coordinate o ID del tag a un server remoto, che li inoltra a un framework di monitoraggio. Sul display l'utente vede la propria posizione su **mappa satellitare** (outdoor) oppure sulla **foto della stanza** corrispondente al tag letto (indoor).

Questo repository contiene il **client Android** della tesi triennale (A.A. 2012/13, aggiornato a **Java 17 / Android SDK 36 / AGP 9**): menu, modalità outdoor e indoor, invio delle posizioni. **Il server Java di tracking remoto non è incluso** in questo repository.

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
- **Indoor** – il lettore RFID (Bluetooth seriale, UUID `00001101-0000-1000-8000-00805F9B34FB`) emette gli ID dei tag; a ogni tag corrisponde la foto della sala con il cursore già impresso. Solo il tag 5 è documentato nella figura della tesi; per gli altri tag la vista utilizza immagini illustrative preparate a partire dalla foto di riferimento (`tools/make_room_photos.py`).
- **Service in background** – invia a intervalli configurabili (3–10 s) `gps:<lat> <lng>` oppure `rfid:<id>`.
- **Protocollo** testuale in stile chat su TCP: `/user <nick>`, `/quit`, `/list`, `/msg <testo>`.

### Flusso di utilizzo
1. **Menu** → *Connetti* (socket verso il server) → *Login* con username.
2. Scelta della frequenza di invio con i due NumberPicker (GPS e RFID).
3. **Outdoor** o **Indoor**: il Service invia la posizione a intervalli fissi.
4. *Logout* / *Disconnetti*.

### Stack
Java 17 · Android SDK 36 (minSdk 21) · osmdroid 6.1.20 · Bluetooth classico RFCOMM/SPP · Gradle (AGP 9) · JUnit 4 + Robolectric (test del parser RFID e generazione degli screenshot).

### Screenshot: figure della tesi (sinistra) e app (destra)
Per ogni schermata, a sinistra la figura della tesi, a destra la schermata dell'app.

**Menu (Fig. 9)**
![Menu: tesi e app](docs/confronto/menu.png)

**Outdoor (Fig. 11)** – mappa satellitare dell'area di prova
![Outdoor: tesi e app](docs/confronto/outdoor.png)

**Indoor (Fig. 15)** – lettura del tag 5
![Indoor: tesi e app](docs/confronto/indoor.png)

Singoli screenshot dell'app: [`docs/screenshots/`](docs/screenshots). Altre figure della tesi: [`docs/figure-tesi/`](docs/figure-tesi).

### Build ed esecuzione
```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties   # percorso del tuo Android SDK
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # test del parser RFID + rigenerazione screenshot (senza tile locali la mappa outdoor resta vuota)
```
Al primo avvio: *Impostazioni* (menu ⋮) → host/porta del server (default `server.example.org:20000`, da sostituire con il proprio) e scelta del lettore RFID Bluetooth (scansione, abbinamento e connessione dall'app; da Android 12 servono i permessi runtime `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`).

### Licenza
MIT per il codice originale – vedi [LICENSE](LICENSE). Componenti di terzi (es. osmdroid): [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Map tiles: © Esri, Maxar, Earthstar Geographics.

### Contatti
Per maggiori informazioni: luigidm91@gmail.com

### Update 2026 – proposta di evoluzione
> **Roadmap / proposta**: nulla di quanto segue è implementato in questo repository. È un'idea di come reimpostare oggi il progetto.

- **Indoor positioning moderno** – al posto del lettore RFID dedicato: beacon BLE (iBeacon, Eddystone) con *RSSI fingerprinting*; **Wi‑Fi RTT** (IEEE 802.11mc, Fine Timing Measurement, API `WifiRttManager` su Android; successore IEEE 802.11az); **UWB** (IEEE 802.15.4z, FiRa) dove serve precisione al decimetro; **Bluetooth 6.0 Channel Sounding** per la misura di distanza via BLE sui dispositivi che lo supporteranno.
- **Sensor fusion** – filtro di **Kalman** (o EKF) che combina GPS, ranging radio e sensori inerziali (IMU/PDR) per una traiettoria continua nel passaggio outdoor→indoor.
- **Mappe** – vettoriali **OpenStreetMap** con **Simple Indoor Tagging** (`indoor=room`, `level=*`) per stanze, corridoi e piani, al posto delle sole foto delle sale.
- **Privacy by design (GDPR)** – calcolo della posizione **on-device**, minimizzazione dei dati (si invia solo la zona/stanza, non le coordinate grezze), pseudonimizzazione, retention limitata, consenso esplicito.
- **Backend** – **MQTT 5.0** (OASIS) con TLS e/o **WebSocket** al posto del protocollo testuale su TCP; database time-series.
- **Digital twin** dell'edificio alimentato dai flussi di posizione.
- **AI/ML** – *anomaly detection* on-device (percorsi o soste anomale) e un **agente AI** che risponde a domande in linguaggio naturale come *«dove si trova l'asset X?»* interrogando il digital twin.

**Architettura proposta**
```mermaid
flowchart LR
  subgraph Edge["Dispositivo (edge, privacy by design)"]
    S["Sensori: GPS, BLE RSSI, Wi-Fi RTT, UWB, IMU"] --> K["Fusione con filtro di Kalman"]
    K --> M["ML on-device: anomaly detection"]
    K --> P["Posizione locale + minimizzazione/pseudonimizzazione"]
  end
  B["Beacon BLE / ancore UWB / AP Wi-Fi RTT"] --> S
  P -- "MQTT 5 (TLS) / WebSocket" --> BR["Broker + backend"]
  BR --> TS[("Time-series DB")]
  BR --> DT["Digital twin dell'edificio"]
  MAP["OSM + Simple Indoor Tagging"] --> DT
  TS --> AG["Agente AI: 'dove si trova l'asset X?'"]
  DT --> AG
  AG --> U["Utente / dashboard"]
```

---

## 🇬🇧 English

### Abstract
Bachelor thesis on a **hybrid tracking system** for Android smartphones. Outdoors the position comes from GPS (assisted by Wi‑Fi and cellular network); indoors, where GPS falls short, from an **active RFID reader connected over Bluetooth** that reads tags placed in the rooms. The phone periodically sends coordinates or tag IDs to a remote server, which forwards them to a monitoring framework. On screen the user sees their position on a **satellite map** (outdoor) or on the **photo of the room** matching the tag just read (indoor).

This repository contains the **Android client** of the bachelor thesis (A.Y. 2012/13, modernized to **Java 17 / Android SDK 36 / AGP 9**): menu, outdoor and indoor modes, and position reporting. **The Java remote tracking server is not included** in this repository.

### Problem
GPS degrades inside buildings, while indoor technologies don't cover the outdoors. Following a person or object through doors and corridors requires *one* client that picks the right source by itself and publishes a consistent stream of positions to a single collection point.

### Hybrid outdoor/indoor architecture
See the diagram above. **Outdoor**: satellite map, position cursor, UNIVERSITA/POSIZIONE checkboxes, GPS-off warning, and an offer to switch to indoor mode inside the test area. **Indoor**: tag IDs arrive from the Bluetooth SPP reader and each one maps to a room photo (only tag 5 appears in the thesis figure; the remaining tag views use illustrative images prepared from that reference photo via `tools/make_room_photos.py`). A background **Service** sends `gps:<lat> <lng>` or `rfid:<id>` every 3–10 s over a chat-like TCP text protocol (`/user`, `/quit`, `/list`, `/msg`) to a server with configurable host/port.

### Flow
Menu → Connect → Login → choose send frequency → Outdoor or Indoor → periodic position messages → Logout.

### Stack
Java 17 · Android SDK 36 (minSdk 21) · osmdroid 6.1.20 · classic Bluetooth RFCOMM/SPP · Gradle (AGP 9) · JUnit 4 + Robolectric (RFID parser tests and screenshot generation).

### Screenshots: thesis figures (left) and app (right)
See the three side-by-side images above (menu, outdoor satellite map, indoor tag 5).

### Build & run
```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # RFID parser tests + regenerates screenshots (outdoor map is blank without local tiles)
```
In *Settings* set the tracking server host/port (default `server.example.org:20000`, replace with yours) and pick the Bluetooth RFID reader (scan, pair, connect from within the app; Android 12+ needs the runtime permissions `BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`).

### License
MIT for original code – see [LICENSE](LICENSE). Third-party components (e.g. osmdroid): [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Map tiles: © Esri, Maxar, Earthstar Geographics.

### Contacts
For more information: luigidm91@gmail.com

### Update 2026 – evolution proposal
> **Roadmap / proposal**: none of the following is implemented in this repository. It is an outline of how the project could be rebuilt today.

- **Modern indoor positioning** – instead of the dedicated RFID reader: BLE beacons (iBeacon, Eddystone) with *RSSI fingerprinting*; **Wi‑Fi RTT** (IEEE 802.11mc, Fine Timing Measurement, Android `WifiRttManager`; successor IEEE 802.11az); **UWB** (IEEE 802.15.4z, FiRa) where decimetre accuracy is needed; **Bluetooth 6.0 Channel Sounding** for BLE distance measurement on supporting devices.
- **Sensor fusion** – **Kalman** filter (or EKF) combining GPS, radio ranging and inertial sensors (IMU/PDR) for a continuous outdoor→indoor trajectory.
- **Maps** – **OpenStreetMap** vector data with **Simple Indoor Tagging** (`indoor=room`, `level=*`) for rooms, corridors and floors, instead of room photos only.
- **Privacy by design (GDPR)** – **on-device** position computation, data minimisation (send only zone/room, not raw coordinates), pseudonymisation, limited retention, explicit consent.
- **Backend** – **MQTT 5.0** (OASIS) over TLS and/or **WebSocket** instead of the plain-text TCP protocol; time-series database.
- Building **digital twin** fed by the position streams.
- **AI/ML** – on-device *anomaly detection* (unusual paths or dwell times) and an **AI agent** answering natural-language questions such as *"where is asset X?"* by querying the digital twin.

**Proposed architecture**
```mermaid
flowchart LR
  subgraph Edge["Device (edge, privacy by design)"]
    S["Sensori: GPS, BLE RSSI, Wi-Fi RTT, UWB, IMU"] --> K["Kalman-filter fusion"]
    K --> M["ML on-device: anomaly detection"]
    K --> P["Local position + data minimisation/pseudonymisation"]
  end
  B["BLE beacons / UWB anchors / Wi-Fi RTT APs"] --> S
  P -- "MQTT 5 (TLS) / WebSocket" --> BR["Broker + backend"]
  BR --> TS[("Time-series DB")]
  BR --> DT["Building digital twin"]
  MAP["OSM + Simple Indoor Tagging"] --> DT
  TS --> AG["Agente AI: 'where is asset X?'"]
  DT --> AG
  AG --> U["User / dashboard"]
```
