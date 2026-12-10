package com.example.memorize.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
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

    val backgroundColor = Color(0xFFF5F5F7)
    val cardColor = Color(0xFFFFFFFF)
    val textColor = Color(0xFF1D1D1F)
    val accentColor = Color(0xFF007AFF)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Memorize — Guia Cultural",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFE9EEF4)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFFFFFFFF)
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
                        },
                        onAddPoint = { title, room, desc, question, isRoom ->
                            viewModel.addCulturalPoint(title, room, desc, question, isRoom)
                        },
                        onVibratePreview = { isRoom ->
                            viewModel.vibrateTypePreview(isRoom)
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
                    Text("Repetir Áudio da Obra", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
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

private fun formatDayHeader(timestamp: Long): String {
    val visitCal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    val todayCal = java.util.Calendar.getInstance()
    val yesterdayCal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -1) }

    return when {
        isSameDay(visitCal, todayCal) -> "Hoje"
        isSameDay(visitCal, yesterdayCal) -> "Ontem"
        else -> {
            val ptLocale = java.util.Locale.forLanguageTag("pt-PT")
            val sdf = java.text.SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", ptLocale)
            val result = sdf.format(java.util.Date(timestamp))
            result.replaceFirstChar { if (it.isLowerCase()) it.titlecase(ptLocale) else it.toString() }
        }
    }
}

private fun isSameDay(cal1: java.util.Calendar, cal2: java.util.Calendar): Boolean {
    return cal1.get(java.util.Calendar.YEAR) == cal2.get(java.util.Calendar.YEAR) &&
            cal1.get(java.util.Calendar.DAY_OF_YEAR) == cal2.get(java.util.Calendar.DAY_OF_YEAR)
}

private fun formatTime(timestamp: Long): String {
    val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestamp))
}

private fun formatDateFull(timestamp: Long): String {
    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(timestamp))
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
    val sortedRecords = remember(visitRecords) {
        visitRecords.sortedByDescending { it.timestamp }
    }

    val groupedVisits = remember(sortedRecords) {
        sortedRecords.groupBy { formatDayHeader(it.timestamp) }
    }

    var selectedDayFilter by remember { mutableStateOf("Todos") }

    val daysAvailable = remember(groupedVisits) {
        listOf("Todos") + groupedVisits.keys.toList()
    }

    val displayGroupedVisits = remember(groupedVisits, selectedDayFilter) {
        if (selectedDayFilter == "Todos") {
            groupedVisits
        } else {
            groupedVisits.filterKeys { it == selectedDayFilter }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "📖 Caderno de Recordações",
            color = textColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = "Organizado por dia para rever facilmente os seus passeios e memórias",
            color = textColor.copy(alpha = 0.6f),
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        if (visitRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "📅", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Ainda não foram registadas visitas.",
                        color = textColor.copy(alpha = 0.7f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Ao aproximar-se de um ponto cultural BLE, o histórico da sua visita surgirá aqui organizado por data.",
                        color = textColor.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            if (daysAvailable.size > 2) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(daysAvailable) { dayLabel ->
                        val count = if (dayLabel == "Todos") visitRecords.size else groupedVisits[dayLabel]?.size ?: 0
                        val isSelected = selectedDayFilter == dayLabel
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedDayFilter = dayLabel },
                            label = {
                                Text(
                                    text = "$dayLabel ($count)",
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                displayGroupedVisits.forEach { (dayTitle, recordsInDay) ->
                    item(key = dayTitle) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📅  $dayTitle",
                                color = textColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = accentColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${recordsInDay.size} ${if (recordsInDay.size == 1) "registo" else "registos"}",
                                    color = accentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    items(recordsInDay, key = { it.id }) { record ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectRecord(record) },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = accentColor.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "📍 ${record.roomName}",
                                            color = accentColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    Text(
                                        text = "🕒 ${formatTime(record.timestamp)}",
                                        color = textColor.copy(alpha = 0.5f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = record.pointTitle,
                                    color = textColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Toque para ver a descrição da obra e pergunta para recordar",
                                    color = textColor.copy(alpha = 0.6f),
                                    fontSize = 13.sp,
                                    fontStyle = FontStyle.Italic
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedVisit != null) {
        val matchingPoint = culturalPoints.firstOrNull { it.id == selectedVisit.culturalPointId }

        AlertDialog(
            onDismissRequest = onDismissDialog,
            title = {
                Column {
                    Text(text = selectedVisit.pointTitle, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "📅 ${formatDateFull(selectedVisit.timestamp)}",
                        fontSize = 12.sp,
                        color = textColor.copy(alpha = 0.6f)
                    )
                }
            },
            text = {
                Column {
                    Surface(
                        color = accentColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = "📍 Sala / Local: ${selectedVisit.roomName}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = matchingPoint?.audioDescription ?: "Registo guardado no Caderno de Recordações da sua visita cultural.",
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )

                    if (matchingPoint?.reminiscenceQuestion != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.08f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "🌸 Pergunta para Recordar em Família:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = accentColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "\"${matchingPoint.reminiscenceQuestion}\"",
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 14.sp
                                )
                            }
                        }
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
    onToggleAdvertising: () -> Unit,
    onAddPoint: (String, String, String, String, Boolean) -> Unit,
    onVibratePreview: (Boolean) -> Unit
) {
    val selected = broadcastExhibit ?: culturalPoints.firstOrNull()
    var showAddDialog by remember { mutableStateOf(false) }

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
                        text = "${selected.roomName} | ${if (selected.targetMode == "ROOM") "🏛️ Sala (Vibração Longa)" else "🖼️ Item (Vibração Curta)"}",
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Adicionar", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Novo Emissor", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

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
                        Text(
                            text = "Sala: ${point.roomName} | ${if (point.targetMode == "ROOM") "🏛️ Sala (Vibração Longa)" else "🖼️ Item (Vibração Curta)"}",
                            color = textColor.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var roomName by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var question by remember { mutableStateOf("") }
        var isRoom by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Adicionar Novo Emissor", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Selecione o Tipo de Emissor:", fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isRoom) {
                                    isRoom = false
                                }
                                onVibratePreview(false)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (!isRoom) accentColor.copy(alpha = 0.15f) else Color.Transparent
                            ),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = androidx.compose.ui.graphics.SolidColor(if (!isRoom) accentColor else Color.LightGray)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text("🖼️ Item / Obra", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textColor)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Vibração Curta ⚡", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Medium)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (!isRoom) {
                                    isRoom = true
                                }
                                onVibratePreview(true)
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isRoom) Color(0xFFFF9500).copy(alpha = 0.15f) else Color.Transparent
                            ),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = androidx.compose.ui.graphics.SolidColor(if (isRoom) Color(0xFFFF9500) else Color.LightGray)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text("🏛️ Sala / Espaço", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textColor)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Vibração Longa 🌊", fontSize = 11.sp, color = Color(0xFFFF9500), fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nome (Ex: Pintura Mona Lisa)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { roomName = it },
                        label = { Text("Nome da Sala (Ex: Sala Principal)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Descrição em Áudio") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text("Pergunta de Memória (Opcional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && roomName.isNotBlank() && description.isNotBlank()) {
                            onAddPoint(title, roomName, description, question, isRoom)
                            showAddDialog = false
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
