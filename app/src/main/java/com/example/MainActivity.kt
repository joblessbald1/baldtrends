package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.configureAppCheck
import com.example.data.model.CountryOption
import com.example.data.model.PlatformFeed
import com.example.data.model.TrendItem
import com.example.data.notifications.NotificationHelper
import com.example.ui.BaldTrendsViewModel
import com.example.ui.LoadState
import com.example.ui.screens.AboutSettingsScreen
import com.example.ui.screens.AiExplainerScreen
import com.example.ui.screens.ApiKeyConfigScreen
import com.example.ui.screens.CrossPlatformCompareScreen
import com.example.ui.screens.CustomApisScreen
import com.example.ui.screens.DailyBriefingScreen
import com.example.ui.screens.DeveloperDashboardScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingApiKeyScreen
import com.example.ui.screens.OnboardingLanguageScreen
import com.example.ui.screens.PlatformFeedScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.TrendDetailScreen
import com.example.ui.screens.WhatsHappeningScreen
import com.example.ui.screens.WhoIsThisScreen
import com.example.ui.screens.WorldExplorerScreen
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalExtraStrings
import com.example.ui.i18n.LocalMessages
import com.example.ui.i18n.extraStringsFor
import com.example.ui.i18n.messagesFor
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.BaldTrendsTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppRoute {
    HOME,
    DISCOVER,
    WORLD,
    NEWS,
    SAVED,
    SEARCH,
    WHO_IS_THIS,
    AI_EXPLAINER,
    BRIEFING,
    NOTIFICATIONS,
    SETTINGS,
    DEV_DASHBOARD,
    ONBOARDING_LANGUAGE,
    ONBOARDING_API_KEY,
    API_KEY_CONFIG,
    CUSTOM_APIS,
    PLATFORM_FEED,
    TREND_DETAIL,
    CROSS_COMPARE
}

private data class NavTab(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PRIMARY_TABS = listOf(
    NavTab(AppRoute.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(AppRoute.DISCOVER, "Platforms", Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavTab(AppRoute.WORLD, "World", Icons.Rounded.Public, Icons.Outlined.Public),
    NavTab(AppRoute.NEWS, "News", Icons.Rounded.Newspaper, Icons.Outlined.Newspaper),
    NavTab(AppRoute.SAVED, "Saved", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder)
)

private fun tabLabel(route: AppRoute, strings: AppStrings): String = when (route) {
    AppRoute.HOME -> strings.navHome
    AppRoute.DISCOVER -> strings.navPlatforms
    AppRoute.WORLD -> strings.navWorld
    AppRoute.NEWS -> strings.navNews
    AppRoute.SAVED -> strings.navSaved
    else -> route.name
}

private val TOP_LEVEL_ROUTES = PRIMARY_TABS.map { it.route }.toSet()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any UI or ViewModel creation.
        configureAppCheck(this, intent)
        NotificationHelper.createChannels(this)
        enableEdgeToEdge()

        setContent {
            val appContext = applicationContext
            val vm: BaldTrendsViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { BaldTrendsViewModel(appContext) }
                }
            )
            BaldTrendsApp(vm)
        }
    }
}

@Composable
fun BaldTrendsApp(viewModel: BaldTrendsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()
    val apiKeyMeta by viewModel.apiKeyMeta.collectAsStateWithLifecycle()
    val apiKeyTestState by viewModel.apiKeyTestState.collectAsStateWithLifecycle()
    val customApis by viewModel.customApis.collectAsStateWithLifecycle()
    val customFeedItems by viewModel.customFeedItems.collectAsStateWithLifecycle()
    val customApiActionState by viewModel.customApiActionState.collectAsStateWithLifecycle()

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val selectedPlatform by viewModel.selectedPlatform.collectAsStateWithLifecycle()
    val platformCountry by viewModel.platformCountry.collectAsStateWithLifecycle()
    val platformSubcategory by viewModel.platformSubcategory.collectAsStateWithLifecycle()
    val platformSort by viewModel.platformSort.collectAsStateWithLifecycle()
    val platformTimeWindow by viewModel.platformTimeWindow.collectAsStateWithLifecycle()
    val platformSearchQuery by viewModel.platformSearchQuery.collectAsStateWithLifecycle()
    val selectedSubreddit by viewModel.selectedSubreddit.collectAsStateWithLifecycle()
    val platformTrendsState by viewModel.platformTrendsState.collectAsStateWithLifecycle()
    val trendDetailState by viewModel.trendDetailState.collectAsStateWithLifecycle()

    val compareState by viewModel.compareState.collectAsStateWithLifecycle()
    val crossPairState by viewModel.crossPairState.collectAsStateWithLifecycle()
    val topicReportState by viewModel.topicReportState.collectAsStateWithLifecycle()
    val selectedNewsSection by viewModel.selectedNewsSection.collectAsStateWithLifecycle()
    val newsState by viewModel.newsState.collectAsStateWithLifecycle()
    val personState by viewModel.personState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchResults.collectAsStateWithLifecycle()
    val liveSearchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val briefingState by viewModel.briefingState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedItems.collectAsStateWithLifecycle()
    val translatedSavedItems by viewModel.translatedSavedItems.collectAsStateWithLifecycle()
    val cloudSearchHistory by viewModel.cloudSearchHistory.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val adminFeedback by viewModel.adminFeedback.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val sourceHealth by viewModel.sourceHealth.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var aiInitialPrompt by remember { mutableStateOf<String?>(null) }
    var onboardingIsReplay by remember { mutableStateOf(false) }
    var didCheckFirstLaunch by remember { mutableStateOf(false) }
    val backStack = remember { mutableStateListOf(AppRoute.HOME) }
    val currentRoute = backStack.lastOrNull() ?: AppRoute.HOME

    fun navigateTo(route: AppRoute) {
        if (route in TOP_LEVEL_ROUTES) {
            backStack.clear()
            backStack.add(route)
        } else if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            backStack.clear()
            backStack.add(AppRoute.HOME)
        }
    }

    fun openAiExplainer(prompt: String?) {
        aiInitialPrompt = prompt
        navigateTo(AppRoute.AI_EXPLAINER)
    }

    fun openPlatform(platform: PlatformFeed) {
        viewModel.openPlatformFeed(platform)
        navigateTo(AppRoute.PLATFORM_FEED)
    }

    fun openTrendDetail(item: TrendItem) {
        viewModel.openTrendDetail(item)
        navigateTo(AppRoute.TREND_DETAIL)
    }

    LaunchedEffect(prefsLoaded) {
        if (prefsLoaded && !didCheckFirstLaunch) {
            didCheckFirstLaunch = true
            if (!localPrefs.onboardingCompleted) {
                onboardingIsReplay = false
                if (!localPrefs.languageSelected) {
                    navigateTo(AppRoute.ONBOARDING_LANGUAGE)
                } else {
                    navigateTo(AppRoute.ONBOARDING_API_KEY)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            viewModel.onUserAuthenticated(auth.currentUser?.uid)
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {}
        )
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val selectedCountry = remember(localPrefs.selectedCountry) {
        CountryOption.byCode(localPrefs.selectedCountry)
    }
    val combinedSearchHistory = remember(cloudSearchHistory, localPrefs.localSearchHistory) {
        (cloudSearchHistory.map { it.query } + localPrefs.localSearchHistory).distinct().take(12)
    }
    val suggestedTopics = remember(homeState) {
        if (homeState is LoadState.Success) {
            (homeState as LoadState.Success).data.worldwideTrends.map { it.title }.take(8)
        } else emptyList()
    }
    val localSuggestionPool = remember(combinedSearchHistory, suggestedTopics) {
        (combinedSearchHistory +
            suggestedTopics +
            PlatformFeed.entries.map { it.shortLabel } +
            listOf(
                "YouTube", "Reddit", "TikTok", "Instagram", "GitHub", "Twitch",
                "Spotify", "Google Trends", "MrBeast", "OpenAI", "Taylor Swift",
                "Minecraft", "Bitcoin", "AI news", "Trending memes"
            )
            ).distinct()
    }
    val unreadCount = remember(alerts) { alerts.count { !it.readFlag } }
    val savedTitles = remember(savedItems, translatedSavedItems) {
        (savedItems.map { it.title.lowercase() } + translatedSavedItems.map { it.title.lowercase() }).toSet()
    }

    val activeLanguage = remember(localPrefs.appLanguage) {
        AppLanguage.fromCode(localPrefs.appLanguage)
    }
    val appStrings = remember(activeLanguage) { stringsFor(activeLanguage) }
    val extraStrings = remember(activeLanguage) { extraStringsFor(activeLanguage) }
    val localizedMessages = remember(activeLanguage) { messagesFor(activeLanguage) }
    val layoutDirection = if (activeLanguage == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    BaldTrendsTheme(themeMode = localPrefs.themeMode) {
        CompositionLocalProvider(
            LocalAppStrings provides appStrings,
            LocalExtraStrings provides extraStrings,
            LocalMessages provides localizedMessages,
            LocalLayoutDirection provides layoutDirection
        ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                val showChrome = currentRoute in TOP_LEVEL_ROUTES

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (showChrome && currentRoute != AppRoute.SAVED) {
                            FloatingActionButton(
                                onClick = { openAiExplainer(null) },
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.testTag("ai_fab_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = extraStrings.aiTitle)
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail && showChrome) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 0.dp
                            ) {
                                PRIMARY_TABS.forEach { tab ->
                                    val active = currentRoute == tab.route
                                    val localizedLabel = tabLabel(tab.route, appStrings)
                                    NavigationBarItem(
                                        selected = active,
                                        onClick = { navigateTo(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = localizedLabel
                                            )
                                        },
                                        label = { Text(localizedLabel, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${tab.route.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail && showChrome) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Spacer(Modifier.weight(1f))
                                PRIMARY_TABS.forEach { tab ->
                                    val active = currentRoute == tab.route
                                    val localizedLabel = tabLabel(tab.route, appStrings)
                                    NavigationRailItem(
                                        selected = active,
                                        onClick = { navigateTo(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = localizedLabel
                                            )
                                        },
                                        label = { Text(localizedLabel) }
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        AnimatedContent(
                            targetState = currentRoute,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            transitionSpec = {
                                fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(110))
                            },
                            label = "route_transition"
                        ) { activeRoute ->
                            when (activeRoute) {
                                AppRoute.HOME -> HomeScreen(
                                    homeState = homeState,
                                    customFeedItems = customFeedItems,
                                    selectedCountry = selectedCountry,
                                    savedItems = savedItems,
                                    unreadAlertCount = unreadCount,
                                    onRefresh = { viewModel.refreshHomeFeed(forceRefresh = true) },
                                    onOpenSearch = { navigateTo(AppRoute.SEARCH) },
                                    onOpenWhoIsThis = { navigateTo(AppRoute.WHO_IS_THIS) },
                                    onOpenAiExplainer = { openAiExplainer(it) },
                                    onOpenBriefing = { navigateTo(AppRoute.BRIEFING) },
                                    onOpenNotifications = { navigateTo(AppRoute.NOTIFICATIONS) },
                                    onOpenSettings = { navigateTo(AppRoute.SETTINGS) },
                                    onOpenPlatform = { openPlatform(it) },
                                    onOpenPlatformsHub = { navigateTo(AppRoute.DISCOVER) },
                                    onOpenCrossCompare = { navigateTo(AppRoute.CROSS_COMPARE) },
                                    onOpenCustomApis = {
                                        viewModel.resetCustomApiActionState()
                                        navigateTo(AppRoute.CUSTOM_APIS)
                                    },
                                    onOpenNews = { navigateTo(AppRoute.NEWS) },
                                    onOpenWorld = { navigateTo(AppRoute.WORLD) },
                                    onSelectTrend = { openTrendDetail(it) },
                                    onSaveTrend = { viewModel.saveTrend(it) },
                                    onSaveNews = { viewModel.saveNews(it) }
                                )

                                AppRoute.DISCOVER -> DiscoverScreen(
                                    selectedCountry = selectedCountry,
                                    onOpenPlatform = { openPlatform(it) },
                                    onOpenCrossCompare = { navigateTo(AppRoute.CROSS_COMPARE) },
                                    onOpenCustomApis = {
                                        viewModel.resetCustomApiActionState()
                                        navigateTo(AppRoute.CUSTOM_APIS)
                                    }
                                )

                                AppRoute.CROSS_COMPARE -> CrossPlatformCompareScreen(
                                    pairState = crossPairState,
                                    topicReportState = topicReportState,
                                    onComparePair = { a, b, country -> viewModel.comparePlatformsPair(a, b, country) },
                                    onCheckTopic = { q, country -> viewModel.checkTopicAcrossPlatforms(q, country) },
                                    onSelectTrend = { openTrendDetail(it) },
                                    onSaveTrend = { viewModel.saveTrend(it) },
                                    onExplain = { openAiExplainer(it) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.PLATFORM_FEED -> PlatformFeedScreen(
                                    platform = selectedPlatform,
                                    countryCode = platformCountry,
                                    subcategory = platformSubcategory,
                                    sortFilter = platformSort,
                                    timeWindow = platformTimeWindow,
                                    searchQuery = platformSearchQuery,
                                    selectedSubreddit = selectedSubreddit,
                                    trendingSubreddits = viewModel.trendingSubreddits,
                                    trendsState = platformTrendsState,
                                    savedItems = savedItems,
                                    onSwitchPlatform = { viewModel.openPlatformFeed(it) },
                                    onSelectCountry = { viewModel.setPlatformCountry(it) },
                                    onSelectSubcategory = { viewModel.setPlatformSubcategory(it) },
                                    onSelectSort = { viewModel.setPlatformSort(it) },
                                    onSelectTimeWindow = { viewModel.setPlatformTimeWindow(it) },
                                    onSearch = { viewModel.setPlatformSearch(it) },
                                    onSelectSubreddit = { viewModel.selectSubreddit(it) },
                                    onRefresh = { viewModel.loadPlatformFeed(forceRefresh = true) },
                                    onSelectTrend = { openTrendDetail(it) },
                                    onSaveTrend = { viewModel.saveTrend(it) },
                                    onExplain = { openAiExplainer(it) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.TREND_DETAIL -> TrendDetailScreen(
                                    state = trendDetailState,
                                    isSaved = trendDetailState.item?.title?.lowercase() in savedTitles,
                                    onSelectRelated = { viewModel.openTrendDetail(it) },
                                    onSave = { viewModel.saveTrend(it) },
                                    onExplain = { openAiExplainer(it) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.WORLD -> WorldExplorerScreen(
                                    compareState = compareState,
                                    onSelectPlatform = { viewModel.setComparePlatform(it) },
                                    onApplyPreset = { pf, c1, c2 -> viewModel.applyComparePreset(pf, c1, c2) },
                                    onSelectPrimaryCountry = { viewModel.setSelectedCountry(it) },
                                    onSelectCompareCountry = { viewModel.setCompareCountry(it) },
                                    onRefresh = { viewModel.refreshCountryCompare() },
                                    onSelectTrend = { openTrendDetail(it) },
                                    onSaveTrend = { viewModel.saveTrend(it) },
                                    onExplain = { openAiExplainer(it) }
                                )

                                AppRoute.NEWS -> WhatsHappeningScreen(
                                    selectedSection = selectedNewsSection,
                                    newsState = newsState,
                                    onSelectSection = { viewModel.loadNewsSection(it) },
                                    onRefresh = { viewModel.loadNewsSection(selectedNewsSection) },
                                    onSaveNews = { viewModel.saveNews(it) },
                                    onExplain = { openAiExplainer(it) }
                                )

                                AppRoute.SAVED -> SavedScreen(
                                    isSignedIn = currentUser != null,
                                    savedItems = translatedSavedItems,
                                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                                    onAuthError = { msg -> viewModel.showAuthError(msg) },
                                    onDeleteItem = { viewModel.deleteSaved(it) },
                                    onExplain = { openAiExplainer("${localizedMessages.askExplainSaved}$it") }
                                )

                                AppRoute.SEARCH -> SearchScreen(
                                    searchState = searchState,
                                    history = combinedSearchHistory,
                                    suggestions = suggestedTopics,
                                    liveSuggestions = liveSearchSuggestions,
                                    onQueryChanged = { viewModel.updateSearchSuggestions(it, localSuggestionPool) },
                                    onClearSuggestions = { viewModel.clearSearchSuggestions() },
                                    onSearch = { viewModel.runUniversalSearch(it) },
                                    onClearHistory = { viewModel.clearSearchHistory() },
                                    onSelectTrend = { openTrendDetail(it) },
                                    onSaveTrend = { viewModel.saveTrend(it) },
                                    onSaveNews = { viewModel.saveNews(it) },
                                    onExplain = { openAiExplainer(it) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.WHO_IS_THIS -> WhoIsThisScreen(
                                    personState = personState,
                                    onSearch = { viewModel.searchPerson(it) },
                                    onSavePerson = { viewModel.savePerson(it) },
                                    onSaveNews = { viewModel.saveNews(it) },
                                    onExplain = { openAiExplainer(it) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.AI_EXPLAINER -> AiExplainerScreen(
                                    initialPrompt = aiInitialPrompt,
                                    aiState = aiState,
                                    hasApiKey = apiKeyMeta.hasKey,
                                    activeModel = apiKeyMeta.selectedModel,
                                    onAskGemini = { viewModel.askGemini(it) },
                                    onSaveExplanation = { q, text, refs -> viewModel.saveAiExplanation(q, text, refs) },
                                    onOpenApiKeySetup = {
                                        viewModel.resetApiKeyTestState()
                                        navigateTo(AppRoute.API_KEY_CONFIG)
                                    },
                                    onOpenTutorial = {
                                        onboardingIsReplay = true
                                        navigateTo(AppRoute.ONBOARDING_API_KEY)
                                    },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.ONBOARDING_LANGUAGE -> OnboardingLanguageScreen(
                                    initialLanguage = activeLanguage,
                                    onSelectPreview = { viewModel.previewAppLanguage(it) },
                                    onConfirmLanguage = { lang ->
                                        viewModel.confirmOnboardingLanguage(lang)
                                        backStack.remove(AppRoute.ONBOARDING_LANGUAGE)
                                        if (onboardingIsReplay) {
                                            navigateBack()
                                        } else {
                                            navigateTo(AppRoute.ONBOARDING_API_KEY)
                                        }
                                    }
                                )

                                AppRoute.ONBOARDING_API_KEY -> OnboardingApiKeyScreen(
                                    isReplay = onboardingIsReplay,
                                    onChangeLanguage = {
                                        navigateTo(AppRoute.ONBOARDING_LANGUAGE)
                                    },
                                    onSkip = {
                                        viewModel.completeOnboarding()
                                        if (onboardingIsReplay) navigateBack() else navigateTo(AppRoute.HOME)
                                    },
                                    onGoToKeySetup = {
                                        viewModel.completeOnboarding()
                                        viewModel.resetApiKeyTestState()
                                        backStack.clear()
                                        backStack.add(AppRoute.HOME)
                                        backStack.add(AppRoute.API_KEY_CONFIG)
                                    }
                                )

                                AppRoute.API_KEY_CONFIG -> ApiKeyConfigScreen(
                                    meta = apiKeyMeta,
                                    testState = apiKeyTestState,
                                    onTestKey = { viewModel.testApiKey(it) },
                                    onSaveKey = { key, done -> viewModel.saveApiKey(key, done) },
                                    onRemoveKey = { viewModel.removeApiKey() },
                                    onSelectModel = { viewModel.selectGeminiModel(it) },
                                    onOpenTutorial = {
                                        onboardingIsReplay = true
                                        navigateTo(AppRoute.ONBOARDING_API_KEY)
                                    },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.CUSTOM_APIS -> CustomApisScreen(
                                    sources = customApis,
                                    customFeedItems = customFeedItems,
                                    actionState = customApiActionState,
                                    savedTitles = savedTitles,
                                    isSignedIn = currentUser != null,
                                    userEmail = currentUser?.email,
                                    onAddSource = { n, u, f, h, p, k, done ->
                                        viewModel.addCustomApi(n, u, f, h, p, k, done)
                                    },
                                    onEditSource = { id, n, u, f, h, p, k, clear, done ->
                                        viewModel.editCustomApi(id, n, u, f, h, p, k, clear, done)
                                    },
                                    onTestSource = { viewModel.testCustomApi(it) },
                                    onToggleSource = { id, en -> viewModel.toggleCustomApi(id, en) },
                                    onRemoveSource = { viewModel.removeCustomApi(it) },
                                    onRefreshFeeds = { viewModel.refreshCustomFeeds() },
                                    onSelectTrend = { openTrendDetail(it) },
                                    onSaveTrend = { viewModel.saveTrend(it) },
                                    onExplain = { openAiExplainer(it) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.BRIEFING -> DailyBriefingScreen(
                                    briefingState = briefingState,
                                    prefs = localPrefs,
                                    onGenerate = { viewModel.generateDailyBriefing() },
                                    onUpdateSchedule = { en, h, m ->
                                        viewModel.updateNotificationPrefs(
                                            briefingEnabled = en,
                                            briefingHour = h,
                                            briefingMinute = m,
                                            quietStartHour = localPrefs.quietStartHour,
                                            quietEndHour = localPrefs.quietEndHour,
                                            notifyViral = localPrefs.notifyViral,
                                            notifyBreaking = localPrefs.notifyBreaking,
                                            notifyRegional = localPrefs.notifyRegional,
                                            notifyPersonalities = localPrefs.notifyPersonalities,
                                            notifySaved = localPrefs.notifySaved,
                                            frequency = localPrefs.frequency
                                        )
                                    },
                                    onUpdatePlatforms = { viewModel.setBriefingPlatforms(it) },
                                    onSelectTrend = { openTrendDetail(it) },
                                    onSaveTrend = { viewModel.saveTrend(it) },
                                    onSaveNews = { viewModel.saveNews(it) },
                                    onExplain = { openAiExplainer(it) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.NOTIFICATIONS -> NotificationsScreen(
                                    prefs = localPrefs,
                                    alerts = alerts,
                                    onCheckLiveAlertNow = { viewModel.checkRealBreakingAlertNow() },
                                    onMarkRead = { viewModel.markAlertRead(it) },
                                    onSavePrefs = { bEn, bH, bM, qS, qE, nV, nB, nR, nP, nS, freq ->
                                        viewModel.updateNotificationPrefs(
                                            bEn, bH, bM, qS, qE, nV, nB, nR, nP, nS, freq
                                        )
                                    },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.SETTINGS -> AboutSettingsScreen(
                                    themeMode = localPrefs.themeMode,
                                    appLanguage = activeLanguage,
                                    apiKeyMeta = apiKeyMeta,
                                    customApiCount = customApis.size,
                                    currentUser = currentUser,
                                    isAdmin = isAdmin,
                                    sourceHealth = sourceHealth,
                                    onChangeTheme = { viewModel.setThemeMode(it) },
                                    onChangeLanguage = { viewModel.setAppLanguage(it) },
                                    onOpenApiKeyConfig = {
                                        viewModel.resetApiKeyTestState()
                                        navigateTo(AppRoute.API_KEY_CONFIG)
                                    },
                                    onOpenCustomApis = {
                                        viewModel.resetCustomApiActionState()
                                        navigateTo(AppRoute.CUSTOM_APIS)
                                    },
                                    onOpenTutorial = {
                                        onboardingIsReplay = true
                                        navigateTo(AppRoute.ONBOARDING_API_KEY)
                                    },
                                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                                    onAuthError = { msg -> viewModel.showAuthError(msg) },
                                    onSubmitFeedback = { type, subj, msg, done ->
                                        viewModel.submitFeedback(type, subj, msg, done)
                                    },
                                    onOpenDeveloperDashboard = { navigateTo(AppRoute.DEV_DASHBOARD) },
                                    onBack = { navigateBack() }
                                )

                                AppRoute.DEV_DASHBOARD -> DeveloperDashboardScreen(
                                    currentUser = currentUser,
                                    isAdmin = isAdmin,
                                    sourceHealth = sourceHealth,
                                    feedbackReports = adminFeedback,
                                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                                    onAuthError = { msg -> viewModel.showAuthError(msg) },
                                    onUpdateReportStatus = { id, status -> viewModel.updateFeedbackStatus(id, status) },
                                    onBack = { navigateBack() }
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}
