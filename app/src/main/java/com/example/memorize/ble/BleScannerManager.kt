package com.example.memorize.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.memorize.data.entity.CulturalPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class BeaconInfo(
    val deviceName: String?,
    val macAddress: String,
    val rssi: Int,
    val major: Int,
    val minor: Int,
    val isRoom: Boolean = false,
    val device: BluetoothDevice? = null,
    val scanRecordBytes: ByteArray? = null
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

            // Extrair Major, Minor e IsRoom dos dados do fabricante (0x004C)
            val manufacturerData = record?.getManufacturerSpecificData(0x004C)
            var major = 0
            var minor = 0
            var isRoom = false
            if (manufacturerData != null && manufacturerData.size >= 4) {
                major = ((manufacturerData[0].toInt() and 0xFF) shl 8) or (manufacturerData[1].toInt() and 0xFF)
                minor = ((manufacturerData[2].toInt() and 0xFF) shl 8) or (manufacturerData[3].toInt() and 0xFF)
                if (manufacturerData.size >= 5) {
                    isRoom = manufacturerData[4] == 1.toByte()
                }
            }

            val beaconInfo = BeaconInfo(
                deviceName = device.name ?: record?.deviceName,
                macAddress = device.address,
                rssi = rssi,
                major = major,
                minor = minor,
                isRoom = isRoom,
                device = device,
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

    @SuppressLint("MissingPermission")
    fun fetchRemoteCulturalPoint(
        device: BluetoothDevice,
        onResult: (CulturalPoint?) -> Unit
    ) {
        val serviceUuid = UUID.fromString("0000FEAA-0000-1000-8000-00805F9B34FB")
        val charUuid = UUID.fromString("0000FEAA-0000-1000-8000-00805F9B34FC")

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
                super.onConnectionStateChange(gatt, status, newState)
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    gatt?.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    gatt?.close()
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
                super.onServicesDiscovered(gatt, status)
                if (status == BluetoothGatt.GATT_SUCCESS && gatt != null) {
                    val service = gatt.getService(serviceUuid)
                    val characteristic = service?.getCharacteristic(charUuid)
                    if (characteristic != null) {
                        gatt.readCharacteristic(characteristic)
                    } else {
                        gatt.disconnect()
                        onResult(null)
                    }
                } else {
                    gatt?.disconnect()
                    onResult(null)
                }
            }

            @Suppress("DEPRECATION")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt?,
                characteristic: BluetoothGattCharacteristic?,
                status: Int
            ) {
                super.onCharacteristicRead(gatt, characteristic, status)
                gatt?.disconnect()
                if (status == BluetoothGatt.GATT_SUCCESS && characteristic != null) {
                    val bytes = characteristic.value ?: byteArrayOf()
                    val rawData = String(bytes, Charsets.UTF_8)
                    val parts = rawData.split("|")
                    if (parts.size >= 7) {
                        val point = CulturalPoint(
                            beaconUuid = "0000FEAA-0000-1000-8000-00805F9B34FB",
                            title = parts[0],
                            roomName = parts[1],
                            audioDescription = parts[2],
                            reminiscenceQuestion = parts[3],
                            targetMode = parts[4],
                            major = parts[5].toIntOrNull() ?: 1,
                            minor = parts[6].toIntOrNull() ?: 100
                        )
                        onResult(point)
                        return
                    }
                }
                onResult(null)
            }
        }

        try {
            device.connectGatt(context, false, callback)
        } catch (_: Exception) {
            onResult(null)
        }
    }

    fun clearBeacons() {
        _detectedBeacons.value = emptyList()
    }
}