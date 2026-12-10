package com.example.memorize.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.example.memorize.data.entity.CulturalPoint
import java.util.UUID

class BleAdvertiserManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val bluetoothLeAdvertiser: BluetoothLeAdvertiser? = bluetoothAdapter?.bluetoothLeAdvertiser

    private var advertiseCallback: AdvertiseCallback? = null
    private var gattServer: BluetoothGattServer? = null

    fun hasAdvertisePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun startAdvertising(
        culturalPoint: CulturalPoint,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasAdvertisePermission() || bluetoothAdapter?.isEnabled != true || bluetoothLeAdvertiser == null) {
            onError("Bluetooth advertising not supported or permissions not granted.")
            return
        }

        stopAdvertising()

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .build()

        val major = culturalPoint.major
        val minor = culturalPoint.minor
        val isRoomByte = if (culturalPoint.targetMode == "ROOM") 1.toByte() else 0.toByte()

        val majorByte1 = (major shr 8).toByte()
        val majorByte2 = (major and 0xFF).toByte()
        val minorByte1 = (minor shr 8).toByte()
        val minorByte2 = (minor and 0xFF).toByte()
        val payload = byteArrayOf(majorByte1, majorByte2, minorByte1, minorByte2, isRoomByte)

        val parcelUuid = ParcelUuid.fromString(culturalPoint.beaconUuid)
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(parcelUuid)
            .addManufacturerData(0x004C, payload)
            .build()

        advertiseCallback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                super.onStartSuccess(settingsInEffect)
                startGattServer(culturalPoint)
                onSuccess()
            }

            override fun onStartFailure(errorCode: Int) {
                super.onStartFailure(errorCode)
                val errorMessage = when (errorCode) {
                    ADVERTISE_FAILED_ALREADY_STARTED -> "Advertising already started"
                    ADVERTISE_FAILED_DATA_TOO_LARGE -> "Data too large to advertise"
                    ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "Feature unsupported"
                    ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal error"
                    else -> "Unknown error ($errorCode)"
                }
                onError(errorMessage)
            }
        }

        bluetoothLeAdvertiser.startAdvertising(settings, data, advertiseCallback)
    }

    @SuppressLint("MissingPermission")
    private fun startGattServer(culturalPoint: CulturalPoint) {
        stopGattServer()
        val manager = bluetoothManager ?: return

        val serviceUuid = UUID.fromString(culturalPoint.beaconUuid)
        val charUuid = UUID.fromString("0000FEAA-0000-1000-8000-00805F9B34FC")

        val payloadStr = "${culturalPoint.title}|${culturalPoint.roomName}|${culturalPoint.audioDescription}|${culturalPoint.reminiscenceQuestion}|${culturalPoint.targetMode}|${culturalPoint.major}|${culturalPoint.minor}"
        val payloadBytes = payloadStr.toByteArray(Charsets.UTF_8)

        val callback = object : BluetoothGattServerCallback() {
            override fun onCharacteristicReadRequest(
                device: BluetoothDevice?,
                requestId: Int,
                offset: Int,
                characteristic: BluetoothGattCharacteristic?
            ) {
                super.onCharacteristicReadRequest(device, requestId, offset, characteristic)
                if (device == null) return
                if (characteristic?.uuid == charUuid) {
                    val value = if (offset < payloadBytes.size) {
                        payloadBytes.copyOfRange(offset, payloadBytes.size)
                    } else {
                        byteArrayOf()
                    }
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
                } else {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                }
            }
        }

        try {
            gattServer = manager.openGattServer(context, callback)
            val service = BluetoothGattService(serviceUuid, BluetoothGattService.SERVICE_TYPE_PRIMARY)
            val characteristic = BluetoothGattCharacteristic(
                charUuid,
                BluetoothGattCharacteristic.PROPERTY_READ,
                BluetoothGattCharacteristic.PERMISSION_READ
            )
            service.addCharacteristic(characteristic)
            gattServer?.addService(service)
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopGattServer() {
        try {
            gattServer?.close()
            gattServer = null
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun stopAdvertising() {
        if (bluetoothAdapter?.isEnabled == true && bluetoothLeAdvertiser != null && advertiseCallback != null) {
            bluetoothLeAdvertiser.stopAdvertising(advertiseCallback)
            advertiseCallback = null
        }
        stopGattServer()
    }
}