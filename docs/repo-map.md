# repo-map

Keep under 5KB. No code. Update by 2 lines after every change.
المرجع الكامل: docs/PROJECT_CONTEXT.md (680 سطراً، اقرأ بالأقسام عبر Grep على العناوين، لا كاملاً).

## Identity
- برق (Barq): تطبيق SMS افتراضي لأندرويد، Kotlin + Compose، عربي RTL + values-en. APP_ID=dev.saged.barq. الإصدار 1.6.0 (VERSION_CODE=1 + رقم run). minSdk 26، target/compile 36.
- مكتوب من الصفر (لا كود Fossify). بدون إنترنت إلا فحص التحديثات عند الضغط. ممنوع إيموجي (استثناء: تفاعلات الرسائل).
- الإرسال دائماً SMS نصي مقسّم، لا تحويل إلى MMS. استقبال MMS اختياري. OTP يُنسخ ولا يُحذف.

## Files (حزمة dev/saged/barq)
- data/: ConversationRepository، SyncManager، ProviderWatcher، db/ (Room v4: Daos، Entities)، backup/ (BackupManager، SettingsSnapshot)، update/UpdateChecker، telephony/، contacts/، settings/، sim/
- sms/: SendEngine، SendQueue، SendDrainer، SendTracker، SendLimit، ScheduleManager، BulkSendService، gateway/ (بوابة HTTP للمطوّرين)
- mms/: MmsPdu، MmsReceivers. notifications/: Notifier، ActiveThread. widget/OtpWidget. work/Maintenance (DbCompactWorker)
- domain/: Classifier، OtpDetector، AutoReplyEngine، ReplyBrain (ReplyText/ReplyPairing/ReplyIndex)، ReplyEngine، PhoneUtils، TextNorm، SheetImport
- ui/: inbox، thread، compose، contact، starred، batch، lock، onboarding، settings، whatsnew، BarqNavHost، MainViewModel
- بناء: .github/workflows/build.yml (+ unpack-zip.yml)، gradle/libs.versions.toml، app/schemas، app/src/main/baseline-prof.txt
- 1.9.0 رد يتعلّم محلياً: ReplyEngine (تعلّم من تاريخ الرسائل + كل رد يرسله المستخدم عبر SendEngine.sendToThread، اقتراح/best) فوق ReplyIndex (IDF-cosine 70% + trigram 30%، وزن التكرار والحداثة؛ AUTO_MIN=0.55 للإرسال التلقائي، SUGGEST_MIN=0.30 للشرائح). حُذف وضع SMART وجدول auto_reply_rules (SMART المخزّن ← LEARNED عبر autoReplyModeOf). شرائح الاقتراح: ThreadViewModel.suggestions ← Composer.suggestions. مفتاح AppSettings.learnReplies.
- 1.9.1: ReplyIntents (ReplyBrain.kt) يكتشف النية (كلمات مطبّعة مثل الفهرس) ← حدّ أدنى 0.60 للتشابه بين نصين بنفس النية، وجواب جاهز بلغة الرسالة عند غياب العادة (AutoReplyEngine: best ← fallback ← النص الثابت). الحروف الممدودة تُختصر في ReplyText.tokens. مهلة الرد 0 = فوري، وحارس burstLimited (4 ردود/10 دقائق لكل شخص، في الذاكرة).
- 1.9.2 جودة الرد: ReplyIndex يرفض ردّاً سابقاً إلا إذا كل كلماته «عامة» (مستعملة في ≥3 صفوف + COMMON) أو في الرسالة نفسها (التطابق التام للمفتاح يتجاوز)؛ best() صارم (نية مشتركة أو cosine ≥0.6 مع كلمتين مشتركتين). ReplyIntents.reply(text, address, withBusy) يصوغ الجواب من عدة نوايا (AMEN، MORNING، EVENING، CONGRATS…) ويعكس «يسعد»؛ ReplyIndex.addressTerm = عادة المخاطبة. ReplyEngine.suggest يضيف الشريحة المصوغة؛ fallback صار suspend. بق محلول: دعاء «يسعد مساك» يُجاب بردّ عن موضوع آخر.
- 2.0.0 الرد: domain/ReplyIntents.kt (نُقل من ReplyBrain.kt): 32 Intent بترتيب الأولوية، ReplyTone {FORMAL, FRIENDLY, BRIEF} (AppSettings.replyTone، مفتاح reply_tone)، reply(text, address, withBusy, tone, greeted, hour, seed): grave (وفاة/تعزية/مرض/عتاب) تُجاب وحدها، pending (طلب/دعوة/سؤال…) سطر «وصلتني» فقط، لهجة HOWARE، نفي URGENT/SICK، needsNoReply للإقرارات. ReplyEngine.answer(incoming, threadId) ← Send/Silent/Unknown يقرأ آخر 8 رسائل (greeted خلال 6 ساعات، جواب سؤالي خلال 12 ساعة)؛ AutoReplyEngine.pickReply يستعمله. الواجهة: نبرة الرد في AutoReplyScreen.
- 2.0.1: بحث الإعدادات = LocalSettingsQuery (SettingsComponents.kt): ClickRow/SwitchRow تخفي نفسها إن لم تطابق، SettingsGroup يخفي عنوانه، SettingsSearchField أول عنصر في SettingsScreen. FailedScreen وBatchScreen بجزر (islandShape/islandColor). build.yml يرفع app/schemas كـartifact.
- 2.7.1: كل اهتزاز عبر ui/motion/Haptics (tick/confirm) فيتوقف مع «إزالة الحركات» (SimSwitch، PillNav، AlphabetBar، MessageBubble، ThreadScreen، InboxScreen). AnimatorScaleTest يحرس أن حركات Compose القياسية تتبع مقياس النظام.
- tools/ui_audit.py v3 (من android-template): حركة عبر المكوّنات، تقدّم محدد لا يُعدّ، `// ui-audit-ok: السبب` للاستثناء المقصود. النتيجة الآن: 0 في كل البنود إلا إيموجي التفاعلات (ميزة).
- 2.7.0 حركة في بقية الشاشات: ListCard (entrance + pressScale) وEmptyHint (EmptyScene) في ToolsScreens تخدم الأدوات والمجموعات؛ GroupsScreens.TonalAction؛ Starred/Folder: skeleton + EmptyScene + entrance؛ Batch: AnimatedNumber + entrance؛ Contact/Onboarding: entrance؛ Update.Ring متحرك؛ اهتزاز: إرسال رسالة جديدة، نسخ احتياطي، رفع الحد، إعادة الفاشل.
- 2.7.0 تدقيق: شاشات بلا حركة 11→1 (SettingsScreen حركته من SettingsGroup/ClickRow، والأداة تبحث عن نص في الملف). «لا تحترم إزالة الحركات» 26 إنذار نصي: الملفات تستخدم الحزمة التي تفحص الإعداد داخلها.
- 2.6.0 حركة: ui/motion (Entrance: دور لأول 8 عناصر مرة واحدة دون itemCount؛ DelayedLoading: skeleton بعد 150ms ويبقى 300ms؛ AnimatedNumber؛ pressScale)؛ components/EmptyScene + Skeletons + SharedAvatar.sharedName؛ FailedViewModel.loaded + allSent؛ SettingsNoMatch؛ BIcons 103 أيقونات وحُذفت material-icons-extended. أشرطة تقدم الوارد إرسال حقيقي: لا تُستبدل بـskeleton.
- 2.6.0 لقطات الحالات: ScreenStatesSnapshotTest → app/build/snapshots.
- 2.6.0 تدقيق ui_audit قبل→بعد: بلا حركة 13→11، ارتفاعات 31→20 (الباقي Spacer وزينة بلا نص)، ألوان 17→2 (إنذاران كاذبان من LocalBarqColors)، وصف null 15→14، spinner 7→7 (تقدم حقيقي)، إزالة الحركات 14→18 (الأداة تبحث عن نص؛ الحزمة تفحصه داخلها). ألوان الهوية الثابتة في theme/BarqBrand.
- النشر: build.yml ينشر latest-build وإصدار vX.Y.Z من main فقط (refs/heads/main)؛ الفروع تبني وتختبر فقط. سببه أن feature/ui-motion نشر 2.6.0 قبل الدمج.
- 2.5.0 مراجعة الإرسال الجماعي: domain/BulkPlan.review (أجزاء SMS، بلا اسم، دقائق حسب SendLimit) + ComposeViewModel.isBulk()/review() + حوار bulkIntro في ComposeScreen (حلّ محل needsBulkIntro).
- 2.4.0 ردود: ReplyMemoryEntity.threadId + ReplyBlockEntity (Room v7، Migration6To7)؛ ReplyIndex.addressTerm(threadId) لكل شخص + ReplyText.withoutAddress تُسقط لقب غيره؛ فهرس مقلوب (byToken/byIntent) وMAX_ROWS=20000؛ ReplyBlocklist (جاكارد ≥0.6، شامل بعد 3 نصوص)؛ ReplyEngine.block/refresh؛ ReplyLearnWorker أسبوعي (MaintenanceScheduler) يدمج الأحدث من settings.replyLearnedAt دون تكرار uses؛ ThreadScreen.SuggestionChip (ضغط مطوّل = حظر).
- بق محلول 2.4.0: لقب «حبيبي/قلبي» عالمي كان يُلحق بكل رد لكل الأشخاص (addressTerm واحد على كل الذاكرة)؛ الآن لكل threadId وتُجرَّد الألقاب من ردود غيره.
- 2.3.0 هجرة: AGP 9.5.1 + Gradle 9.6.0 + Kotlin 2.4.21 (مدمج في AGP: لا kotlin.android) + Hilt 2.60.1 + BOM 2026.09 + Core 1.19.1 + Lifecycle 2.11 + Nav 2.10.2 + androidx.hilt 1.4 + coroutines 1.11 + serialization 1.13 + KSP 2.3.14؛ compileSdk 37 (target 36). 2.2.2 كان KSP/Robolectric فقط.
- 2.2.0 أرقام: PhoneUtils.searchKey/localJoined؛ ConversationDao.inbox(+numberKey) يطابق الرقم بأي مقدمة؛ ThreadScreen/ContactScreen/InboxScreen ينسخون ويعرضون localPs (059…). جمع: ui/components/PluralText.pluralText + 16 plurals (ar كاملة zero..other، en one/other، بقية اللغات other فقط) بدل strings؛ المفاتيح الباقية %d (مثنى متعدد الأرقام) لم تُحوَّل.
- 2.1.1 نسخ رقم المرسل: ThreadScreen (شريحة الرقم تحت الاسم + ضغط مطوّل على الرأس + MessageMenu.onCopyNumber)، InboxScreen.SelectionTopBar.onCopyNumber. تنظيف lint: SDK_INT>=O محذوفة، mutableIntStateOf، SimSwitch.offset lambda، LRI/PDI بـ\u escapes، WRITE_SMS tools:ignore.
- 2.1.0 نسخ بنقرة: domain/CopyableValues (قيمة بعد «:» في آخر السطر، بريد، رمز مختلط، أرقام ≥4) ← MessageBubble.linkify (LinkAnnotation.Clickable) ← NotificationActionReceiver.copyText. بحث بفلاتر: domain/SearchFilters (فترة/اتجاه/رابط/مبلغ/رمز) + MessageDao.recent ← InboxViewModel.searchFilters ← InboxScreen.SearchFilterChips (زر Tune). التصنيف (Classifier + شرائح الفئات) كان موجوداً ولم يتغير.
- 2.1.0 تعلّم من التصحيح: ThreadViewModel.insertSuggestion يحفظ الشريحة المختارة؛ بعد الإرسال ReplyEngine.onSuggestionEdited ينقص uses للشريحة (ReplyDao.demote/deleteSpent) ويزيد الرد المعدّل. مسافات: contentPadding للمحادثة، ConversationRow 14dp، فقاعة 10dp.
- 2.0.0 واجهة المحادثة: MessageBubble(joinsOlder, joinsNewer) + MessageEntity.joins (3 دقائق، نفس اليوم والطرف)؛ فقاعة الصادر في الداكن = primaryContainer.
- 1.9.3 سلة الرسائل: جدول trashed_messages (Room v6، Migration5To6، TrashDao). ConversationRepository.deleteMessages ينقل الرسائل النهائية (INBOX/SENT/FAILED) إلى السلة ويحذفها من messages ومن مخزن النظام؛ restoreMessages يعيد إدراجها (provider.insertSms + threadIdFor إن اختفت المحادثة)؛ deleteTrashedForever/purge/empty. الواجهة: FolderScreen قسم bin_messages (يعيد استخدام ConversationRow عبر asRow). بق محلول: حذف رسالة منفردة كان نهائياً ولا يظهر في السلة.
- 1.9.0 الأمان: لا يُحفظ رد فيه رقم/رابط/@/اسم الجهة؛ يُتعلَّم فقط من محادثة مع شخص واحد وجهة PERSONAL قابلة للرد؛ ردود autoReply لا تُستخدم للتعلّم؛ الوضع LEARNED لا يرد إطلاقاً على غير PERSONAL.
- 1.9.0 اختبار: MigrationTest.smartRulesBecomeTheReplyMemory (4→5 بلا ملفات schemas)؛ ReplyBrainTest. app/schemas غير مُلتزَم في git فاختبار «كل نسخة محفوظة» لا يرى نسخاً قديمة.
- 1.8.1 One UI لبقية الشاشات: SettingsScaffold/StarredScreen/FolderScreen = LargeTopAppBar + islandColor؛ لم يُحوَّل بعد: ContactScreen، ComposeScreen، Health/Crash/Developer (شاشاتها المستقلة)، ThreadScreen الكامل.
- 1.8.0 شريط الكبسولة: يُرسم في BarqNavHost (ثابت على INBOX/STARRED/ARCHIVE/SETTINGS فقط)، مفتاح AppSettings.pillNav (إعدادات ← المظهر، ومحفوظ في النسخ)، المحتوى يحجز LocalBottomBarInset، انتقال بين التبويبات تلاشٍ (tabSwap).
- 1.8.0: ui/theme/Theme.kt (islandColor/islandShape)، ui/components/PillNav + SharedAvatar، ui/icons/BIcons، util/LocaleHelper + ui/settings/LanguageDialog، res/values-xx (es fr pt ru zh hi bn ur: 558 مفتاحاً، 290 مترجمة والباقي إنجليزي)، drawable/ic_flag_*، اختبار LocalizationTest. barq_rtl للاتجاه (ar وur)، barq_arabic لنص التفاعلات.
- docs/: PROJECT_CONTEXT.md، PHASE3_PLAN.md، PUBLISHING.md، releases/vX.Y.Z.md

## Versions
- 1.0 أساس · 1.1 جهات · 1.2 بحث وقوائم · 1.3 محرك إرسال · 1.4 بوابة ومجموعات · 1.5.0 قفل وExcel ومفضلة (DB 4) · 1.5.1 Noto · 1.5.2 حد 6 ساعات · 1.6.0 غير المقروءة (أخضر) · 1.6.1 فاشلة/سحب/اتصال · 1.7.0 تحديث داخلي (أخضر) · 1.8.0 One UI + شعار + 10 لغات (أخضر، لم يُجرَّب على الجوال)

## Decisions
- 2.11.0 الإرسال: «الإطلاق المباشر» (settings.directSend، مطفأ افتراضياً، يتطلب رفع الحد): sendPlan() في SendDrainer يعطي نافذة 64 وبلا فاصل ويتجاوز حد أندرويد = الراديو مملوء على أقصى طاقته. الخطر: حظر الشريحة (قرار ساجد مقبول). المفتاح في SendLimitScreen (قسم limit_behaviour)، معطّل ما لم يُرفع الحد. اختبار SendPlanTest.
- 2.11.0 التمرير: InboxScreen يستعيد موضع القائمة بأمان بعد وصول الصفحات المخزّنة؛ تغيير الفئة/غير المقروء/فلاتر البحث يمرّر للأعلى صراحةً.
- 2.10.1 حدود النظام: ui/components/SystemBarsFrame.kt (حزام علوي statusBandColor أغمق من الرأس، سفلي navBandColor = barColor، هوامش جانبية آمنة، consumeWindowInsets)، LockStatusBand/LockNavBand لشاشة القفل، sheetInsets() للأوراق. الإثبات SystemBarsTest ولقطات bars-*.png.
- 2.10.0 الإطار: ui/components/ContentSheet.kt (`Modifier.contentSheet(padding)`) + `barColor()` = surfaceContainerHighest: كل Scaffold لونه barColor والمحتوى لوح background بزوايا Island. PillNav راسٍ (72dp) لا عائم. MainActivity يضبط SystemBarStyle حسب وضع برق (isBarqDark) والقفل.
- 2.10.0 التعلّم: domain/PhraseModel.kt (تكملة الجملة، في الذاكرة، من MessageDao.writtenByMe) ← ReplyEngine.complete ← ThreadViewModel.completions ← Composer.completions. ReplyEngine.catchUp (بدل rebuildIfEmpty): replyLearnVersion < LEARN_VERSION يعيد القراءة كاملة، وإلا الجديد كل يوم؛ replyClearedAt حدّ المسح. الرسائل المتتابعة ReplyPairing.continues. لا تعلّم من batchId/fromOtherApp/broadcastBodies. LearnedRepliesScreen (Routes.LEARNED_REPLIES).
- 2.10.0 الإعدادات: reclassify(personalToo) بعد تغيير قاعدة أو فلتر المزعج؛ templatesSeeded؛ SettingsViewModel.working للنسخ؛ AppLock.prompt يهبط إلى ANY. اختبار SettingsWorkTest يبني الشاشات والـViewModels الحقيقية بقاعدة بيانات (لقطات s-*).
- 2.9.0 الواجهة «نقي»: DESIGN.md هو المرجع. Theme.kt (ألوان، Plex، BarqShape الزوايا الوحيدة، islandColor = surfaceContainer). InboxScreen: SearchField في topBar مع InboxMenu، FilterChips/CategoryChip؛ صفوف مسطحة. pillNav افتراضه false.
- 2.9.0 الإعدادات: SettingsSection (LOOK, MESSAGES, TOOLS, SECURITY, BACKUP, ABOUT) + Routes.settings(section)؛ SettingsScreen(section=null) يعرض الأقسام، ومع البحث كل الصفوف. RowDivider يرسم الفراغ وزوايا البلوكات. الرد التلقائي انتقل من DeveloperScreen إلى TOOLS.
- 2.9.0 المحادثة: ThreadViewModel.newFrom (يُقرأ قبل markRead عبر newFromReady) ← NewMessagesDivider؛ الوقت خارج الفقاعة، quiet = joinsNewer. ConversationRow.onCopyCode ← OtpDetector على المقتطف. لقطات n-* في ScreenStatesSnapshotTest.
- 2.8.1 الاستقبال: sms/IncomingJournal.kt (files/incoming، ملف لكل رسالة قبل أي فحص، يُحذف بعد التخزين) ← IncomingProcessor.onSms/retryPending (عند بدء العملية ومع كل رسالة)؛ retry يفحص MessageDao.findIncoming وprovider.hasIncomingSms فلا تكرار. util/Receivers.goAsync لا يقطع العمل بعد 9 ثوانٍ، يحرّر المستقبِل فقط.
- 2.8.1 CI: Unit tests قبل خطوات النشر وبلا continue-on-error (إعادة واحدة للشبكة)؛ فشلها يوقف النشر. Lint وحده continue-on-error.
- 2.8.1 الواجهة: ToNewestButton (ThreadScreen)؛ deleteSelected مع تراجع، confirmDelete عند إيقاف السلة، confirmBlock؛ SearchQuickBar فوق المحادثات (quickOnly/narrowed)، HITS_LIMIT=500؛ localDigits (Common.kt) لكل العدّادات.
- 2.8.0 المكان في المحادثة: data/ThreadPositions.kt (SharedPreferences thread_positions: messageId:offset:newestId، حد 400)؛ ThreadViewModel.restoreIndex يُلغى إن تغيّرت أحدث رسالة؛ ThreadScreen يحفظ عند ON_STOP والخروج. التسخين: ConversationRow.onPressStart ← InboxViewModel.warm ← MessageDao.warmThread.
- 2.8.0 البحث: InboxViewModel.hitThread/shownHits + SearchQuickBar (مدة + أشخاص)؛ المسار thread/{id}?focus=&q= يحمل الكلمات، MessageBubble(marks) يضيئها بـTextNorm.fold1to1. الروابط LinkSheet (فتح/نسخ/مشاركة) في PhoneSheet.kt.
- 2.8.0 الأرقام داخل الرسائل: domain/PhoneUtils.kt `PhoneSpans` (9–15 رقماً تبدأ بـ0 أو + أو 00)، MessageBubble.linkify يقدّمها على الروابط والقيم القابلة للنسخ ويعرض اسم المحفوظ (lookupCached)، ui/thread/PhoneSheet.kt لوحة نسخ/اتصال/رسائل/حفظ أو فتح جهة الاتصال.
- التحديث الداخلي (1.7.0): data/update/{UpdateChecker,UpdateManager,UpdateDownloadService,UpdateInstallReceiver,UpdateNotifications}، ui/update/UpdateUi.kt (UpdateLayer)؛ APK في files/updates ويُحذف في UpdateManager.restore() عند بدء البرنامج؛ CI ينشر version.json مع الإصدار.
- Room مصدر حقيقة الواجهة + مزامنة مع content://sms تحت providerLock (منع التكرار).
- Receivers عبر EntryPoint لا حقن حقول.
- AGP 8.13.2 وHilt 2.58 عمداً (AGP 9 يغيّر نموذج البناء).
- خدمة dataSync يجب أن تعالج onTimeout (أندرويد 15+).
- رفع zip يضيف ويستبدل ولا يحذف: الملف المحذوف يُستبدل بملف فارغ (سطر package فقط).
- نص واجهة جديد يُضاف في values و values-en بنفس الاسم. تغيير جدول Room = رفع version + Migration + اختبار.
- الرفع من الجوال فقط، الأسرار الأربعة موجودة، المفتاح خارج المستودع.

## Details (PROJECT_CONTEXT 4/11/13)
- Room: v5 (Migration1To2، 2To3، 3To4، 4To5؛ ممنوع fallbackToDestructiveMigration). جداول: conversations، messages (+FTS4 messages_fts على searchText مطبّع عربياً)، send_groups(+members)، blocked_*، category_rules، templates، auto_reply_log، reply_memory (incoming/reply/uses/lastUsed).
- box: INBOX=1 SENT=2 OUTBOX=4 FAILED=5 QUEUED=6.
- مسار الإرسال: SendEngine ← OutgoingRepository.enqueue ← SendQueue/BulkSendService ← SendDrainer ← SmsSender ← SmsStatusReceiver.
- البوابة (1.4.0): POST /send، مفتاح X-Api-Key، منفذ 8080، شبكة محلية فقط، لوحة ويب assets/gateway.html، متوافقة مع SMS Sendr (بوت المالك).
- وضع المطوّر: 3 ضغطات على سطر الإصدار. خط Readex Pro.
- المالك: يعمل من الهاتف فقط، يجمع المشاكل ثم يقول «ابدأ»، لهجة شامية.
- الأرقام الفلسطينية ← 05x (PhoneUtils.localPs)؛ matchKey آخر 9 خانات.

## Solved bugs (never reintroduce)
- 2.11.0 القائمة تقفز للنص عند الرجوع من محادثة: السبب استعادة الموضع بالرقم فتُقصقص على أول صفحة محمّلة. الحل في InboxScreen: لا نحفظ الموضع حتى ننتهي من الاستعادة (restored gate)، والاستعادة تنتظر وصول الصفحات المخزّنة حتى count>target بسقف زمني ثم scrollToItem. لا تُعِد الحفظ قبل الاستعادة.
- 2.10.1 حدود النظام: المحتوى كان يُرسم تحت الساعة والبطارية وتحت أزرار التنقل. الآن SystemBarsFrame في MainActivity بحزامين صلبين ويستهلك الحدود؛ لا تقرأ WindowInsets.statusBars/navigationBars في شاشة، والأوراق `sheetInsets()`، والحوار الكامل داخل SystemBarsFrame (يحرسه SystemBarsTest).
- 2.10.0 reply_memory.incoming مفتاح جاهز: لا تمرّره على ReplyText.key ثانية (الجذر يتغير: «والدين» ← «دين»)؛ الحذف من القائمة عبر ReplyEngine.forget.
- 2.10.0 الاقتراح قد يكون لرسالتين مدموجتين (ReplyEngine.burst): الحظر والتصحيح يأخذان النصّين معاً.
- 2.10.0 تكملة الجملة: عبارة كُتبت لشخص واحد لا تظهر إلا في محادثته (PhraseModel.SHARED). بناء النموذج في AppScope لا في الشاشة.
- 2.10.0 reclassify بلا قاعدة مطابقة يغيّر أحدث رسالة فقط لا التاريخ كله، ويعمل في AppScope.
- 2.9.0 أول عنصر في قائمة الوارد (key = "top"، ارتفاع 1dp) مرساة: بدونه تُدرَج الشرائح وشريط البحث فوق الظاهر فلا تُرى. لا تحذفه ولا تجعله 0dp.
- 2.9.0 روابط الأرقام داخل الفقاعة المرسلة بلون المحتوى لا primary (الفقاعة نفسها primary). quiet لا يشمل رسالة فشل تسليمها أو أرسلها تطبيق آخر.
- Solved bug (2.2.1) InboxScreen انهيار IndexOutOfBounds "index N in ItemSnapshotList of size N": السبب convCount خارج LazyColumn (قيمة قديمة)؛ الإصلاح: اقرأ pagingItems.itemCount داخل محتوى LazyColumn دائماً، ولا تمرّره كمتغير من التركيب.
- بناء 1.7.0: serialization 1.13/coroutines 1.11 تتطلبان Kotlin 2.4؛ حُلّت في 2.3.0 بالانتقال إلى Kotlin 2.4.21. لا تُرجِع Kotlin دون إرجاعهما.
- «لا يظهر تحديث»: المستودع private فيرجع 404 لأي طلب بلا دخول (api وgithub.com)؛ يلزم مستودع عام. الفحص الآن 3 طبقات (version.json ← تحويل /releases/latest ← API) ويعرض السبب؛ المقارنة versionName ثم versionCode.
- سجل المكالمات يفتح المحادثة المفتوحة: launchSingleTop على thread/{id}؛ احذف المفتوحة قبل navigate (BarqNavHost).
- السحب ينفَّذ باللمسة: سرعة السحبة؛ فحص الإزاحة 45% داخل confirmValueChange (SwipeableRow).
- القائمة تقفز لأعلى بعد الرجوع: Paging فارغ لحظة الاستعادة؛ scrollIndex في InboxViewModel.
- بناء #4: ملف محذوف بقي في المستودع (MessageRepository.kt) وكسر البناء؛ الحل ملف فارغ.
- بناء #8: latestIncoming معرّفة مرتين في MessageDao (Conflicting overloads)؛ احذف المكرر.
- متغير Paging باسم items يتعارض مع items(): استعمل pagingItems.
- زر «رسالة» من الجهات كان يفتح compose بدل المحادثة (حُلّ في 1.2.0 عبر threadResolver).
- Solved bug (2.8.0) نتيجة البحث «تعلق بنص الطريق»: placeholders بارتفاع صفر + skeleton يبقي العدد 0 لحظة scrollToItem ثم focusDone يمنع الإعادة. الإصلاح: ui/thread/SettleOn.kt (`LazyListState.settleOn`) ينتظر العنصر وجيرانه ويثبّته في المنتصف، وplaceholder بارتفاع 64dp، ولا entrance عند فتح رسالة. لا تُرجِع scrollToItem المجرّد ولا `?: return@items`. اختبار SettleOnTest.

- Solved bug (2.8.1) رسالة واردة قد تضيع: goAsync كان يلغي العمل بعد 9 ثوانٍ ويبلع الخطأ قبل التخزين. لا تُرجِع withTimeoutOrNull حول العمل نفسه.

## Open issues
- لا يوجد docs/code-index.md (مطلوب في بروتوكول المالك).
- ترحيل AGP 9 + compileSdk 37 مؤجل (يفتح Hilt 2.60 وCompose 1.12 وKotlin 2.4).
- MMS والشريحتان لم تُختبرا. استعادة نسخ أندرويد قد لا تعمل خارج Play.
- أفكار غير منفّذة فعلاً: MMS صادر اختياري، اختبارات Compose UI (البحث داخل المحادثة والإحصائيات منفّذان).
- ملفات يحذفها المالك يدوياً (اختياري): res/drawable/ic_star.xml.
