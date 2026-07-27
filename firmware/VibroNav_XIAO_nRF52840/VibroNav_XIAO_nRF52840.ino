/*
 * VibroNav wearable firmware  —  Seeed Studio XIAO nRF52840
 * ----------------------------------------------------------
 * Firmware for the WRIST WEARABLE. Flash it onto each XIAO nRF52840.
 * Flash it TWICE: once as the LEFT band, once as the RIGHT band
 * (see the CONFIG block below).
 *
 * The Android app (BleManager.kt) connects to each band and writes a single
 * byte to a characteristic. When this firmware receives that write, it pulses
 * the vibration motor.
 *
 * ---- BEFORE YOU CAN BUILD THIS ----
 * 1. Arduino IDE  >  File > Preferences > "Additional boards manager URLs":
 *    https://files.seeedstudio.com/arduino/package_seeeduino_boards_index.json
 * 2. Tools > Board > Boards Manager > search "Seeed nRF52" > install
 *    "Seeed nRF52 Boards" (bundles the Adafruit Bluefruit BLE library).
 * 3. Tools > Board > Seeed nRF52 Boards > "Seeed XIAO nRF52840"
 *    (the plain one, NOT "Sense", unless you have the Sense variant).
 * 4. Plug in the XIAO, pick its port under Tools > Port, then Upload.
 *    If upload fails, double-tap the RESET button to enter bootloader mode.
 */

#include <Adafruit_TinyUSB.h>   // REQUIRED on nRF52840 for Serial (USB) to link
#include <bluefruit.h>

// ====================================================================
//  CONFIG  - change these two lines per band, then re-upload
// ====================================================================
#define DEVICE_NAME   "VibroNav-R"   // LEFT band: "VibroNav-L"   RIGHT band: "VibroNav-R"
#define BUZZ_ON_BYTE  0x01           // LEFT band: 0x01           RIGHT band: 0x02
// (Buzzes on ANY non-zero byte, so even a crossed value still buzzes the right
//  band. BUZZ_ON_BYTE is mostly documentation.)

// ---- Hardware ----
#define MOTOR_PIN     D0             // pin driving the motor's TRANSISTOR (D9 works too)
#define BUZZ_MS       250            // how long one buzz lasts, in milliseconds

// ====================================================================
//  BLE service + characteristic (16-bit short forms of the 128-bit UUIDs
//  the Android app uses). Keep in sync with BleManager.kt:
//    service        0000ffe0-0000-1000-8000-00805f9b34fb
//    characteristic 0000ffe1-0000-1000-8000-00805f9b34fb
// ====================================================================
BLEService        navService = BLEService(0xFFE0);
BLECharacteristic navChar    = BLECharacteristic(0xFFE1);

void onConnect(uint16_t conn_handle) {
  (void) conn_handle;
  Serial.println("[VibroNav] Phone connected.");

  for (int i = 0; i < 2; i++) {           // double-buzz to signal "connected"
    digitalWrite(MOTOR_PIN, HIGH);
    delay(120);
    digitalWrite(MOTOR_PIN, LOW);
    delay(150);
  }
}

void onDisconnect(uint16_t conn_handle, uint8_t reason) {
  (void) conn_handle;
  (void) reason;
  Serial.println("[VibroNav] Phone disconnected. Advertising again...");
}

// Called every time the phone writes to our characteristic.
void onWrite(uint16_t conn_hdl, BLECharacteristic* chr, uint8_t* data, uint16_t len) {
  (void) conn_hdl;
  (void) chr;
  if (len < 1) return;

  uint8_t cmd = data[0];
  Serial.print("[VibroNav] Got byte 0x");
  Serial.println(cmd, HEX);

  if (cmd != 0x00) {
    digitalWrite(MOTOR_PIN, HIGH);
    delay(BUZZ_MS);
    digitalWrite(MOTOR_PIN, LOW);
  }
}

void startAdvertising() {
  Bluefruit.Advertising.addFlags(BLE_GAP_ADV_FLAGS_LE_ONLY_GENERAL_DISC_MODE);
  Bluefruit.Advertising.addTxPower();
  Bluefruit.Advertising.addService(navService);
  Bluefruit.ScanResponse.addName();

  Bluefruit.Advertising.restartOnDisconnect(true);
  Bluefruit.Advertising.setInterval(32, 244);
  Bluefruit.Advertising.setFastTimeout(30);
  Bluefruit.Advertising.start(0);                 // 0 = advertise forever
}

void setup() {
  pinMode(MOTOR_PIN, OUTPUT);
  digitalWrite(MOTOR_PIN, LOW);

  Serial.begin(115200);
  // Don't block on `while(!Serial)` - the band must work without a USB cable.

  Bluefruit.begin();
  Bluefruit.setTxPower(4);
  Bluefruit.setName(DEVICE_NAME);

  Bluefruit.Periph.setConnectCallback(onConnect);
  Bluefruit.Periph.setDisconnectCallback(onDisconnect);

  navService.begin();

  navChar.setProperties(CHR_PROPS_WRITE | CHR_PROPS_WRITE_WO_RESP);
  navChar.setPermission(SECMODE_OPEN, SECMODE_OPEN);
  navChar.setMaxLen(20);
  navChar.setWriteCallback(onWrite);
  navChar.begin();

  startAdvertising();

  Serial.print("[VibroNav] ");
  Serial.print(DEVICE_NAME);
  Serial.println(" ready and advertising.");

  // Power-on self-test buzz so you know the motor wiring works.
  digitalWrite(MOTOR_PIN, HIGH);
  delay(150);
  digitalWrite(MOTOR_PIN, LOW);
}

void loop() {
  delay(100);   // everything happens in the BLE write callback
}

/*
 * ===================  MOTOR WIRING  ===================
 * The coin motor (~3V, ~85 mA) pulls far more current than any nRF52840 pin
 * should source. NEVER wire the motor straight to a pin. Use an S8050 NPN
 * transistor as a low-side switch:
 *
 *   3V3  -> motor red (+)
 *   motor blue (-) -> transistor COLLECTOR
 *   transistor EMITTER -> GND
 *   MOTOR_PIN -> 1 kohm -> transistor BASE
 *   1N4148 flyback diode ACROSS the motor, band (cathode) toward the 3V3 side
 *   LiPo: red -> BAT+, black -> BAT-
 *
 * S8050 pinout (flat face toward you, legs down): E - B - C, left to right.
 * Full step-by-step in docs/BUILD_GUIDE.md.
 */
