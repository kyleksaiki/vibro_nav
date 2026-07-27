# VibroNav Wearable — Build Guide

Building the wrist band: a Seeed XIAO nRF52840 that buzzes a coin vibration
motor when your phone sends it a Bluetooth command. You build **two** of these —
one left, one right. Everything below is for one band; repeat for the second.

The phone app is already done. This guide is only the hardware plus the final
step of pointing the app at each band.

---

## 1. Your parts

| Part | What it is | Its job |
|---|---|---|
| Seeed XIAO nRF52840 | The microcontroller + Bluetooth radio | Receives the buzz command, switches the motor on |
| Coin vibration motor | Flat pancake motor, red (+) / blue (−) leads, ~3 V, ~85 mA | The thing you feel on your wrist |
| LiPo battery | 3.7 V, 150 mAh, with protection board + JST plug | Powers the band when unplugged from USB |
| S8050 transistor | NPN bipolar transistor, TO-92 package | Electronic switch — lets the tiny D0 pin control the motor's big current |
| Flyback diode | 1N4148-type, glass body, black band, rated 75 V | Absorbs the voltage spike the motor kicks back when it switches off |
| Resistor | ~1 kΩ | Limits current into the transistor's base so the pin isn't strained |
| Perfboard, header pins, solder | — | Physical assembly |

---

## 2. Why the transistor and diode exist (read this once)

**The transistor is a switch.** The XIAO's D0 pin can only safely push a few
milliamps, but the motor wants about 85 mA. So D0 can't power the motor directly.
Instead, D0 sends a tiny signal into the transistor's **base**, and the transistor
lets the motor's much larger current flow from the **collector** to the
**emitter** (which goes to ground). The motor's power comes from the 3V3 rail,
not from the pin. The pin only *controls*; the transistor does the heavy lifting.

**The diode is a one-way pressure valve.** A motor is a coil of wire, and coils
resist having their current cut off suddenly. When the transistor switches the
motor off, the collapsing magnetic field kicks back a sharp reverse voltage spike
that can damage the transistor or the XIAO. The flyback diode is wired across the
motor so it does nothing during normal operation, but the instant that reverse
spike appears, the diode opens and safely loops that energy away. This is why its
band direction matters — see below.

---

## 3. The circuit

```
  3V3  ───────────►  motor  red (+)
                     motor  blue (−)  ──────►  COLLECTOR
                                                 S8050  ── EMITTER ──►  GND
  D0   ──►  [ 1 kΩ ]  ──►  BASE

  Flyback diode ACROSS the motor:
        band (cathode) end  ──►  3V3 / red side
        plain end           ──►  collector / blue side

  Battery (underside pads):
        red   ──►  BAT+
        black ──►  BAT−
```

**Two orientations you must get right:**

- **S8050 pinout** — hold it with the flat face toward you and the legs pointing
  down. The legs are, left to right: **Emitter, Base, Collector (E-B-C)**.
  Swapping E and C is the most common mistake and stops it from switching.
- **Diode band** — the black band marks the cathode. It goes to the **3V3 (red)
  side** of the motor. Backwards, it shorts the motor whenever the transistor
  turns on.

---

## 4. The connections (exact pad labels)

On your XIAO, `0` is the pad marked `0` (that is D0). `3V3` and `GND` are on the
left edge. The two battery pads are in the **center of the underside**, marked
`+` and `−`.

1. `3V3` → motor **red** wire
2. Motor **blue** wire → S8050 **collector** (right leg)
3. S8050 **emitter** (left leg) → `GND`
4. `0` (D0) → 1 kΩ resistor → S8050 **base** (middle leg)
5. Diode across the two motor wires — **band toward the red / 3V3 side**
6. Battery **red** → `+` pad, **black** → `−` pad (do this last, USB unplugged)

---

## 5. Soldering, in order

Do it in this sequence so you're never working around fragile joints.

1. **Solder the header pins onto the XIAO first.** This anchors it to the
   perfboard and gives you sturdy points to work from.
2. **Solder the S8050.** Give its three legs separate perfboard holes with a
   little gap so they can't bridge. Confirm E-B-C orientation before committing.
   Don't hold the iron on the legs more than a few seconds — heat damages
   semiconductors.
3. **Solder the 1 kΩ resistor** from the D0 (`0`) row to the base (middle) leg.
4. **Solder the diode** across the motor's two solder points, band toward the
   red / 3V3 side.
5. **Solder the motor leads** — red to 3V3, blue to the collector.
6. **Solder the battery last** (next section).

After every joint, look closely for **solder bridges** — stray blobs connecting
two neighboring pads. They are the number-one cause of "it doesn't work" and can
short power to ground. Before connecting the battery, set a multimeter to
continuity and touch 3V3 and GND: it should **not** beep. If it beeps, you have a
short — find and clear it before powering up.

---

## 6. Connecting the battery

Your LiPo ends in a JST plug, but the XIAO has bare solder pads, so the simplest
route is to cut the plug off and solder the wires directly.

1. **Unplug USB.** Never solder the battery with the board powered.
2. Cut the JST plug off, leaving as much wire as you can.
3. **Strip and tin one wire at a time.** Never let the bare red and black leads
   touch each other — a LiPo can dump a large current into a short.
4. Solder **red → `+` pad**, **black → `−` pad** on the underside center.

Getting polarity right matters: reversing the battery can destroy the XIAO
instantly.

**Charging:** just plug in USB-C. The XIAO's onboard charging chip tops up the
LiPo automatically at a safe current for a 150 mAh cell. Don't charge a puffy or
damaged cell, and don't leave it charging unattended overnight.

*(If you'd rather keep the battery removable, solder a matching JST-PH socket to
the pads instead of the bare wires.)*

---

## 7. Test the hardware BEFORE any Bluetooth

The firmware gives **one short buzz on power-up**, on purpose.

- Flash the board (next section), then power it from USB or the battery.
- **If the motor twitches once at boot, your entire motor circuit is correct** —
  transistor, resistor, diode, and wiring — and you've proven it with zero
  Bluetooth involved.
- **No buzz = the problem is in the wiring, not the app.**

To check the motor by itself, you can briefly touch its red and blue leads
straight to 3V3 and GND. The motor is fine to test that way — the *pin* is not,
which is the whole reason the transistor exists.

---

## 8. Flash the firmware (per band)

You've got the Seeed board package installed already, so:

1. Open `VibroNav_XIAO_nRF52840.ino`.
2. **Left band:** leave `DEVICE_NAME "VibroNav-L"` and `BUZZ_ON_BYTE 0x01`.
   Upload. If upload fails, double-tap the XIAO's RESET button to force
   bootloader mode, then upload again.
3. **Right band:** change those two lines to `"VibroNav-R"` and `0x02`, then
   upload to the second XIAO.

---

## 9. Connect the app to the bands

The app already detects turns and calls `buzz()` — it just needs to know which
physical band is which.

1. **Get each band's MAC address.** Install the free **nRF Connect** app, scan,
   and find `VibroNav-L` and `VibroNav-R`. The address (like `AA:BB:CC:DD:EE:FF`)
   is shown under each name.
2. **Add the connect calls** in `MainActivity.kt`:

```kotlin
private val permissionLauncher =
    registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        connectBands()
    }

private fun connectBands() {
    val ble = BleManager.getInstance(this)
    ble.connect(BleManager.Wrist.LEFT,  "AA:BB:CC:DD:EE:FF")   // your VibroNav-L MAC
    ble.connect(BleManager.Wrist.RIGHT, "11:22:33:44:55:66")   // your VibroNav-R MAC
}
```

Add `import com.example.vibronav.ble.BleManager` at the top if it isn't there.

Turn the bands on, open the app with Bluetooth enabled, and the Home card lights
up that wrist. Your next Maps turn buzzes it, and the Log tab flips from
"No device" to "Buzzed."

---

## 10. Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| No boot buzz | Wiring | Recheck S8050 E/C orientation, diode band direction, look for solder bridges |
| Motor won't run even direct to 3V3/GND | Bad motor joint or dead motor | Re-solder the leads; test motor on its own |
| Buzzes constantly / stays on | Emitter & collector swapped, or diode backwards | Re-seat the transistor / flip the diode |
| Boot buzz works, app never buzzes | Band not connected | Recheck MAC addresses, phone Bluetooth on, band visible in nRF Connect |
| Board resets / browns out when motor fires | Motor current dip disturbs the chip | Add a small capacitor (e.g. 10–100 µF) across the battery |

---

## 11. Safety notes

- LiPo batteries are the one genuinely hazardous part. Never short the leads,
  never solder with the battery connected, connect it last, and get polarity
  right.
- Solder in a ventilated area, tip around 350 °C, and keep heat off the
  transistor legs.
- A puffy, hot, or damaged LiPo should be retired, not charged.

Get the single boot-buzz working first — that proves the hardware. Then flash,
add the MACs, and you'll have your first real over-Bluetooth wrist buzz.
