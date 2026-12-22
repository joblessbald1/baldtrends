package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ConnectionTestResult
import com.example.data.firebase.FirestoreRepository
import com.example.data.firebase.GeminiExplainerRepository
import com.example.data.firebase.MissingApiKeyException
import com.example.data.local.ApiKeyMeta
import com.example.data.local.CustomApiFormat
import com.example.data.local.CustomApiSource
import com.example.data.local.CustomApiStore
import com.example.data.local.LocalPrefs
import com.example.data.local.SecureKeyStore
import com.example.data.local.ThemePreferencesStore
import com.example.data.model.AiSourceRef
import com.example.data.model.AlertLogRecord
import com.example.data.model.CountryOption
import com.example.data.model.CrossPlatformTopicReport
import com.example.data.model.DailyBriefingData
import com.example.data.model.DataVerification
import com.example.data.model.FeedbackReportRecord
import com.example.data.model.NewsSection
import com.example.data.model.NewsStory
import com.example.data.model.PersonProfile
import com.example.data.model.PlatformFeed
import com.example.data.model.SavedItemRecord
import com.example.data.model.SearchHistoryRecord
import com.example.data.model.SortFilter
import com.example.data.model.SourceHealth
import com.example.data.model.TimeWindowFilter
import com.example.data.model.TrendCategory
import com.example.data.model.TrendItem
import com.example.data.model.UserPreferencesRecord
import com.example.data.notifications.NotificationHelper
import com.example.data.remote.CustomApiFetcher
import com.example.data.remote.LiveTranslator
import com.example.data.remote.LiveTrendsRepository
import com.example.data.remote.SearchSuggestionResult
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalizedMessages
import com.example.ui.i18n.extraStringsFor
import com.example.ui.i18n.messagesFor
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AppThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LoadState<out T> {
    data object Idle : LoadState<Nothing>
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object MissingApiKey : AiUiState
    data object RetrievingSources : AiUiState
    data class Streaming(val text: String, val sources: List<AiSourceRef>) : AiUiState
    data class Success(val text: String, val sources: List<AiSourceRef>, val query: String) : AiUiState
    data class Error(val message: String, val sources: List<AiSourceRef> = emptyList()) : AiUiState
}

data class HomeFeedData(
    val worldwideTrends: List<TrendItem> = emptyList(),
    val countryTrends: List<TrendItem> = emptyList(),
    val fastestGrowing: List<TrendItem> = emptyList(),
    val viralMemes: List<TrendItem> = emptyList(),
    val popularDiscussions: List<TrendItem> = emptyList(),
    val trendingPersonalities: List<NewsStory> = emptyList(),
    val latestNews: List<NewsStory> = emptyList(),
    val techHighlights: List<TrendItem> = emptyList(),
    val lastUpdatedMillis: Long = 0L
)

data class CountryCompareState(
    val platform: PlatformFeed = PlatformFeed.GOOGLE_SEARCH,
    val primaryCountry: CountryOption = CountryOption.byCode("US"),
    val compareCountry: CountryOption = CountryOption.byCode("IN"),
    val primaryTrends: List<TrendItem> = emptyList(),
    val compareTrends: List<TrendItem> = emptyList(),
    val sharedTopics: List<String> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

data class TrendDetailState(
    val item: TrendItem? = null,
    val relatedTrends: List<TrendItem> = emptyList(),
    val wikiContext: PersonProfile? = null,
    val loadingContext: Boolean = false
)

data class CrossPlatformPairState(
    val platformA: PlatformFeed = PlatformFeed.REDDIT,
    val platformB: PlatformFeed = PlatformFeed.X_TWITTER,
    val countryCode: String = "WW",
    val trendsA: List<TrendItem> = emptyList(),
    val trendsB: List<TrendItem> = emptyList(),
    val sharedTopics: List<String> = emptyList(),
    val earliestShared: TrendItem? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class BaldTrendsViewModel(
    private val context: Context,
    private val liveRepo: LiveTrendsRepository = LiveTrendsRepository(),
    private val geminiRepo: GeminiExplainerRepository = GeminiExplainerRepository(),
    private val prefsStore: ThemePreferencesStore = ThemePreferencesStore(context),
    private val keyStore: SecureKeyStore = SecureKeyStore(context),
    private val customApiStore: CustomApiStore = CustomApiStore(context),
    private val firestoreRepo: FirestoreRepository = FirestoreRepository(context)
) : ViewModel() {

    val localPrefs: StateFlow<LocalPrefs> = prefsStore.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LocalPrefs())

    val prefsLoaded: MutableStateFlow<Boolean> = MutableStateFlow(false)

    val sourceHealth: StateFlow<List<SourceHealth>> = liveRepo.sourceHealth

    val trendingSubreddits: List<String> = liveRepo.trendingSubreddits

    // Personal Gemini API Key state (Android Keystore AES-256-GCM encrypted)
    private val _apiKeyMeta = MutableStateFlow(keyStore.readMeta())
    val apiKeyMeta: StateFlow<ApiKeyMeta> = _apiKeyMeta.asStateFlow()

    private val _apiKeyTestState = MutableStateFlow<LoadState<ConnectionTestResult>>(LoadState.Idle)
    val apiKeyTestState: StateFlow<LoadState<ConnectionTestResult>> = _apiKeyTestState.asStateFlow()

    // User-added Custom APIs & RSS/JSON Feeds (encrypted locally on device)
    private val _customApis = MutableStateFlow(customApiStore.listSources())
    val customApis: StateFlow<List<CustomApiSource>> = _customApis.asStateFlow()

    private val _customFeedItems = MutableStateFlow<List<TrendItem>>(emptyList())
    val customFeedItems: StateFlow<List<TrendItem>> = _customFeedItems.asStateFlow()

    private val _customApiActionState = MutableStateFlow<LoadState<String>>(LoadState.Idle)
    val customApiActionState: StateFlow<LoadState<String>> = _customApiActionState.asStateFlow()

    private val _homeState = MutableStateFlow<LoadState<HomeFeedData>>(LoadState.Loading)
    val homeState: StateFlow<LoadState<HomeFeedData>> = _homeState.asStateFlow()

    // Dedicated Individual Platform Feed State
    private val _selectedPlatform = MutableStateFlow(PlatformFeed.GOOGLE_SEARCH)
    val selectedPlatform: StateFlow<PlatformFeed> = _selectedPlatform.asStateFlow()

    private val _platformCountry = MutableStateFlow("US")
    val platformCountry: StateFlow<String> = _platformCountry.asStateFlow()

    private val _platformSubcategory = MutableStateFlow("All")
    val platformSubcategory: StateFlow<String> = _platformSubcategory.asStateFlow()

    private val _platformSort = MutableStateFlow(SortFilter.LATEST)
    val platformSort: StateFlow<SortFilter> = _platformSort.asStateFlow()

    private val _platformTimeWindow = MutableStateFlow(TimeWindowFilter.DAYS_7)
    val platformTimeWindow: StateFlow<TimeWindowFilter> = _platformTimeWindow.asStateFlow()

    private val _platformSearchQuery = MutableStateFlow("")
    val platformSearchQuery: StateFlow<String> = _platformSearchQuery.asStateFlow()

    private val _selectedSubreddit = MutableStateFlow("popular")
    val selectedSubreddit: StateFlow<String> = _selectedSubreddit.asStateFlow()

    private var rawPlatformItems: List<TrendItem> = emptyList()

    private val _platformTrendsState = MutableStateFlow<LoadState<List<TrendItem>>>(LoadState.Idle)
    val platformTrendsState: StateFlow<LoadState<List<TrendItem>>> = _platformTrendsState.asStateFlow()

    // Trend Detail full page state
    private val _trendDetailState = MutableStateFlow(TrendDetailState())
    val trendDetailState: StateFlow<TrendDetailState> = _trendDetailState.asStateFlow()

    private val _compareState = MutableStateFlow(CountryCompareState())
    val compareState: StateFlow<CountryCompareState> = _compareState.asStateFlow()

    // Cross-Platform Compare State (e.g. Reddit vs X, TikTok vs YouTube, meme/person spread)
    private val _crossPairState = MutableStateFlow(CrossPlatformPairState())
    val crossPairState: StateFlow<CrossPlatformPairState> = _crossPairState.asStateFlow()

    private val _topicReportState = MutableStateFlow<LoadState<CrossPlatformTopicReport>>(LoadState.Idle)
    val topicReportState: StateFlow<LoadState<CrossPlatformTopicReport>> = _topicReportState.asStateFlow()

    private val _selectedNewsSection = MutableStateFlow(NewsSection.BREAKING)
    val selectedNewsSection: StateFlow<NewsSection> = _selectedNewsSection.asStateFlow()

    private val _newsState = MutableStateFlow<LoadState<List<NewsStory>>>(LoadState.Loading)
    val newsState: StateFlow<LoadState<List<NewsStory>>> = _newsState.asStateFlow()

    private val _personState = MutableStateFlow<LoadState<PersonProfile>>(LoadState.Idle)
    val personState: StateFlow<LoadState<PersonProfile>> = _personState.asStateFlow()

    private val _searchResults = MutableStateFlow<LoadState<Pair<List<TrendItem>, List<NewsStory>>>>(LoadState.Idle)
    val searchResults: StateFlow<LoadState<Pair<List<TrendItem>, List<NewsStory>>>> = _searchResults.asStateFlow()

    private val _searchSuggestions = MutableStateFlow(SearchSuggestionResult())
    val searchSuggestions: StateFlow<SearchSuggestionResult> = _searchSuggestions.asStateFlow()
    private var suggestJob: Job? = null

    private val _briefingState = MutableStateFlow<LoadState<DailyBriefingData>>(LoadState.Idle)
    val briefingState: StateFlow<LoadState<DailyBriefingData>> = _briefingState.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(
        if (keyStore.readMeta().hasKey) AiUiState.Idle else AiUiState.MissingApiKey
    )
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _savedItems = MutableStateFlow<List<SavedItemRecord>>(emptyList())
    val savedItems: StateFlow<List<SavedItemRecord>> = _savedItems.asStateFlow()

    private val _translatedSavedItems = MutableStateFlow<List<SavedItemRecord>>(emptyList())
    val translatedSavedItems: StateFlow<List<SavedItemRecord>> = _translatedSavedItems.asStateFlow()

    private val _cloudSearchHistory = MutableStateFlow<List<SearchHistoryRecord>>(emptyList())
    val cloudSearchHistory: StateFlow<List<SearchHistoryRecord>> = _cloudSearchHistory.asStateFlow()

    private val _alerts = MutableStateFlow<List<AlertLogRecord>>(emptyList())
    val alerts: StateFlow<List<AlertLogRecord>> = _alerts.asStateFlow()

    private val _adminFeedback = MutableStateFlow<List<FeedbackReportRecord>>(emptyList())
    val adminFeedback: StateFlow<List<FeedbackReportRecord>> = _adminFeedback.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var savedJob: Job? = null
    private var translateSavedJob: Job? = null
    private var retranslateActiveJob: Job? = null
    private var historyJob: Job? = null
    private var alertsJob: Job? = null
    private var adminFeedbackJob: Job? = null
    private var customApisJob: Job? = null
    private var platformJob: Job? = null
    private var detailJob: Job? = null
    private var homeJob: Job? = null
    private var newsJob: Job? = null
    private var compareJob: Job? = null
    private var crossPairJob: Job? = null
    private var topicReportJob: Job? = null
    private var briefingJob: Job? = null
    private var personJob: Job? = null
    private var searchJob: Job? = null
    private var customFeedJob: Job? = null

    init {
        viewModelScope.launch {
            prefsStore.prefsFlow.collect {
                if (!prefsLoaded.value) {
                    _platformCountry.value = it.selectedCountry
                    liveRepo.setLanguage(AppLanguage.fromCode(it.appLanguage))
                    prefsLoaded.value = true
                    refreshHomeFeed(it.selectedCountry)
                    loadNewsSection(NewsSection.BREAKING, it.selectedCountry)
                    refreshCountryCompare(primaryOverride = it.selectedCountry)
                }
            }
        }
        if (_customApis.value.any { it.enabled }) {
            refreshCustomFeeds()
        }
    }

    private fun activeLang(): AppLanguage = AppLanguage.fromCode(localPrefs.value.appLanguage)

    private fun msg(): LocalizedMessages = messagesFor(activeLang())

    private fun retranslateSavedItems(items: List<SavedItemRecord>, lang: AppLanguage) {
        translateSavedJob?.cancel()
        _translatedSavedItems.value = items
        if (items.isEmpty()) return
        translateSavedJob = viewModelScope.launch {
            try {
                _translatedSavedItems.value = LiveTranslator.translateSavedItems(items, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep raw items if translation fails
            }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun showAuthError(msg: String) {
        Log.w("Auth", msg)
        showToast(msg)
    }

    fun isCurrentUserAdmin(): Boolean = firestoreRepo.isCurrentUserAdmin()

    fun completeOnboarding() {
        viewModelScope.launch {
            prefsStore.setOnboardingCompleted(true)
        }
    }

    // --- Personal Gemini API Key Actions ---

    fun resetApiKeyTestState() {
        _apiKeyTestState.value = LoadState.Idle
    }

    fun testApiKey(rawKey: String? = null) {
        val candidate = rawKey?.trim().takeIf { !it.isNullOrBlank() } ?: keyStore.getApiKey().orEmpty()
        if (candidate.isBlank()) {
            _apiKeyTestState.value = LoadState.Error(msg().errEnterKeyFirst)
            return
        }
        viewModelScope.launch {
            _apiKeyTestState.value = LoadState.Loading
            val res = geminiRepo.testPersonalApiKey(candidate)
            if (res.success) {
                if (rawKey.isNullOrBlank() || candidate == keyStore.getApiKey()) {
                    keyStore.saveConnectionMeta("Connected", res.models.takeIf { it.isNotEmpty() })
                    if (res.models.isNotEmpty() && _apiKeyMeta.value.selectedModel !in res.models) {
                        keyStore.setSelectedModel(res.models.first())
                    }
                    _apiKeyMeta.value = keyStore.readMeta()
                }
                _apiKeyTestState.value = LoadState.Success(res)
            } else {
                if (rawKey.isNullOrBlank() || candidate == keyStore.getApiKey()) {
                    keyStore.saveConnectionMeta("Error: ${res.message.take(60)}")
                    _apiKeyMeta.value = keyStore.readMeta()
                }
                _apiKeyTestState.value = LoadState.Error(res.message)
            }
        }
    }

    fun saveApiKey(rawKey: String, onDone: (Boolean) -> Unit = {}) {
        val clean = rawKey.trim()
        if (clean.length < 12) {
            showToast(msg().toastInvalidKey)
            onDone(false)
            return
        }
        viewModelScope.launch {
            val saved = keyStore.saveApiKey(clean)
            if (!saved) {
                showToast(msg().toastEncryptFailed)
                onDone(false)
                return@launch
            }
            _apiKeyTestState.value = LoadState.Loading
            val test = geminiRepo.testPersonalApiKey(clean)
            if (test.success) {
                keyStore.saveConnectionMeta("Connected", test.models.takeIf { it.isNotEmpty() })
                if (test.models.isNotEmpty()) {
                    val currentSelected = keyStore.readMeta().selectedModel
                    if (currentSelected !in test.models) {
                        keyStore.setSelectedModel(test.models.first())
                    }
                }
                _apiKeyTestState.value = LoadState.Success(test)
                _aiState.value = AiUiState.Idle
                showToast(msg().toastKeyConnected)
            } else {
                keyStore.saveConnectionMeta("Saved (verification failed)")
                _apiKeyTestState.value = LoadState.Error(test.message)
                _aiState.value = AiUiState.Idle
                showToast(msg().toastKeySavedError)
            }
            _apiKeyMeta.value = keyStore.readMeta()
            onDone(true)
        }
    }

    fun removeApiKey() {
        keyStore.removeApiKey()
        _apiKeyMeta.value = keyStore.readMeta()
        _apiKeyTestState.value = LoadState.Idle
        _aiState.value = AiUiState.MissingApiKey
        showToast(msg().toastKeyRemoved)
    }

    fun selectGeminiModel(modelId: String) {
        keyStore.setSelectedModel(modelId)
        _apiKeyMeta.value = keyStore.readMeta()
        showToast(String.format(msg().toastModelSetFmt, modelId))
    }

    // --- Custom APIs & Extra Feeds Actions ---

    fun resetCustomApiActionState() {
        _customApiActionState.value = LoadState.Idle
    }

    fun addCustomApi(
        name: String,
        url: String,
        format: CustomApiFormat,
        headerName: String,
        headerPrefix: String,
        rawApiKey: String,
        onDone: (Boolean) -> Unit = {}
    ) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isBlank()) {
            _customApiActionState.value = LoadState.Error(msg().toastGiveName)
            onDone(false)
            return
        }
        val validationError = CustomApiFetcher.validatePublicHttpsUrl(cleanUrl)
        if (validationError != null) {
            _customApiActionState.value = LoadState.Error(validationError)
            onDone(false)
            return
        }
        viewModelScope.launch {
            _customApiActionState.value = LoadState.Loading
            val previewSource = CustomApiSource(
                id = "preview",
                name = cleanName,
                url = cleanUrl,
                format = format,
                authHeaderName = headerName.trim(),
                authHeaderPrefix = headerPrefix
            )
            val testResult = CustomApiFetcher.fetch(previewSource, rawApiKey.trim().takeIf { it.isNotEmpty() })
            if (!testResult.success) {
                _customApiActionState.value = LoadState.Error(testResult.message)
                onDone(false)
                return@launch
            }
            val saved = customApiStore.addSource(
                name = cleanName,
                url = cleanUrl,
                format = format,
                authHeaderName = headerName,
                authHeaderPrefix = headerPrefix,
                rawApiKey = rawApiKey
            )
            customApiStore.updateStatus(saved.id, testResult.message, testResult.items.size)
            _customApis.value = customApiStore.listSources()
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.upsertCustomApi(saved)
            }
            _customApiActionState.value = LoadState.Success("${saved.name} · ${testResult.message}")
            showToast(
                if (Firebase.auth.currentUser != null) msg().toastFeedAddedSynced
                else String.format(msg().toastFeedAddedFmt, saved.name)
            )
            refreshCustomFeeds()
            onDone(true)
        }
    }

    fun editCustomApi(
        id: String,
        name: String,
        url: String,
        format: CustomApiFormat,
        headerName: String,
        headerPrefix: String,
        newRawApiKey: String,
        clearExistingKey: Boolean,
        onDone: (Boolean) -> Unit = {}
    ) {
        val cleanName = name.trim()
        val cleanUrl = url.trim()
        if (cleanName.isBlank()) {
            _customApiActionState.value = LoadState.Error(msg().toastGiveName)
            onDone(false)
            return
        }
        val validationError = CustomApiFetcher.validatePublicHttpsUrl(cleanUrl)
        if (validationError != null) {
            _customApiActionState.value = LoadState.Error(validationError)
            onDone(false)
            return
        }
        viewModelScope.launch {
            _customApiActionState.value = LoadState.Loading
            val existing = _customApis.value.firstOrNull { it.id == id }
            if (existing == null) {
                _customApiActionState.value = LoadState.Error(msg().toastFeedNotFound)
                onDone(false)
                return@launch
            }
            val keyForTest = when {
                newRawApiKey.trim().isNotEmpty() -> newRawApiKey.trim()
                clearExistingKey -> null
                else -> customApiStore.getDecryptedKey(id)
            }
            val previewSource = existing.copy(
                name = cleanName,
                url = cleanUrl,
                format = format,
                authHeaderName = headerName.trim(),
                authHeaderPrefix = headerPrefix
            )
            val testResult = CustomApiFetcher.fetch(previewSource, keyForTest)
            if (!testResult.success) {
                _customApiActionState.value = LoadState.Error(testResult.message)
                onDone(false)
                return@launch
            }
            val updated = customApiStore.updateSource(
                id = id,
                name = cleanName,
                url = cleanUrl,
                format = format,
                authHeaderName = headerName,
                authHeaderPrefix = headerPrefix,
                newRawApiKey = newRawApiKey,
                clearExistingKey = clearExistingKey
            )
            if (updated != null) {
                customApiStore.updateStatus(updated.id, testResult.message, testResult.items.size)
                _customApis.value = customApiStore.listSources()
                if (Firebase.auth.currentUser != null) {
                    firestoreRepo.upsertCustomApi(updated)
                }
                _customApiActionState.value = LoadState.Success(String.format(msg().toastFeedUpdatedFmt, updated.name))
                showToast(
                    if (Firebase.auth.currentUser != null) msg().toastFeedUpdatedSynced
                    else String.format(msg().toastFeedUpdatedFmt, updated.name)
                )
                refreshCustomFeeds()
                onDone(true)
            } else {
                _customApiActionState.value = LoadState.Error(msg().toastSaveChangesFailed)
                onDone(false)
            }
        }
    }

    fun testCustomApi(id: String) {
        val src = _customApis.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            _customApiActionState.value = LoadState.Loading
            val key = customApiStore.getDecryptedKey(id)
            val res = CustomApiFetcher.fetch(src, key)
            customApiStore.updateStatus(id, res.message, res.items.size)
            _customApis.value = customApiStore.listSources()
            _customApiActionState.value = if (res.success) LoadState.Success("${src.name}: ${res.message}")
            else LoadState.Error("${src.name}: ${res.message}")
            if (res.success) refreshCustomFeeds()
        }
    }

    fun toggleCustomApi(id: String, enabled: Boolean) {
        customApiStore.setEnabled(id, enabled)
        _customApis.value = customApiStore.listSources()
        val updated = _customApis.value.firstOrNull { it.id == id }
        if (updated != null && Firebase.auth.currentUser != null) {
            viewModelScope.launch { firestoreRepo.upsertCustomApi(updated) }
        }
        refreshCustomFeeds()
    }

    fun removeCustomApi(id: String) {
        customApiStore.removeSource(id)
        _customApis.value = customApiStore.listSources()
        _customFeedItems.value = _customFeedItems.value.filterNot { it.id.startsWith("custom_${id}_") }
        if (Firebase.auth.currentUser != null) {
            viewModelScope.launch { firestoreRepo.deleteCustomApi(id) }
        }
        showToast(msg().toastFeedRemoved)
    }

    fun refreshCustomFeeds(languageOverride: AppLanguage? = null) {
        val enabledSources = customApiStore.listSources().filter { it.enabled }
        if (enabledSources.isEmpty()) {
            _customFeedItems.value = emptyList()
            return
        }
        val targetLang = languageOverride ?: activeLang()
        customFeedJob?.cancel()
        customFeedJob = viewModelScope.launch {
            val collected = mutableListOf<TrendItem>()
            coroutineScope {
                enabledSources.map { src ->
                    async {
                        val key = customApiStore.getDecryptedKey(src.id)
                        val res = CustomApiFetcher.fetch(src, key)
                        customApiStore.updateStatus(src.id, res.message, res.items.size)
                        res.items
                    }
                }.forEach { deferred ->
                    collected.addAll(deferred.await())
                }
            }
            _customApis.value = customApiStore.listSources()
            val sorted = collected.sortedByDescending { it.publishedAtMillis }
            _customFeedItems.value = try {
                LiveTranslator.translateTrends(sorted, targetLang)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                sorted
            }
        }
    }

    // --- Auth & Cloud Sync ---

    fun onUserAuthenticated(uid: String?) {
        savedJob?.cancel()
        historyJob?.cancel()
        alertsJob?.cancel()
        adminFeedbackJob?.cancel()
        customApisJob?.cancel()

        if (uid.isNullOrBlank()) {
            _savedItems.value = emptyList()
            _translatedSavedItems.value = emptyList()
            _cloudSearchHistory.value = emptyList()
            _alerts.value = emptyList()
            _adminFeedback.value = emptyList()
            _isAdmin.value = false
            return
        }

        viewModelScope.launch {
            val remotePrefs = firestoreRepo.loadPreferences(uid)
            if (remotePrefs != null) {
                val mode = enumValues<AppThemeMode>().firstOrNull { it.name == remotePrefs.themeMode }
                    ?: AppThemeMode.OLED_BLACK
                prefsStore.setThemeMode(mode)
                prefsStore.setSelectedCountry(remotePrefs.selectedCountry)
                prefsStore.setCompareCountry(remotePrefs.compareCountry)
                prefsStore.saveNotificationSettings(
                    briefingEnabled = remotePrefs.notifyBriefing,
                    briefingHour = remotePrefs.briefingHour,
                    briefingMinute = remotePrefs.briefingMinute,
                    quietStartHour = remotePrefs.quietStartHour,
                    quietEndHour = remotePrefs.quietEndHour,
                    notifyViral = remotePrefs.notifyViral,
                    notifyBreaking = remotePrefs.notifyBreaking,
                    notifyRegional = remotePrefs.notifyRegional,
                    notifyPersonalities = remotePrefs.notifyPersonalities,
                    notifySaved = remotePrefs.notifySaved,
                    frequency = remotePrefs.frequency
                )
            }
        }

        savedJob = viewModelScope.launch {
            firestoreRepo.observeSavedItems(uid)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    Log.e("BaldTrendsVM", "Saved items stream error", error)
                }
                .collect {
                    _savedItems.value = it
                    retranslateSavedItems(it, activeLang())
                }
        }

        historyJob = viewModelScope.launch {
            firestoreRepo.observeSearchHistory(uid)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    Log.e("BaldTrendsVM", "Search history stream error", error)
                }
                .collect { _cloudSearchHistory.value = it }
        }

        alertsJob = viewModelScope.launch {
            firestoreRepo.observeAlerts(uid)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    Log.e("BaldTrendsVM", "Alerts stream error", error)
                }
                .collect { _alerts.value = it }
        }

        var uploadedLocalApis = false
        customApisJob = viewModelScope.launch {
            firestoreRepo.observeCustomApis(uid)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    Log.e("BaldTrendsVM", "Custom APIs stream error", error)
                }
                .collect { cloudList ->
                    if (!uploadedLocalApis) {
                        uploadedLocalApis = true
                        val cloudIds = cloudList.map { it.id }.toSet()
                        val localOnly = customApiStore.listSources().filterNot { it.id in cloudIds }
                        val merged = customApiStore.mergeFromCloud(cloudList, keepLocalOnly = true)
                        _customApis.value = merged
                        if (localOnly.isNotEmpty()) {
                            localOnly.forEach { src -> firestoreRepo.upsertCustomApi(src) }
                        }
                    } else {
                        _customApis.value = customApiStore.mergeFromCloud(cloudList, keepLocalOnly = false)
                    }
                    refreshCustomFeeds()
                }
        }

        adminFeedbackJob = viewModelScope.launch {
            val admin = firestoreRepo.refreshAdminStatus(uid)
            _isAdmin.value = admin
            if (admin) {
                firestoreRepo.observeFeedbackReportsForAdmin(uid)
                    .catch { error ->
                        val fe = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fe == null && error is CancellationException) throw error
                        Log.e("BaldTrendsVM", "Admin feedback stream error", error)
                    }
                    .collect { _adminFeedback.value = it }
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
            syncPrefsToCloud(modeOverride = mode)
        }
    }

    private fun applyLanguageAndReload(language: AppLanguage, showConfirmation: Boolean) {
        liveRepo.setLanguage(language)
        homeJob?.cancel()
        newsJob?.cancel()
        compareJob?.cancel()
        platformJob?.cancel()
        crossPairJob?.cancel()
        topicReportJob?.cancel()
        briefingJob?.cancel()
        personJob?.cancel()
        searchJob?.cancel()
        retranslateActiveJob?.cancel()
        viewModelScope.launch {
            prefsStore.setAppLanguage(language.code)
            if (showConfirmation) {
                prefsStore.setLanguageSelected(true)
            }
            val country = localPrefs.value.selectedCountry
            refreshHomeFeed(country, forceRefresh = true, languageOverride = language)
            loadNewsSection(_selectedNewsSection.value, country, languageOverride = language)
            refreshCountryCompare(primaryOverride = country, languageOverride = language)
            if (_platformTrendsState.value is LoadState.Success) {
                loadPlatformFeed(forceRefresh = true, languageOverride = language)
            }
            if (_crossPairState.value.trendsA.isNotEmpty() || _crossPairState.value.trendsB.isNotEmpty()) {
                comparePlatformsPair(languageOverride = language)
            }
            if (_briefingState.value is LoadState.Success) {
                generateDailyBriefing(languageOverride = language)
            }
            retranslateSavedItems(_savedItems.value, language)
            retranslateActiveJob = launch {
                try {
                    val currentReport = _topicReportState.value
                    if (currentReport is LoadState.Success) {
                        _topicReportState.value = LoadState.Success(
                            LiveTranslator.translateCrossPlatformReport(currentReport.data, language)
                        )
                    }
                    val currentBriefing = _briefingState.value
                    if (currentBriefing is LoadState.Success) {
                        _briefingState.value = LoadState.Success(
                            LiveTranslator.translateBriefing(currentBriefing.data, language)
                        )
                    }
                    val currentPerson = _personState.value
                    if (currentPerson is LoadState.Success) {
                        _personState.value = LoadState.Success(
                            LiveTranslator.translatePerson(currentPerson.data, language)
                        )
                    }
                    val currentSearch = _searchResults.value
                    if (currentSearch is LoadState.Success) {
                        val (trends, news) = currentSearch.data
                        _searchResults.value = LoadState.Success(
                            LiveTranslator.translateTrends(trends, language) to
                                LiveTranslator.translateNews(news, language)
                        )
                    }
                    val detail = _trendDetailState.value
                    if (detail.item != null) {
                        val tItem = LiveTranslator.translateTrends(listOf(detail.item), language).firstOrNull() ?: detail.item
                        val tRel = LiveTranslator.translateTrends(detail.relatedTrends, language)
                        val tWiki = detail.wikiContext?.let { LiveTranslator.translatePerson(it, language) }
                        _trendDetailState.value = detail.copy(
                            item = tItem,
                            relatedTrends = tRel,
                            wikiContext = tWiki
                        )
                    }
                    val custom = _customFeedItems.value
                    if (custom.isNotEmpty()) {
                        _customFeedItems.value = LiveTranslator.translateTrends(custom, language)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Best-effort live re-translation of already-loaded secondary screens
                }
            }
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        applyLanguageAndReload(language, showConfirmation = true)
        showToast(String.format(messagesFor(language).languageSwitchedFmt, language.flag, language.nativeName))
    }

    fun previewAppLanguage(language: AppLanguage) {
        liveRepo.setLanguage(language)
        viewModelScope.launch {
            prefsStore.setAppLanguage(language.code)
        }
    }

    fun confirmOnboardingLanguage(language: AppLanguage) {
        applyLanguageAndReload(language, showConfirmation = true)
    }

    fun setSelectedCountry(code: String) {
        _platformCountry.value = code
        viewModelScope.launch {
            prefsStore.setSelectedCountry(code)
            syncPrefsToCloud(countryOverride = code)
            refreshHomeFeed(code)
            loadNewsSection(_selectedNewsSection.value, code)
            refreshCountryCompare(primaryOverride = code)
        }
    }

    fun setCompareCountry(code: String) {
        viewModelScope.launch {
            prefsStore.setCompareCountry(code)
            syncPrefsToCloud(compareOverride = code)
            refreshCountryCompare(compareOverride = code)
        }
    }

    fun setBriefingPlatforms(platforms: Set<String>) {
        viewModelScope.launch {
            prefsStore.setBriefingPlatforms(platforms)
        }
    }

    fun updateNotificationPrefs(
        briefingEnabled: Boolean,
        briefingHour: Int,
        briefingMinute: Int,
        quietStartHour: Int,
        quietEndHour: Int,
        notifyViral: Boolean,
        notifyBreaking: Boolean,
        notifyRegional: Boolean,
        notifyPersonalities: Boolean,
        notifySaved: Boolean,
        frequency: String
    ) {
        viewModelScope.launch {
            prefsStore.saveNotificationSettings(
                briefingEnabled, briefingHour, briefingMinute,
                quietStartHour, quietEndHour,
                notifyViral, notifyBreaking, notifyRegional,
                notifyPersonalities, notifySaved, frequency
            )
            NotificationHelper.scheduleDailyBriefing(context, briefingEnabled, briefingHour, briefingMinute)
            syncPrefsToCloud()
            showToast(if (briefingEnabled) msg().toastBriefingScheduled else msg().toastPrefsSaved)
        }
    }

    private suspend fun syncPrefsToCloud(
        modeOverride: AppThemeMode? = null,
        countryOverride: String? = null,
        compareOverride: String? = null
    ) {
        if (Firebase.auth.currentUser == null) return
        val p = localPrefs.value
        firestoreRepo.savePreferences(
            UserPreferencesRecord(
                themeMode = (modeOverride ?: p.themeMode).name,
                selectedCountry = countryOverride ?: p.selectedCountry,
                compareCountry = compareOverride ?: p.compareCountry,
                notifyViral = p.notifyViral,
                notifyBreaking = p.notifyBreaking,
                notifyRegional = p.notifyRegional,
                notifyPersonalities = p.notifyPersonalities,
                notifySaved = p.notifySaved,
                notifyBriefing = p.briefingEnabled,
                briefingHour = p.briefingHour,
                briefingMinute = p.briefingMinute,
                quietStartHour = p.quietStartHour,
                quietEndHour = p.quietEndHour,
                frequency = p.frequency
            )
        )
    }

    // --- Home Dashboard ---

    private fun newsToTrendItem(story: NewsStory, category: TrendCategory, platformLabel: String): TrendItem =
        TrendItem(
            id = "loc_${category.name}_${story.id}",
            title = story.title,
            subtitle = story.summary.ifBlank { story.source },
            source = story.source,
            platform = platformLabel,
            country = story.country,
            url = story.url,
            publishedAtMillis = story.publishedAtMillis,
            trafficHint = story.source,
            isEstimatedPopularity = false,
            category = category,
            verification = DataVerification.INFERRED_NEWS,
            imageUrl = story.imageUrl
        )

    fun refreshHomeFeed(
        countryCode: String = localPrefs.value.selectedCountry,
        forceRefresh: Boolean = false,
        languageOverride: AppLanguage? = null
    ) {
        val activeLang = languageOverride ?: AppLanguage.fromCode(localPrefs.value.appLanguage)
        if (forceRefresh && _customApis.value.any { it.enabled }) {
            refreshCustomFeeds(languageOverride = activeLang)
        }
        liveRepo.setLanguage(activeLang)
        homeJob?.cancel()
        homeJob = viewModelScope.launch {
            _homeState.value = LoadState.Loading
            try {
                val data = coroutineScope {
                    val countryGt = async { liveRepo.fetchGoogleTrends(countryCode, forceRefresh, activeLang) }
                    val usGt = async {
                        if (countryCode != "US" && countryCode != "WW") liveRepo.fetchGoogleTrends("US", forceRefresh, activeLang)
                        else emptyList()
                    }
                    val news = async { liveRepo.fetchCountryHeadlines(countryCode, forceRefresh, activeLang) }
                    val worldNews = async {
                        if (activeLang != AppLanguage.EN) liveRepo.fetchNewsSection(NewsSection.GLOBAL, countryCode, forceRefresh, activeLang)
                        else emptyList()
                    }
                    val hn = async { liveRepo.fetchHackerNewsTop(10, forceRefresh, activeLang) }
                    val reddit = async {
                        liveRepo.fetchRedditSubreddit(
                            "popular",
                            TrendCategory.REDDIT,
                            PlatformFeed.REDDIT,
                            "WW",
                            8,
                            updateHealthFlag = true,
                            forceRefresh = forceRefresh,
                            language = activeLang
                        )
                    }
                    val memes = async {
                        liveRepo.fetchPlatformFeed(PlatformFeed.MEMES, countryCode, forceRefresh = forceRefresh, language = activeLang)
                    }
                    val people = async { liveRepo.fetchNewsSection(NewsSection.PERSONALITIES, countryCode, forceRefresh, activeLang) }

                    val localTrends = countryGt.await()
                    val globalTrends = if (countryCode == "US" || countryCode == "WW") localTrends else usGt.await()
                    val hnTrends = hn.await()
                    val redditTrends = reddit.await()
                    val latestNews = news.await()
                    val worldHeadlines = worldNews.await()
                    val memeItems = memes.await()
                    val peopleNews = people.await()

                    val newsFallback = latestNews.map { newsToTrendItem(it, TrendCategory.WORLDWIDE, messagesFor(activeLang).liveBadge) }
                    val worldFallback = worldHeadlines.map { newsToTrendItem(it, TrendCategory.WORLDWIDE, messagesFor(activeLang).liveBadge) }
                    val effectiveGlobal = (globalTrends + hnTrends).ifEmpty { worldFallback.ifEmpty { newsFallback } }
                    val effectiveLocal = localTrends.ifEmpty { newsFallback }
                    val combined = (effectiveLocal + effectiveGlobal + hnTrends + redditTrends).distinctBy { it.title.lowercase() }
                    val fastest = combined.sortedByDescending {
                        it.trafficScore * 10L + (it.publishedAtMillis / 3_600_000L)
                    }.take(8)

                    HomeFeedData(
                        worldwideTrends = effectiveGlobal.take(12),
                        countryTrends = effectiveLocal.take(12),
                        fastestGrowing = fastest,
                        viralMemes = memeItems.take(6),
                        popularDiscussions = (redditTrends + hnTrends.take(4)).take(8),
                        trendingPersonalities = peopleNews.take(6),
                        latestNews = latestNews.take(10),
                        techHighlights = hnTrends.take(6),
                        lastUpdatedMillis = System.currentTimeMillis()
                    )
                }
                if (data.worldwideTrends.isEmpty() && data.countryTrends.isEmpty() && data.latestNews.isEmpty()) {
                    _homeState.value = LoadState.Error(messagesFor(activeLang).errReachLiveTrends)
                } else {
                    _homeState.value = LoadState.Success(data)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _homeState.value = LoadState.Error(e.localizedMessage ?: messagesFor(activeLang).errRefreshFailed)
            }
        }
    }

    // --- Dedicated Individual Platform Feeds ---

    fun openPlatformFeed(platform: PlatformFeed, countryCode: String? = null) {
        val targetCountry = countryCode ?: _platformCountry.value.ifBlank { localPrefs.value.selectedCountry }
        _selectedPlatform.value = platform
        _platformCountry.value = targetCountry
        _platformSubcategory.value = "All"
        _platformSearchQuery.value = ""
        if (platform == PlatformFeed.REDDIT && _selectedSubreddit.value.isBlank()) {
            _selectedSubreddit.value = "popular"
        }
        loadPlatformFeed(
            platform = platform,
            country = targetCountry,
            subcategory = "All",
            query = "",
            subreddit = if (platform == PlatformFeed.REDDIT) _selectedSubreddit.value else "",
            forceRefresh = false
        )
    }

    fun setPlatformCountry(code: String) {
        _platformCountry.value = code
        loadPlatformFeed(country = code)
    }

    fun setPlatformSubcategory(sub: String) {
        _platformSubcategory.value = sub
        loadPlatformFeed(subcategory = sub)
    }

    fun setPlatformSort(sort: SortFilter) {
        _platformSort.value = sort
        applyPlatformFilters()
    }

    fun setPlatformTimeWindow(window: TimeWindowFilter) {
        _platformTimeWindow.value = window
        applyPlatformFilters()
    }

    fun setPlatformSearch(query: String) {
        _platformSearchQuery.value = query
        loadPlatformFeed(query = query)
    }

    fun selectSubreddit(subreddit: String) {
        val clean = subreddit.removePrefix("r/").trim().ifEmpty { "popular" }
        _selectedSubreddit.value = clean
        _platformSubcategory.value = "All"
        loadPlatformFeed(platform = PlatformFeed.REDDIT, subreddit = clean, forceRefresh = false)
    }

    fun loadPlatformFeed(
        platform: PlatformFeed = _selectedPlatform.value,
        country: String = _platformCountry.value,
        subcategory: String = _platformSubcategory.value,
        query: String = _platformSearchQuery.value,
        subreddit: String = if (platform == PlatformFeed.REDDIT) _selectedSubreddit.value else "",
        forceRefresh: Boolean = false,
        languageOverride: AppLanguage? = null
    ) {
        val targetLang = languageOverride ?: activeLang()
        platformJob?.cancel()
        _selectedPlatform.value = platform
        platformJob = viewModelScope.launch {
            _platformTrendsState.value = LoadState.Loading
            try {
                val items = liveRepo.fetchPlatformFeed(
                    platform = platform,
                    countryCode = country,
                    subcategory = subcategory,
                    searchQuery = query,
                    customSubreddit = subreddit,
                    forceRefresh = forceRefresh,
                    language = targetLang
                )
                rawPlatformItems = items
                applyPlatformFilters()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _platformTrendsState.value = LoadState.Error(
                    e.localizedMessage ?: String.format(messagesFor(targetLang).errPlatformLoadFmt, platform.shortLabel)
                )
            }
        }
    }

    private fun applyPlatformFilters() {
        val sort = _platformSort.value
        val window = _platformTimeWindow.value
        val now = System.currentTimeMillis()
        val timeFiltered = rawPlatformItems.filter { item ->
            item.publishedAtMillis <= 0L || (now - item.publishedAtMillis) <= window.maxAgeMs
        }.ifEmpty { rawPlatformItems }

        val sorted = when (sort) {
            SortFilter.LATEST -> timeFiltered.sortedByDescending { it.publishedAtMillis }
            SortFilter.MOST_POPULAR -> timeFiltered.sortedByDescending { it.trafficScore * 10L + (it.publishedAtMillis / 3_600_000L) }
            SortFilter.FASTEST_GROWING -> timeFiltered.sortedByDescending {
                val ageHrs = ((now - it.publishedAtMillis).coerceAtLeast(3_600_000L)) / 3_600_000.0
                (it.trafficScore.coerceAtLeast(10)) / ageHrs
            }
        }
        if (sorted.isEmpty()) {
            _platformTrendsState.value = LoadState.Error(
                String.format(msg().errPlatformEmptyFmt, _selectedPlatform.value.label)
            )
        } else {
            _platformTrendsState.value = LoadState.Success(sorted)
        }
    }

    // --- Full Trend Detail Page ---

    fun openTrendDetail(item: TrendItem) {
        detailJob?.cancel()
        val pool = buildList {
            if (_platformTrendsState.value is LoadState.Success) {
                addAll((_platformTrendsState.value as LoadState.Success).data)
            }
            if (_homeState.value is LoadState.Success) {
                val h = (_homeState.value as LoadState.Success).data
                addAll(h.worldwideTrends)
                addAll(h.countryTrends)
                addAll(h.viralMemes)
                addAll(h.popularDiscussions)
            }
        }
        val words = item.title.lowercase().split(" ").filter { it.length > 3 }.toSet()
        val related = pool
            .filter { it.id != item.id }
            .sortedByDescending { candidate ->
                val samePlatform = if (candidate.platform == item.platform) 2 else 0
                val overlap = candidate.title.lowercase().split(" ").count { it.length > 3 && it in words }
                samePlatform + overlap * 3
            }
            .distinctBy { it.title.lowercase() }
            .take(5)

        _trendDetailState.value = TrendDetailState(
            item = item,
            relatedTrends = related,
            wikiContext = null,
            loadingContext = true
        )

        val targetLang = activeLang()
        detailJob = viewModelScope.launch {
            val lookupQuery = item.title.split(" - ", " | ", ":").firstOrNull()?.take(60)?.trim().orEmpty()
            val wiki = if (lookupQuery.length >= 3) {
                try {
                    liveRepo.lookupPerson(lookupQuery, item.country, targetLang)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            } else null
            _trendDetailState.value = _trendDetailState.value.copy(
                wikiContext = wiki,
                loadingContext = false
            )
        }
    }

    // --- World Explorer & Country/Platform Compare ---

    fun setComparePlatform(platform: PlatformFeed) {
        refreshCountryCompare(platformOverride = platform)
    }

    fun applyComparePreset(platform: PlatformFeed, primaryCode: String, compareCode: String) {
        viewModelScope.launch {
            prefsStore.setSelectedCountry(primaryCode)
            prefsStore.setCompareCountry(compareCode)
            refreshCountryCompare(
                platformOverride = platform,
                primaryOverride = primaryCode,
                compareOverride = compareCode
            )
        }
    }

    fun refreshCountryCompare(
        platformOverride: PlatformFeed? = null,
        primaryOverride: String? = null,
        compareOverride: String? = null,
        languageOverride: AppLanguage? = null
    ) {
        val platform = platformOverride ?: _compareState.value.platform
        val c1 = CountryOption.byCode(primaryOverride ?: localPrefs.value.selectedCountry)
        val c2 = CountryOption.byCode(compareOverride ?: localPrefs.value.compareCountry)
        val targetLang = languageOverride ?: activeLang()
        compareJob?.cancel()
        compareJob = viewModelScope.launch {
            _compareState.value = _compareState.value.copy(
                platform = platform,
                primaryCountry = c1,
                compareCountry = c2,
                loading = true,
                error = null
            )
            try {
                val (t1, t2) = coroutineScope {
                    val a = async { liveRepo.fetchPlatformFeed(platform, c1.code, language = targetLang) }
                    val b = async { liveRepo.fetchPlatformFeed(platform, c2.code, language = targetLang) }
                    a.await() to b.await()
                }
                val words1 = t1.flatMap { it.title.lowercase().split(" ") }.filter { it.length > 3 }.toSet()
                val shared = t2.filter { item ->
                    item.title.lowercase().split(" ").any { it.length > 3 && it in words1 }
                }.map { it.title }.distinct().take(6)

                _compareState.value = CountryCompareState(
                    platform = platform,
                    primaryCountry = c1,
                    compareCountry = c2,
                    primaryTrends = t1,
                    compareTrends = t2,
                    sharedTopics = shared,
                    loading = false,
                    error = if (t1.isEmpty() && t2.isEmpty()) String.format(messagesFor(targetLang).errPlatformEmptyFmt, platform.shortLabel) else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _compareState.value = _compareState.value.copy(
                    loading = false,
                    error = e.localizedMessage ?: messagesFor(targetLang).errCompareFailed
                )
            }
        }
    }

    // --- Cross-Platform Trend Comparison & Origin Tracking ---

    fun comparePlatformsPair(
        platformA: PlatformFeed = _crossPairState.value.platformA,
        platformB: PlatformFeed = _crossPairState.value.platformB,
        countryCode: String = _crossPairState.value.countryCode,
        languageOverride: AppLanguage? = null
    ) {
        val targetLang = languageOverride ?: activeLang()
        crossPairJob?.cancel()
        crossPairJob = viewModelScope.launch {
            _crossPairState.value = _crossPairState.value.copy(
                platformA = platformA,
                platformB = platformB,
                countryCode = countryCode,
                loading = true,
                error = null
            )
            try {
                val (listA, listB) = coroutineScope {
                    val a = async { liveRepo.fetchPlatformFeed(platformA, countryCode, language = targetLang) }
                    val b = async { liveRepo.fetchPlatformFeed(platformB, countryCode, language = targetLang) }
                    a.await() to b.await()
                }
                val wordsA = listA.flatMap { it.title.lowercase().split(" ") }.filter { it.length > 3 }.toSet()
                val matchingB = listB.filter { item ->
                    item.title.lowercase().split(" ").any { it.length > 3 && it in wordsA }
                }
                val matchingA = listA.filter { item ->
                    val bw = matchingB.flatMap { m -> m.title.lowercase().split(" ") }.filter { it.length > 3 }.toSet()
                    item.title.lowercase().split(" ").any { it.length > 3 && it in bw }
                }
                val shared = matchingB.map { it.title }.distinct().take(6)
                val earliest = (matchingA + matchingB).filter { it.publishedAtMillis > 0L }.minByOrNull { it.publishedAtMillis }

                _crossPairState.value = CrossPlatformPairState(
                    platformA = platformA,
                    platformB = platformB,
                    countryCode = countryCode,
                    trendsA = listA,
                    trendsB = listB,
                    sharedTopics = shared,
                    earliestShared = earliest,
                    loading = false,
                    error = if (listA.isEmpty() && listB.isEmpty()) String.format(messagesFor(targetLang).errCompareFeedsFmt, platformA.shortLabel, platformB.shortLabel) else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _crossPairState.value = _crossPairState.value.copy(
                    loading = false,
                    error = e.localizedMessage ?: messagesFor(targetLang).errCompareFailed
                )
            }
        }
    }

    fun checkTopicAcrossPlatforms(
        query: String,
        countryCode: String = _crossPairState.value.countryCode
    ) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val targetLang = activeLang()
        val targets = listOf(
            PlatformFeed.REDDIT,
            PlatformFeed.INSTAGRAM,
            PlatformFeed.TIKTOK,
            PlatformFeed.YOUTUBE,
            PlatformFeed.X_TWITTER,
            PlatformFeed.GOOGLE_SEARCH,
            PlatformFeed.TWITCH,
            PlatformFeed.SPOTIFY
        )
        topicReportJob?.cancel()
        topicReportJob = viewModelScope.launch {
            _topicReportState.value = LoadState.Loading
            recordSearch(clean, "CROSS_PLATFORM")
            try {
                val report = liveRepo.compareTopicAcrossPlatforms(clean, targets, countryCode, targetLang)
                _topicReportState.value = LoadState.Success(report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _topicReportState.value = LoadState.Error(e.localizedMessage ?: messagesFor(targetLang).errCrossSearchFailed)
            }
        }
    }

    // --- News & People ---

    fun loadNewsSection(
        section: NewsSection,
        countryCode: String = localPrefs.value.selectedCountry,
        languageOverride: AppLanguage? = null
    ) {
        val targetLang = languageOverride ?: activeLang()
        _selectedNewsSection.value = section
        newsJob?.cancel()
        newsJob = viewModelScope.launch {
            _newsState.value = LoadState.Loading
            try {
                val list = liveRepo.fetchNewsSection(section, countryCode, language = targetLang)
                if (list.isEmpty()) {
                    val secLabel = stringsFor(targetLang).newsSectionLabel(section.name)
                    _newsState.value = LoadState.Error(String.format(messagesFor(targetLang).errNoHeadlinesSectionFmt, secLabel))
                } else {
                    _newsState.value = LoadState.Success(list)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _newsState.value = LoadState.Error(e.localizedMessage ?: messagesFor(targetLang).errLoadNewsFailed)
            }
        }
    }

    fun searchPerson(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val targetLang = activeLang()
        personJob?.cancel()
        personJob = viewModelScope.launch {
            _personState.value = LoadState.Loading
            recordSearch(clean, "PERSON")
            try {
                val profile = liveRepo.lookupPerson(clean, localPrefs.value.selectedCountry, targetLang)
                if (profile != null) {
                    _personState.value = LoadState.Success(profile)
                } else {
                    _personState.value = LoadState.Error(String.format(messagesFor(targetLang).errNoWikiFmt, clean))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _personState.value = LoadState.Error(e.localizedMessage ?: messagesFor(targetLang).errLookupFailed)
            }
        }
    }

    fun updateSearchSuggestions(rawQuery: String, localPool: List<String>) {
        suggestJob?.cancel()
        val clean = rawQuery.trim()
        if (clean.length < 2) {
            _searchSuggestions.value = SearchSuggestionResult()
            return
        }
        val lower = clean.lowercase()
        val localMatches = localPool
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .mapNotNull { candidate ->
                val cl = candidate.lowercase()
                val score = when {
                    cl.startsWith(lower) -> 0
                    cl.contains(lower) -> 1
                    clean.length >= 4 -> {
                        val dist = levenshtein(lower, cl.take(lower.length + 2))
                        if (dist in 1..2) 2 + dist else null
                    }
                    else -> null
                }
                score?.let { candidate to it }
            }
            .sortedBy { it.second }
            .map { it.first }
            .take(4)

        val localFuzzyDidYouMean = localPool
            .firstOrNull { candidate ->
                val cl = candidate.trim().lowercase()
                clean.length >= 4 && !cl.equals(lower) && levenshtein(lower, cl) in 1..2
            }

        _searchSuggestions.value = SearchSuggestionResult(
            didYouMean = localFuzzyDidYouMean,
            suggestions = localMatches
        )

        val targetLang = activeLang()
        suggestJob = viewModelScope.launch {
            delay(220)
            try {
                val remote = liveRepo.fetchSearchSuggestions(clean, limit = 6, language = targetLang)
                val merged = (localMatches + remote.suggestions)
                    .distinctBy { it.lowercase() }
                    .take(7)
                _searchSuggestions.value = SearchSuggestionResult(
                    didYouMean = remote.didYouMean ?: localFuzzyDidYouMean,
                    suggestions = merged
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep instant local matches if network call fails
            }
        }
    }

    fun clearSearchSuggestions() {
        suggestJob?.cancel()
        _searchSuggestions.value = SearchSuggestionResult()
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }

    fun runUniversalSearch(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val targetLang = activeLang()
        suggestJob?.cancel()
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _searchResults.value = LoadState.Loading
            recordSearch(clean, "ALL")
            try {
                val results = liveRepo.universalSearch(clean, localPrefs.value.selectedCountry, targetLang)
                if (results.first.isEmpty() && results.second.isEmpty()) {
                    _searchResults.value = LoadState.Error(String.format(messagesFor(targetLang).errNoSearchResultsFmt, clean))
                } else {
                    _searchResults.value = LoadState.Success(results)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _searchResults.value = LoadState.Error(e.localizedMessage ?: messagesFor(targetLang).errSearchFailed)
            }
        }
    }

    private fun recordSearch(query: String, category: String) {
        viewModelScope.launch {
            prefsStore.addLocalSearch(query)
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.addSearchHistory(query, category)
            }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            prefsStore.clearLocalSearchHistory()
            _cloudSearchHistory.value.forEach {
                if (it.id.isNotBlank()) firestoreRepo.deleteSearchHistoryItem(it.id)
            }
        }
    }

    // --- Daily Briefing ---

    fun generateDailyBriefing(languageOverride: AppLanguage? = null) {
        val prefs = localPrefs.value
        val country = CountryOption.byCode(prefs.selectedCountry)
        val enabled = prefs.briefingPlatforms
        val targetLang = languageOverride ?: activeLang()
        briefingJob?.cancel()
        briefingJob = viewModelScope.launch {
            _briefingState.value = LoadState.Loading
            try {
                val data = coroutineScope {
                    val world = async { liveRepo.fetchGoogleTrends("US", language = targetLang) }
                    val local = async { liveRepo.fetchGoogleTrends(country.code, language = targetLang) }
                    val ig = async { if ("INSTAGRAM" in enabled) liveRepo.fetchPlatformFeed(PlatformFeed.INSTAGRAM, country.code, language = targetLang) else emptyList() }
                    val tt = async { if ("TIKTOK" in enabled) liveRepo.fetchPlatformFeed(PlatformFeed.TIKTOK, country.code, language = targetLang) else emptyList() }
                    val yt = async { if ("YOUTUBE" in enabled) liveRepo.fetchPlatformFeed(PlatformFeed.YOUTUBE, country.code, language = targetLang) else emptyList() }
                    val rd = async { if ("REDDIT" in enabled) liveRepo.fetchPlatformFeed(PlatformFeed.REDDIT, country.code, language = targetLang) else emptyList() }
                    val news = async { liveRepo.fetchCountryHeadlines(country.code, language = targetLang) }
                    val people = async { liveRepo.fetchNewsSection(NewsSection.PERSONALITIES, country.code, language = targetLang) }
                    val slang = async { liveRepo.fetchCategoryTrends(TrendCategory.SLANG, country.code, language = targetLang) }
                    val devs = async { liveRepo.fetchNewsSection(NewsSection.DEVELOPMENTS, country.code, language = targetLang) }
                    DailyBriefingData(
                        generatedAtMillis = System.currentTimeMillis(),
                        selectedCountry = country,
                        worldwideTop = world.await().take(5),
                        countryTop = local.await().take(5),
                        instagramTop = ig.await().take(4),
                        tiktokTop = tt.await().take(4),
                        youtubeTop = yt.await().take(4),
                        redditTop = rd.await().take(4),
                        importantNews = news.await().take(5),
                        viralPersonalities = people.await().take(4),
                        internetSlang = slang.await().take(4),
                        majorDevelopments = devs.await().take(4)
                    )
                }
                _briefingState.value = LoadState.Success(data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _briefingState.value = LoadState.Error(e.localizedMessage ?: messagesFor(targetLang).errBriefingFailed)
            }
        }
    }

    // --- Grounded Gemini AI Explainer (BYOK personal key) ---

    fun askGemini(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val apiKey = keyStore.getApiKey()
        if (apiKey.isNullOrBlank()) {
            _aiState.value = AiUiState.MissingApiKey
            return
        }
        val selectedModel = keyStore.readMeta().selectedModel
        viewModelScope.launch {
            _aiState.value = AiUiState.RetrievingSources
            var refs: List<AiSourceRef> = emptyList()
            try {
                refs = liveRepo.retrieveAiContext(clean, localPrefs.value.selectedCountry)
                var latest = ""
                val activeLang = AppLanguage.fromCode(localPrefs.value.appLanguage)
                geminiRepo.generateGroundedWithUserKey(clean, refs, apiKey, selectedModel, activeLang).collect { output ->
                    latest = output
                    _aiState.value = AiUiState.Streaming(output, refs)
                }
                _aiState.value = AiUiState.Success(latest, refs, clean)
            } catch (_: MissingApiKeyException) {
                _aiState.value = AiUiState.MissingApiKey
            } catch (e: TimeoutCancellationException) {
                Log.e("BaldTrendsVM", "Gemini timed out", e)
                _aiState.value = AiUiState.Error(msg().errGeminiTimeout, refs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("BaldTrendsVM", "Gemini failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: msg().errGeminiFailed, refs)
            }
        }
    }

    // --- Bookmarks & Persistence ---

    fun saveTrend(item: TrendItem) {
        if (Firebase.auth.currentUser == null) {
            showToast(msg().toastSignInToSave)
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.saveItem(
                itemType = if (item.category == TrendCategory.MEMES) "MEME" else "TREND",
                title = item.title,
                subtitle = item.subtitle,
                source = item.source,
                platform = item.platform,
                country = item.country,
                url = item.url,
                content = item.relatedHeadline.ifBlank { item.subtitle },
                dataFreshness = item.verification.badgeLabel,
                verifiedSource = item.verification == DataVerification.VERIFIED_DIRECT ||
                    item.verification == DataVerification.PUBLIC_OBSERVED
            )
            showToast(
                if (res.isSuccess) msg().toastSavedCloud
                else "${msg().toastSaveFailed}: ${res.exceptionOrNull()?.localizedMessage.orEmpty()}"
            )
        }
    }

    fun saveNews(story: NewsStory) {
        if (Firebase.auth.currentUser == null) {
            showToast(msg().toastSignInToSave)
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.saveItem(
                itemType = "NEWS",
                title = story.title,
                subtitle = story.summary,
                source = story.source,
                platform = story.section.label,
                country = story.country,
                url = story.url,
                content = "${story.classification.label}: ${story.summary}",
                dataFreshness = "Live RSS",
                verifiedSource = true
            )
            showToast(if (res.isSuccess) msg().toastStorySaved else msg().toastSaveFailed)
        }
    }

    fun savePerson(profile: PersonProfile) {
        if (Firebase.auth.currentUser == null) {
            showToast(msg().toastSignInToSave)
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.saveItem(
                itemType = "PERSON",
                title = profile.title,
                subtitle = profile.description,
                source = profile.sourceName,
                platform = "Wikipedia",
                country = "GLOBAL",
                url = profile.wikipediaUrl,
                content = profile.extract,
                dataFreshness = "Live Wiki Summary",
                verifiedSource = true
            )
            showToast(if (res.isSuccess) msg().toastProfileSaved else msg().toastSaveFailed)
        }
    }

    fun saveAiExplanation(query: String, explanation: String, sources: List<AiSourceRef>) {
        if (Firebase.auth.currentUser == null) {
            showToast(msg().toastSignInToSave)
            return
        }
        viewModelScope.launch {
            val sourceNames = sources.take(3).joinToString(", ") { it.source }.ifBlank { "No web match" }
            val res = firestoreRepo.saveItem(
                itemType = "EXPLANATION",
                title = query,
                subtitle = "Gemini explanation grounded in $sourceNames",
                source = "Gemini AI Explainer",
                platform = "BALDTRENDS AI",
                country = localPrefs.value.selectedCountry,
                url = sources.firstOrNull()?.url.orEmpty(),
                content = explanation,
                dataFreshness = "Grounded",
                verifiedSource = sources.isNotEmpty()
            )
            showToast(if (res.isSuccess) msg().toastExplanationSaved else msg().toastSaveFailed)
        }
    }

    fun deleteSaved(itemId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteSavedItem(itemId)
            if (res.isFailure) showToast(msg().toastRemoveFailed)
        }
    }

    fun checkRealBreakingAlertNow() {
        viewModelScope.launch {
            val country = localPrefs.value.selectedCountry
            val headlines = liveRepo.fetchCountryHeadlines(country, forceRefresh = true)
            val top = headlines.firstOrNull()
            if (top == null) {
                showToast(msg().toastNoHeadlinesNow)
                return@launch
            }
            val localizedCountry = extraStringsFor(activeLang()).countryName(country, CountryOption.byCode(country).name)
            val posted = NotificationHelper.postRealNotification(
                context = context,
                channelId = NotificationHelper.CHANNEL_BREAKING,
                notificationId = top.id.hashCode(),
                title = "${msg().liveBadge} ($localizedCountry): ${top.source}",
                body = top.title
            )
            if (Firebase.auth.currentUser != null) {
                firestoreRepo.logRealAlert(
                    notifType = "BREAKING",
                    title = top.title,
                    body = top.source,
                    source = top.source,
                    country = country,
                    url = top.url
                )
            }
            showToast(
                if (posted) msg().toastAlertSent
                else msg().toastAlertLogged
            )
        }
    }

    fun markAlertRead(notifId: String) {
        viewModelScope.launch {
            firestoreRepo.markAlertRead(notifId)
        }
    }

    fun submitFeedback(reportType: String, subject: String, message: String, onDone: (Boolean) -> Unit) {
        if (Firebase.auth.currentUser == null) {
            showToast(msg().toastSignInFeedback)
            onDone(false)
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.submitFeedback(reportType, subject, message, "1.0.0")
            showToast(
                if (res.isSuccess) msg().toastFeedbackSent
                else "${msg().toastFeedbackFailed}: ${res.exceptionOrNull()?.localizedMessage.orEmpty()}"
            )
            onDone(res.isSuccess)
        }
    }

    fun updateFeedbackStatus(reportId: String, status: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateFeedbackStatus(reportId, status)
            showToast(if (res.isSuccess) String.format(msg().toastMarkedFmt, status) else msg().toastUpdateDenied)
        }
    }
}
