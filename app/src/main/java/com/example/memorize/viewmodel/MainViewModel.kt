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
    VISIT_NOTEBOOK,    // Caderno de Recordações (History)
    BEACON_EMITTER     // Modo Emissor / Beacon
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

    private val _broadcastExhibit = MutableStateFlow<CulturalPoint?>(null)
    val broadcastExhibit: StateFlow<CulturalPoint?> = _broadcastExhibit.asStateFlow()

    private val _selectedVisitDetail = MutableStateFlow<VisitRecord?>(null)
    val selectedVisitDetail: StateFlow<VisitRecord?> = _selectedVisitDetail.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _statusMessage = MutableStateFlow("A Procurar...")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    val bleScanner = BleScannerManager(application)
    val bleAdvertiser = BleAdvertiserManager(application)
    val ttsManager = TtsManager(application)
    val vibrationManager = VibrationManager(application)

    init {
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

    fun setBroadcastExhibit(point: CulturalPoint) {
        _broadcastExhibit.value = point
        vibrationManager.vibrateClick()
    }

    fun selectVisitRecord(record: VisitRecord) {
        _selectedVisitDetail.value = record
        vibrationManager.vibrateClick()
        ttsManager.speak("Registo de visita: ${record.pointTitle}, na ${record.roomName}.")
    }

    fun clearSelectedVisitDetail() {
        _selectedVisitDetail.value = null
        vibrationManager.vibrateClick()
    }

    fun vibrateTypePreview(isRoom: Boolean) {
        if (isRoom) {
            vibrationManager.vibrateRoomDetected()
        } else {
            vibrationManager.vibrateItemDetected()
        }
    }

    fun addCulturalPoint(
        title: String,
        roomName: String,
        audioDescription: String,
        reminiscenceQuestion: String,
        isRoom: Boolean
    ) {
        viewModelScope.launch {
            val currentPoints = allCulturalPoints.value
            val maxMinor = currentPoints.maxOfOrNull { it.minor } ?: 100
            val autoMinor = maxMinor + 1
            val autoMajor = if (isRoom) 2 else 1

            culturalPointDao.insert(
                CulturalPoint(
                    beaconUuid = "0000FEAA-0000-1000-8000-00805F9B34FB",
                    major = autoMajor,
                    minor = autoMinor,
                    title = title,
                    roomName = roomName,
                    audioDescription = audioDescription,
                    reminiscenceQuestion = reminiscenceQuestion,
                    targetMode = if (isRoom) "ROOM" else "ALL"
                )
            )

            if (isRoom) {
                vibrationManager.vibrateRoomDetected()
            } else {
                vibrationManager.vibrateItemDetected()
            }

            ttsManager.speak("Novo emissor $title guardado com sucesso.")
        }
    }

    private fun matchBeaconWithDatabase(beacons: List<BeaconInfo>) {
        if (beacons.isEmpty()) {
            _currentExhibit.value = null
            _statusMessage.value = "A Procurar..."
            return
        }

        val closest = beacons.first() // Maior RSSI
        if (closest.major == 0 && closest.minor == 0) return

        viewModelScope.launch {
            val points = allCulturalPoints.value
            val matched = culturalPointDao.getByBeacon(
                uuid = "0000FEAA-0000-1000-8000-00805F9B34FB",
                major = closest.major,
                minor = closest.minor
            ) ?: points.firstOrNull { it.major == closest.major && it.minor == closest.minor }

            if (matched != null) {
                if (_currentExhibit.value?.id != matched.id) {
                    _currentExhibit.value = matched
                    _statusMessage.value = "Detetado: ${matched.title} (${matched.roomName})"

                    if (matched.targetMode == "ROOM") {
                        vibrationManager.vibrateRoomDetected()
                    } else {
                        vibrationManager.vibrateItemDetected()
                    }

                    val textToSpeak = "${matched.roomName}. ${matched.audioDescription}"
                    ttsManager.speak(textToSpeak)

                    visitRecordDao.insert(
                        VisitRecord(
                            culturalPointId = matched.id,
                            pointTitle = matched.title,
                            roomName = matched.roomName
                        )
                    )
                }
            } else {
                // Novo emissor detetado que não está na base de dados do recetor!
                // Descarregar dados via BLE GATT do emissor
                if (closest.device != null) {
                    _statusMessage.value = "A descarregar dados do novo emissor..."
                    bleScanner.fetchRemoteCulturalPoint(closest.device) { downloadedPoint ->
                        viewModelScope.launch {
                            val finalPoint = downloadedPoint ?: CulturalPoint(
                                beaconUuid = "0000FEAA-0000-1000-8000-00805F9B34FB",
                                major = closest.major,
                                minor = closest.minor,
                                title = if (closest.isRoom) "Sala Espaço ${closest.minor}" else "Obra Cultural ${closest.minor}",
                                roomName = if (closest.isRoom) "Nova Sala Espaço" else "Galeria de Exposição",
                                audioDescription = "Ponto cultural detetado por proximidade.",
                                reminiscenceQuestion = "Recorda-se de visitar este espaço ou peça?",
                                targetMode = if (closest.isRoom) "ROOM" else "ALL"
                            )

                            val newId = culturalPointDao.insert(finalPoint)
                            val savedPoint = finalPoint.copy(id = newId)

                            if (_currentExhibit.value?.id != savedPoint.id) {
                                _currentExhibit.value = savedPoint
                                _statusMessage.value = "Detetado: ${savedPoint.title} (${savedPoint.roomName})"

                                if (savedPoint.targetMode == "ROOM") {
                                    vibrationManager.vibrateRoomDetected()
                                } else {
                                    vibrationManager.vibrateItemDetected()
                                }

                                val textToSpeak = "${savedPoint.roomName}. ${savedPoint.audioDescription}"
                                ttsManager.speak(textToSpeak)

                                visitRecordDao.insert(
                                    VisitRecord(
                                        culturalPointId = savedPoint.id,
                                        pointTitle = savedPoint.title,
                                        roomName = savedPoint.roomName
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun selectExhibit(point: CulturalPoint) {
        _currentExhibit.value = point

        if (point.targetMode == "ROOM") {
            vibrationManager.vibrateRoomDetected()
        } else {
            vibrationManager.vibrateItemDetected()
        }

        val text = "${point.roomName}. ${point.audioDescription}"
        ttsManager.speak(text)

        viewModelScope.launch {
            visitRecordDao.insert(
                VisitRecord(
                    culturalPointId = point.id,
                    pointTitle = point.title,
                    roomName = point.roomName
                )
            )
        }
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
            _currentExhibit.value = null
        } else {
            val started = bleScanner.startScan()
            if (started) {
                _statusMessage.value = "A Procurar..."
                vibrationManager.vibrateAlert()
            } else {
                _statusMessage.value = "Erro: Verifique permissões de Bluetooth e Localização."
            }
        }
    }

    fun toggleAdvertising(point: CulturalPoint? = null) {
        if (_isAdvertising.value) {
            bleAdvertiser.stopAdvertising()
            _isAdvertising.value = false
            _statusMessage.value = "Emissor desligado."
        } else {
            val targetPoint = point ?: _broadcastExhibit.value ?: allCulturalPoints.value.firstOrNull()
            if (targetPoint != null) {
                bleAdvertiser.startAdvertising(
                    culturalPoint = targetPoint,
                    onSuccess = {
                        _isAdvertising.value = true
                        _broadcastExhibit.value = targetPoint
                        _statusMessage.value = "Emissor ativo: ${targetPoint.title} (${targetPoint.roomName})"
                        if (targetPoint.targetMode == "ROOM") {
                            vibrationManager.vibrateRoomDetected()
                        } else {
                            vibrationManager.vibrateItemDetected()
                        }
                    },
                    onError = { err ->
                        _statusMessage.value = "Erro ao iniciar emissor: $err"
                    }
                )
            } else {
                _statusMessage.value = "Nenhum ponto cultural disponível para emitir."
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        bleScanner.stopScan()
        bleAdvertiser.stopAdvertising()
        ttsManager.shutdown()
    }
}
