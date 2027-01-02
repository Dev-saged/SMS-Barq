# code-index (يُولَّد تلقائياً — لا تقرأه كاملاً)

> الاستعمال: `Grep "اسم_الرمز" docs/code-index.md` ثم Read بنطاق أسطر من الملف الناتج.

<!-- repomap:auto:start (tools/repomap.py — لا تعدّل يدوياً) -->
## Code index (auto)
> 238 ملفاً · 40246 سطراً. للتفاصيل: Grep باسم الرمز ثم Read بنطاق أسطر، لا تقرأ الملفات الكبيرة كاملة.
> الأكبر: InboxScreen.kt 1531 · 7.json 865 · ThreadScreen.kt 850 · strings.xml 844 · 6.json 809 · GroupsScreens.kt 790 · strings.xml 709 · PROJECT_CONTEXT.md 707

### ./
- CLAUDE.md (83)
- DESIGN.md (19)
- NOTICE.md (35)
- README.md (132)
- build.gradle.kts (8)
- settings.gradle.kts (19)
### .github/workflows/
- build.yml (254)
- repomap.yml (41)
- screens.yml (110)
- unpack-zip.yml (79)
### app/
- build.gradle.kts (156)
### app/schemas/dev.saged.barq.data.db.BarqDatabase/
- 6.json (809)
- 7.json (865)
### app/src/main/
- AndroidManifest.xml (205)
### app/src/main/assets/
- gateway.html (357)
### app/src/main/java/dev/saged/barq/
- BarqApp.kt (124): BarqApp
- MainActivity.kt (201): MainActivity
### app/src/main/java/dev/saged/barq/data/
- BlockList.kt (51): BlockList
- ConversationRepository.kt (447): ConversationRepository
- IncomingRepository.kt (106): IncomingRepository
- MessageRepository.kt (8)
- OutgoingRepository.kt (234): OutgoingRepository
- ProviderLock.kt (19): ProviderLock
- ProviderWatcher.kt (68): ProviderWatcher
- ReactionRepository.kt (64): ReactionRepository
- SyncManager.kt (198): SyncManager
- ThreadPositions.kt (44): SavedPosition, ThreadPositions
### app/src/main/java/dev/saged/barq/data/backup/
- BackupManager.kt (429): BackupMessage, BackupConversation, BackupRule, BackupSettings, BackupGroupMember, BackupGroup, BackupFile +4
- SettingsSnapshot.kt (74): SettingsSnapshot
- SmsXml.kt (103): SmsXml
### app/src/main/java/dev/saged/barq/data/contacts/
- ContactsRepository.kt (277): ContactInfo, ContactEntry, ContactsRepository
- ContactsWatcher.kt (36): ContactsWatcher
- PhoneGroups.kt (105): PhoneGroup, PhoneGroups
### app/src/main/java/dev/saged/barq/data/db/
- BarqDatabase.kt (198): Converters, BarqDatabase, Migration1To2, Migration2To3, Migration3To4, Migration4To5, Migration5To6 +1
- Daos.kt (675): ConversationDao, MessageDao, ThreadHit, StatRow, TopThread, TrashDao, GroupDao +5
- Entities.kt (305): Category, Box, DeliveryStatus, SendError, Attachment, ConversationEntity, MessageEntity +22
### app/src/main/java/dev/saged/barq/data/settings/
- SettingsRepository.kt (337): ThemeMode, SwipeAction, AutoReplyMode, autoReplyModeOf, BackupFrequency, LockMethod, AppSettings +1
### app/src/main/java/dev/saged/barq/data/sim/
- SimRepository.kt (36): SimInfo, SimRepository
### app/src/main/java/dev/saged/barq/data/telephony/
- TelephonyProvider.kt (198): ProviderSms, ProviderState, TelephonyProvider
### app/src/main/java/dev/saged/barq/data/update/
- UpdateChecker.kt (172): UpdateChecker
- UpdateDownloadService.kt (65): UpdateDownloadService
- UpdateInstallReceiver.kt (24): UpdateInstallReceiver
- UpdateManager.kt (279): UpdateManager
- UpdateNotifications.kt (91): UpdateNotifications
### app/src/main/java/dev/saged/barq/di/
- AppModule.kt (49): AppScope, AppModule
- BarqEntryPoint.kt (45): BarqEntryPoint
### app/src/main/java/dev/saged/barq/domain/
- AutoReplyEngine.kt (99): AutoReplyEngine
- BulkPlan.kt (28): BulkPlan
- Classifier.kt (86): Classifier
- CopyableValues.kt (69): CopySpan, CopyableValues
- OtpDetector.kt (48): OtpDetector
- Personalize.kt (25): Personalize
- PhoneUtils.kt (171): PhoneUtils, NumberText, PhoneSpan, PhoneSpans
- PhraseModel.kt (120): Completion, PhraseModel
- ReactionText.kt (125): ReactionText
- ReplyBrain.kt (354): Memory, Suggestion, ReplyText, Turn, ReplyPairing, ReplyBlocklist, ReplyIndex
- ReplyEngine.kt (397): ReplyEngine
- ReplyIntents.kt (440): ReplyTone, replyToneOf, Intent, ReplyIntents
- SearchFilters.kt (55): SearchPeriod, SearchDirection, SearchHas, SearchFilters
- SheetImport.kt (198): SheetImport
- TextNorm.kt (97): TextNorm
### app/src/main/java/dev/saged/barq/mms/
- MmsPdu.kt (320): MmsPdu
- MmsReceivers.kt (126): MmsWapPushReceiver, MmsDownloadedReceiver, MmsTransport
### app/src/main/java/dev/saged/barq/notifications/
- ActiveThread.kt (20): ActiveThread
- NotificationActionReceiver.kt (94): NotificationActionReceiver
- Notifier.kt (490): Notifier
### app/src/main/java/dev/saged/barq/sms/
- AutoSpeed.kt (52): AutoSpeed
- BulkSendService.kt (183): BulkSendService
- HeadlessSmsSendService.kt (35): HeadlessSmsSendService
- IncomingJournal.kt (83): IncomingJournal
- IncomingProcessor.kt (66): IncomingProcessor
- ScheduleManager.kt (61): ScheduleManager
- SendDrainer.kt (205): SendDrainer, sendPlan
- SendEngine.kt (253): SendEngine
- SendErrors.kt (28): SendErrors
- SendLimit.kt (82): SendLimit
- SendQueue.kt (47): SendQueue
- SendQueueWorker.kt (47): SendQueueWorker
- SendTracker.kt (52): SendTracker, BulkState
- SmsDeliverReceiver.kt (35): SmsDeliverReceiver
- SmsSender.kt (56): SmsSender
- SmsStatusReceiver.kt (64): SmsStatusReceiver
- SystemReceivers.kt (37): ScheduledAlarmReceiver, BootReceiver
### app/src/main/java/dev/saged/barq/sms/gateway/
- GatewayServer.kt (636): GatewayServer
- GatewayService.kt (239): GatewayService
### app/src/main/java/dev/saged/barq/ui/
- BarqNavHost.kt (338): Routes, BarqNavHost
- MainViewModel.kt (124): MainViewModel
### app/src/main/java/dev/saged/barq/ui/batch/
- BatchScreen.kt (259): BatchFilter, BatchViewModel, BatchScreen
### app/src/main/java/dev/saged/barq/ui/components/
- AlphabetBar.kt (191): AlphabetBar
- Common.kt (230): Category.icon, Category.label, rememberContactPhoto, contactsVersion, rememberWithNames, rememberContactName, Avatar +2
- ContactList.kt (170): ContactList, ContactRow
- ContentSheet.kt (26): Modifier.contentSheet
- ConversationRow.kt (286): ConversationRow, CategoryTag, UnreadBadge
- DefaultSmsRequest.kt (27): rememberDefaultSmsRequest
- EmptyScene.kt (104): EmptyScene
- FluentEmoji.kt (4)
- PillNav.kt (111): PillNavItem, PillNav
- PluralText.kt (14): pluralText
- ReactionEmoji.kt (56): ReactionEmoji, Emoji
- SharedAvatar.kt (30): Modifier.sharedAvatar, Modifier.sharedName
- SimSwitch.kt (112): SimSwitch
- Skeletons.kt (85): ListSkeleton, ThreadSkeleton
- SystemBarsFrame.kt (73): SystemBarsFrame, sheetInsets
### app/src/main/java/dev/saged/barq/ui/compose/
- ComposeScreen.kt (683): Recipient, ComposeViewModel, ComposeScreen
### app/src/main/java/dev/saged/barq/ui/contact/
- ContactScreen.kt (285): ContactUi, ContactViewModel, ContactScreen
### app/src/main/java/dev/saged/barq/ui/failed/
- FailedScreen.kt (329): FailedViewModel, FailedScreen
### app/src/main/java/dev/saged/barq/ui/icons/
- BIcons.kt (573): BIcons
### app/src/main/java/dev/saged/barq/ui/inbox/
- FolderScreen.kt (304): FolderViewModel, FolderScreen, ConfirmDialog
- InboxScreen.kt (1531): InboxScreen, SearchField, SearchQuickBar, FilterChips, InfoCard, SwipeableRow
- InboxViewModel.kt (285): BulkUi, ExternalUi, InboxViewModel
### app/src/main/java/dev/saged/barq/ui/lock/
- AppLock.kt (129): AppLock
- LockScreen.kt (116): LockScreen
### app/src/main/java/dev/saged/barq/ui/motion/
- AnimatedNumber.kt (61): AnimatedNumber, rememberCountUp
- DelayedLoading.kt (38): SkeletonTiming, rememberSkeletonVisible
- Entrance.kt (51): Entrance, rememberEntrance, Modifier.entrance
- Haptics.kt (27): Haptics, rememberHaptics
- MotionSpecs.kt (23): MotionSpecs
- PressScale.kt (29): Modifier.pressScale
- Pressable.kt (25): Modifier.pressable, rememberPress
- ReducedMotion.kt (20): rememberMotionEnabled
- Skeleton.kt (43): Modifier.shimmer
- Staggered.kt (27): Modifier.staggeredEntrance
### app/src/main/java/dev/saged/barq/ui/onboarding/
- OnboardingScreen.kt (166): OnboardingScreen
### app/src/main/java/dev/saged/barq/ui/settings/
- AboutCard.kt (154): AboutCard
- CrashAndStatsScreens.kt (402): CrashLogScreen, DayBar, SimParts, Stats, StatsViewModel, StatsScreen
- DeveloperScreen.kt (315): DeveloperViewModel, DeveloperScreen
- GroupsScreens.kt (790): GroupsViewModel, GroupsScreen, GroupScreen, GroupPickerScreen
- HealthScreens.kt (438): HealthViewModel, HealthScreen, SendLimitScreen, CommandBox
- LanguageDialog.kt (87): LanguageDialog
- SettingsComponents.kt (310): SettingsScaffold, SettingsNoMatch, SettingsSearchField, SettingsGroup, SwitchRow, ClickRow, RowDivider +1
- SettingsScreen.kt (586): SettingsViewModel, SettingsSection, SettingsScreen
- ToolsScreens.kt (681): ToolsViewModel, ListCard, RemoveButton, EmptyHint, AddFab, TextInputDialog, BlockedScreen +4
### app/src/main/java/dev/saged/barq/ui/starred/
- StarredScreen.kt (152): StarredViewModel, StarredScreen
### app/src/main/java/dev/saged/barq/ui/theme/
- Theme.kt (233): CategoryColors, BarqExtraColors, BarqBrand, BarqShape, islandColor, barColor, statusBandColor +4
### app/src/main/java/dev/saged/barq/ui/thread/
- Dialogs.kt (165): ScheduleDialog, CategoryDialog
- MessageBubble.kt (546): MessageBubble, NewMessagesDivider, DayHeader, MessageEntity.joins
- PhoneSheet.kt (240): PhoneSheet, PhoneSheetContent, LinkSheet, LinkSheetContent
- SettleOn.kt (49): LazyListState.settleOn, LazyListState.restoreTo
- ThreadScreen.kt (850): ThreadScreen, ToNewestButton, Composer
- ThreadViewModel.kt (408): SmsCount, ThreadViewModel
### app/src/main/java/dev/saged/barq/ui/update/
- UpdateUi.kt (231): UpdateLayer
### app/src/main/java/dev/saged/barq/ui/whatsnew/
- WhatsNew.kt (177): WhatsNewHost, WhatsNewSheet
### app/src/main/java/dev/saged/barq/util/
- CrashLog.kt (103): CrashLog
- LocaleHelper.kt (68): LocaleHelper
- Receivers.kt (30): BroadcastReceiver.goAsync
- SmsManagers.kt (19): smsManagerFor
### app/src/main/java/dev/saged/barq/widget/
- OtpWidget.kt (139): OtpWidget, CopyOtpAction, OtpWidgetReceiver
### app/src/main/java/dev/saged/barq/work/
- Maintenance.kt (136): MaintenanceScheduler, MaintenanceWorker, DbCompactWorker, ReplyLearnWorker
### app/src/main/res/drawable/
- ic_copy.xml (7)
- ic_done.xml (7)
- ic_flag_bd.xml (11)
- ic_flag_br.xml (13)
- ic_flag_cn.xml (15)
- ic_flag_es.xml (12)
- ic_flag_fr.xml (12)
- ic_flag_gb.xml (17)
- ic_flag_in.xml (14)
- ic_flag_pk.xml (13)
- ic_flag_ps.xml (13)
- ic_flag_ru.xml (12)
- ic_heart.xml (11)
- ic_launcher_background.xml (31)
- ic_launcher_foreground.xml (14)
- ic_launcher_monochrome.xml (14)
- ic_reply.xml (7)
- ic_shield.xml (7)
- ic_shortcut_unread.xml (22)
- ic_social_facebook.xml (11)
- ic_social_github.xml (11)
- ic_social_instagram.xml (15)
- ic_social_whatsapp.xml (13)
- ic_social_x.xml (13)
- ic_star.xml (11)
- ic_stat_barq.xml (9)
- logo_mark.xml (40)
### app/src/main/res/mipmap-anydpi-v26/
- ic_launcher.xml (7)
### app/src/main/res/values/
- bools.xml (7)
- colors.xml (9)
- strings.xml (844)
- themes.xml (11)
### app/src/main/res/values-bn/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/values-en/
- bools.xml (6)
- strings.xml (709)
### app/src/main/res/values-es/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/values-fr/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/values-hi/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/values-night/
- themes.xml (11)
### app/src/main/res/values-pt/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/values-ru/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/values-ur/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/values-zh/
- bools.xml (6)
- strings.xml (685)
### app/src/main/res/xml/
- backup_rules.xml (6)
- data_extraction_rules.xml (15)
- file_paths.xml (6)
- locales_config.xml (14)
- otp_widget_info.xml (12)
### app/src/test/java/dev/saged/barq/
- LocalizationTest.kt (68): LocalizationTest
### app/src/test/java/dev/saged/barq/data/
- ThreadPositionsTest.kt (39): ThreadPositionsTest
### app/src/test/java/dev/saged/barq/data/backup/
- SmsXmlTest.kt (74): SmsXmlTest
### app/src/test/java/dev/saged/barq/data/db/
- MigrationTest.kt (209): MigrationTest
### app/src/test/java/dev/saged/barq/data/update/
- UpdateCheckerTest.kt (37): UpdateCheckerTest
### app/src/test/java/dev/saged/barq/domain/
- BulkPlanTest.kt (34): BulkPlanTest
- CopyableValuesTest.kt (56): CopyableValuesTest
- DomainTest.kt (145): OtpDetectorTest, ClassifierTest, PhoneUtilsTest, NumberTextTest, PalestineNumberTest, SheetImportTest, PersonalizeTest
- OtpPersonTest.kt (38): OtpPersonTest
- PhoneDisplayTest.kt (34): PhoneDisplayTest
- PhoneSpansTest.kt (35): PhoneSpansTest
- PhraseModelTest.kt (61): PhraseModelTest
- ReplyBrainTest.kt (336): ReplyTextTest, ReplyIntentsTest, ReplyPairingTest, ReplyIndexTest
- SearchFiltersTest.kt (75): SearchFiltersTest
### app/src/test/java/dev/saged/barq/mms/
- MmsPduTest.kt (85): MmsPduTest
### app/src/test/java/dev/saged/barq/sms/
- AutoSpeedTest.kt (54): AutoSpeedTest
- IncomingJournalTest.kt (55): IncomingJournalTest
- SendPlanTest.kt (28): SendPlanTest
### app/src/test/java/dev/saged/barq/ui/
- AnimatorScaleTest.kt (60): AnimatorScaleTest
- MotionLogicTest.kt (32): MotionLogicTest
- ScreenStatesSnapshotTest.kt (259): ScreenStatesSnapshotTest
- SettingsWorkTest.kt (323): SettingsWorkTest
- SettleOnTest.kt (81): SettleOnTest
- SystemBarsTest.kt (260): SystemBarsTest
### docs/
- PHASE3_PLAN.md (183)
- PROJECT_CONTEXT.md (707)
- PUBLISHING.md (91)
- phase7-backlog.md (20)
- repo-map.md (114)
### tools/
- check-updates.py (30): key
- readme-assets.py (282): font_face, Svg, icon, list_icons, feature, chip, hero +6
- repomap.py (151): files, symbols, build, main
- screens.py (208): run, shell, nodes, bounds, tabs, emulator, slug +2
- ui_audit.py (271): waived, code_files, chunks, call_rx, movers, indeterminate, missing_desc +5
<!-- repomap:auto:end -->
