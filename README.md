# Blennay GT86 — Telemetria OBD2 per Autoradio Android (ATOTO A5)

App Android in **Kotlin + Jetpack Compose** progettata in modalità landscape per autoradio Android (**ATOTO A5**) e calibrata su misura per **Toyota GT86 / Subaru BRZ (ZN6 • FA20 2.0 Boxer, cambio 6 marce TL70)**.

L'interfaccia fonde lo stile pulito **Apple CarPlay Liquid Glass** con i colori, la trama mesh ondulata antracite, le ghiere in argento satinato, la fascia bianca contagiri e gli accenti rossi del cruscotto originale della **GT86 2013**.

---

## Funzionalità principali

### 1. Plancia Personalizzabile (3 Manometri Circolari + 4 Widget)
- **Manometri circolari ad alto contrasto** in stile Liquid Glass con fascia bianca contagiri OEM 2013, zona rossa **7400–9000 RPM**, marker di picco e **allerta rossa lampeggiante** al superamento delle soglie di sicurezza.
- **Personalizzazione completa**: tocca qualsiasi manometro, widget inferiore oppure il menu rapido nei **9 quadrati** in basso a sinistra per scegliere tra **11 parametri OBD2**:
  - Giri Motore (`010C`), Velocità (`010D`), Temperatura Acqua ECT (`0105`), **Temperatura Olio Motore via ISO-TP (`2101` / `221107` / `015C`)**, Tensione Batteria (`ATRV` / `0142`), Anticipo Accensione (`010E`), Rapporto Stechiometrico AFR (`0144`), Aria Aspirata IAT (`010F`), Pressione Collettore MAP (`010B`), Carico Motore (`0104`), Farfalla TPS (`0111`).
- **Polling adattivo**: l'adattatore ELM327 interroga prioritariamente i PID attivi in plancia per massimizzare la fluidità (Hz).
- **4 stili cruscotto** (`GT86 OEM`, `GT86 Dark`, `Night Amber`, `Silver Ice`).

### 2. Sezione ECO — Coach Guida FA20 Zero-Distrazioni
- Stima in tempo reale **Pendenza Strada** (**Salita / Pianura / Discesa**) confrontando carico motore, farfalla e accelerazione OBD2 rispetto al modello di resistenza della GT86.
- Evita il **sottocoppia sul boxer FA20** (suggerendo di scalare in salita), indica il **cambio marcia ottimale** (`↑` / `↓`), rileva il **Cut-Off carburante (`0.0 L/100km`)** in rilascio/discesa e mostra una barra periferica di sforzo del motore con punteggio ECO.

### 3. Sezione Salute & Warm-Up FA20
- **Monitor termico in 4 fasi** meccanicamente corrette per motori moderni D-4S:
  1. **Avvio (`< 42 °C`)**: consiglia partenza dolce immediata evitando il riscaldamento prolungato da fermo.
  2. **Riscaldamento Attivo (`42–75 °C`)**: guida normale fluida OK, avvisa in rosso se si superano 4000 giri o carico elevato a olio freddo.
  3. **FA20 Pronta (`75–118 °C` e acqua ≥ 78 °C)**: piena prestazione `7400 RPM` OK.
  4. **Cool-Down (`≥ 118 °C`)**: consiglia 1–2 minuti di guida calma prima di spegnere il motore.
- **Check Salute Boxer live**: **Fuel Trim (`LTFT` `0107` + `STFT` `0106`)**, stato **alternatore/batteria**, delta termico Olio/Acqua e stato **spia MIL**.

### 4. Errori ECU (Diagnosi OBD2)
- Lettura stato spia motore **MIL** (`Mode 0101`), **errori confermati (`Mode 03`)** e **pendenti (`Mode 07`)** con dizionario dedicato ai codici tipici **FA20 / GT86** (`P0016–P0019`, `P0351–P0354`, `P0420`, `P0171`, `C1201`, ecc.).
- **Cancellazione errori (`Mode 04`)** con conferma di sicurezza + **terminale live ELM327 / ISO-TP** per test manuali di comandi `AT` e UDS/Mode 21.

### 5. Connessione Bluetooth Classic ELM327 + Modalità Demo
- Connessione **Bluetooth Classic RFCOMM/SPP** (`00001101-0000-1000-8000-00805F9B34FB`) con doppio fallback per autoradio Android e cloni ELM327, gestione permessi Android 8–11 e Android 12+, e riconnessione automatica.
- **Parser & Riassemblatore ISO-TP (ISO 15765-2)** completo per frame singoli e multi-frame (calibrato di default su `TX 7E0 / RX 7E8`, comando `2101`, byte offset `28 = AC - 40` per la temperatura olio GT86 2013, con profili alternativi e PID personalizzabile).
- **Modalità Demo FA20 integrata** per provare tutta l'app anche senza adattatore collegato.

---

## Requisiti e Installazione su ATOTO A5

- **Android**: 8.0+ (API 26+) — testata in modalità landscape fullscreen con schermo sempre attivo (`FLAG_KEEP_SCREEN_ON`).
- **Adattatore OBD2**: qualsiasi adattatore **ELM327 Bluetooth Classic** (es. OBDII, Vgate iCar, Veepeak, Konnwei, OBDLink).

### Compilazione APK da sorgente
```bash
./gradlew assembleDebug
```
L'APK viene generato in:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Esecuzione test unitari (ISO-TP, Eco Coach, Salute FA20)
```bash
./gradlew testDebugUnitTest
```

### Setup rapido in auto
1. Installa l'APK sull'ATOTO A5 via chiavetta USB o `adb install`.
2. Associa l'adattatore ELM327 nelle impostazioni Bluetooth dell'ATOTO (PIN tipico `1234` o `0000`).
3. Apri **Blennay GT86**, tocca i **9 quadrati** in basso a sinistra → **BT OBD** e seleziona l'adattatore associato.

---

## Struttura del progetto

```text
app/src/main/java/com/carplay/obd/
├── MainActivity.kt                  # Immersive landscape host & navigazione
├── obd/
│   ├── Elm327BluetoothClient.kt     # Client RFCOMM/SPP, init ELM327, polling & DTC
│   ├── IsoTpReassembler.kt          # Decodifica Mode 01/03/07 & ISO-TP multi-frame
│   ├── EcoCoachEngine.kt            # Stima pendenza strada & coach anti-sottocoppia FA20
│   ├── Fa20HealthEngine.kt          # Logica Warm-Up 4 fasi, Fuel Trim & stato ECU
│   ├── TelemetryModels.kt           # Modelli telemetria, profili ISO-TP & temi GT86
│   └── TelemetrySimulator.kt        # Simulatore realistico GT86 FA20 / TL70
├── viewmodel/
│   └── TelemetryViewModel.kt        # StateFlow, persistenza SharedPreferences & sessioni
└── ui/
    ├── theme/CarPlayTheme.kt        # Palette GT86 2013, Liquid Glass & mesh ondulata
    ├── components/                  # Dock, top pill bar, manometri, menu 9 quadrati, modali
    └── screens/                     # Plancia, ECO Coach, Salute FA20, Errori ECU, Setup
```
