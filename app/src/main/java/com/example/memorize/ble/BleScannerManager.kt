package com.example.memorize.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BeaconInfo(
    val deviceName: String?,
    val macAddress: String,
    val rssi: Int,
    val major: Int,
    val minor: Int,
    val scanRecordBytes: ByteArray?
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as BeaconInfo
        return macAddress == other.macAddress
    }

    override fun hashCode(): Int {
        return macAddress.hashCode()
    }
}

class BleScannerManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bluetoothLeScanner: BluetoothLeScanner? = bluetoothAdapter?.bluetoothLeScanner

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _detectedBeacons = MutableStateFlow<List<BeaconInfo>>(emptyList())
    val detectedBeacons: StateFlow<List<BeaconInfo>> = _detectedBeacons.asStateFlow()

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            super.onScanResult(callbackType, result)
            val device = result.device
            val rssi = result.rssi
            val record = result.scanRecord

            // Extrair Major e Minor dos dados do fabricante (0x004C)
            val manufacturerData = record?.getManufacturerSpecificData(0x004C)
            var major = 0
            var minor = 0
            if (manufacturerData != null && manufacturerData.size >= 4) {
                major = ((manufacturerData[0].toInt() and 0xFF) shl 8) or (manufacturerData[1].toInt() and 0xFF)
                minor = ((manufacturerData[2].toInt() and 0xFF) shl 8) or (manufacturerData[3].toInt() and 0xFF)
            }

            val beaconInfo = BeaconInfo(
                deviceName = device.name ?: record?.deviceName,
                macAddress = device.address,
                rssi = rssi,
                major = major,
                minor = minor,
                scanRecordBytes = record?.bytes
            )

            val currentList = _detectedBeacons.value.toMutableList()
            val existingIndex = currentList.indexOfFirst { it.macAddress == beaconInfo.macAddress }
            if (existingIndex >= 0) {
                currentList[existingIndex] = beaconInfo
            } else {
                currentList.add(beaconInfo)
            }
            _detectedBeacons.value = currentList.sortedByDescending { it.rssi }
        }

        override fun onScanFailed(errorCode: Int) {
            super.onScanFailed(errorCode)
            _isScanning.value = false
        }
    }

    fun hasPermissions(): Boolean {
        val scanPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val locationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return scanPermission && locationPermission
    }

    @SuppressLint("MissingPermission")
    fun startScan(): Boolean {
        if (!hasPermissions() || bluetoothAdapter?.isEnabled != true || bluetoothLeScanner == null) {
            return false
        }

        if (_isScanning.value) return true

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        bluetoothLeScanner.startScan(null, settings, scanCallback)
        _isScanning.value = true
        return true
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!_isScanning.value || bluetoothAdapter?.isEnabled != true || bluetoothLeScanner == null) {
            return
        }
        bluetoothLeScanner.stopScan(scanCallback)
        _isScanning.value = false
    }

    fun clearBeacons() {
        _detectedBeacons.value = emptyList()
    }
}
