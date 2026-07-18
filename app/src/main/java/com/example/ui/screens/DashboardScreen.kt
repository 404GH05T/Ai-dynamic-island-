package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entity.AutomationRule
import com.example.data.entity.ChatMessage
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.*
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    islandViewModel: DynamicIslandViewModel,
    aiViewModel: AIWorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    val config by islandViewModel.config.collectAsState()
    
    // Floating widgets flags
    val ocrOpen by aiViewModel.ocrScannerOpen.collectAsState()
    val calcOpen by aiViewModel.calculatorOpen.collectAsState()
    val transOpen by aiViewModel.translatorOpen.collectAsState()
    val notesOpen by aiViewModel.notesOpen.collectAsState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        // Futuristic Glowing Neon Accents in background
        Box(
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-50).dp)
                .blur(80.dp)
                .background(Color(config.accentColor).copy(alpha = 0.15f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(250.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-80).dp, y = 100.dp)
                .blur(90.dp)
                .background(MetricBlue.copy(alpha = 0.1f), CircleShape)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 44.dp), // space for notch/status status
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Anchored Interactive Dynamic Island
            DynamicIsland(
                viewModel = islandViewModel,
                onWorkspaceRequested = {
                    selectedTab = 0 // Auto focus AI Chat Workspace
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Tab Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassWhite)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TabItem(title = "AI Chat", icon = Icons.Default.Psychology, isSelected = selectedTab == 0) { selectedTab = 0 }
                TabItem(title = "System", icon = Icons.Default.Leaderboard, isSelected = selectedTab == 1) { selectedTab = 1 }
                TabItem(title = "Routines", icon = Icons.Default.AutoMode, isSelected = selectedTab == 2) { selectedTab = 2 }
                TabItem(title = "Custom", icon = Icons.Default.Palette, isSelected = selectedTab == 3) { selectedTab = 3 }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Tab Body Cards (Glassmorphic containers)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(GlassWhite)
                    .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                when (selectedTab) {
                    0 -> AiChatWorkspace(aiViewModel, islandViewModel)
                    1 -> SystemTelemetryDeck(islandViewModel, aiViewModel)
                    2 -> AutomationLab(islandViewModel)
                    3 -> CustomizerAndEventLauncher(islandViewModel, aiViewModel)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 4. Floating Widget Overlay
        if (ocrOpen) {
            FloatingOcrScanner(viewModel = aiViewModel, onClose = { aiViewModel.setOcrScannerOpen(false) })
        }
        if (calcOpen) {
            FloatingCalculator(viewModel = aiViewModel, onClose = { aiViewModel.setCalculatorOpen(false) })
        }
        if (transOpen) {
            FloatingTranslator(viewModel = aiViewModel, onClose = { aiViewModel.setTranslatorOpen(false) })
        }
        if (notesOpen) {
            FloatingStickyNotes(viewModel = aiViewModel, onClose = { aiViewModel.setNotesOpen(false) })
        }
    }
}

@Composable
fun TabItem(title: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PureWhite else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) AmoledBlack else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                color = if (isSelected) AmoledBlack else TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// -------------------------------------------------------------
// AI Chat Workspace Composable
// -------------------------------------------------------------
@Composable
fun AiChatWorkspace(viewModel: AIWorkspaceViewModel, islandViewModel: DynamicIslandViewModel) {
    val messages by viewModel.currentMessages.collectAsState()
    val chatState by viewModel.chatUiState.collectAsState()
    var promptInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "GEMINI CORE BRAIN",
                color = NothingRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            IconButton(
                onClick = { viewModel.createNewChat("Sync Session: " + (messages.size + 1)) },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Default.Add, "New Chat", tint = PureWhite, modifier = Modifier.size(16.dp))
            }
        }
        Divider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp))

        // Chats history bubble stream
        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Psychology, "Gemini brain", tint = TextSecondary, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "I am the Dynamic Island AI Hub.\nSelect a prompt shortcut or start chatting below.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = false,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        ChatBubble(msg)
                    }
                }
            }
        }

        if (chatState is ChatUiState.Loading) {
            LinearProgressIndicator(
                color = NothingRed,
                trackColor = GlassWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }

        // Quick shortcut triggers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            QuickPromptTag(label = "Summarize Logs") {
                viewModel.summarizeRecentNotifications()
                islandViewModel.setActiveActivity(ActiveActivity.CLIPBOARD)
            }
            QuickPromptTag(label = "AI Code Assist") {
                promptInput = "Explain the architecture of a custom Android Overlay Dynamic Island"
            }
            QuickPromptTag(label = "Hacker Predict") {
                viewModel.sendUserMessage("Predict which apps the user will open next based on headphone plug state")
            }
        }

        // Input row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AmoledBlack)
                .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                placeholder = { Text("Query AI Brain...", fontSize = 12.sp, color = TextSecondary, fontFamily = FontFamily.Monospace) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                textStyle = TextStyle(color = PureWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (promptInput.trim().isNotEmpty()) {
                        viewModel.sendUserMessage(promptInput)
                        promptInput = ""
                        focusManager.clearFocus()
                    }
                }),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (promptInput.trim().isNotEmpty()) {
                        viewModel.sendUserMessage(promptInput)
                        promptInput = ""
                        focusManager.clearFocus()
                    }
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Send, "Send", tint = NothingRed, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun ChatBubble(msg: ChatMessage) {
    val isUser = msg.role == "user"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isUser) GlassBorder else GlassWhite)
                .border(1.dp, if (isUser) NothingRed.copy(alpha = 0.3f) else GlassBorder, RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Text(
                text = if (isUser) "USER HOST" else "GEMINI INTELLIGENCE",
                color = if (isUser) NothingRed else MetricBlue,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = msg.content,
                color = PureWhite,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun QuickPromptTag(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(GlassWhite)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, color = TextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
    }
}

// -------------------------------------------------------------
// System Telemetry Deck Composable
// -------------------------------------------------------------
@Composable
fun SystemTelemetryDeck(viewModel: DynamicIslandViewModel, aiViewModel: AIWorkspaceViewModel) {
    val cpu by viewModel.cpuUsage.collectAsState()
    val ram by viewModel.ramUsage.collectAsState()
    val bat by viewModel.batteryLevel.collectAsState()
    val net by viewModel.networkSpeed.collectAsState()
    val vpn by viewModel.vpnStatus.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "AMOLED HD SYSTEM INSIGHTS",
            color = MetricBlue,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Divider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp))

        // System progress rows
        TelemetryProgressRow(name = "CPU PROCESSOR", percent = cpu, color = MetricBlue)
        TelemetryProgressRow(name = "LPDDR5 RAM", percent = ram, color = MetricGreen)
        TelemetryProgressRow(name = "BATTERY MODULE", percent = bat, color = MetricYellow)

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("NETWORK TUNNEL", color = TextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Text(net, color = PureWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("VPN SYSTEM ENCRYPTION", color = TextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Text(if (vpn) "SECURE (AES-256)" else "UNPROTECTED", color = if (vpn) MetricGreen else NothingRed, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Grid of floating widgets triggers
        Text(
            text = "FLOATING WORKSPACE MODULES",
            color = TextSecondary,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            WidgetTriggerCard(name = "Sticky Note", icon = Icons.Default.Note, color = MetricYellow) {
                aiViewModel.setNotesOpen(true)
            }
            WidgetTriggerCard(name = "OCR Scanner", icon = Icons.Default.QrCodeScanner, color = MetricGreen) {
                aiViewModel.setOcrScannerOpen(true)
            }
            WidgetTriggerCard(name = "Calculator", icon = Icons.Default.Calculate, color = MetricBlue) {
                aiViewModel.setCalculatorOpen(true)
            }
            WidgetTriggerCard(name = "Translator", icon = Icons.Default.Translate, color = MetricBlue) {
                aiViewModel.setTranslatorOpen(true)
            }
        }
    }
}

@Composable
fun TelemetryProgressRow(name: String, percent: Int, color: Color) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, color = PureWhite, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Text("$percent%", color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(GlassWhite)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(percent / 100f)
                    .background(color)
            )
        }
    }
}

@Composable
fun RowScope.WidgetTriggerCard(name: String, icon: ImageVector, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(GlassWhite)
            .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = name, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(name, color = PureWhite, fontSize = 8.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center)
        }
    }
}

// -------------------------------------------------------------
// Automation Lab Composable
// -------------------------------------------------------------
@Composable
fun AutomationLab(viewModel: DynamicIslandViewModel) {
    val rules by viewModel.automationRules.collectAsState()
    val scope = rememberCoroutineScope()

    var showRuleBuilder by remember { mutableStateOf(false) }
    var selectedTrigger by remember { mutableStateOf("HEADPHONE") }
    var selectedAction by remember { mutableStateOf("LAUNCH_APP") }
    var actionVal by remember { mutableStateOf("Spotify") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NEURAL AUTOMATION LAB",
                color = NothingRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            IconButton(
                onClick = { showRuleBuilder = !showRuleBuilder },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (showRuleBuilder) Icons.Default.Cancel else Icons.Default.AddCircle,
                    contentDescription = "Add rule",
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Divider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp))

        if (showRuleBuilder) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmoledBlack)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text("CREATE VISUAL ROUTINE", color = NothingRed, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(8.dp))
                
                // IF TRIGGER
                Text("IF TRIGGER EVENT:", color = TextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("HEADPHONE", "BATTERY", "LOCATION", "TIME").forEach { tr ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selectedTrigger == tr) NothingRed else GlassWhite)
                                .clickable { selectedTrigger = tr }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tr, color = PureWhite, fontSize = 7.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                // THEN ACTION
                Text("THEN ACTIONS:", color = TextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("LAUNCH_APP", "BATTERY_SAVER", "WIFI", "PROFILE").forEach { act ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selectedAction == act) MetricBlue else GlassWhite)
                                .clickable { selectedAction = act }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(act.replace("_", " "), color = PureWhite, fontSize = 7.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        scope.launch {
                            viewModel.automationRepository.addRule(
                                triggerType = selectedTrigger,
                                triggerValue = when(selectedTrigger) {
                                    "HEADPHONE" -> "CONNECTED"
                                    "BATTERY" -> "< 20%"
                                    "LOCATION" -> "ARRIVING_HOME"
                                    else -> "18:00"
                                },
                                actionType = selectedAction,
                                actionValue = when(selectedAction) {
                                    "LAUNCH_APP" -> "Spotify"
                                    "BATTERY_SAVER" -> "ENABLE"
                                    "WIFI" -> "ENABLE"
                                    else -> "WORK"
                                }
                            )
                            showRuleBuilder = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NothingRed),
                    modifier = Modifier.fillMaxWidth().height(28.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("DEPLOY AUTOMATION ROUTINE", fontSize = 9.sp, color = PureWhite, fontFamily = FontFamily.Monospace)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Active rules list
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(rules) { rule ->
                AutomationRuleCard(rule = rule, onToggle = {
                    scope.launch { viewModel.automationRepository.toggleRule(rule.id, !rule.isActive) }
                }, onDelete = {
                    scope.launch { viewModel.automationRepository.deleteRule(rule.id) }
                }, onSimulate = {
                    viewModel.triggerAutomationRuleSimulation(rule)
                })
            }
        }
    }
}

@Composable
fun AutomationRuleCard(
    rule: AutomationRule,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onSimulate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassWhite)
            .border(1.dp, if (rule.isActive) NothingRed.copy(alpha = 0.3f) else GlassBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "IF ${rule.triggerType} IS ${rule.triggerValue}",
                color = PureWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "THEN ${rule.actionType} -> ${rule.actionValue}",
                color = MetricBlue,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSimulate, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.PlayArrow, "Simulate", tint = MetricGreen, modifier = Modifier.size(16.dp))
            }
            Switch(
                checked = rule.isActive,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhite,
                    checkedTrackColor = NothingRed,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = GlassWhite
                ),
                modifier = Modifier.scale(0.7f)
            )
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.DeleteOutline, "Delete", tint = NothingRed, modifier = Modifier.size(16.dp))
            }
        }
    }
}

// -------------------------------------------------------------
// Customizer & Settings & Simulated Event Launcher
// -------------------------------------------------------------
@Composable
fun CustomizerAndEventLauncher(viewModel: DynamicIslandViewModel, aiViewModel: AIWorkspaceViewModel) {
    val config by viewModel.config.collectAsState()
    val scope = rememberCoroutineScope()

    var blurInput by remember { mutableStateOf(config.blurStrength) }
    var cornerInput by remember { mutableStateOf(config.cornerRadius) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "DYNAMIC ISLAND STYLING & TRIGGERS",
            color = NothingRed,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Divider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp))

        // Styles Configuration sliders
        Text("ISLAND CORNER RADIUS: ${cornerInput.toInt()}dp", color = PureWhite, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        Slider(
            value = cornerInput,
            onValueChange = {
                cornerInput = it
                viewModel.updateConfig(config.copy(cornerRadius = it))
            },
            valueRange = 8f..32f,
            colors = SliderDefaults.colors(thumbColor = NothingRed, activeTrackColor = NothingRed)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("120Hz OPTIMIZATION", color = PureWhite, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            Switch(
                checked = config.refreshRate120Hz,
                onCheckedChange = { viewModel.updateConfig(config.copy(refreshRate120Hz = it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = NothingRed)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Simulated event launcher
        Text(
            text = "STREAMING EMULATOR SYSTEM EVENTS",
            color = MetricBlue,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { viewModel.triggerMockCharging() },
                colors = ButtonDefaults.buttonColors(containerColor = GlassWhite),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FlashOn, "Charging", tint = MetricGreen, modifier = Modifier.size(14.dp))
                    Text("CHARGING", fontSize = 8.sp, fontFamily = FontFamily.Monospace, color = PureWhite)
                }
            }
            
            Button(
                onClick = { viewModel.mockClipboardCopy("OTP: 781920 code from Okami system secure module.") },
                colors = ButtonDefaults.buttonColors(containerColor = GlassWhite),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Assignment, "Clipboard", tint = MetricYellow, modifier = Modifier.size(14.dp))
                    Text("CLIP COPY", fontSize = 8.sp, fontFamily = FontFamily.Monospace, color = PureWhite)
                }
            }
            
            Button(
                onClick = {
                    viewModel.setActiveActivity(ActiveActivity.CALL)
                },
                colors = ButtonDefaults.buttonColors(containerColor = GlassWhite),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Call, "Call", tint = MetricGreen, modifier = Modifier.size(14.dp))
                    Text("CALL RING", fontSize = 8.sp, fontFamily = FontFamily.Monospace, color = PureWhite)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Mock notification injection
        Button(
            onClick = {
                scope.launch {
                    val titles = listOf("Okami Secure Guard", "Work Email Slack", "Bank Alert OTP", "Social Telegram")
                    val bodies = listOf("Critical threat neutralized successfully.", "Urgent meeting requested in 10 mins.", "Verification PIN: 928102 received.", "Hey! Are we heading out today?")
                    val packageNames = listOf("com.okami.secure", "com.slack", "com.bank.pay", "org.telegram.messenger")
                    
                    val idx = (0..3).random()
                    viewModel.notificationRepository.logNotification(
                        title = titles[idx],
                        body = bodies[idx],
                        packageName = packageNames[idx]
                    )
                    viewModel.setActiveActivity(ActiveActivity.CLIPBOARD)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NothingRed),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(36.dp)
        ) {
            Text("INJECT SIMULATED NOTIFICATION LOG", fontSize = 9.sp, color = PureWhite, fontFamily = FontFamily.Monospace)
        }
    }
}
