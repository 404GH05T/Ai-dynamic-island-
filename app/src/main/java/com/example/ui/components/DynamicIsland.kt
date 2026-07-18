package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.ActiveActivity
import com.example.ui.viewmodel.DynamicIslandViewModel
import com.example.ui.viewmodel.IslandSize
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DynamicIsland(
    viewModel: DynamicIslandViewModel,
    modifier: Modifier = Modifier,
    onWorkspaceRequested: () -> Unit = {}
) {
    val sizeState by viewModel.islandSize.collectAsState()
    val activityState by viewModel.activeActivity.collectAsState()
    val config by viewModel.config.collectAsState()
    val alertMessage by viewModel.islandAlertMessage.collectAsState()

    // Springs for smooth fluid liquid physics
    val springSpec = spring<Dp>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )

    // Calculate dimensions based on state
    val targetWidth = when (sizeState) {
        IslandSize.TINY -> 56.dp
        IslandSize.MEDIUM -> 190.dp
        IslandSize.EXPANDED -> 340.dp
        IslandSize.WORKSPACE -> 360.dp
    }

    val targetHeight = when (sizeState) {
        IslandSize.TINY -> 56.dp
        IslandSize.MEDIUM -> 42.dp
        IslandSize.EXPANDED -> {
            when (activityState) {
                ActiveActivity.MUSIC -> 140.dp
                ActiveActivity.CALL -> 110.dp
                ActiveActivity.SYSTEM_MONITOR -> 150.dp
                ActiveActivity.CLIPBOARD -> 100.dp
                ActiveActivity.AUTOMATION -> 110.dp
                ActiveActivity.CHARGING -> 80.dp
                else -> 120.dp
            }
        }
        IslandSize.WORKSPACE -> 180.dp
    }

    val width by animateDpAsState(targetValue = targetWidth, animationSpec = springSpec)
    val height by animateDpAsState(targetValue = targetHeight, animationSpec = springSpec)
    val cornerRadius by animateFloatAsState(
        targetValue = if (sizeState == IslandSize.TINY) 28f else config.cornerRadius,
        animationSpec = spring<Float>(dampingRatio = 0.8f, stiffness = 400f)
    )

    // Red light pulsing for Recording activity
    val infiniteTransition = rememberInfiniteTransition(label = "pulsing")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier
            .testTag("dynamic_island_container")
            .width(width)
            .height(height)
            .drawBehind {
                if (config.particleEffectEnabled && sizeState != IslandSize.TINY) {
                    // Floating hacker particle glows
                    drawCircle(
                        color = Color(config.accentColor).copy(alpha = 0.15f * pulseAlpha),
                        radius = size.width / 1.6f,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }
            }
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AmoledBlack.copy(alpha = config.opacity),
                        DarkSlate.copy(alpha = config.opacity)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlassBorder,
                        Color(config.accentColor).copy(alpha = 0.3f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius.dp)
            )
            .combinedClickable(
                onClick = { viewModel.onIslandTapped() },
                onDoubleClick = { viewModel.onIslandDoubleTapped() },
                onLongClick = {
                    viewModel.onIslandLongPressed()
                    onWorkspaceRequested()
                }
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    if (dragAmount.y > 15) {
                        viewModel.onIslandSwipedDown()
                    } else if (dragAmount.y < -15) {
                        viewModel.onIslandSwipedUp()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = Triple(sizeState, activityState, alertMessage),
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
            },
            label = "islandContent"
        ) { (size, activity, alert) ->
            if (alert != null && size != IslandSize.TINY) {
                // Show dynamic alerts in pill capsule
                IslandAlertContent(message = alert, accentColor = Color(config.accentColor))
            } else {
                when (size) {
                    IslandSize.TINY -> IslandTinyContent(pulseAlpha)
                    IslandSize.MEDIUM -> IslandMediumContent(activity, viewModel)
                    IslandSize.EXPANDED -> IslandExpandedContent(activity, viewModel)
                    IslandSize.WORKSPACE -> IslandWorkspaceQuickActions(viewModel, onWorkspaceRequested)
                }
            }
        }
    }
}

@Composable
fun IslandTinyContent(pulseAlpha: Float) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // High contrast dot dot matrix
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(NothingRed.copy(alpha = pulseAlpha))
        )
    }
}

@Composable
fun IslandAlertContent(message: String, accentColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.OfflineBolt,
            contentDescription = "Alert icon",
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = message,
            color = PureWhite,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IslandMediumContent(activity: ActiveActivity, viewModel: DynamicIslandViewModel) {
    val progress by viewModel.trackProgress.collectAsState()
    val cpu by viewModel.cpuUsage.collectAsState()
    val timerSec by viewModel.timerSeconds.collectAsState()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        when (activity) {
            ActiveActivity.MUSIC -> {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Music",
                    tint = NothingRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                // Clean mini status progress bar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(GlassWhite)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(PureWhite)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.Hearing,
                    contentDescription = "Playing",
                    tint = PureWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
            ActiveActivity.SYSTEM_MONITOR -> {
                Icon(
                    imageVector = Icons.Default.DeveloperMode,
                    contentDescription = "CPU load",
                    tint = MetricBlue,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "CPU ${cpu}%",
                    color = PureWhite,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = "RAM load",
                    tint = MetricGreen,
                    modifier = Modifier.size(14.dp)
                )
            }
            ActiveActivity.CLIPBOARD -> {
                Icon(
                    imageVector = Icons.Default.Assignment,
                    contentDescription = "Clipboard",
                    tint = MetricYellow,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "CLIPBOARD SYNC",
                    color = PureWhite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            ActiveActivity.TIMER -> {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Timer",
                    tint = MetricBlue,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "POMODORO: ${timerSec}s",
                    color = PureWhite,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            ActiveActivity.CHARGING -> {
                Icon(
                    imageVector = Icons.Default.BatteryChargingFull,
                    contentDescription = "Charging",
                    tint = MetricGreen,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "CHARGING OPTIMIZED",
                    color = MetricGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            ActiveActivity.AUTOMATION -> {
                Icon(
                    imageVector = Icons.Default.AutoMode,
                    contentDescription = "Automation",
                    tint = NothingRed,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "ROUTINE ACTIVE",
                    color = PureWhite,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            ActiveActivity.CALL -> {
                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = "Call",
                    tint = MetricGreen,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "INCOMING OKAMI LINE",
                    color = PureWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            else -> {
                Text(
                    text = "AI DYNAMIC ISLAND",
                    color = PureWhite,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun IslandExpandedContent(activity: ActiveActivity, viewModel: DynamicIslandViewModel) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        when (activity) {
            ActiveActivity.MUSIC -> {
                val track by viewModel.musicTrack.collectAsState()
                val artist by viewModel.musicArtist.collectAsState()
                val progress by viewModel.trackProgress.collectAsState()
                val isPlaying by viewModel.isPlaying.collectAsState()
                val lyrics by viewModel.currentLyrics.collectAsState()

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track,
                                color = PureWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = artist,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        
                        // Mini waveform audio visualizer
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.height(14.dp)
                        ) {
                            val list = listOf(0.4f, 0.9f, 0.5f, 0.7f, 0.3f)
                            list.forEachIndexed { i, h ->
                                val animatedH by animateFloatAsState(
                                    targetValue = if (isPlaying) (sin(progress * 150f + i) * 0.4f + 0.6f) else 0.15f,
                                    animationSpec = tween(200)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .fillMaxHeight(animatedH)
                                        .background(NothingRed)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = lyrics,
                        color = NothingRed,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.weight(1f))

                    // Progress slider bar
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
                                .fillMaxWidth(progress)
                                .background(PureWhite)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Player buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.prevTrack() }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.SkipPrevious, "Prev track", tint = PureWhite, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { viewModel.togglePlayPause() }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,
                                contentDescription = "Play/Pause",
                                tint = PureWhite,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.nextTrack() }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.SkipNext, "Next track", tint = PureWhite, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            ActiveActivity.SYSTEM_MONITOR -> {
                val cpu by viewModel.cpuUsage.collectAsState()
                val ram by viewModel.ramUsage.collectAsState()
                val speed by viewModel.networkSpeed.collectAsState()
                val vpnActive by viewModel.vpnStatus.collectAsState()

                Column(modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = "AMOLED TELEMETRY",
                        color = MetricBlue,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("CPU LOAD", color = TextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("$cpu%", color = PureWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("RAM USAGE", color = TextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text("$ram%", color = PureWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                        Column {
                            Text("NET SPEED", color = TextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            Text(speed, color = PureWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VPN Status: ${if (vpnActive) "ON (ENCRYPTED)" else "OFF (PUBLIC)"}",
                            color = if (vpnActive) MetricGreen else NothingRed,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Button(
                            onClick = { viewModel.toggleVpn() },
                            colors = ButtonDefaults.buttonColors(containerColor = if (vpnActive) NothingRed else GlassBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("TOGGLE", fontSize = 10.sp, color = PureWhite, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            ActiveActivity.CLIPBOARD -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("AI CLIPBOARD LAB", color = MetricYellow, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        IconButton(onClick = { viewModel.clearClipboard() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.DeleteSweep, "Clear history", tint = NothingRed, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "New clipboard sync captured! Ready to optimize, translation correct or trigger an explanation inside the Gemini Workspace.",
                        color = PureWhite,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ActiveActivity.TIMER -> {
                val timerSec by viewModel.timerSeconds.collectAsState()
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("POMODORO FOCUS INTERVAL", color = MetricBlue, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("$timerSec seconds remaining", color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Auto-triggers 'Gaming Mode' profile when complete.", color = TextSecondary, fontSize = 9.sp)
                }
            }
            ActiveActivity.CHARGING -> {
                val battery by viewModel.batteryLevel.collectAsState()
                Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CHARGING POWER MODULE", color = MetricGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FlashOn, "Charging", tint = MetricGreen, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("$battery% Charged", color = PureWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Predictive optimization: Fully filled in 34 mins", color = TextSecondary, fontSize = 10.sp)
                }
            }
            ActiveActivity.AUTOMATION -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text("ACTIVE IF-THEN ROUTINE", color = NothingRed, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "IF [Headphone connected] THEN launch [Spotify] programmatically inside workspace.",
                        color = PureWhite,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ActiveActivity.CALL -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Text("SECURE VOIP CALL", color = MetricGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("OKAMI NEURAL SECURITY", color = PureWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.weight(1f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        IconButton(onClick = { viewModel.onIslandSwipedUp() }, modifier = Modifier.background(NothingRed, CircleShape).size(28.dp)) {
                            Icon(Icons.Default.CallEnd, "Decline", tint = PureWhite, modifier = Modifier.size(14.dp))
                        }
                        IconButton(onClick = { viewModel.onIslandTapped() }, modifier = Modifier.background(MetricGreen, CircleShape).size(28.dp)) {
                            Icon(Icons.Default.Call, "Accept", tint = AmoledBlack, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
fun IslandWorkspaceQuickActions(viewModel: DynamicIslandViewModel, onWorkspaceRequested: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GEMINI ACTIVE WORKSPACE",
                color = NothingRed,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = { onWorkspaceRequested() },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInNew,
                    contentDescription = "Expand workspace",
                    tint = PureWhite,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            QuickWorkspaceBtn(icon = Icons.Default.Psychology, label = "AI Ask", onClick = onWorkspaceRequested)
            QuickWorkspaceBtn(icon = Icons.Default.QrCodeScanner, label = "OCR", onClick = {
                viewModel.setActiveActivity(ActiveActivity.CLIPBOARD)
                onWorkspaceRequested()
            })
            QuickWorkspaceBtn(icon = Icons.Default.AutoMode, label = "Routines", onClick = onWorkspaceRequested)
            QuickWorkspaceBtn(icon = Icons.Default.Settings, label = "Styles", onClick = onWorkspaceRequested)
        }
    }
}

@Composable
fun RowScope.QuickWorkspaceBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = GlassWhite),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 3.dp)
            .height(44.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = PureWhite, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = label, fontSize = 8.sp, color = TextSecondary, fontFamily = FontFamily.Monospace)
        }
    }
}
