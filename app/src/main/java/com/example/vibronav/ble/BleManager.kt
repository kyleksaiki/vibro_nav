package com.example.vibronav.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

/**
 * Connects to TWO Seeed XIAO nRF52840 wearables at once and sends each a one-byte
 * haptic command (0x01 = buzz left, 0x02 = buzz right).
 *
 * Permissions (BLUETOOTH_CONNECT / SCAN, or FINE_LOCATION on old Android)
 * are requested in MainActivity before any of this runs, so the
 * @SuppressLint("MissingPermission") below is intentional.
 */
@SuppressLint("MissingPermission")
class BleManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "VibroNav/BLE"

        // 🔧 REPLACE only if you change the UUIDs in the firmware.
        //    (These defaults match firmware/VibroNav_XIAO_nRF52840.ino)
        val SERVICE_UUID: UUID = UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb")
        val CHARACTERISTIC_UUID: UUID = UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")

        // Command bytes your firmware switches on.
        const val CMD_BUZZ_LEFT: Byte = 0x01
        const val CMD_BUZZ_RIGHT: Byte = 0x02

        @Volatile
        private var instance: BleManager? = null

        fun getInstance(context: Context): BleManager =
            instance ?: synchronized(this) {
                instance ?: BleManager(context.applicationContext).also { instance = it }
            }
    }

    enum class Wrist { LEFT, RIGHT }

    // ── Observable connection state (read directly from Compose) ──
    // These flip true once a band's services are discovered, false on disconnect.
    // Because they're Compose state, any composable that reads them recomposes
    // automatically when a band connects or drops.
    var leftConnected by mutableStateOf(false)
        private set
    var rightConnected by mutableStateOf(false)
        private set

    private fun setConnected(wrist: Wrist, value: Boolean) {
        if (wrist == Wrist.LEFT) leftConnected = value else rightConnected = value
    }

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager.adapter

    private var leftGatt: BluetoothGatt? = null
    private var rightGatt: BluetoothGatt? = null

    // ───────────────────────── Public API ─────────────────────────

    /** Connect to a wrist by MAC address, e.g. "AA:BB:CC:DD:EE:FF". */
    fun connect(wrist: Wrist, macAddress: String) {
        val adapter = adapter
        if (adapter == null || !adapter.isEnabled) {
            Log.e(TAG, "Bluetooth is off or unavailable.")
            return
        }
        val device = try {
            adapter.getRemoteDevice(macAddress)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Invalid MAC address: $macAddress", e)
            return
        }
        connectDevice(wrist, device)
    }

    /** Buzz a single wrist. Safe to call even if not connected (it just logs). */
    fun buzz(wrist: Wrist) {
        val gatt = if (wrist == Wrist.LEFT) leftGatt else rightGatt
        val command = if (wrist == Wrist.LEFT) CMD_BUZZ_LEFT else CMD_BUZZ_RIGHT
        writeCommand(gatt, byteArrayOf(command))
    }

    fun isConnected(wrist: Wrist): Boolean =
        if (wrist == Wrist.LEFT) leftConnected else rightConnected

    fun disconnectAll() {
        leftGatt?.close(); leftGatt = null
        rightGatt?.close(); rightGatt = null
        leftConnected = false
        rightConnected = false
        Log.d(TAG, "All wearables disconnected.")
    }

    // ───────────────────────── Internals ──────────────────────────

    private fun connectDevice(wrist: Wrist, device: BluetoothDevice) {
        Log.d(TAG, "Connecting $wrist -> ${device.address}")
        val gatt = device.connectGatt(
            context,
            /* autoConnect = */ false,
            gattCallback(wrist),
            BluetoothDevice.TRANSPORT_LE,
        )
        if (wrist == Wrist.LEFT) leftGatt = gatt else rightGatt = gatt
    }

    private fun gattCallback(wrist: Wrist) = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "$wrist connected — discovering services…")
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.w(TAG, "$wrist disconnected (status=$status)")
                    setConnected(wrist, false)
                    gatt.close()
                    if (wrist == Wrist.LEFT) leftGatt = null else rightGatt = null
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val characteristic = gatt.getService(SERVICE_UUID)
                    ?.getCharacteristic(CHARACTERISTIC_UUID)
                val found = characteristic != null
                Log.d(TAG, "$wrist services discovered. Characteristic found = $found")
                // Only mark "connected" once we can actually reach the buzz characteristic.
                setConnected(wrist, found)
            } else {
                Log.e(TAG, "$wrist service discovery failed: status=$status")
                setConnected(wrist, false)
            }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            Log.d(TAG, "$wrist write complete (status=$status)")
        }
    }

    @Suppress("DEPRECATION") // pre-Android-13 write API is deprecated but still required
    private fun writeCommand(gatt: BluetoothGatt?, bytes: ByteArray) {
        if (gatt == null) {
            Log.w(TAG, "Cannot buzz — wearable not connected.")
            return
        }
        val characteristic = gatt.getService(SERVICE_UUID)?.getCharacteristic(CHARACTERISTIC_UUID)
        if (characteristic == null) {
            Log.e(TAG, "Characteristic not found — check your UUIDs.")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13 (API 33)+ uses the new typed write API.
            gatt.writeCharacteristic(
                characteristic,
                bytes,
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
            )
        } else {
            // Older devices use the now-deprecated value/writeType setters.
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            characteristic.value = bytes
            gatt.writeCharacteristic(characteristic)
        }
    }
}