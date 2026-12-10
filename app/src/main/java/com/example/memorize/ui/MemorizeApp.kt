package com.example.memorize.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.memorize.data.entity.CulturalPoint
import com.example.memorize.data.entity.VisitRecord
import com.example.memorize.viewmodel.AppMode
import com.example.memorize.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorizeApp(viewModel: MainViewModel) {
    val appMode by viewModel.appMode.collectAsState()
    val currentExhibit by viewModel.currentExhibit.collectAsState()
    val broadcastExhibit by viewModel.broadcastExhibit.collectAsState()
    val culturalPoints by viewModel.allCulturalPoints.collectAsState()
    val visitRecords by viewModel.allVisits.collectAsState()
    val selectedVisitDetail by viewModel.selectedVisitDetail.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val isScanning by viewModel.bleScanner.isScanning.collectAsState()
    val isAdvertising by viewModel.isAdvertising.collectAsState()

    val isBlindMode = appMode == AppMode.BLIND_MODE
    val backgroundColor = if (isBlindMode) Color(0xFF000000) else Color(0xFFF5F5F7)
    val cardColor = if (isBlindMode) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val textColor = if (isBlindMode) Color(0xFFFFFFFF) else Color(0xFF1D1D1F)
    val accentColor = if (isBlindMode) Color(0xFFFFD60A) else Color(0xFF007AFF)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Memorize — Guia Cultural",
                        fontWeight = FontWeight.Bold,
                        color = if (isBlindMode) Color.White else Color.Black
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isBlindMode) Color(0xFF121212) else Color(0xFFE9EEF4)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = if (isBlindMode) Color(0xFF121212) else Color(0xFFFFFFFF)
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Modo Invisuais") },
                    label = { Text("Invisuais", fontSize = 11.sp) },
                    selected = appMode == AppMode.BLIND_MODE,
                    onClick = { viewModel.setAppMode(AppMode.BLIND_MODE) }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Star, contentDescription = "Modo Memória") },
                    label = { Text("Memória", fontSize = 11.sp) },
                    selected = appMode == AppMode.MEMORY_MODE,
                    onClick = { viewModel.setAppMode(AppMode.MEMORY_MODE) }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Recordações") },
                    label = { Text("Histórico", fontSize = 11.sp) },
                    selected = appMode == AppMode.VISIT_NOTEBOOK,
                    onClick = { viewModel.setAppMode(AppMode.VISIT_NOTEBOOK) }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Share, contentDescription = "Modo Emissor") },
                    label = { Text("Emissor", fontSize = 11.sp) },
                    selected = appMode == AppMode.BEACON_EMITTER,
                    onClick = { viewModel.setAppMode(AppMode.BEACON_EMITTER) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Barra de Estado BLE
            if (appMode != AppMode.BEACON_EMITTER) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = statusMessage,
                                color = textColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Button(
                            onClick = { viewModel.toggleScanning() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isScanning) Color(0xFFFF3B30) else accentColor
                            )
                        ) {
                            Text(if (isScanning) "Parar Busca" else "Iniciar Busca")
                        }
                    }
                }
            }

            // Conteúdo baseado no Modo selecionado
            when (appMode) {
                AppMode.BLIND_MODE -> {
                    BlindModeContent(
                        currentExhibit = currentExhibit,
                        culturalPoints = culturalPoints,
                        textColor = textColor,
                        cardColor = cardColor,
                        accentColor = accentColor,
                        onRepeat = { viewModel.repeatAudio() },
                        onSelect = { viewModel.selectExhibit(it) }
                    )
                }
                AppMode.MEMORY_MODE -> {
                    MemoryModeContent(
                        currentExhibit = currentExhibit,
                        culturalPoints = culturalPoints,
                        textColor = textColor,
                        cardColor = cardColor,
                        accentColor = accentColor,
                        onSelect = { viewModel.selectExhibit(it) }
                    )
                }
                AppMode.VISIT_NOTEBOOK -> {
                    VisitNotebookContent(
                        visitRecords = visitRecords,
                        culturalPoints = culturalPoints,
                        selectedVisit = selectedVisitDetail,
                        textColor = textColor,
                        cardColor = cardColor,
                        accentColor = accentColor,
                        onSelectRecord = { viewModel.selectVisitRecord(it) },
                        onDismissDialog = { viewModel.clearSelectedVisitDetail() }
                    )
                }
                AppMode.BEACON_EMITTER -> {
                    BeaconEmitterContent(
                        culturalPoints = culturalPoints,
                        broadcastExhibit = broadcastExhibit,
                        isAdvertising = isAdvertising,
                        textColor = textColor,
                        cardColor = cardColor,
                        accentColor = accentColor,
                        onSelectExhibit = { viewModel.setBroadcastExhibit(it) },
                        onToggleAdvertising = {
                            val exhibit = broadcastExhibit ?: culturalPoints.firstOrNull()
                            if (exhibit != null) {
                                viewModel.toggleAdvertising(exhibit.major, exhibit.minor)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun BlindModeContent(
    currentExhibit: CulturalPoint?,
    culturalPoints: List<CulturalPoint>,
    textColor: Color,
    cardColor: Color,
    accentColor: Color,
    onRepeat: () -> Unit,
    onSelect: (CulturalPoint) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🔊 NARRAÇÃO AUTOMÁTICA ATIVA",
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = currentExhibit?.title ?: "Aproxime-se de um emissor BLE...",
                    color = textColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = currentExhibit?.roomName ?: "Nenhuma sala detetada no momento.",
                    color = textColor.copy(alpha = 0.7f),
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                if (currentExhibit != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Beacon [Major: ${currentExhibit.major}, Minor: ${currentExhibit.minor}]",
                        color = accentColor.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = currentExhibit?.audioDescription ?: "A app irá narrar automaticamente os detalhes da obra assim que detetar o sinal de proximidade, ou toque num ponto abaixo para testar.",
                    color = textColor,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onRepeat,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Text("Repetir Áudio da Obra", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(text = "Pontos na Exposição (Toque para simular):", color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        LazyColumn(modifier = Modifier.height(120.dp).fillMaxWidth()) {
            items(culturalPoints) { point ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(point) }
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${point.title} (M:${point.major}, m:${point.minor})", color = textColor, fontSize = 14.sp)
                    Text(point.roomName, color = textColor.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun MemoryModeContent(
    currentExhibit: CulturalPoint?,
    culturalPoints: List<CulturalPoint>,
    textColor: Color,
    cardColor: Color,
    accentColor: Color,
    onSelect: (CulturalPoint) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🌸 ESTIMULAÇÃO DE MEMÓRIA",
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = currentExhibit?.title ?: "Explore as memórias do museu",
                    color = textColor,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = currentExhibit?.reminiscenceQuestion ?: "Aproxime-se de uma peça para despertar recordações e conversas em família.",
                    color = textColor,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 26.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(text = "Escolher Peça:", color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        LazyColumn(modifier = Modifier.height(120.dp).fillMaxWidth()) {
            items(culturalPoints) { point ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onSelect(point) }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${point.title} (M:${point.major}, m:${point.minor})", color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(point.roomName, color = textColor.copy(alpha = 0.7f), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun VisitNotebookContent(
    visitRecords: List<VisitRecord>,
    culturalPoints: List<CulturalPoint>,
    selectedVisit: VisitRecord?,
    textColor: Color,
    cardColor: Color,
    accentColor: Color,
    onSelectRecord: (VisitRecord) -> Unit,
    onDismissDialog: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "📖 Caderno de Recordações (Histórico de Visitas)",
            color = textColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (visitRecords.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Ainda não foram registadas visitas a pontos culturais.", color = textColor.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(visitRecords) { record ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clickable { onSelectRecord(record) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(text = record.pointTitle, color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "Local: ${record.roomName}", color = textColor.copy(alpha = 0.7f), fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    // Popup Dialog para detalhes da visita
    if (selectedVisit != null) {
        val matchingPoint = culturalPoints.firstOrNull { it.id == selectedVisit.culturalPointId }

        AlertDialog(
            onDismissRequest = onDismissDialog,
            title = {
                Text(text = selectedVisit.pointTitle, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "Sala / Local: ${selectedVisit.roomName}",
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = matchingPoint?.audioDescription ?: "Registo guardado no Caderno de Recordações da visita cultural."
                    )
                    if (matchingPoint?.reminiscenceQuestion != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pergunta de Memória: \"${matchingPoint.reminiscenceQuestion}\"",
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = onDismissDialog) {
                    Text("Fechar")
                }
            }
        )
    }
}

@Composable
fun BeaconEmitterContent(
    culturalPoints: List<CulturalPoint>,
    broadcastExhibit: CulturalPoint?,
    isAdvertising: Boolean,
    textColor: Color,
    cardColor: Color,
    accentColor: Color,
    onSelectExhibit: (CulturalPoint) -> Unit,
    onToggleAdvertising: () -> Unit
) {
    val selected = broadcastExhibit ?: culturalPoints.firstOrNull()

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cardColor),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "📡 MODO EMISSOR DE BEACON",
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isAdvertising) "A transmitir como:" else "Selecione o que este telemóvel representa:",
                    color = textColor,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = selected?.title ?: "Nenhum selecionado",
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                if (selected != null) {
                    Text(
                        text = "${selected.roomName} (Major: ${selected.major}, Minor: ${selected.minor})",
                        color = textColor.copy(alpha = 0.7f),
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onToggleAdvertising,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAdvertising) Color(0xFFFF3B30) else Color(0xFF34C759)
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(
                        text = if (isAdvertising) "Desligar Emissor" else "Iniciar Emissor (Transmitir)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Text(
            text = "Escolher peça para este Emissor:",
            color = textColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start).padding(bottom = 8.dp)
        )

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(culturalPoints) { point ->
                val isSelected = selected?.id == point.id
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) accentColor.copy(alpha = 0.2f) else cardColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectExhibit(point) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(point.title, color = textColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            if (isSelected) {
                                Text("✓ SELECIONADO", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Sala: ${point.roomName} | Major: ${point.major}, Minor: ${point.minor}", color = textColor.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
