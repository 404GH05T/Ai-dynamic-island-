package com.example.ui.viewmodel

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.entity.AutomationRule
import com.example.data.entity.ClipboardItem
import com.example.data.entity.NotificationLog
import com.example.data.repository.AutomationRepository
import com.example.data.repository.ClipboardRepository
import com.example.data.repository.NotificationRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class IslandSize {
    TINY,       // Single dot
    MEDIUM,     // Pill shape with standard active info
    EXPANDED,   // Detailed live action dropdown
    WORKSPACE   // Huge panel workspace
}

enum class ActiveActivity {
    NONE,
    MUSIC,
    CALL,
    CHARGING,
    CLIPBOARD,
    AUTOMATION,
    SYSTEM_MONITOR,
    TIMER
}

// Custom configuration data for Dynamic Island styles
data class IslandStyleConfig(
    val blurStrength: Float = 15f,
    val opacity: Float = 0.85f,
    val cornerRadius: Float = 28f,
    val accentColor: Long = 0xFFFF003C, // Glowing Neon Red
    val isHapticEnabled: Boolean = true,
    val particleEffectEnabled: Boolean = true,
    val isGlassmorphic: Boolean = true,
    val refreshRate120Hz: Boolean = true
)

class DynamicIslandViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    
    val automationRepository = AutomationRepository(database.automationDao())
    val clipboardRepository = ClipboardRepository(database.clipboardDao())
    val notificationRepository = NotificationRepository(database.notificationDao(), com.example.data.ai.GeminiAiEngine())

    // UI States
    private val _islandSize = MutableStateFlow(IslandSize.MEDIUM)
    val islandSize: StateFlow<IslandSize> = _islandSize.asStateFlow()

    private val _activeActivity = MutableStateFlow(ActiveActivity.MUSIC)
    val activeActivity: StateFlow<ActiveActivity> = _activeActivity.asStateFlow()

    private val _config = MutableStateFlow(IslandStyleConfig())
    val config: StateFlow<IslandStyleConfig> = _config.asStateFlow()

    // Mock Live Activities State
    // Music
    private val _musicTrack = MutableStateFlow("Okami Synthesis")
    val musicTrack: StateFlow<String> = _musicTrack.asStateFlow()
    
    private val _musicArtist = MutableStateFlow("Nothing Sound Lab")
    val musicArtist: StateFlow<String> = _musicArtist.asStateFlow()

    private val _isPlaying = MutableStateFlow(true)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _trackProgress = MutableStateFlow(0.35f)
    val trackProgress: StateFlow<Float> = _trackProgress.asStateFlow()

    private val _currentLyrics = MutableStateFlow("Initiating Neural Wave...")
    val currentLyrics: StateFlow<String> = _currentLyrics.asStateFlow()

    // System Metrics (AMOLED High Fidelity 120Hz simulations)
    private val _cpuUsage = MutableStateFlow(34)
    val cpuUsage: StateFlow<Int> = _cpuUsage.asStateFlow()

    private val _ramUsage = MutableStateFlow(58)
    val ramUsage: StateFlow<Int> = _ramUsage.asStateFlow()

    private val _batteryLevel = MutableStateFlow(72)
    val batteryLevel: StateFlow<Int> = _batteryLevel.asStateFlow()

    private val _isCharging = MutableStateFlow(false)
    val isCharging: StateFlow<Boolean> = _isCharging.asStateFlow()

    private val _networkSpeed = MutableStateFlow("4.2 MB/s")
    val networkSpeed: StateFlow<String> = _networkSpeed.asStateFlow()

    private val _vpnStatus = MutableStateFlow(false)
    val vpnStatus: StateFlow<Boolean> = _vpnStatus.asStateFlow()

    // Timer State
    private val _timerSeconds = MutableStateFlow(45)
    val timerSeconds: StateFlow<Int> = _timerSeconds.asStateFlow()

    // Trigger History or System Event Alerts inside the Island
    private val _islandAlertMessage = MutableStateFlow<String?>(null)
    val islandAlertMessage: StateFlow<String?> = _islandAlertMessage.asStateFlow()

    // Databases mapped directly to StateFlows for Compose observation
    val automationRules: StateFlow<List<AutomationRule>> = automationRepository.getRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clipboardHistory: StateFlow<List<ClipboardItem>> = clipboardRepository.getHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationLogs: StateFlow<List<NotificationLog>> = notificationRepository.getLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Start live loops for high-frequency AMOLED system updating (e.g. visualizers, CPU/progress)
        startStateLoops()
        // Initialize default custom automation rules so database is never empty
        seedDefaultRules()
    }

    private fun seedDefaultRules() {
        viewModelScope.launch {
            automationRepository.addRule("HEADPHONE", "CONNECTED", "LAUNCH_APP", "Spotify")
            automationRepository.addRule("BATTERY", "< 20%", "BATTERY_SAVER", "ENABLE")
            automationRepository.addRule("LOCATION", "ARRIVING_HOME", "WIFI", "ENABLE")
        }
    }

    private fun startStateLoops() {
        viewModelScope.launch {
            while (true) {
                // Update track progress if playing
                if (_isPlaying.value) {
                    val nextProgress = _trackProgress.value + 0.005f
                    _trackProgress.value = if (nextProgress > 1f) 0f else nextProgress

                    // Lyrics synchronizer loop
                    _currentLyrics.value = when {
                        _trackProgress.value < 0.25f -> "🌌 Initiating Neural Wave Soundscapes..."
                        _trackProgress.value < 0.50f -> "🧬 Frequency sync matching AMOLED 120Hz..."
                        _trackProgress.value < 0.75f -> "🔋 Low latency glassmorphic animation loops..."
                        else -> "🔴 OKAMI Dynamic Island fully initialized."
                    }
                }

                // Update system metrics with natural noise
                _cpuUsage.value = (30 + Random.nextInt(-8, 12)).coerceIn(5, 95)
                _ramUsage.value = (55 + Random.nextInt(-2, 3)).coerceIn(10, 99)
                val currentSpeed = Random.nextDouble(1.2, 8.9)
                _networkSpeed.value = String.format("%.1f MB/s", currentSpeed)

                delay(1200) // update frequently enough to feel fully alive
            }
        }
    }

    // Island Gestures / Triggers
    fun onIslandTapped() {
        triggerHaptic()
        _islandSize.value = when (_islandSize.value) {
            IslandSize.TINY -> IslandSize.MEDIUM
            IslandSize.MEDIUM -> IslandSize.EXPANDED
            IslandSize.EXPANDED -> IslandSize.TINY
            IslandSize.WORKSPACE -> IslandSize.MEDIUM
        }
    }

    fun onIslandDoubleTapped() {
        triggerHaptic()
        // Cycles through active live activities
        val nextAct = when (_activeActivity.value) {
            ActiveActivity.MUSIC -> ActiveActivity.SYSTEM_MONITOR
            ActiveActivity.SYSTEM_MONITOR -> ActiveActivity.CLIPBOARD
            ActiveActivity.CLIPBOARD -> ActiveActivity.TIMER
            ActiveActivity.TIMER -> ActiveActivity.CHARGING
            ActiveActivity.CHARGING -> ActiveActivity.AUTOMATION
            ActiveActivity.AUTOMATION -> ActiveActivity.CALL
            ActiveActivity.CALL -> ActiveActivity.MUSIC
            else -> ActiveActivity.MUSIC
        }
        _activeActivity.value = nextAct
        _islandSize.value = IslandSize.MEDIUM
        showAlertInIsland("Activity: ${nextAct.name}")
    }

    fun onIslandLongPressed() {
        triggerHaptic()
        // Swings the user straight into the Full AI Workspace state
        _islandSize.value = IslandSize.WORKSPACE
    }

    fun onIslandSwipedUp() {
        triggerHaptic()
        _islandSize.value = IslandSize.TINY
    }

    fun onIslandSwipedDown() {
        triggerHaptic()
        _islandSize.value = IslandSize.EXPANDED
    }

    fun setIslandSize(size: IslandSize) {
        _islandSize.value = size
    }

    fun setActiveActivity(act: ActiveActivity) {
        _activeActivity.value = act
        _islandSize.value = IslandSize.EXPANDED
    }

    fun updateConfig(newConfig: IslandStyleConfig) {
        _config.value = newConfig
    }

    // Media Player Commands
    fun togglePlayPause() {
        triggerHaptic()
        _isPlaying.value = !_isPlaying.value
        showAlertInIsland(if (_isPlaying.value) "Music Play" else "Music Paused")
    }

    fun nextTrack() {
        triggerHaptic()
        _musicTrack.value = "Pulse of Antigravity"
        _musicArtist.value = "Gemini Core Beats"
        _trackProgress.value = 0f
        showAlertInIsland("Next Track: ${_musicTrack.value}")
    }

    fun prevTrack() {
        triggerHaptic()
        _musicTrack.value = "Hacker Mode Active"
        _musicArtist.value = "Okami Lab Synth"
        _trackProgress.value = 0f
        showAlertInIsland("Prev Track: ${_musicTrack.value}")
    }

    // System Monitor Switches
    fun toggleVpn() {
        triggerHaptic()
        _vpnStatus.value = !_vpnStatus.value
        showAlertInIsland(if (_vpnStatus.value) "VPN Shield Connected" else "VPN Disabled")
    }

    fun toggleFlashlight() {
        triggerHaptic()
        showAlertInIsland("Flashlight Toggled")
    }

    fun triggerMockCharging() {
        triggerHaptic()
        viewModelScope.launch {
            _isCharging.value = true
            _batteryLevel.value = (_batteryLevel.value + 1).coerceIn(0, 100)
            _activeActivity.value = ActiveActivity.CHARGING
            _islandSize.value = IslandSize.EXPANDED
            delay(4000)
            _isCharging.value = false
        }
    }

    // Clipboard Action
    fun mockClipboardCopy(text: String) {
        viewModelScope.launch {
            clipboardRepository.addClipboardItem(text)
            _activeActivity.value = ActiveActivity.CLIPBOARD
            _islandSize.value = IslandSize.EXPANDED
            showAlertInIsland("Clipboard Copied")
        }
    }

    // Visual Automation Engine Trigger Simulation
    fun triggerAutomationRuleSimulation(rule: AutomationRule) {
        viewModelScope.launch {
            _activeActivity.value = ActiveActivity.AUTOMATION
            _islandSize.value = IslandSize.EXPANDED
            showAlertInIsland("Routine: ${rule.triggerType} -> ${rule.actionType}")
            
            // Execute mock routine reaction
            when (rule.actionType) {
                "LAUNCH_APP" -> {
                    showAlertInIsland("Automation: Launched ${rule.actionValue}!")
                }
                "BATTERY_SAVER" -> {
                    showAlertInIsland("Automation: Battery Saver Enabled!")
                }
                "WIFI" -> {
                    showAlertInIsland("Automation: WiFi toggled to ${rule.actionValue}")
                }
                "PROFILE" -> {
                    showAlertInIsland("Automation: Switched to ${rule.actionValue} Mode!")
                }
            }
        }
    }

    // Clipboard Operations
    fun clearClipboard() {
        viewModelScope.launch {
            clipboardRepository.clearHistory()
            showAlertInIsland("Clipboard Cleared")
        }
    }

    // Helper alerts in island
    private fun showAlertInIsland(msg: String) {
        _islandAlertMessage.value = msg
        viewModelScope.launch {
            delay(2500)
            if (_islandAlertMessage.value == msg) {
                _islandAlertMessage.value = null
            }
        }
    }

    private fun triggerHaptic() {
        if (_config.value.isHapticEnabled) {
            // Simulated haptic feedback feedback. 
            // Real device would call view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
}
