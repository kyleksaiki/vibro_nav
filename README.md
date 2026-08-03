# VibroNav

Learn more about this project at: 🚀🌐www.kylesaiki.com 🌐🚀


**Haptic turn-by-turn navigation.** VibroNav reads Google Maps' turn-by-turn
directions on your phone and relays each turn to a wrist wearable as a vibration —
left wrist buzzes for a left turn, right wrist for a right turn — so you can
navigate without looking at a screen.

> Placed 7th of 30+ teams at SJSU's SpartUp Startup Competition.

The system has two halves: an **Android app** (Kotlin + Jetpack Compose) and
**wrist-band firmware** for the Seeed Studio XIAO nRF52840, connected over
Bluetooth Low Energy.

---

## How it works

1. Google Maps posts a turn-by-turn navigation notification.
2. A `NotificationListenerService` in the app reads that notification's text.
3. A parser detects whether the next maneuver is **left** or **right**.
4. A de-duplication layer collapses Maps' ~1 Hz notification refreshes so each
   maneuver buzzes **once**, not repeatedly.
5. `BleManager` writes a one-byte command over BLE to the matching wrist band.
6. The band's firmware receives the byte and pulses its vibration motor.

Every detected turn is recorded in an in-app **Log** tab (direction, time, and
whether a band actually buzzed).

---

## Repository structure

```
VibroNav/
├── app/                     Android app (Kotlin, Jetpack Compose)
│   └── src/main/java/com/example/vibronav/
│       ├── MainActivity.kt          app entry, permissions, band connect
│       ├── ble/BleManager.kt        BLE connect + buzz commands
│       ├── service/                 Maps notification listener + turn parser
│       ├── core/TurnLogStore.kt     in-memory turn history
│       └── ui/                      Compose dashboard, Log, Settings
├── firmware/
│   └── VibroNav_XIAO_nRF52840/      Arduino sketch for the wrist band
├── docs/
│   └── BUILD_GUIDE.md               step-by-step wearable build + wiring
├── build.gradle.kts, settings.gradle.kts, gradle.properties
└── README.md
```

---

## Hardware (per wrist band — build two)

| Part | Notes |
|---|---|
| Seeed Studio XIAO nRF52840 | microcontroller + BLE radio |
| Coin vibration motor | ~3 V, ~85 mA, red (+) / blue (−) leads |
| S8050 NPN transistor | low-side switch (TO-92, pinout E-B-C) |
| 1N4148 diode | flyback protection across the motor |
| 1 kΩ resistor | transistor base |
| 3.7 V LiPo | e.g. 150 mAh, charges over the XIAO's USB-C |

**Wiring in one line:** `3V3 → motor(+)`, `motor(−) → transistor collector`,
`emitter → GND`, `D0 (or D9) → 1 kΩ → base`, flyback diode across the motor with
the band toward the 3V3 side, and the LiPo on the `BAT+`/`BAT−` pads. Full
step-by-step with diagram is in [`docs/BUILD_GUIDE.md`](docs/BUILD_GUIDE.md).

---

## Build & run the Android app

1. Open the project in Android Studio.
2. Run on an Android device (Android 8.0 / API 26 or newer; BLE requires a
   physical device, not the emulator).
3. Grant **Notification access**: Settings → Apps → Special access →
   Notification access → enable VibroNav. Without this the app can't read Maps.
4. Put each band's MAC address in `MainActivity.connectBands()` (find the MAC
   with the free **nRF Connect** app by scanning for `VibroNav-L` / `VibroNav-R`).

## Flash the firmware

1. Install the Arduino IDE and add the Seeed board package (URL in the sketch
   header), then install **Seeed nRF52 Boards**.
2. Open `firmware/VibroNav_XIAO_nRF52840/VibroNav_XIAO_nRF52840.ino`.
   (The `#include <Adafruit_TinyUSB.h>` at the top is required on this board.)
3. Set `DEVICE_NAME` / `BUZZ_ON_BYTE` per band and upload. If upload fails,
   double-tap the XIAO's RESET button to enter bootloader mode.

---

## Notes

- `local.properties` is intentionally git-ignored — it holds a machine-specific
  Android SDK path and should not be committed.
- The app package is `com.example.vibronav` (placeholder).
- Firmware defaults `MOTOR_PIN` to `D0`; change it if you wired the transistor
  base to a different pin (e.g. `D9`).
