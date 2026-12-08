# Tiva C + HC-05 Android Controller

Android app built in Kotlin with Android Studio to control and monitor a Tiva C system over Classic Bluetooth (SPP) via an **HC-05** module.

## Features
- **Lamp Control (R1):** `Lamp On` (`LAMP:1`) and `Lamp Off` (`LAMP:0`)
- **Plug Control (R2):** `Plug On` (`PLUG:1`) and `Plug Off` (`PLUG:0`)
- **Door Status (R3):** Displays `DOOR:OPEN` / `DOOR:CLOSED`
- **Room Temperature (R4):** Displays live `TEMP:<value>` readings
- **Temperature Limit & Alert (R5):** Sends `LIMIT:<value>` and shows an alert banner on `ALARM:1` (hides on `ALARM:0`)
- **Door Log (R6):** Logs timestamped door state changes using the phone clock, alongside a TX/RX serial log

## Serial Protocol (`\n`-terminated)
- **App -> Tiva C:** `LAMP:1`, `LAMP:0`, `PLUG:1`, `PLUG:0`, `LIMIT:<number>`, `STATUS`
- **Tiva C -> App:** `DOOR:OPEN`, `DOOR:CLOSED`, `TEMP:<value>`, `ALARM:1`, `ALARM:0`

## How to Run

### Emulator (UI & Logic)
1. Open `TivaHc05Controller` in Android Studio and wait for Gradle sync to finish.
2. Select a virtual device and click **Run (`▶`)**.
3. Test buttons, logs, and disconnected-state behavior. *(Real Bluetooth connection to HC-05 requires a physical Android device.)*

### Physical Hardware (Android Phone + Tiva C + HC-05)
1. Connect Tiva C UART to HC-05 (`TX -> RX`, `RX -> TX`, shared `GND`) at matching baud rate (`9600`, `8N1`) with `\n` line endings.
2. Pair **HC-05** in your phone's Bluetooth settings (usually PIN `1234` or `0000`).
3. Enable **USB Debugging** on the phone, connect via USB, select it in Android Studio, and click **Run (`▶`)**.
4. Tap **Connect HC-05**, allow Bluetooth permissions, and test commands and telemetry.

## Project Files & Setup Notes
- `app/src/main/res/layout/activity_main.xml`: UI controls for Lamp (`R1`), Plug (`R2`), Status, Door (`R3`), Room Temperature (`R4`), Temperature Limit & Alert (`R5`), Door Log (`R6`), and Serial Log.
- `app/src/main/java/com/example/tivahc05controller/MainActivity.kt`: Button command triggers, Bluetooth permission handling, and `DOOR:` / `TEMP:` / `ALARM:` telemetry parser.
- `app/src/main/java/com/example/tivahc05controller/Hc05Manager.kt`: Bluetooth SPP connection, line-based read/write threads, and socket lifecycle management.
- `.gitignore`: Ignores generated build/cache files (`build/`, `.gradle/`, `local.properties`, etc.).