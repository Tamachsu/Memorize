# Memorize
Esta app foca-se em dois públicos específicos — pessoas invisuais (ou com baixa visão) e pessoas com doença de Alzheimer — utilizando sinais Bluetooth de proximidade para entregar conteúdos de forma automática, simples e sem barreiras.


## 1. A Ideia do Projeto 

Partilho a minha proposta de projeto: uma aplicação Android desenvolvida em Kotlin que usa tecnologia Bluetooth Low Energy (BLE) para tornar museus, exposições e espaços culturais mais acessíveis. 

A ideia nasceu para resolver um problema real: a maioria dos guias digitais exige ler códigos QR, navegar em menus complexos ou ter boa visão e destreza digital. Esta app foca-se em dois públicos específicos — pessoas invisuais (ou com baixa visão) e pessoas com doença de Alzheimer — utilizando sinais Bluetooth de proximidade para entregar conteúdos de forma automática, simples e sem barreiras. 

## 2. Funcionalidades Principais 

### Para Pessoas Invisuais e com Baixa Visão 

- Audiodescrição Automática: Ao aproximar-se de uma obra ou entrar numa sala com um emissor BLE, a app começa a narrar automaticamente (via Text-to-Speech) o que está no espaço e o contexto da peça, sem precisar de tocar no ecrã. 

- Alertas por Vibração e Som: Pequenos sinais sonoros e vibrações discretas avisam quando há um ponto de interesse por perto ou mudança de sala. 

- Controlo Simples e TalkBack: Ecrã minimalista com botões grandes, alto contraste e total compatibilidade com o TalkBack do Android para pausar ou repetir o áudio. 

### Para Pessoas com Doença de Alzheimer 

- Estímulo da Memória (Reminiscência): A proximidade a objetos antigos, fotografias ou músicas de época ativa histórias curtas, sons familiares e perguntas simples que ajudam a despertar memórias e facilitam a conversa com familiares ou cuidadores. 

- Ecrãs Limpos e Sem Confusão: Apenas uma informação de cada vez (imagem grande, título claro e voz calma), evitando menus complicados ou excesso de notificações. 

- Orientação e Caderno de Recordações: Mensagens de voz tranquilizadoras situam o visitante no espaço (ex.: «Está na Sala da Música Antiga») e guardam automaticamente os pontos visitados para rever mais tarde em família. 

## 3. Implementação Técnica (Kotlin & BLE) 

### Do ponto de vista técnico, o projeto explora várias ferramentas nativas do Android: 

| Área Técnica | Solução em Kotlin|
|--------|-----------|
| Proximidade Bluetooth | BluetoothLeScanner e ScanCallback para detetar sinais BLE e calcular a distância aproximada através da força do sinal (RSSI). |
| Voz e Vibração | TextToSpeech (TTS) em português com velocidade ajustável, VibratorManager para feedback tátil e suporte a TalkBack. |
| Interface Adaptativa | Jetpack Compose com dois modos simples: «Modo Invisuais» (foco em áudio) e «Modo Memória / Alzheimer» (cartões visuais amplos e claros). |
| Emissor para Testes | Uso de BluetoothLeAdvertiser num segundo telemóvel Android para simular os pontos culturais durante a apresentação. |
| Base de Dados Offline | Room Database (SQLite) + Coroutines para guardar conteúdos e registos de visita localmente, funcionando mesmo sem Internet. |
