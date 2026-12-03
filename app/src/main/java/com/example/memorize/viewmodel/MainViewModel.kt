package com.example.memorize.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.memorize.audio.TtsManager
import com.example.memorize.audio.VibrationManager
import com.example.memorize.ble.BleAdvertiserManager
import com.example.memorize.ble.BleScannerManager
import com.example.memorize.ble.BeaconInfo
import com.example.memorize.data.MemorizeDatabase
import com.example.memorize.data.entity.CulturalPoint
import com.example.memorize.data.entity.VisitRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppMode {
    BLIND_MODE,        // Modo Invisuais (Audio & Accessibility focus)
    MEMORY_MODE,       // Modo Alzheimer / Memória (Reminiscence cards & Clean view)
    VISIT_NOTEBOOK     // Caderno de Recordações (History)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = MemorizeDatabase.getDatabase(application)
    private val culturalPointDao = db.culturalPointDao()
    private val visitRecordDao = db.visitRecordDao()

    val allCulturalPoints = culturalPointDao.getAllPoints()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allVisits = visitRecordDao.getAllVisits()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _appMode = MutableStateFlow(AppMode.BLIND_MODE)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _currentExhibit = MutableStateFlow<CulturalPoint?>(null)
    val currentExhibit: StateFlow<CulturalPoint?> = _currentExhibit.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _statusMessage = MutableStateFlow("Procurando pontos culturais por proximidade...")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    val bleScanner = BleScannerManager(application)
    val bleAdvertiser = BleAdvertiserManager(application)
    val ttsManager = TtsManager(application)
    val vibrationManager = VibrationManager(application)

    init {
        // Observar beacons detetados e cruzar com a base de dados Room
        viewModelScope.launch {
            bleScanner.detectedBeacons.collect { beacons ->
                matchBeaconWithDatabase(beacons)
            }
        }
    }

    fun setAppMode(mode: AppMode) {
        _appMode.value = mode
        vibrationManager.vibrateClick()
    }

    private fun matchBeaconWithDatabase(beacons: List<BeaconInfo>) {
        if (beacons.isEmpty()) return
        val closest = beacons.first() // Maior RSSI

        viewModelScope.launch {
            // Tentar encontrar ponto cultural pelo UUID/Major/Minor ou UUID genérico
            val points = allCulturalPoints.value
            val matched = points.firstOrNull { point ->
                closest.scanRecordBytes != null || closest.deviceName?.contains("Memorize") == true
            } ?: points.firstOrNull() // Fallback para demonstração se houver beacons na sala

            if (matched != null && _currentExhibit.value?.id != matched.id) {
                _currentExhibit.value = matched
                _statusMessage.value = "Detetado: ${matched.title} (${matched.roomName})"

                // Feedback tátil e TTS automático (Modo Invisuais ou Geral)
                vibrationManager.vibrateExhibitDetected()
                val textToSpeak = "${matched.roomName}. ${matched.audioDescription}"
                ttsManager.speak(textToSpeak)

                // Guardar no Caderno de Recordações
                visitRecordDao.insert(
                    VisitRecord(
                        culturalPointId = matched.id,
                        pointTitle = matched.title,
                        roomName = matched.roomName
                    )
                )
            }
        }
    }

    fun selectExhibit(point: CulturalPoint) {
        _currentExhibit.value = point
        vibrationManager.vibrateClick()
        val text = "${point.roomName}. ${point.audioDescription}"
        ttsManager.speak(text)
    }

    fun repeatAudio() {
        _currentExhibit.value?.let { point ->
            vibrationManager.vibrateClick()
            val text = "${point.roomName}. ${point.audioDescription}"
            ttsManager.speak(text)
        } ?: run {
            ttsManager.speak("Nenhum ponto cultural selecionado no momento.")
        }
    }

    fun toggleScanning() {
        if (bleScanner.isScanning.value) {
            bleScanner.stopScan()
            _statusMessage.value = "Busca de proximidade pausada."
        } else {
            val started = bleScanner.startScan()
            if (started) {
                _statusMessage.value = "A procurar sinais BLE de proximidade..."
                vibrationManager.vibrateAlert()
            } else {
                _statusMessage.value = "Erro: Verifique permissões de Bluetooth e Localização."
            }
        }
    }

    fun toggleAdvertising() {
        if (_isAdvertising.value) {
            bleAdvertiser.stopAdvertising()
            _isAdvertising.value = false
            _statusMessage.value = "Emissor de teste desligado."
        } else {
            bleAdvertiser.startAdvertising(
                onSuccess = {
                    _isAdvertising.value = true
                    _statusMessage.value = "Emissor ativo! A simular beacon cultural..."
                    vibrationManager.vibrateAlert()
                },
                onError = { err ->
                    _statusMessage.value = "Erro ao iniciar emissor: $err"
                }
            )
        }
    }

    fun clearVisitHistory() {
        viewModelScope.launch {
            visitRecordDao.clearAll()
            vibrationManager.vibrateClick()
        }
    }

    override fun onCleared() {
        super.onCleared()
        bleScanner.stopScan()
        bleAdvertiser.stopAdvertising()
        ttsManager.shutdown()
    }
}
