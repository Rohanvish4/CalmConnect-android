package com.calmconnect.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.calmconnect.data.BlockedUserEntity
import com.calmconnect.data.CalmConnectRepository
import com.calmconnect.data.HotlineEntity
import com.calmconnect.data.MessageEntity
import com.calmconnect.data.TipEntity
import com.calmconnect.data.UserEntity
import com.calmconnect.network.FcmTokenStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CalmConnectViewModel(
    application: Application,
    private val repository: CalmConnectRepository
) : AndroidViewModel(application) {

    private val networkManager = com.calmconnect.network.NetworkManager.getInstance(application)

    // ── Network Settings ──────────────────────────────────────────────────────
    private val _webSocketUrlInput = MutableStateFlow(networkManager.webSocketUrl)
    val webSocketUrlInput = _webSocketUrlInput.asStateFlow()

    private val _webSocketsEnabledInput = MutableStateFlow(networkManager.isWebSocketsEnabled)
    val webSocketsEnabledInput = _webSocketsEnabledInput.asStateFlow()

    private val _notificationsEnabledInput = MutableStateFlow(networkManager.areNotificationsEnabled)
    val notificationsEnabledInput = _notificationsEnabledInput.asStateFlow()

    private val _webSocketConnected = MutableStateFlow(networkManager.isConnectedToWebSocket)
    val webSocketConnected = _webSocketConnected.asStateFlow()

    // Firestore is always connected via google-services.json
    val firestoreConnected = MutableStateFlow(true).asStateFlow()

    // ── Auth ──────────────────────────────────────────────────────────────────
    val currentUserSession: StateFlow<UserEntity?> = repository.currentUserSession


    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val hotlinesJob  = viewModelScope.launch {
        repository.allHotlines
            .catch { exception ->
                Log.e("CalmConnectViewModel", "Hotlines flow error: ${exception.message}")
                // Emit empty list on error to prevent crash
                emit(emptyList())
            }
            .collect { hotlines ->
            _uiState.update { it.copy(hotlines = hotlines) }
        }

    }

    init {
        viewModelScope.launch {
            currentUserSession
                .map { it?.id }
                .distinctUntilChanged()
                .collect { uid ->
                    if (!uid.isNullOrBlank()) {
                        syncFcmToken()
                    }
                }
        }


    }

    fun updateWebSocketUrl(url: String) {
        _webSocketUrlInput.value = url
        networkManager.webSocketUrl = url.trim()
    }

    fun toggleWebSockets(enabled: Boolean) {
        _webSocketsEnabledInput.value = enabled
        networkManager.isWebSocketsEnabled = enabled
        if (enabled) networkManager.connect() else networkManager.disconnect()
        _webSocketConnected.value = networkManager.isConnectedToWebSocket
    }

    fun toggleNotifications(enabled: Boolean) {
        _notificationsEnabledInput.value = enabled
        networkManager.areNotificationsEnabled = enabled
    }

    fun updateNotificationPermissionState(isGranted: Boolean) {
        if (!isGranted) {
            _notificationsEnabledInput.value = false
            networkManager.areNotificationsEnabled = false
        }
    }

    fun setShowAddDialog(show: Boolean) {
        _uiState.update { it.copy(showAddDialog = show, error = null, successMessage = null) }
    }

    fun syncFcmToken() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            repository.syncFcmToken(
                context = app,
                cachedToken = FcmTokenStore.getToken(app)
            )
        }
    }

    // Add hotline (called when counselor submits form)
    fun onAddHotline(title: String, number: String, details: String,
                     region: String, category: String) {
        viewModelScope.launch {
            Log.d("CalmConnectViewModel", "onAddHotline start: title=${title}, number=${number}")
            _uiState.update { it.copy(isLoading = true, error = null) }

            val result = repository.addHotline(title, number, details, region, category)

            Log.d("CalmConnectViewModel", "onAddHotline result: success=${result.isSuccess}")

            result.onSuccess { hotline ->
                _uiState.update { it.copy(
                    isLoading = false,
                    showAddDialog = false,
                    successMessage = "Hotline added successfully!"
                ) }
                // Auto-dismiss success message after 3 seconds
                viewModelScope.launch {
                    delay(3000)
                    _uiState.update { it.copy(successMessage = null) }
                }
            }

            result.onFailure { exception ->
                _uiState.update { it.copy(
                    isLoading = false,
                    error = exception.message ?: "Failed to add hotline"
                ) }
            }
        }
    }

    // Delete hotline (soft-delete)
    fun onDeleteHotline(hotlineId: String) {
        viewModelScope.launch {
            val success = repository.deleteHotline(hotlineId)
            if (!success) {
                _uiState.update { it.copy(
                    error = "Only hotline creators and admins can delete"
                ) }
            }
        }
    }


    fun refreshWebSocketConnectionStatus() { _webSocketConnected.value = networkManager.isConnectedToWebSocket }
    fun forceReconnectWebSocket() { networkManager.connect(); _webSocketConnected.value = networkManager.isConnectedToWebSocket }

    fun triggerTestNotification() {
        com.calmconnect.network.AppNotificationHelper.showNotification(
            getApplication(),
            "CalmConnect Notification Test",
            "Push notifications are working. Firebase is connected and ready."
        )
    }


    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    // ── Search & Filter ───────────────────────────────────────────────────────
    private val _counsellorSearchQuery = MutableStateFlow("")
    val counsellorSearchQuery = _counsellorSearchQuery.asStateFlow()

    private val _counsellorSpecializationFilter = MutableStateFlow("All")
    val counsellorSpecializationFilter = _counsellorSpecializationFilter.asStateFlow()

    private val _tipCategoryFilter = MutableStateFlow("All")
    val tipCategoryFilter = _tipCategoryFilter.asStateFlow()

    // ── Blocked users ─────────────────────────────────────────────────────────
    val blockedUsers: StateFlow<List<BlockedUserEntity>> = repository.getBlockedUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── Counsellors ───────────────────────────────────────────────────────────
    val activeCounsellors: StateFlow<List<UserEntity>> = combine(
        repository.allActiveUsers, blockedUsers, _counsellorSearchQuery, _counsellorSpecializationFilter
    ) { users, blocked, query, spec ->
        val blockedIds = blocked.map { it.blockedUserId }.toSet()
        users.filter { u ->
            u.role == "COUNSELLOR" && u.isVerified && !blockedIds.contains(u.id) &&
            (spec == "All" || u.specialization.contains(spec, ignoreCase = true)) &&
            (query.isEmpty() || u.displayName.contains(query, true) || u.specialization.contains(query, true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePeers: StateFlow<List<UserEntity>> = combine(
        repository.allActiveUsers, blockedUsers
    ) { users, blocked ->
        val blockedIds = blocked.map { it.blockedUserId }.toSet()
        users.filter { it.role == "PEER" && !blockedIds.contains(it.id) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── Tips ──────────────────────────────────────────────────────────────────
    val filteredTips: StateFlow<List<TipEntity>> = combine(
        repository.allTips, _tipCategoryFilter
    ) { tips, filter ->
        if (filter == "All") tips else tips.filter { it.category.equals(filter, true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _tipSubmissionError = MutableStateFlow<String?>(null)
    val tipSubmissionError = _tipSubmissionError.asStateFlow()

    // ── Chat ──────────────────────────────────────────────────────────────────
    private val _activeChatRecipient = MutableStateFlow<UserEntity?>(null)
    val activeChatRecipient = _activeChatRecipient.asStateFlow()

    val activeChatMessages: StateFlow<List<MessageEntity>> = _activeChatRecipient
        .flatMapLatest { recipient ->
            if (recipient == null) flowOf(emptyList())
            else repository.getMessagesForUser(recipient.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _chatInputText = MutableStateFlow("")
    val chatInputText = _chatInputText.asStateFlow()

    // ── Filter helpers ────────────────────────────────────────────────────────
    fun setCounsellorSearchQuery(query: String) { _counsellorSearchQuery.value = query }
    fun setCounsellorSpecializationFilter(spec: String) { _counsellorSpecializationFilter.value = spec }
    fun setTipCategoryFilter(category: String) { _tipCategoryFilter.value = category }
    fun setChatInputText(text: String) { _chatInputText.value = text }
    fun clearAuthError() { _authError.value = null }
    fun clearTipSubmissionError() { _tipSubmissionError.value = null }

    // ── Auth Actions ──────────────────────────────────────────────────────────
    fun handleLogin(email: String, passwordSync: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.loginWithEmail(email, passwordSync)
            _isLoading.value = false
            if (result.isSuccess) { _authError.value = null; onSuccess() }
            else _authError.value = result.exceptionOrNull()?.message ?: "Login failed"
        }
    }

    fun handleSignUp(
        displayName: String, email: String, password: String = "",
        role: String, bio: String, specialization: String = "",
        qualifications: String = "", experience: String = "0 years", onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = repository.signUpNewUser(displayName, email, password, role, bio, specialization, qualifications, experience)
            _isLoading.value = false
            if (result.isSuccess) { _authError.value = null; onSuccess() }
            else _authError.value = result.exceptionOrNull()?.message ?: "Sign up failed"
        }
    }

    fun handleLogout(onLogoutComplete: () -> Unit) {
        repository.logout()
        _activeChatRecipient.value = null
        _chatInputText.value = ""
        onLogoutComplete()
    }

    fun handleDeleteAccount(onDeleteComplete: () -> Unit) {
        viewModelScope.launch {
            if (repository.deleteCurrentUserAccount()) {
                _activeChatRecipient.value = null
                _chatInputText.value = ""
                onDeleteComplete()
            }
        }
    }

    fun handleUpdateProfile(updatedUser: UserEntity) {
        viewModelScope.launch { repository.updateProfile(updatedUser) }
    }

    // ── Tip Actions ───────────────────────────────────────────────────────────
    fun handlePostTip(title: String, body: String, category: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = repository.insertNewTip(title, body, category)
            if (result.isSuccess) { _tipSubmissionError.value = null; onSuccess() }
            else _tipSubmissionError.value = result.exceptionOrNull()?.message ?: "Unable to post tip"
        }
    }

    fun handleToggleLikeTip(tipId: String) { viewModelScope.launch { repository.toggleLikeTip(tipId) } }
    fun handleDeleteTip(tipId: String) { viewModelScope.launch { repository.deleteTip(tipId) } }

    // ── Chat Actions ──────────────────────────────────────────────────────────
    fun setActiveChat(recipient: UserEntity?) {
        _activeChatRecipient.value = recipient
        _chatInputText.value = ""
    }

    fun handleSendChatMessage() {
        val recipient = _activeChatRecipient.value ?: return
        val text = _chatInputText.value.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            repository.sendMessage(recipient.id, text)
            _chatInputText.value = ""
        }
    }

    fun handleBlockAndMute(blockedUserId: String) {
        viewModelScope.launch {
            repository.blockUser(blockedUserId)
            if (_activeChatRecipient.value?.id == blockedUserId) _activeChatRecipient.value = null
        }
    }

    fun handleReportMessage(messageId: String) {
        viewModelScope.launch { repository.flagMessage(messageId) }
    }

    // ── Factory ───────────────────────────────────────────────────────────────
    class Factory(private val application: Application, private val repository: CalmConnectRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CalmConnectViewModel::class.java))
                return CalmConnectViewModel(application, repository) as T
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }

    data class UiState(
        val hotlines: List<HotlineEntity> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val showAddDialog: Boolean = false,
        val successMessage: String? = null
    )
}
