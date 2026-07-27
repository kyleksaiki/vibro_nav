package com.example.vibronav

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.vibronav.ble.BleManager
import com.example.vibronav.ui.VibroNavApp
import com.example.vibronav.ui.theme.CharcoalBlack
import com.example.vibronav.ui.theme.VibroNavTheme

class MainActivity : ComponentActivity() {

    // Asks for the runtime Bluetooth permissions, then connects to the band(s)
    // once the user responds. The callback fires on every launch — including when
    // permissions were already granted — so connectBands() runs each time.
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            connectBands()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestBluetoothPermissions()

        setContent {
            VibroNavTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = CharcoalBlack,
                ) {
                    VibroNavApp()
                }
            }
        }
    }

    private fun requestBluetoothPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12 (API 31)+ uses the new Bluetooth runtime permissions.
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
            )
        } else {
            // Older Android needs location permission to scan for BLE devices.
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        permissionLauncher.launch(permissions)
    }

    // Connect to the wrist band(s). Right band only for now — add the left band's
    // MAC when you build it.
    private fun connectBands() {
        val ble = BleManager.getInstance(this)
        ble.connect(BleManager.Wrist.RIGHT, "DB:0C:01:CA:9D:22")   // VibroNav-R
        // ble.connect(BleManager.Wrist.LEFT, "XX:XX:XX:XX:XX:XX")  // VibroNav-L (later)
    }
}