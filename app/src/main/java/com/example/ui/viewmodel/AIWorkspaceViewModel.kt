package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiAiEngine
import com.example.data.database.AppDatabase
import com.example.data.entity.ChatConversation
import com.example.data.entity.ChatMessage
import com.example.data.repository.ChatRepository
import com.example.data.repository.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ChatUiState {
    object Idle : ChatUiState
    object Loading : ChatUiState
    data class Success(val response: String) : ChatUiState
    data class Error(val errorMsg: String) : ChatUiState
}

class AIWorkspaceViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val aiEngine = GeminiAiEngine()
    
    val chatRepository = ChatRepository(database.chatDao(), aiEngine)
    val notificationRepository = NotificationRepository(database.notificationDao(), aiEngine)

    // Current Conversation ID
    private val _currentConversationId = MutableStateFlow<String?>(null)
    val currentConversationId: StateFlow<String?> = _currentConversationId.asStateFlow()

    // Chat UI state (for progress bars or typing indicators)
    private val _chatUiState = MutableStateFlow<ChatUiState>(ChatUiState.Idle)
    val chatUiState: StateFlow<ChatUiState> = _chatUiState.asStateFlow()

    // All conversations stream
    val conversations: StateFlow<List<ChatConversation>> = chatRepository.getConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Messages stream for currently active conversation
    private val _currentMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val currentMessages: StateFlow<List<ChatMessage>> = _currentMessages.asStateFlow()

    // Floating Widgets States
    private val _ocrScannerOpen = MutableStateFlow(false)
    val ocrScannerOpen: StateFlow<Boolean> = _ocrScannerOpen.asStateFlow()

    private val _calculatorOpen = MutableStateFlow(false)
    val calculatorOpen: StateFlow<Boolean> = _calculatorOpen.asStateFlow()

    private val _translatorOpen = MutableStateFlow(false)
    val translatorOpen: StateFlow<Boolean> = _translatorOpen.asStateFlow()

    private val _notesOpen = MutableStateFlow(false)
    val notesOpen: StateFlow<Boolean> = _notesOpen.asStateFlow()

    // Temporary Note Content
    private val _stickyNoteContent = MutableStateFlow("Tap to start typing floating AI stickies...")
    val stickyNoteContent: StateFlow<String> = _stickyNoteContent.asStateFlow()

    // AI Notification Summary Result
    private val _notificationSummary = MutableStateFlow<String?>(null)
    val notificationSummary: StateFlow<String?> = _notificationSummary.asStateFlow()

    init {
        // Automatically fetch or create initial conversation on startup
        viewModelScope.launch {
            val list = chatRepository.getConversations().first()
            if (list.isNotEmpty()) {
                selectConversation(list.first().id)
            } else {
                createNewChat("First Dynamic Conversation")
            }
        }
    }

    fun selectConversation(id: String) {
        _currentConversationId.value = id
        viewModelScope.launch {
            chatRepository.getMessages(id).collect {
                _currentMessages.value = it
            }
        }
    }

    fun createNewChat(title: String) {
        viewModelScope.launch {
            val id = chatRepository.createNewConversation(title)
            selectConversation(id)
        }
    }

    fun deleteChat(id: String) {
        viewModelScope.launch {
            chatRepository.deleteConversation(id)
            val list = conversations.value
            if (list.isNotEmpty() && _currentConversationId.value == id) {
                val nextConv = list.firstOrNull { it.id != id }
                if (nextConv != null) {
                    selectConversation(nextConv.id)
                } else {
                    _currentConversationId.value = null
                    _currentMessages.value = emptyList()
                }
            }
        }
    }

    fun sendUserMessage(text: String) {
        val convId = _currentConversationId.value ?: return
        if (text.trim().isEmpty()) return

        _chatUiState.value = ChatUiState.Loading
        viewModelScope.launch {
            val result = chatRepository.sendChatMessage(
                conversationId = convId,
                messageText = text,
                currentHistory = _currentMessages.value
            )
            if (result.isSuccess) {
                _chatUiState.value = ChatUiState.Success(result.getOrThrow())
            } else {
                _chatUiState.value = ChatUiState.Error(result.exceptionOrNull()?.localizedMessage ?: "Unknown error")
            }
        }
    }

    // Direct Quick AI Prompts
    fun summarizeRecentNotifications() {
        _chatUiState.value = ChatUiState.Loading
        viewModelScope.launch {
            val logs = notificationRepository.getLogs().first()
            val summary = notificationRepository.summarizeAll(logs)
            _notificationSummary.value = summary
            _chatUiState.value = ChatUiState.Success(summary)
        }
    }

    fun performQuickOcrSimulation(simulatedImageText: String) {
        _chatUiState.value = ChatUiState.Loading
        viewModelScope.launch {
            val result = aiEngine.performOcr(simulatedImageText)
            if (result.isSuccess) {
                val ocrResult = result.getOrThrow()
                _chatUiState.value = ChatUiState.Success(ocrResult)
                // Append this output directly to active conversation if open
                _currentConversationId.value?.let { id ->
                    chatRepository.sendChatMessage(id, "Analyze this OCR/Barcode Scan:\n$simulatedImageText", _currentMessages.value)
                }
            } else {
                _chatUiState.value = ChatUiState.Error("OCR parsing failed.")
            }
        }
    }

    fun translateQuickText(text: String, language: String) {
        _chatUiState.value = ChatUiState.Loading
        viewModelScope.launch {
            val result = aiEngine.translateText(text, language)
            if (result.isSuccess) {
                _chatUiState.value = ChatUiState.Success(result.getOrThrow())
            } else {
                _chatUiState.value = ChatUiState.Error("Translation failed.")
            }
        }
    }

    // Setters for floating widgets
    fun setOcrScannerOpen(open: Boolean) { _ocrScannerOpen.value = open }
    fun setCalculatorOpen(open: Boolean) { _calculatorOpen.value = open }
    fun setTranslatorOpen(open: Boolean) { _translatorOpen.value = open }
    fun setNotesOpen(open: Boolean) { _notesOpen.value = open }
    fun updateStickyNote(text: String) { _stickyNoteContent.value = text }
}
