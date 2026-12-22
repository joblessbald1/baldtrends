package com.example.ui.i18n

import androidx.compose.runtime.compositionLocalOf
import com.example.data.model.AiPromptTemplate
import com.example.data.model.ClaimClassification
import com.example.data.model.DataVerification
import com.example.data.model.PlatformGroup
import com.example.data.model.SortFilter
import com.example.data.model.TimeWindowFilter
import com.example.ui.theme.AppThemeMode

data class TutorialStepText(
    val title: String,
    val summary: String,
    val detail: String
)

/**
 * Full-app secondary copy pack covering every screen, dialog, badge, filter,
 * country name, theme label, tutorial step, and relative timestamp across all 10 languages.
 * Only the app brand name (BALDTRENDS), email address, URLs, and literal third-party brand names stay unchanged.
 */
data class ExtraStringsCore(
    // Common
    val save: String,
    val saved: String,
    val share: String,
    val cancel: String,
    val test: String,
    val replace: String,
    val saveKey: String,
    val retrySync: String,
    val explainWithAi: String,
    val openOriginal: String,
    val openOriginalOn: String,
    val publicView: String,
    val refresh: String,
    val check: String,
    val edit: String,
    val delete: String,
    val clearSearch: String,
    val noLiveItems: String,
    val unavailable: String,
    val justNow: String,
    val minAgoFmt: String,
    val hourAgoFmt: String,
    val dayAgoFmt: String,
    val weekAgoFmt: String,
    val timeUnavailable: String,
    val shareVia: String,

    // Verification & claim badges
    val verDirectLabel: String,
    val verDirectExplain: String,
    val verObservedLabel: String,
    val verObservedExplain: String,
    val verInferredLabel: String,
    val verInferredExplain: String,
    val verUnavailableLabel: String,
    val verUnavailableExplain: String,
    val claimConfirmed: String,
    val claimAnalysis: String,
    val claimUnconfirmed: String,

    // Platform groups
    val groupSocial: String,
    val groupVideo: String,
    val groupSearch: String,
    val groupCulture: String,

    // Platform honesty notes
    val pfNoteDirect: String,
    val pfNoteObserved: String,
    val pfNoteInferred: String,
    val pfLoginOpen: String,
    val pfLoginMayAsk: String,

    // Sort & time windows
    val sortLatest: String,
    val sortPopular: String,
    val sortGrowing: String,
    val tw24h: String,
    val tw7d: String,
    val tw30d: String,

    // Countries
    val countries: Map<String, String>,

    // Themes
    val themeOledLabel: String,
    val themeOledDesc: String,
    val themeDarkLabel: String,
    val themeDarkDesc: String,
    val themeLightLabel: String,
    val themeLightDesc: String,
    val themeSystemLabel: String,
    val themeSystemDesc: String,

    // 8 Tutorial steps + button
    val tutorialSteps: List<TutorialStepText>,
    val openAiStudioBtn: String,

    // AI Explainer
    val aiTitle: String,
    val aiKeyReadyFmt: String,
    val aiKeyRequired: String,
    val aiPromptPlaceholder: String,
    val aiGroundingNote: String,
    val aiMissingTitle: String,
    val aiMissingBody: String,
    val aiSetupKeyBtn: String,
    val aiViewTutBtn: String,
    val aiEmptyTitle: String,
    val aiEmptySub: String,
    val aiRetrieving: String,
    val aiStreamingTitle: String,
    val aiDoneTitle: String,
    val aiSourcesFmt: String,
    val aiSaveBtn: String,
    val tplMemeLabel: String,
    val tplMemePrefix: String,
    val tplPersonLabel: String,
    val tplPersonPrefix: String,
    val tplSlangLabel: String,
    val tplSlangPrefix: String,
    val tplTalkingLabel: String,
    val tplTalkingPrefix: String,
    val tplIncidentLabel: String,
    val tplIncidentPrefix: String,
    val tplSimpleLabel: String,
    val tplSimplePrefix: String,

    // Who Is This
    val whoTitle: String,
    val whoSubtitle: String,
    val whoPlaceholder: String,
    val whoLookupBtn: String,
    val whoEmptyTitle: String,
    val whoEmptySub: String,
    val whoBackground: String,
    val whoAskAiBtn: String,
    val whoSaveProfile: String,
    val whoRelatedNews: String
)

data class ExtraStringsScreens(
    // Daily Briefing
    val briefTitle: String,
    val briefSubIdle: String,
    val briefSubFmt: String,
    val briefReminderTitle: String,
    val briefScheduledFmt: String,
    val briefSaveTime: String,
    val briefIncludedPlatforms: String,
    val briefSecWorld: String,
    val briefSecCountryFmt: String,
    val briefSecReddit: String,
    val briefSecNews: String,
    val briefSecPeople: String,
    val briefSecSlang: String,
    val briefSecDev: String,
    val briefSecPlatformFmt: String,

    // Trend Detail
    val detailNoneSelected: String,
    val detailTitle: String,
    val detailMetaPlatform: String,
    val detailMetaCategory: String,
    val detailMetaSource: String,
    val detailMetaPopularity: String,
    val detailMetaAccuracy: String,
    val detailVerifiedCount: String,
    val detailEstimatedCount: String,
    val detailMetricUnavailable: String,
    val detailViewOnFmt: String,
    val detailNoteDirectLoginFmt: String,
    val detailNoteDirectFmt: String,
    val detailNoteInferredFmt: String,
    val detailWikiChecking: String,
    val detailWikiHeading: String,
    val detailWikiRead: String,
    val detailRelated: String,

    // Platform Feed
    val pfDedicatedSub: String,
    val pfAccessFmt: String,
    val pfOpenDirectFmt: String,
    val pfSearchWithinFmt: String,
    val pfSubredditExplorer: String,
    val pfSubredditHint: String,

    // World Explorer
    val worldQuickComparisons: String,
    val worldPlatformToCompare: String,
    val worldPrimaryCountry: String,
    val worldCompareAgainst: String,
    val worldSharedTrendsFmt: String,
    val worldVs: String,
    val worldCompareLabelFmt: String,

    // Cross-Platform Compare
    val crossTitle: String,
    val crossSubtitle: String,
    val crossSpreadHeading: String,
    val crossSpreadPlaceholder: String,
    val crossSpreadNote: String,
    val crossFoundFmt: String,
    val crossEarliestFmt: String,
    val crossSourceFmt: String,
    val crossNoDated: String,
    val crossMatchesFmt: String,
    val crossNoMatch: String,
    val crossSideBySideHeading: String,
    val crossPlatformAFmt: String,
    val crossPlatformBFmt: String,
    val crossOverlapFmt: String,
    val crossEarliestOverlapFmt: String,
    val crossNoLiveTitle: String,

    // Notifications
    val notifTitle: String,
    val notifSubtitle: String,
    val notifInfoBody: String,
    val notifFetchBtn: String,
    val notifPrefsHeader: String,
    val notifViral: String,
    val notifBreaking: String,
    val notifRegional: String,
    val notifPeople: String,
    val notifSaved: String,
    val notifBriefing: String,
    val notifFrequency: String,
    val notifFreqRealtime: String,
    val notifFreqHourly: String,
    val notifFreqDaily: String,
    val notifQuietFmt: String,
    val notifStartPlus: String,
    val notifEndPlus: String,
    val notifSavePrefs: String,
    val notifLoggedHeader: String,
    val notifEmptyTitle: String,
    val notifEmptySub: String
)

data class ExtraStringsSettings(
    // API Key Config
    val keyTitle: String,
    val keySubtitle: String,
    val keyConfigured: String,
    val keyNone: String,
    val keyStoredFmt: String,
    val keyActiveModelFmt: String,
    val keyTestedFmt: String,
    val keyNoneBody: String,
    val keyReplaceHeading: String,
    val keyEnterHeading: String,
    val keyFieldLabel: String,
    val keyHide: String,
    val keyShow: String,
    val keyRemoveBtn: String,
    val keyGetStudioBtn: String,
    val keyModelHeader: String,
    val keyModelHint: String,
    val keySafeHeading: String,
    val keySafeBody: String,

    // Custom APIs
    val apiTitle: String,
    val apiSubtitle: String,
    val apiSyncedFmt: String,
    val apiSyncedNoEmail: String,
    val apiSignInHint: String,
    val apiPresetsHeader: String,
    val apiEditFmt: String,
    val apiAddHeading: String,
    val apiNameLabel: String,
    val apiNameHint: String,
    val apiUrlLabel: String,
    val apiFormatLabel: String,
    val apiHideKeySettings: String,
    val apiShowKeySettings: String,
    val apiKeyStyleHint: String,
    val apiBearerLabel: String,
    val apiHeaderLabel: String,
    val apiKeyHeaderLabel: String,
    val apiNewKeyLabel: String,
    val apiPasteKeyLabel: String,
    val apiRemoveKeyReq: String,
    val apiTestSaveBtn: String,
    val apiTestAddBtn: String,
    val apiPrivacyNote: String,
    val apiSavedHeaderFmt: String,
    val apiEmptyTitle: String,
    val apiEmptySub: String,
    val apiNeedsKeyBadge: String,
    val apiKeySavedFmt: String,
    val apiLatestHeader: String,

    // Discover extra
    val discoverCompareSub: String,
    val discoverCustomSub: String,
    val discoverOneKeyNote: String,

    // Saved extra
    val savedEmptyTitle: String,
    val savedEmptySub: String,

    // Settings extra
    val setAiSaved: String,
    val setAiNone: String,
    val setAiPreviewFmt: String,
    val setAiOptionalHint: String,
    val setCustomTitle: String,
    val setCustomNone: String,
    val setCustomCountFmt: String,
    val setCustomSub: String,
    val setAccountTitle: String,
    val setAccountSub: String,
    val setSignedInFallback: String,
    val setVerifiedAdmin: String,
    val setAboutBody: String,
    val setDevLabel: String,
    val setContactLabel: String,
    val setFeedbackTypeFeedback: String,
    val setFeedbackTypeBug: String,
    val setFeedbackTypeData: String,
    val setFeedbackSubject: String,
    val setFeedbackDetails: String,
    val setFeedbackSubmit: String,
    val setLegalHeader: String,
    val setChangelogTitle: String,
    val setChangelogBody: String,
    val setPrivacyTitle: String,
    val setPrivacyBody: String,
    val setTermsTitle: String,
    val setTermsBody: String,

    // Dev Dashboard
    val devTitle: String,
    val devSubtitle: String,
    val devAuthTitle: String,
    val devAuthSub: String,
    val devRestrictedTitle: String,
    val devRestrictedFmt: String,
    val devHealthHeader: String,
    val devQueueHeaderFmt: String,
    val devNoReportsTitle: String,
    val devNoReportsSub: String,
    val devOpen: String,
    val devReviewed: String,
    val devResolved: String
)

data class ExtraStrings(
    val core: ExtraStringsCore,
    val screens: ExtraStringsScreens,
    val settings: ExtraStringsSettings
) {
    // Delegated properties (keeps all call sites across the app unchanged)
    val save: String get() = core.save
    val saved: String get() = core.saved
    val share: String get() = core.share
    val cancel: String get() = core.cancel
    val test: String get() = core.test
    val replace: String get() = core.replace
    val saveKey: String get() = core.saveKey
    val retrySync: String get() = core.retrySync
    val explainWithAi: String get() = core.explainWithAi
    val openOriginal: String get() = core.openOriginal
    val openOriginalOn: String get() = core.openOriginalOn
    val publicView: String get() = core.publicView
    val refresh: String get() = core.refresh
    val check: String get() = core.check
    val edit: String get() = core.edit
    val delete: String get() = core.delete
    val clearSearch: String get() = core.clearSearch
    val noLiveItems: String get() = core.noLiveItems
    val unavailable: String get() = core.unavailable
    val justNow: String get() = core.justNow
    val minAgoFmt: String get() = core.minAgoFmt
    val hourAgoFmt: String get() = core.hourAgoFmt
    val dayAgoFmt: String get() = core.dayAgoFmt
    val weekAgoFmt: String get() = core.weekAgoFmt
    val timeUnavailable: String get() = core.timeUnavailable
    val shareVia: String get() = core.shareVia
    val verDirectLabel: String get() = core.verDirectLabel
    val verDirectExplain: String get() = core.verDirectExplain
    val verObservedLabel: String get() = core.verObservedLabel
    val verObservedExplain: String get() = core.verObservedExplain
    val verInferredLabel: String get() = core.verInferredLabel
    val verInferredExplain: String get() = core.verInferredExplain
    val verUnavailableLabel: String get() = core.verUnavailableLabel
    val verUnavailableExplain: String get() = core.verUnavailableExplain
    val claimConfirmed: String get() = core.claimConfirmed
    val claimAnalysis: String get() = core.claimAnalysis
    val claimUnconfirmed: String get() = core.claimUnconfirmed
    val groupSocial: String get() = core.groupSocial
    val groupVideo: String get() = core.groupVideo
    val groupSearch: String get() = core.groupSearch
    val groupCulture: String get() = core.groupCulture
    val pfNoteDirect: String get() = core.pfNoteDirect
    val pfNoteObserved: String get() = core.pfNoteObserved
    val pfNoteInferred: String get() = core.pfNoteInferred
    val pfLoginOpen: String get() = core.pfLoginOpen
    val pfLoginMayAsk: String get() = core.pfLoginMayAsk
    val sortLatest: String get() = core.sortLatest
    val sortPopular: String get() = core.sortPopular
    val sortGrowing: String get() = core.sortGrowing
    val tw24h: String get() = core.tw24h
    val tw7d: String get() = core.tw7d
    val tw30d: String get() = core.tw30d
    val countries: Map<String, String> get() = core.countries
    val themeOledLabel: String get() = core.themeOledLabel
    val themeOledDesc: String get() = core.themeOledDesc
    val themeDarkLabel: String get() = core.themeDarkLabel
    val themeDarkDesc: String get() = core.themeDarkDesc
    val themeLightLabel: String get() = core.themeLightLabel
    val themeLightDesc: String get() = core.themeLightDesc
    val themeSystemLabel: String get() = core.themeSystemLabel
    val themeSystemDesc: String get() = core.themeSystemDesc
    val tutorialSteps: List<TutorialStepText> get() = core.tutorialSteps
    val openAiStudioBtn: String get() = core.openAiStudioBtn
    val aiTitle: String get() = core.aiTitle
    val aiKeyReadyFmt: String get() = core.aiKeyReadyFmt
    val aiKeyRequired: String get() = core.aiKeyRequired
    val aiPromptPlaceholder: String get() = core.aiPromptPlaceholder
    val aiGroundingNote: String get() = core.aiGroundingNote
    val aiMissingTitle: String get() = core.aiMissingTitle
    val aiMissingBody: String get() = core.aiMissingBody
    val aiSetupKeyBtn: String get() = core.aiSetupKeyBtn
    val aiViewTutBtn: String get() = core.aiViewTutBtn
    val aiEmptyTitle: String get() = core.aiEmptyTitle
    val aiEmptySub: String get() = core.aiEmptySub
    val aiRetrieving: String get() = core.aiRetrieving
    val aiStreamingTitle: String get() = core.aiStreamingTitle
    val aiDoneTitle: String get() = core.aiDoneTitle
    val aiSourcesFmt: String get() = core.aiSourcesFmt
    val aiSaveBtn: String get() = core.aiSaveBtn
    val tplMemeLabel: String get() = core.tplMemeLabel
    val tplMemePrefix: String get() = core.tplMemePrefix
    val tplPersonLabel: String get() = core.tplPersonLabel
    val tplPersonPrefix: String get() = core.tplPersonPrefix
    val tplSlangLabel: String get() = core.tplSlangLabel
    val tplSlangPrefix: String get() = core.tplSlangPrefix
    val tplTalkingLabel: String get() = core.tplTalkingLabel
    val tplTalkingPrefix: String get() = core.tplTalkingPrefix
    val tplIncidentLabel: String get() = core.tplIncidentLabel
    val tplIncidentPrefix: String get() = core.tplIncidentPrefix
    val tplSimpleLabel: String get() = core.tplSimpleLabel
    val tplSimplePrefix: String get() = core.tplSimplePrefix
    val whoTitle: String get() = core.whoTitle
    val whoSubtitle: String get() = core.whoSubtitle
    val whoPlaceholder: String get() = core.whoPlaceholder
    val whoLookupBtn: String get() = core.whoLookupBtn
    val whoEmptyTitle: String get() = core.whoEmptyTitle
    val whoEmptySub: String get() = core.whoEmptySub
    val whoBackground: String get() = core.whoBackground
    val whoAskAiBtn: String get() = core.whoAskAiBtn
    val whoSaveProfile: String get() = core.whoSaveProfile
    val whoRelatedNews: String get() = core.whoRelatedNews

    val briefTitle: String get() = screens.briefTitle
    val briefSubIdle: String get() = screens.briefSubIdle
    val briefSubFmt: String get() = screens.briefSubFmt
    val briefReminderTitle: String get() = screens.briefReminderTitle
    val briefScheduledFmt: String get() = screens.briefScheduledFmt
    val briefSaveTime: String get() = screens.briefSaveTime
    val briefIncludedPlatforms: String get() = screens.briefIncludedPlatforms
    val briefSecWorld: String get() = screens.briefSecWorld
    val briefSecCountryFmt: String get() = screens.briefSecCountryFmt
    val briefSecReddit: String get() = screens.briefSecReddit
    val briefSecNews: String get() = screens.briefSecNews
    val briefSecPeople: String get() = screens.briefSecPeople
    val briefSecSlang: String get() = screens.briefSecSlang
    val briefSecDev: String get() = screens.briefSecDev
    val briefSecPlatformFmt: String get() = screens.briefSecPlatformFmt
    val detailNoneSelected: String get() = screens.detailNoneSelected
    val detailTitle: String get() = screens.detailTitle
    val detailMetaPlatform: String get() = screens.detailMetaPlatform
    val detailMetaCategory: String get() = screens.detailMetaCategory
    val detailMetaSource: String get() = screens.detailMetaSource
    val detailMetaPopularity: String get() = screens.detailMetaPopularity
    val detailMetaAccuracy: String get() = screens.detailMetaAccuracy
    val detailVerifiedCount: String get() = screens.detailVerifiedCount
    val detailEstimatedCount: String get() = screens.detailEstimatedCount
    val detailMetricUnavailable: String get() = screens.detailMetricUnavailable
    val detailViewOnFmt: String get() = screens.detailViewOnFmt
    val detailNoteDirectLoginFmt: String get() = screens.detailNoteDirectLoginFmt
    val detailNoteDirectFmt: String get() = screens.detailNoteDirectFmt
    val detailNoteInferredFmt: String get() = screens.detailNoteInferredFmt
    val detailWikiChecking: String get() = screens.detailWikiChecking
    val detailWikiHeading: String get() = screens.detailWikiHeading
    val detailWikiRead: String get() = screens.detailWikiRead
    val detailRelated: String get() = screens.detailRelated
    val pfDedicatedSub: String get() = screens.pfDedicatedSub
    val pfAccessFmt: String get() = screens.pfAccessFmt
    val pfOpenDirectFmt: String get() = screens.pfOpenDirectFmt
    val pfSearchWithinFmt: String get() = screens.pfSearchWithinFmt
    val pfSubredditExplorer: String get() = screens.pfSubredditExplorer
    val pfSubredditHint: String get() = screens.pfSubredditHint
    val worldQuickComparisons: String get() = screens.worldQuickComparisons
    val worldPlatformToCompare: String get() = screens.worldPlatformToCompare
    val worldPrimaryCountry: String get() = screens.worldPrimaryCountry
    val worldCompareAgainst: String get() = screens.worldCompareAgainst
    val worldSharedTrendsFmt: String get() = screens.worldSharedTrendsFmt
    val worldVs: String get() = screens.worldVs
    val worldCompareLabelFmt: String get() = screens.worldCompareLabelFmt
    val crossTitle: String get() = screens.crossTitle
    val crossSubtitle: String get() = screens.crossSubtitle
    val crossSpreadHeading: String get() = screens.crossSpreadHeading
    val crossSpreadPlaceholder: String get() = screens.crossSpreadPlaceholder
    val crossSpreadNote: String get() = screens.crossSpreadNote
    val crossFoundFmt: String get() = screens.crossFoundFmt
    val crossEarliestFmt: String get() = screens.crossEarliestFmt
    val crossSourceFmt: String get() = screens.crossSourceFmt
    val crossNoDated: String get() = screens.crossNoDated
    val crossMatchesFmt: String get() = screens.crossMatchesFmt
    val crossNoMatch: String get() = screens.crossNoMatch
    val crossSideBySideHeading: String get() = screens.crossSideBySideHeading
    val crossPlatformAFmt: String get() = screens.crossPlatformAFmt
    val crossPlatformBFmt: String get() = screens.crossPlatformBFmt
    val crossOverlapFmt: String get() = screens.crossOverlapFmt
    val crossEarliestOverlapFmt: String get() = screens.crossEarliestOverlapFmt
    val crossNoLiveTitle: String get() = screens.crossNoLiveTitle
    val notifTitle: String get() = screens.notifTitle
    val notifSubtitle: String get() = screens.notifSubtitle
    val notifInfoBody: String get() = screens.notifInfoBody
    val notifFetchBtn: String get() = screens.notifFetchBtn
    val notifPrefsHeader: String get() = screens.notifPrefsHeader
    val notifViral: String get() = screens.notifViral
    val notifBreaking: String get() = screens.notifBreaking
    val notifRegional: String get() = screens.notifRegional
    val notifPeople: String get() = screens.notifPeople
    val notifSaved: String get() = screens.notifSaved
    val notifBriefing: String get() = screens.notifBriefing
    val notifFrequency: String get() = screens.notifFrequency
    val notifFreqRealtime: String get() = screens.notifFreqRealtime
    val notifFreqHourly: String get() = screens.notifFreqHourly
    val notifFreqDaily: String get() = screens.notifFreqDaily
    val notifQuietFmt: String get() = screens.notifQuietFmt
    val notifStartPlus: String get() = screens.notifStartPlus
    val notifEndPlus: String get() = screens.notifEndPlus
    val notifSavePrefs: String get() = screens.notifSavePrefs
    val notifLoggedHeader: String get() = screens.notifLoggedHeader
    val notifEmptyTitle: String get() = screens.notifEmptyTitle
    val notifEmptySub: String get() = screens.notifEmptySub

    val keyTitle: String get() = settings.keyTitle
    val keySubtitle: String get() = settings.keySubtitle
    val keyConfigured: String get() = settings.keyConfigured
    val keyNone: String get() = settings.keyNone
    val keyStoredFmt: String get() = settings.keyStoredFmt
    val keyActiveModelFmt: String get() = settings.keyActiveModelFmt
    val keyTestedFmt: String get() = settings.keyTestedFmt
    val keyNoneBody: String get() = settings.keyNoneBody
    val keyReplaceHeading: String get() = settings.keyReplaceHeading
    val keyEnterHeading: String get() = settings.keyEnterHeading
    val keyFieldLabel: String get() = settings.keyFieldLabel
    val keyHide: String get() = settings.keyHide
    val keyShow: String get() = settings.keyShow
    val keyRemoveBtn: String get() = settings.keyRemoveBtn
    val keyGetStudioBtn: String get() = settings.keyGetStudioBtn
    val keyModelHeader: String get() = settings.keyModelHeader
    val keyModelHint: String get() = settings.keyModelHint
    val keySafeHeading: String get() = settings.keySafeHeading
    val keySafeBody: String get() = settings.keySafeBody
    val apiTitle: String get() = settings.apiTitle
    val apiSubtitle: String get() = settings.apiSubtitle
    val apiSyncedFmt: String get() = settings.apiSyncedFmt
    val apiSyncedNoEmail: String get() = settings.apiSyncedNoEmail
    val apiSignInHint: String get() = settings.apiSignInHint
    val apiPresetsHeader: String get() = settings.apiPresetsHeader
    val apiEditFmt: String get() = settings.apiEditFmt
    val apiAddHeading: String get() = settings.apiAddHeading
    val apiNameLabel: String get() = settings.apiNameLabel
    val apiNameHint: String get() = settings.apiNameHint
    val apiUrlLabel: String get() = settings.apiUrlLabel
    val apiFormatLabel: String get() = settings.apiFormatLabel
    val apiHideKeySettings: String get() = settings.apiHideKeySettings
    val apiShowKeySettings: String get() = settings.apiShowKeySettings
    val apiKeyStyleHint: String get() = settings.apiKeyStyleHint
    val apiBearerLabel: String get() = settings.apiBearerLabel
    val apiHeaderLabel: String get() = settings.apiHeaderLabel
    val apiKeyHeaderLabel: String get() = settings.apiKeyHeaderLabel
    val apiNewKeyLabel: String get() = settings.apiNewKeyLabel
    val apiPasteKeyLabel: String get() = settings.apiPasteKeyLabel
    val apiRemoveKeyReq: String get() = settings.apiRemoveKeyReq
    val apiTestSaveBtn: String get() = settings.apiTestSaveBtn
    val apiTestAddBtn: String get() = settings.apiTestAddBtn
    val apiPrivacyNote: String get() = settings.apiPrivacyNote
    val apiSavedHeaderFmt: String get() = settings.apiSavedHeaderFmt
    val apiEmptyTitle: String get() = settings.apiEmptyTitle
    val apiEmptySub: String get() = settings.apiEmptySub
    val apiNeedsKeyBadge: String get() = settings.apiNeedsKeyBadge
    val apiKeySavedFmt: String get() = settings.apiKeySavedFmt
    val apiLatestHeader: String get() = settings.apiLatestHeader
    val discoverCompareSub: String get() = settings.discoverCompareSub
    val discoverCustomSub: String get() = settings.discoverCustomSub
    val discoverOneKeyNote: String get() = settings.discoverOneKeyNote
    val savedEmptyTitle: String get() = settings.savedEmptyTitle
    val savedEmptySub: String get() = settings.savedEmptySub
    val setAiSaved: String get() = settings.setAiSaved
    val setAiNone: String get() = settings.setAiNone
    val setAiPreviewFmt: String get() = settings.setAiPreviewFmt
    val setAiOptionalHint: String get() = settings.setAiOptionalHint
    val setCustomTitle: String get() = settings.setCustomTitle
    val setCustomNone: String get() = settings.setCustomNone
    val setCustomCountFmt: String get() = settings.setCustomCountFmt
    val setCustomSub: String get() = settings.setCustomSub
    val setAccountTitle: String get() = settings.setAccountTitle
    val setAccountSub: String get() = settings.setAccountSub
    val setSignedInFallback: String get() = settings.setSignedInFallback
    val setVerifiedAdmin: String get() = settings.setVerifiedAdmin
    val setAboutBody: String get() = settings.setAboutBody
    val setDevLabel: String get() = settings.setDevLabel
    val setContactLabel: String get() = settings.setContactLabel
    val setFeedbackTypeFeedback: String get() = settings.setFeedbackTypeFeedback
    val setFeedbackTypeBug: String get() = settings.setFeedbackTypeBug
    val setFeedbackTypeData: String get() = settings.setFeedbackTypeData
    val setFeedbackSubject: String get() = settings.setFeedbackSubject
    val setFeedbackDetails: String get() = settings.setFeedbackDetails
    val setFeedbackSubmit: String get() = settings.setFeedbackSubmit
    val setLegalHeader: String get() = settings.setLegalHeader
    val setChangelogTitle: String get() = settings.setChangelogTitle
    val setChangelogBody: String get() = settings.setChangelogBody
    val setPrivacyTitle: String get() = settings.setPrivacyTitle
    val setPrivacyBody: String get() = settings.setPrivacyBody
    val setTermsTitle: String get() = settings.setTermsTitle
    val setTermsBody: String get() = settings.setTermsBody
    val devTitle: String get() = settings.devTitle
    val devSubtitle: String get() = settings.devSubtitle
    val devAuthTitle: String get() = settings.devAuthTitle
    val devAuthSub: String get() = settings.devAuthSub
    val devRestrictedTitle: String get() = settings.devRestrictedTitle
    val devRestrictedFmt: String get() = settings.devRestrictedFmt
    val devHealthHeader: String get() = settings.devHealthHeader
    val devQueueHeaderFmt: String get() = settings.devQueueHeaderFmt
    val devNoReportsTitle: String get() = settings.devNoReportsTitle
    val devNoReportsSub: String get() = settings.devNoReportsSub
    val devOpen: String get() = settings.devOpen
    val devReviewed: String get() = settings.devReviewed
    val devResolved: String get() = settings.devResolved

    fun countryName(code: String, fallback: String): String =
        countries[code.uppercase()] ?: fallback

    fun verificationLabel(v: DataVerification): String = when (v) {
        DataVerification.VERIFIED_DIRECT -> verDirectLabel
        DataVerification.PUBLIC_OBSERVED -> verObservedLabel
        DataVerification.INFERRED_NEWS -> verInferredLabel
        DataVerification.UNAVAILABLE -> verUnavailableLabel
    }

    fun verificationExplain(v: DataVerification): String = when (v) {
        DataVerification.VERIFIED_DIRECT -> verDirectExplain
        DataVerification.PUBLIC_OBSERVED -> verObservedExplain
        DataVerification.INFERRED_NEWS -> verInferredExplain
        DataVerification.UNAVAILABLE -> verUnavailableExplain
    }

    fun claimLabel(c: ClaimClassification): String = when (c) {
        ClaimClassification.CONFIRMED_REPORT -> claimConfirmed
        ClaimClassification.ANALYSIS_OPINION -> claimAnalysis
        ClaimClassification.UNCONFIRMED_CLAIM -> claimUnconfirmed
    }

    fun platformGroupLabel(g: PlatformGroup): String = when (g) {
        PlatformGroup.SOCIAL -> groupSocial
        PlatformGroup.VIDEO_LIVE -> groupVideo
        PlatformGroup.SEARCH_COMMUNITY -> groupSearch
        PlatformGroup.CULTURE_AUDIO -> groupCulture
    }

    fun platformNote(v: DataVerification): String = when (v) {
        DataVerification.VERIFIED_DIRECT -> pfNoteDirect
        DataVerification.PUBLIC_OBSERVED -> pfNoteObserved
        DataVerification.INFERRED_NEWS -> pfNoteInferred
        DataVerification.UNAVAILABLE -> verUnavailableExplain
    }

    fun platformLoginNote(loginRequired: Boolean): String =
        if (loginRequired) pfLoginMayAsk else pfLoginOpen

    fun sortLabel(s: SortFilter): String = when (s) {
        SortFilter.LATEST -> sortLatest
        SortFilter.MOST_POPULAR -> sortPopular
        SortFilter.FASTEST_GROWING -> sortGrowing
    }

    fun timeWindowLabel(t: TimeWindowFilter): String = when (t) {
        TimeWindowFilter.HOURS_24 -> tw24h
        TimeWindowFilter.DAYS_7 -> tw7d
        TimeWindowFilter.DAYS_30 -> tw30d
    }

    fun promptLabel(t: AiPromptTemplate): String = when (t) {
        AiPromptTemplate.MEME -> tplMemeLabel
        AiPromptTemplate.PERSON -> tplPersonLabel
        AiPromptTemplate.SLANG -> tplSlangLabel
        AiPromptTemplate.EVERYONE_TALKING -> tplTalkingLabel
        AiPromptTemplate.VIRAL_INCIDENT -> tplIncidentLabel
        AiPromptTemplate.EXPLAIN_SIMPLE -> tplSimpleLabel
    }

    fun promptPrefix(t: AiPromptTemplate): String = when (t) {
        AiPromptTemplate.MEME -> tplMemePrefix
        AiPromptTemplate.PERSON -> tplPersonPrefix
        AiPromptTemplate.SLANG -> tplSlangPrefix
        AiPromptTemplate.EVERYONE_TALKING -> tplTalkingPrefix
        AiPromptTemplate.VIRAL_INCIDENT -> tplIncidentPrefix
        AiPromptTemplate.EXPLAIN_SIMPLE -> tplSimplePrefix
    }

    fun themeLabel(mode: AppThemeMode): String = when (mode) {
        AppThemeMode.OLED_BLACK -> themeOledLabel
        AppThemeMode.REGULAR_DARK -> themeDarkLabel
        AppThemeMode.LIGHT -> themeLightLabel
        AppThemeMode.SYSTEM -> themeSystemLabel
    }

    fun themeDesc(mode: AppThemeMode): String = when (mode) {
        AppThemeMode.OLED_BLACK -> themeOledDesc
        AppThemeMode.REGULAR_DARK -> themeDarkDesc
        AppThemeMode.LIGHT -> themeLightDesc
        AppThemeMode.SYSTEM -> themeSystemDesc
    }

    fun reportStatusLabel(status: String): String = when (status) {
        "OPEN" -> devOpen
        "REVIEWED" -> devReviewed
        "RESOLVED" -> devResolved
        else -> status
    }

    fun relativeTime(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return timeUnavailable
        val diffMs = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        val hours = mins / 60L
        val days = hours / 24L
        return when {
            mins < 2L -> justNow
            mins < 60L -> String.format(minAgoFmt, mins)
            hours < 24L -> String.format(hourAgoFmt, hours)
            days < 7L -> String.format(dayAgoFmt, days)
            else -> String.format(weekAgoFmt, days / 7L)
        }
    }
}

fun extraStringsFor(language: AppLanguage): ExtraStrings = when (language) {
    AppLanguage.EN -> extraStringsEn
    AppLanguage.HI -> extraStringsHi
    AppLanguage.ML -> extraStringsMl
    AppLanguage.TA -> extraStringsTa
    AppLanguage.ES -> extraStringsEs
    AppLanguage.FR -> extraStringsFr
    AppLanguage.ZH -> extraStringsZh
    AppLanguage.AR -> extraStringsAr
    AppLanguage.PT -> extraStringsPt
    AppLanguage.JA -> extraStringsJa
}

val LocalExtraStrings = compositionLocalOf { extraStringsEn }
