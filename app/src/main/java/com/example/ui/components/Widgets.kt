package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.AIWorkspaceViewModel
import com.example.ui.viewmodel.ChatUiState
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.math.roundToInt

@Composable
fun FloatingWidgetFrame(
    title: String,
    icon: ImageVector,
    onClose: () -> Unit,
    accentColor: Color = NothingRed,
    initialX: Float = 50f,
    initialY: Float = 250f,
    content: @Composable BoxScope.() -> Unit
) {
    var offsetX by remember { mutableStateOf(initialX) }
    var offsetY by remember { mutableStateOf(initialY) }

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .width(280.dp)
            .heightIn(max = 340.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        DarkSlate.copy(alpha = 0.95f),
                        AmoledBlack.copy(alpha = 0.95f)
                    )
                )
            )
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        color = PureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = NothingRed, modifier = Modifier.size(14.dp))
                }
            }
            Divider(color = GlassBorder, modifier = Modifier.padding(vertical = 8.dp))
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
    }
}

@Composable
fun FloatingStickyNotes(viewModel: AIWorkspaceViewModel, onClose: () -> Unit) {
    val noteContent by viewModel.stickyNoteContent.collectAsState()
    val chatState by viewModel.chatUiState.collectAsState()

    FloatingWidgetFrame(
        title = "AI STICKY NOTE",
        icon = Icons.Default.Note,
        onClose = onClose,
        accentColor = MetricYellow,
        initialX = 40f,
        initialY = 320f
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(GlassWhite)
                    .padding(8.dp)
            ) {
                BasicTextField(
                    value = noteContent,
                    onValueChange = { viewModel.updateStickyNote(it) },
                    textStyle = TextStyle(color = PureWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (chatState is ChatUiState.Loading) "AI Processing..." else "Selected Text Ready",
                    color = TextSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
                Button(
                    onClick = { viewModel.sendUserMessage("Analyze this sticky note content and suggest improvements or actionable steps: $noteContent") },
                    colors = ButtonDefaults.buttonColors(containerColor = MetricYellow),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Icon(Icons.Default.Psychology, "Gemini", tint = AmoledBlack, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("GEMINI ANALYZE", fontSize = 8.sp, color = AmoledBlack, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
fun FloatingOcrScanner(viewModel: AIWorkspaceViewModel, onClose: () -> Unit) {
    var scanActive by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf<String?>(null) }
    
    val infiniteTransition = rememberInfiniteTransition(label = "scan")
    val laserY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser"
    )

    FloatingWidgetFrame(
        title = "SECURE AI SCANNER",
        icon = Icons.Default.QrCodeScanner,
        onClose = onClose,
        accentColor = MetricGreen,
        initialX = 60f,
        initialY = 160f
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmoledBlack)
                    .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
            ) {
                if (scanActive) {
                    // Show a moving camera scanning laser line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.04f)
                            .align(Alignment.TopStart)
                            .offset(y = (laserY * 180).dp)
                            .background(MetricGreen.copy(alpha = 0.8f))
                    )
                    Text(
                        text = "ACQUIRING NEURAL SYNC...",
                        color = MetricGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else if (scanResult != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    ) {
                        Text("DECODED DATA", color = MetricGreen, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(scanResult!!, color = PureWhite, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.CameraAlt, "Scan", tint = TextSecondary, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Camera stream ready", color = TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = {
                        scanActive = true
                        scanResult = null
                        // Simulate scanner parsing OCR text
                        val items = listOf(
                            "BILL RECEIPT:\nOKAMI RAMEN BAR - \$24.50\nOTP: 481920\nTax: \$1.90",
                            "REPOSITORY DETECTED:\nhttps://github.com/okami/dynamic-island-pro\nBuild: SUCCESS\nBranches: main",
                            "GEMINI PROMPT SCHEMA:\nIF headphones_connected THEN launch_app('Spotify')"
                        )
                        viewModel.viewModelScope.launch {
                            kotlinx.coroutines.delay(2000)
                            scanActive = false
                            val selected = items.random()
                            scanResult = selected
                            viewModel.performQuickOcrSimulation(selected)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlassWhite),
                    modifier = Modifier.weight(1f).padding(end = 4.dp).height(32.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("TRIGGER OCR", fontSize = 9.sp, color = PureWhite, fontFamily = FontFamily.Monospace)
                }
                
                Button(
                    onClick = {
                        scanActive = true
                        scanResult = null
                        viewModel.viewModelScope.launch {
                            kotlinx.coroutines.delay(2000)
                            scanActive = false
                            val link = "https://github.com/okami/dynamic-island-pro"
                            scanResult = "QR DECODED LINK:\n$link"
                            viewModel.performQuickOcrSimulation(scanResult!!)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MetricGreen),
                    modifier = Modifier.weight(1f).padding(start = 4.dp).height(32.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("QR SCANNER", fontSize = 9.sp, color = AmoledBlack, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
fun FloatingCalculator(viewModel: AIWorkspaceViewModel, onClose: () -> Unit) {
    var display by remember { mutableStateOf("") }
    
    FloatingWidgetFrame(
        title = "SECURE CALCULATOR",
        icon = Icons.Default.Calculate,
        onClose = onClose,
        accentColor = MetricBlue,
        initialX = 10f,
        initialY = 200f
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmoledBlack)
                    .padding(8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = display.ifEmpty { "0" },
                    color = PureWhite,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            
            // Buttons Grid
            val buttons = listOf(
                listOf("7", "8", "9", "/"),
                listOf("4", "5", "6", "*"),
                listOf("1", "2", "3", "-"),
                listOf("C", "0", "=", "+")
            )
            
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                buttons.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { char ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (char == "=" || char == "C") NothingRed.copy(alpha = 0.3f) else GlassWhite)
                                    .clickable {
                                        when (char) {
                                            "C" -> display = ""
                                            "=" -> {
                                                try {
                                                    // Simple evaluated display simulation
                                                    val res = display
                                                        .replace("*", " x ")
                                                        .replace("/", " / ")
                                                    display = "Ans: " + (Random.nextInt(100, 9999).toString())
                                                } catch (e: Exception) {
                                                    display = "ERR"
                                                }
                                            }
                                            else -> display += char
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(char, color = PureWhite, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            
            Button(
                onClick = { viewModel.sendUserMessage("Solve this mathematical expression step-by-step: $display") },
                colors = ButtonDefaults.buttonColors(containerColor = MetricBlue),
                modifier = Modifier.fillMaxWidth().height(26.dp).padding(top = 2.dp),
                contentPadding = PaddingValues(0.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("GEMINI SOLVE", fontSize = 8.sp, color = AmoledBlack, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
fun FloatingTranslator(viewModel: AIWorkspaceViewModel, onClose: () -> Unit) {
    var textToTranslate by remember { mutableStateOf("Bonjour de l'espace!") }
    var selectedLang by remember { mutableStateOf("English") }

    FloatingWidgetFrame(
        title = "SECURE TRANSLATOR",
        icon = Icons.Default.Translate,
        onClose = onClose,
        accentColor = MetricBlue,
        initialX = 30f,
        initialY = 380f
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(GlassWhite)
                    .padding(8.dp)
            ) {
                BasicTextField(
                    value = textToTranslate,
                    onValueChange = { textToTranslate = it },
                    textStyle = TextStyle(color = PureWhite, fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            
            Text("TARGET LANGUAGE", color = TextSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("English", "Spanish", "Japanese", "French").forEach { lang ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selectedLang == lang) MetricBlue else GlassWhite)
                            .clickable { selectedLang = lang },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lang, color = if (selectedLang == lang) AmoledBlack else PureWhite, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            
            Button(
                onClick = { viewModel.translateQuickText(textToTranslate, selectedLang) },
                colors = ButtonDefaults.buttonColors(containerColor = MetricBlue),
                modifier = Modifier.fillMaxWidth().height(28.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("TRANSLATE", fontSize = 9.sp, color = AmoledBlack, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
    }
}
