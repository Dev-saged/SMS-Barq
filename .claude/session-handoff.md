# session-handoff

## State (2026-12-23)
- main = 2.6.0، منشور v2.6.0 وlatest-build من main (بناء + Unit tests + Lint خضراء بقراءة السجل). feature/ui-motion مدموج.
- 2.6.0: حزمة الحركة ui/motion، دخول متتابع لأول 8 عناصر مرة واحدة، ضغط حي، skeleton متأخر 150ms، حالات فارغة (EmptyScene)، اسم وصورة مشتركان بين الوارد والمحادثة، أرقام متحركة، اهتزاز عند الإرسال وعند نجاح الدفعة فقط، 103 أيقونات BIcons بدل Material، ارتفاعات تكبر مع الخط 200%، ألوان الهوية في theme/BarqBrand.
- 2.5.0 مراجعة قبل الإرسال الجماعي؛ 2.4.x ردود لكل شخص + «لا تقترح هذا» + ذاكرة 20000 (Room v7)؛ 2.3.0 هجرة AGP 9. التفاصيل في docs/repo-map.md.

## Decisions
- النشر من main فقط (build.yml: refs/heads/main). الفروع تبني وتختبر ولا تصل للمستخدمين.
- أشرطة التقدم في الوارد (إرسال جماعي، بوابة، تطبيق آخر) وفي التحديث تقدّم حقيقي: لا تُستبدل بـskeleton.
- contentDescription = null الباقي زخرفي (أيقونة بجانب نص). إيموجي التفاعلات ميزة مقصودة.
- الانتقال المشترك للصورة والاسم فقط، لا للصف كاملاً (يتعارض مع انزلاق الشاشة).

## Open issues
- لا شيء من 1.7.0 إلى 2.6.0 جُرّب على جهاز حقيقي: الحركة والاهتزاز وTalkBack والوضع الداكن غير مرئية. لقطات المكوّنات فقط (ScreenStatesSnapshotTest → app/build/snapshots).
- 11 شاشة بلا حركة خاصة بها (منها ComposeScreen، UpdateUi، ToolsScreens، HealthScreens).
- ui_audit يعدّ «حركة لا تحترم إزالة الحركات» بالبحث عن نص؛ الملفات التي تستخدم الحزمة تظهر خطأً (18).
- plurals متعددة الأرقام ما زالت strings. لا اختبار آلي لـReplyEngine.onSuggestionEdited.
- 13 فرعاً قديماً مدموجاً على GitHub لم تُحذف (تنتظر قرار ساجد).

## Next step
- انتظار تجربة ساجد لـ2.6.0 على جهازه. إن ظهرت مشكلة: إصلاح على فرع ثم دمج، أو إعادة نشر 2.5.0 برقم أعلى.
- البناء المحلي: --max-workers=1، Xmx2400m، kotlin in-process (الذاكرة 7GB).
- تنبيه CI: Unit tests وLint continue-on-error؛ اقرأ السجل (grep "tests completed|FAILED|What went wrong").
- عند تغيير مخطط Room: Migration جديد ثم التزام app/schemas من artifact «Barq-schemas».
