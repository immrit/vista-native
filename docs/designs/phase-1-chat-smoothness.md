# فاز ۱: بهینه‌سازی سرعت، روانی و ایزوله‌سازی IME در چت و زیرساخت‌های مشترک (`vista_native`)

*   **Author:** ahmad
*   **Status:** Proposed (Revised Post-EGM Review — Ready for Implementation)
*   **Date:** 2026-12-25

--------------------------------------------------------------------------------

## Overview

این سند طراحی فنی **فاز ۱** بهینه‌سازی عملکرد اپلیکیشن اندروید `vista_native` (Kotlin / Jetpack Compose / Room / Hilt / OkHttp / Coil `2.6.0`) است. محدوده این فاز شامل صفحات **`ConversationListScreen`**، **`MessageDetailScreen`** و **`VistaShell`** و زیرساخت‌های مشترک آن‌ها (`VistaGlass`، `VistaApplication`، `InternalAuthorizationInterceptor`، `OfflineFirstChatRepository` و `MessagesViewModel`) است.

**قید بصری:** طراحی **Liquid Glass (`VistaGlass`)** حفظ می‌شود و به سطح تخت یا نیمه‌شفاف ساده تبدیل نمی‌شود. تمام تغییرات این فاز فقط پاس‌های اضافی GPU، محاسبات بلااستفاده شیدر، رمزگشایی تکراری و هزینه layout/recompose در انیمیشن کیبورد را حذف می‌کنند.

**چارچوب اجرایی:** فقط **Waves 0–3** در این سند پوشش داده می‌شوند — بدون تغییر schema در `ChatDatabase`، بدون افزودن کتابخانه خارجی جدید (`dependencyLocking { lockAllConfigurations() }` روی همه ۱۶ ماژول فعال است)، بدون ماژول `:baselineprofile` و بدون تغییر در `vista-backend`.

--------------------------------------------------------------------------------

## The Problem

بررسی مستقیم کدبیس `vista_native` چهار دسته گلوگاه مشخص را نشان می‌دهد که میزان اثر هرکدام پیش از تغییر و پس از آن با خط پایه `Wave 0` سنجیده خواهد شد:

1.  **هزینه اضافی رندر در `VistaGlass` و `VistaShell`:**
    *   `vistaGlassHalo` در [VistaGlass.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L601-L626) در هر رسم یک `nativeCanvas.saveLayer` تمام‌عرض با `BlendMode.DstIn` و `restore()` اجرا می‌کند.
    *   `LIQUID_GLASS_AGSL` ([VistaGlass.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L839-L859)) در سطح داخلی صاف شیشه (`sdRaw <= -thickness`) همچنان ۳ بار `sdfRect`، `sqrt`، `normalize` و `refract` اجرا می‌کند، در حالی که جابه‌جایی refraction در این ناحیه صفر است.
    *   `VistaGlassState.invalidate()` ([VistaGlass.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L98-L104)) با آستانه زمانی `15L` ms (`uptimeMillis`) محدود شده است؛ روی نمایشگر `120Hz` (دوره `8.3ms`) نرخ به‌روزرسانی بلور به `~60Hz` و روی نمایشگر `90Hz` (دوره `11.1ms`) به `~45Hz` کاهش می‌یابد.
    *   `VistaShell.kt` ([خطوط ۴۶۳–۵۱۸](file:///E:/vista_native/feature/shell/src/main/java/ir/coffevista/vista_native/features/shell/VistaShell.kt#L463-L518)) کل `NavHost` را زیر `vistaGlassSource` می‌پوشاند و `ConversationListScreen` ([ChatScreens.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L514-L680)) یک `vistaGlassSource` داخلی دوم روی محتوای لیست دارد (ضبط تو در تو).
    *   `shadowPaint` با `BlurMaskFilter` داخل `ClipOp.Difference` روی هر draw بازاجرا می‌شود ([VistaGlass.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L241-L254))؛ `overscan` با سقف ثابت `14px` ([خط ۳۰۲](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L302)) و `12px` ([خط ۴۸۶](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L486)) روی صفحه‌های `xxxhdpi` باعث برش لبه blur می‌شود؛ خطاهای `RuntimeShader` ([خطوط ۷۷۴–۷۷۷ و ۸۰۴–۸۰۶](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L804-L806)) بدون لاگ بلعیده می‌شوند؛ و `rememberVistaGlassBlurSupported()` تغییر زنده `isPowerSaveMode()` را دنبال نمی‌کند.
2.  **هزینه رندر و layout در انیمیشن کیبورد (IME):**
    *   `MessageDetailScreen` از `LazyColumn(reverseLayout = true)` استفاده می‌کند ([ChatScreens.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L2642)) و `WindowInsets.ime.getBottom(density)`، `isImeVisible` و `navigationBars` را در ریشه تابع می‌خواند ([خطوط ۲۰۱۶–۲۰۴۷](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L2016-L2047))؛ همچنین `imeBottomDp` در خطوط [۳۲۵۴–۳۲۵۶](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L3254-L3256) و [۳۳۱۳](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L3313) نیز خوانده می‌شود.
    *   `Spacer(Modifier.height(imeBottomDp))` ([خط ۳۳۴۴](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L3344)) داخل همان `Column` قرار دارد که `vistaGlassHalo.matchParentSize()` ([خط ۳۱۰۹](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L3109)) آن را می‌پوشاند؛ هنگام باز شدن کیبورد، هالوی blur روی ~۳۵۰–۴۰۰dp پیکسل پنهان پشت کیبورد رشد می‌کند و `drawWithCache` در هر فریم بازسازی می‌شود.
    *   `onSizeChanged` مقدار `composerHeightDp` را در هر فریم تغییر می‌دهد و `contentPadding.bottom` لیست ([خط ۲۶۴۷](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L2647)) را در هر فریم بازاندازه‌گیری می‌کند؛ هم‌زمان `LaunchedEffect(isImeOpen, imeBottomDp.value)` در هر تغییر پیکسلی coroutine قبلی را لغو و یک `delay(80)` جدید می‌سازد.
3.  **رمزگشایی و invalidation تکراری در چت و اینباکس:**
    *   در [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L716-L727)، `distinctUntilChanged` فیلد `replyToContentCiphertext: ByteArray?` را مقایسه نمی‌کند؛ در هر چتی که حداقل یک ریپلای غیر-null دارد، هر نوشتن روی جدول `chat_message` (شامل پیشرفت آپلود از طریق `advanceMessageTransferProgress` و `updateMessageTransfer` در [ChatDatabase.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/local/ChatDatabase.kt#L606-L629)) باعث رمزگشایی و map دوباره تمام پیام‌ها می‌شود.
    *   در `observeConversations` ([خطوط ۲۲۷–۲۶۰](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L227-L260))، با هر پکت `typing` تمام پیش‌نمایش‌های اینباکس دوباره رمزگشایی می‌شوند و در هر `subscribe` یک `purgeDuplicateConversations` اجرا می‌شود.
    *   `MessagesViewModel.bind()` ([خطوط ۱۵۷–۲۱۸](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/messages/MessagesViewModel.kt#L157-L218)) ۵ فیلد سشن/تنظیمات/گیف مقداردهی‌شده در `init` را بازنویسی می‌کند و وضعیت چت قبلی (`optimisticPendingMessages` و ...) را پاک نمی‌کند؛ `forwardTargetsObserver` ([خطوط ۲۸۴–۲۸۹](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/messages/MessagesViewModel.kt#L284-L289)) کل اینباکس را در هر چت باز زنده نگه می‌دارد؛ و `evaluateAutoDownloads()` روی هر تیک پیشرفت دانلود اجرا می‌شود.
4.  **سربار زیرساخت مشترک (`Keystore`، `Interceptor`، `Coil` و `ChatScreens`):**
    *   [VistaApplication.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/VistaApplication.kt#L96-L138) و [getOrCreateSessionCredsKey](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/VistaApplication.kt#L211-L230) در هر درخواست HTTP بدون کش و بدون قفل `@Synchronized` به `AndroidKeyStore` مراجعه می‌کنند و در خطای encrypt با `?: return` بی‌صدا متوقف می‌شوند.
    *   [InternalAuthorizationInterceptor.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/InternalAuthorizationInterceptor.kt#L55-L77) روی هر درخواست هدرهای ثابت دستگاه را `sanitize` می‌کند و خطای خواندن توکن ([خط ۱۰۵](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/InternalAuthorizationInterceptor.kt#L105)) را بدون لاگ رد می‌کند.
    *   `.crossfade(true)` سراسری در Coil ([VistaApplication.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/VistaApplication.kt#L155)) روی تامبنیل‌های بازیافتی در اسکرول سریع انیمیشن اضافی اجرا می‌کند.
    *   در `MessageDetailScreen`: `animateColorAsState` برای هر آیتم مرئی ساخته می‌شود ([خط ۲۷۰۲](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L2702))، `visibleItemsInfo.map { it.index }` در هر فریم اسکرول لیست می‌سازد ([خطوط ۲۵۱۴–۲۵۲۱](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L2514-L2521))، `renderItem.messages.map(Message::stableKey)` درون `itemsIndexed` اجرا می‌شود ([خط ۲۶۶۳](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L2663))، `selectedMessages` کل لیست را اسکن می‌کند ([خط ۳۳۹۴](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L3394))، و `.blur(animateDpAsState)` روی مدیا در لیست اجرا می‌شود ([خطوط ۷۱۹۸ و ۷۳۱۷](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt#L7198)).

--------------------------------------------------------------------------------

## Goals

*   **G1 — خط پایه قابل تکرار (Wave 0):** افزودن بیلدتایپ `benchmark` (`betaDirectBenchmark` با `applicationId = ir.coffevista.vista_native.beta` و `<profileable android:shell="true" />`) و ثبت `gfxinfo framestats`، اسکرین‌شات‌های مرجع Light/Dark/RTL و trace های synchronous روی امولاتور پیش از تغییرات Waves 1–3.
*   **G2 — حذف رمزگشایی و invalidation اضافه (Wave 1):** `0` رمزگشایی `toDomain(cipher)` در `observeMessages` روی تیک آپلود رسانه یا نوشتن روی چت دیگر (شامل چت‌های دارای ریپلای غیر-null)، `0` رمزگشایی مجدد پیش‌نمایش اینباکس روی پکت `typing`، حفظ ۵ فیلد `init` در `MessagesViewModel.bind()` بدون نشت بین چت‌ها/حساب‌ها، و حذف مصرف `state.downloads` از ریشه لیست و صف صوت/مدیا.
*   **G3 — حذف سربار Keystore و Interceptor و Coil (Wave 1):** `0` فراخوانی تکراری Keystore Binder IPC برای خواندن `SecretKey` و توکن سشن پس از اولین بارگذاری، حذف race condition ایجاد کلید، sanitize یک‌باره `DeviceMetadata` در زمان ساخت، و حذف `.crossfade(true)` سراسری Coil.
*   **G4 — بهینه‌سازی `VistaGlass` با حفظ ظاهر Liquid Glass (Wave 2):** `0` فراخوانی `nativeCanvas.saveLayer` در `vistaGlassHalo` (جایگزینی با یک خط لوله واحد `1/4×` Offscreen Masked `GraphicsLayer` برای کل API 31+)، early-out روی بدنه داخلی صاف در `LIQUID_GLASS_AGSL` (`sdRaw <= -thickness`)، حذف ضبط تو در توی `vistaGlassSource` بین `VistaShell` و `ConversationListScreen`، همگام‌سازی Vsync به‌جای `15L` ms، `overscan` مبتنی بر `3σ` و clamp هر ضلع، مشاهده زنده `ACTION_POWER_SAVE_MODE_CHANGED`، کش سایه per-modifier و `ColorMatrix`، و ثبت یک‌باره خطای AGSL با `Log.w`. معیار بصری: تطابق رنگ‌افزایی، لبه refraction و محوشدگی گرادیانت با اسکرین‌شات مرجع Wave 0 (به‌جز رفع برش لبه `xxxhdpi` و تطابق نرخ Vsync).
*   **G5 — ایزوله‌سازی IME و حذف هات‌اسپات‌های لیست (Wave 3):** `0` بار recompose ریشه `MessageDetailScreen` در یک چرخه کامل باز/بسته شدن کیبورد، ثابت ماندن ارتفاع `vistaGlassHalo` پایین (فقط پشت نوار کامپوزر)، جابه‌جایی بدون پرش `IME ↔ EmojiPanel`، و حذف `.blur(animateDpAsState)`، `animateColorAsState` هر آیتم و تخصیص‌های هر فریم اسکرول.

--------------------------------------------------------------------------------

## Non-Goals

*   **حذف یا تخت‌سازی Liquid Glass (`VistaGlass`)** یا فریز کردن بلور حین اسکرول/IME یا کاهش `downsampleFactor` به `1/6`.
*   **افزودن ۶ انیمیشن تزئینی جدید فنری** (فشار حباب `0.97f`، چرخش دکمه ارسال/ویس، reaction pop، پرش آیکون تب، بازنویسی `Swipe-to-Reply`) — این موارد قابلیت UI جدید هستند و از فاز ۱ حذف و به PR طراحی UX جداگانه موکول می‌شوند.
*   **ایجاد `VistaGlassPerfFlags.kt` (پرچم‌های runtime دائمی)** — کامیت‌های مجزای موج‌ها + `betaDirectBenchmark` برای مقایسه A/B و rollback کافی هستند.
*   **تغییر schema در `ChatDatabase`** (بدون ارتقای `version`، بدون `LIMIT` روی `observeMessages` — موکول به Wave 4).
*   **بهینه‌سازی `GroupDetailsScreen`، `SharedMedia`، `FullscreenMediaViewerDialog`** یا تب‌های `Feed`، `Search`، `Profile`، `Services` و صفحات تودرتوی `Reels`/`Stories` (فقط تست smoke عدم پسرفت).
*   **ساخت ماژول `:baselineprofile`، افزودن کتابخانه خارجی (`Haze`، `Paging 3`، `kotlinx-collections-immutable`) یا تغییر `vista-backend`.**
*   **ساخت SPI جدید گزارش‌دهی خطا بین ماژول‌ها** (`Log.w` یک‌باره در نشست برای خطای AGSL و Keystore کافی است).
*   **تغییر تایم‌اوت‌های `InternalNetworkModule` یا افزودن `respectCacheHeaders(false)` / `allowRgb565` سراسری** تا پیش از بررسی `PolicyAwareInternalCallFactory` و `BoundedRetryInterceptor`.
*   **بازنویسی یکجای فایل‌های `ChatScreens.kt` (۱۰٬۰۸۱ خط) یا `OfflineFirstChatRepository.kt` (۴٬۸۰۵ خط).**

--------------------------------------------------------------------------------

## Open Questions

*   **Q1 — `PolicyAwareInternalCallFactory` و `BoundedRetryInterceptor`:** پیش از Wave 4 باید برای بودجه retry و جداسازی تایم‌اوت متادیتا از مدیا بررسی شوند.
*   **Q2 — دستگاه فیزیکی میان‌رده:** چون فعلاً گوشی فیزیکی متصل نیست، اندازه‌گیری امولاتور فقط گیت پروکسی است. تأیید نهایی روی حداقل یک گوشی فیزیکی اندروید ۱۲–۱۴ (`60Hz`: `p95 ≤ 16.6ms`، `90Hz`: `p95 ≤ 11.1ms`، یا `120Hz`: `p95 ≤ 8.3ms`، نرخ jank `< 5%`) پیش از انتشار نهایی باز می‌ماند.
*   **Q3 — انتقال `ChatDatabase` به `:core:database` و `exportSchema = true`:** خارج از Waves 0–3 است و فقط در صورت نیاز به تغییر schema در Wave 4 تصمیم‌گیری می‌شود.

--------------------------------------------------------------------------------

## Critical User Journeys (CUJs)

### CUJ 1: باز کردن چت دارای ریپلای و آپلود/دانلود فعال
*   **Given:** کاربر وارد حساب شده و یک چت با صدها پیام (شامل ریپلای‌های دارای `replyToContentCiphertext` غیر-null) در `ChatDatabase` دارد و یک آپلود یا دانلود مدیا در جریان است.
*   **When:** کاربر از `ConversationListScreen` روی آن چت می‌زند و `MessageDetailScreen` باز می‌شود.
*   **Then:** پیام‌ها بدون انتظار برای شبکه نمایش داده می‌شوند، فیلدهای سشن/تنظیمات/گیف ریست نمی‌شوند، پیام‌های pending چت قبلی نشت نمی‌کنند، و تیک‌های پیشرفت آپلود/دانلود باعث باز-رمزگشایی `observeMessages` یا recompose کل صفحه چت نمی‌شوند.

### CUJ 2: اسکرول سریع در اینباکس و چت همراه با پکت `typing`
*   **Given:** کاربر روی نمایشگر `60Hz`، `90Hz` یا `120Hz` با فعال بودن `VistaGlass` در `ConversationListScreen` یا `MessageDetailScreen` اسکرول می‌کند و پکت‌های `typing` می‌رسند.
*   **When:** محتوا از زیر هدر و نوار کامپوزر عبور می‌کند.
*   **Then:** نرخ به‌روزرسانی شیشه همگام با Vsync نمایشگر است (بدون افت ناشی از آستانه `15L` ms)، `vistaGlassHalo` هیچ `nativeCanvas.saveLayer` اجرا نمی‌کند، پکت `typing` باعث رمزگشایی مجدد پیش‌نمایش مکالمات نمی‌شود، و در `ConversationListScreen` ضبط تو در توی `vistaGlassSource` وجود ندارد.

### CUJ 3: باز و بسته شدن کیبورد و جابه‌جایی `IME ↔ EmojiPanel`
*   **Given:** کاربر در `MessageDetailScreen` است (چت کوتاه ۲ پیامی یا چت بلند ۵۰۰ پیامی)، روی API 24–29، API 30–34 یا API 35–36.
*   **When:** روی فیلد پیام می‌زند، بین کیبورد و پنل ایموجی سوییچ می‌کند، پیام چندخطی تایپ می‌کند، و کیبورد را می‌بندد.
*   **Then:** در فریم‌های میانی انیمیشن IME ریشه `MessageDetailScreen` `0` بار recompose می‌شود، هالوی `vistaGlassHalo` پایین فقط پشت نوار کامپوزر باقی می‌ماند، رشد ناشی از چندخطی شدن متن/بنر ریپلای همچنان روی آخرین پیام را نمی‌پوشاند، در چت کوتاه پیام‌های ابتدای لیست زیر هدر پنهان نمی‌شوند، و روی API 24–29 دوطبقه شدن ارتفاع `EmojiPanel + IME` رخ نمی‌دهد.

### CUJ 4: جابه‌جایی بین تب‌های `VistaShell` و تغییر زنده Power Save
*   **Given:** کاربر در `VistaShell` بین تب‌های `Feed`، `Search`، `Chat`، `Profile` و `Services` جابه‌جا می‌شود.
*   **When:** Power Save Mode در حین اجرا روشن و خاموش می‌شود.
*   **Then:** `rememberVistaGlassBlurSupported()` به‌صورت زنده به حالت fallback (مشابه API 24–30) تغییر می‌کند و با خاموش شدن Power Save به حالت blur برمی‌گردد؛ تب‌های `Feed`، `Search`، `Profile`، `Services` و نماهای `Reels`/`Stories` پس از حذف `.crossfade(true)` سراسری Coil پسرفت بصری ندارند.

--------------------------------------------------------------------------------

## Technical Plan (Architecture)

ترتیب اجرا کاملاً ترتیبی (`Wave 0 → Wave 1 → Wave 2 → Wave 3`) است و پایان هر موج باید **قابل کامپایل و قابل تست** باشد.

```mermaid
flowchart TD
    subgraph Wave0["Wave 0 — Measurement Harness"]
        B["create('benchmark') + profileable"]
        T["Baseline gfxinfo + Reference Screenshots + Sync Traces"]
        B --> T
    end

    subgraph Wave1["Wave 1 — Data, Crypto, Session & Coil (Green Build)"]
        R1["OfflineFirstChatRepository: 1-line replyToContentCiphertext fix + decrypt before typing"]
        R2["ChatDao: filtered observeTransfers projection + discrete chat_message states"]
        R3["MessagesViewModel + ChatScreens call sites: bind() fix + lazy forwardTargets + downloadsFlow"]
        R4["VistaApplication: @Synchronized SecretKey & token cache + remove Coil crossfade(true)"]
        R5["DeviceMetadata sanitized once at creation"]
    end

    subgraph Wave2["Wave 2 — VistaGlass Single-Path Optimization"]
        G1["LIQUID_GLASS_AGSL: interior early-out (sdRaw <= -thickness)"]
        G2["vistaGlassHalo: single 1/4x offscreen masked GraphicsLayer (all API 31+)"]
        G3["VistaGlassState: Choreographer dirty latch replacing 15ms throttle"]
        G4["Child-registered content-only vistaGlassSource (ConversationListScreen -> VistaShell)"]
        G5["3-sigma per-side overscan + per-modifier shadow layer + ColorMatrix cache + live PowerSave + Log.w"]
    end

    subgraph Wave3["Wave 3 — IME Isolation & List Hotspot Fixes"]
        I1["Decouple Spacer(imeBottomDp) & EmojiPanel from vistaGlassHalo.matchParentSize()"]
        I2["WindowInsetsAnimationCompat.Callback: onStart target padding + frame translation + onEnd reconcile"]
        I3["vistaGlass draw-phase translationOffsetProvider + non-IME composer height tracking"]
        I4["EmojiPanel handoff clamp [220.dp, 55%] + snapshotFlow + API 24-29 guard"]
        I5["Remove per-item animateColorAsState, list allocs, and .blur(animateDpAsState)"]
    end

    Wave0 --> Wave1 --> Wave2 --> Wave3
```

### ۱. Wave 0 — زیرساخت اندازه‌گیری (بدون تغییر رفتاری روی پروداکشن)

*   افزودن `create("benchmark")` در بلوک `buildTypes` در `app/build.gradle.kts` (`initWith(getByName("release"))`، `isDebuggable = false`، `isMinifyEnabled = true`، `isShrinkResources = true`، `matchingFallbacks += "release"`، `signingConfig = signingConfigs.getByName("debug")`) و ساخت `app/src/benchmark/AndroidManifest.xml` با `<profileable android:shell="true" tools:targetApi="29" />`.
*   واریانت استاندارد مقایسه: `betaDirectBenchmark` با `applicationId = ir.coffevista.vista_native.beta` (بدون `applicationIdSuffix`).
*   ثبت خط پایه با `adb shell dumpsys gfxinfo ir.coffevista.vista_native.beta framestats`، اسکرین‌شات‌های Light/Dark/RTL (حالت ثابت، اسکرول، کیبورد در حال باز شدن، کیبورد باز و پنل ایموجی) و برش‌های `android.os.Trace` فقط روی بلاک‌های **synchronous** با شرط `android.os.Trace.isEnabled()` (هرگز `BuildConfig.DEBUG` چون `benchmark` دارای `isDebuggable = false` است).

### ۲. Wave 1 — حذف رمزگشایی اضافه، رفع نشت state و سربار Keystore/Coil

#### ۲.۱. اصلاح یک‌خطی `distinctUntilChanged` در `observeMessages`
*   به‌جای نوشتن مقایسه دستی ۳۷ فیلدی (که با افزودن ستون‌های بعدی در آینده drift می‌دهد)، همان الگوی `old.copy(...) == new` حفظ می‌شود و صرفاً مقایسه nullable برای `replyToContentCiphertext` اضافه می‌گردد:
    *   `sameReply = oldReply === newReply || (oldReply != null && newReply != null && oldReply.contentEquals(newReply))`
    *   `old.contentCiphertext.contentEquals(new.contentCiphertext) && sameReply && old.copy(contentCiphertext = new.contentCiphertext, replyToContentCiphertext = new.replyToContentCiphertext) == new`
*   *(حافظه میانی per-row `scan`/`HashMap` به Wave 4 موکول می‌شود و فقط اگر trace واقعی نیازش را نشان داد اضافه می‌گردد.)*

#### ۲.۲. جداسازی تیک پیشرفت آپلود از `chat_message` (بدون تغییر schema)
*   **پروجکشن بدون `ByteArray`:** تعریف `data class TransferProgressRow(val clientId: String, val progress: Float, val state: String)` تا `captionCiphertext: ByteArray` در `TransferTaskEntity` خوانده نشود و invalidation بی‌مورد تولید نکند.
*   **فیلتر فقط آپلودهای فعال در `ChatDao`:**
    ```sql
    SELECT clientId, progress, state FROM chat_transfer
    WHERE accountId = :accountId AND conversationId = :conversationId
      AND state IN ('QUEUED', 'UPLOADING')
    ORDER BY createdAtEpochMillis DESC
    ```
*   **قرارداد `ChatRepository`:** افزودن متد با بدنه پیش‌فرض برای نشکستن test fake ها:
    `fun observeTransferProgress(conversationId: String): Flow<Map<String, TransferProgressRow>> = flowOf(emptyMap())`
*   **حالت‌های گسسته روی `chat_message.transferState`:** نوشتن `chat_message.transferState` فقط در انتقال‌های گسسته (`QUEUED`، `UPLOADING` یک‌بار در شروع آپلود، `FAILED`، `CANCELLED` و `COMPLETE`) و حذف فراخوانی `advanceMessageTransferProgress` در تیک‌های میانی. داخل حباب پیام، خواندن با `.map { it[clientId] }.distinctUntilChanged()` انجام می‌شود.

#### ۲.۳. اصلاح `observeConversations`، `MessagesViewModel.bind()` و انتقال هم‌زمان `downloadsFlow`
*   **`observeConversations` (`OfflineFirstChatRepository.kt`):**
    *   حذف `scope.launch { purgeDuplicateConversations(accountId) }` از مسیر subscribe (خط `230`)؛ فراخوانی‌های مسیر نوشتن/sync (`176, 329, 478, 580`) حفظ می‌شوند.
    *   افزودن `distinctUntilChanged` روی `ConversationEntity` (شامل `lastMessageCiphertext`) و انتقال `row.toDomain(cipher)` به **قبل از** `combine(..., typing)` تا در `combine` نهایی فقط `copy(typingUserIds = ...)` روی اشیاء رمزگشایی‌شده اعمال شود.
*   **`recoveredAccounts`:** محافظت از `mediaDownloader.recover(accountId)` با مجموعه `ConcurrentHashMap.newKeySet<String>()` و **پاک‌سازی آن در خروج/تغییر حساب**.
*   **`MessagesViewModel.bind()`:**
    *   بررسی تطابق `sessionStore?.read()?.userId` با `mutableState.value.currentUserId`: در صورت تغییر حساب یا تهی بودن، کل ۵ فیلد (`currentUserId`, `currentUserDisplayName`, `settingsPreferences`, `connectionTransport`, `savedGifs`) بازخوانی/پاک می‌شوند؛ در غیر این صورت حفظ می‌شوند.
    *   پاک‌سازی/لغو وضعیت‌های چت قبلی (`failedContractActions`, `inFlightDuelPreviews`, `autoDownloadAttemptedKeys`, `loadedGroupId`, `searchJob`, `gifSearchJob`)؛ برای `optimisticPendingMessages`، کلیدبندی یا فیلتر بر اساس شناسه منطقی چت تا در فراخوانی بازگشتی `bind(canonical.id)` (`MessagesViewModel.kt:303`) پیام‌های در حال ارسال همان چت پاک نشوند.
    *   ادغام دو `mutableState.update` پشت‌سرهم در `conversationObserver` برای چت‌های محرمانه.
    *   تبدیل `forwardTargetsObserver` به اشتراک تنبل با `startObservingForwardTargets()` / `stopObservingForwardTargets()` و اتصال آن‌ها به باز/بسته شدن شیت فوروارد در همان PR Wave 1.
*   **انتقال اتمیک `downloadsFlow` (هم‌زمان در Wave 1 تا بیلد سبز بماند):**
    *   انتقال `downloads: Map<String, DownloadTask>` از `MessagesUiState` به `val downloadsFlow: StateFlow<Map<String, DownloadTask>>` روی `MessagesViewModel`.
    *   به‌روزرسانی `evaluateAutoDownloads()` (`MessagesViewModel.kt:957, 964`) برای خواندن `downloadsFlow.value`، و نگهداری `prevDownloadStates: Map<String, DownloadState>` تا `evaluateAutoDownloads()` فقط در تغییر وضعیت گسسته (نه تیک‌های پیشرفت) اجرا شود.
    *   تولید یک `completedDownloadUrisFlow: StateFlow<Map<String, String>>` مشتق‌شده با `distinctUntilChanged` برای `voiceQueue`/`musicQueue` (`ChatScreens.kt:2164`) و `activeMediaList` (`ChatScreens.kt:4437`) تا بدون وابستگی به تیک‌های پیشرفت دانلود، `dl?.localUri` حفظ شود.
    *   به‌روزرسانی امضای `MessageDetailRoute`، `MessageDetailScreen`، `MediaAlbumBubble` و `MessageBubble` برای دریافت per-message `downloadsFlow.map { it[key] }.distinctUntilChanged()` و `transferProgressFlow.map { it[clientId] }.distinctUntilChanged()`.

#### ۲.۴. کش اتمیک کلید/توکن، `DeviceMetadata` و تنظیم Coil
*   **`VistaApplication.kt`:**
    *   نگهداری یک قفل `@Synchronized` واحد حول `cachedSessionCredsKey: SecretKey?` و جفت `(rawEncryptedToken: String, decryptedToken: String)` (بدون آینه اضافه برای `sessionId`/`userId` چون `SharedPreferences` پس از بارگذاری درون حافظه است).
    *   دریافت تمام خواندن-رمزگشایی-نوشتن‌ها و `clear()` تحت همان قفل `@Synchronized` تا race condition بازگرداندن توکن logoutشده (TOCTOU) از بین برود.
    *   در صورت بروز `InvalidKeyException` / `UnrecoverableKeyException`، پاک کردن `cachedSessionCredsKey` و ثبت یک‌باره `Log.w` در نشست.
    *   در خطای `encryptSessionToken` هنگام `saveSessionCredentials()` (حفظ نوع بازگشتی `Unit`)، پاک کردن امن `KEY_SESSION_ID`/`KEY_SESSION_TOKEN`/`KEY_SESSION_USER_ID` و ثبت `Log.w` یک‌باره تا `sessionId` جدید هیچ‌گاه با توکن قدیمی ترکیب نشود؛ همچنین اگر `userId` تهی/خالی بود `KEY_SESSION_USER_ID` حذف شود.
    *   حذف `.crossfade(true)` سراسری از `ImageLoader.Builder` (`VistaApplication.kt:155`).
*   **`DeviceMetadata` و `InternalAuthorizationInterceptor.kt`:**
    *   انجام `sanitizeHeaderValue` **یک بار در زمان ساخت `cachedDeviceMetadata`** (و fallback مقادیر `Build.*` در زمان `meta == null`) به‌جای ایجاد کش مرجع در `InternalAuthorizationInterceptor`.
    *   حذف `?.` اضافه روی `deviceIdProvider` غیر-null (خط `39`) و ثبت `Log.w` یک‌باره در نشست هنگام خطای خواندن توکن (خط `105`) بدون لاگ کردن مقدار توکن.

### ۳. Wave 2 — بهینه‌سازی تک‌مسیره `VistaGlass` (حفظ کامل ظاهر Liquid Glass)

1.  **Early-out در `LIQUID_GLASS_AGSL` ([VistaGlass.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L839-L859)):**
    *   در بدنه صاف داخلی شیشه (`sdRaw <= -thickness`)، خروجی جابه‌جایی صفر است. دو خط محاسبه `ign` داخل این شاخه inline می‌شوند تا در کل سطح داخلی ۳ بار `sdfRect`، `sqrt`، `normalize` و `refract` اجرا نشوند. *(میزان صرفه‌جویی روی نوارهای عریض بالا و روی پیل‌های کوچک کمتر است؛ اثر دقیق در Wave 2 اندازه گرفته می‌شود.)*
2.  **یک خط لوله واحد `1/4×` Offscreen Masked `GraphicsLayer` برای `vistaGlassHalo` (همه API 31+):**
    *   `HALO_FADE_AGSL` در فاز ۱ ساخته نمی‌شود (به تعویق افتاده تا بعد از اندازه‌گیری این مسیر ساده).
    *   **API 31+:** استفاده از **دو** `GraphicsLayer` کوچک `1/4×` مجزا: لایه اول (`blurLayer`) فقط محتوای source را با `RenderEffect` بلور و رنگ‌افزایی ضبط می‌کند؛ لایه دوم (`maskLayer` با `CompositingStrategy.Offscreen`) `drawLayer(blurLayer)` + `tint` (`topTintBrush` یا `tintColor`) + `drawRect(alphaGradient, blendMode = BlendMode.DstIn)` را انجام می‌دهد تا بلور روی لبه ماسک پخش نشود. رسم نهایی یک `drawLayer(maskLayer)` با مقیاس `invDownsample` است (`0` `nativeCanvas.saveLayer` تمام‌عرض، و **کاهش تعداد پیکسل ماسک به `1/16`** نسبت به `1×`).
    *   **API 24–30:** حفظ `drawRect(fallbackBrush)`.
3.  **همگام‌سازی تک‌مرجع Vsync در `VistaGlassState`:**
    *   حذف `uptimeMillis() >= 15L`.
    *   نگهداری یک پرچم `dirty` و زمان‌بندی یک `Choreographer.getInstance().postFrameCallback` تک‌باره خود-غیرفعال‌شونده داخل `VistaGlassState` (صفر مصرف در حالت ثابت). تمام صدا زننده‌ها (`onPostScroll`، `onPostFling`، `onGloballyPositioned`، تغییر IME و تغییر Power Save) فقط `invalidate()` را صدا می‌زنند و فریم بعدی دقیقاً یک‌بار `invalidationTick++` را اجرا می‌کند.
4.  **حذف ضبط تو در توی `vistaGlassSource` (مالکیت تک‌مسیره بدون حلقه بازخورد):**
    *   ثبت `LocalVistaGlassSourceRegistrar` (`CompositionLocal` owned by `VistaShell`) با شمارش ارجاع route محور.
    *   `ConversationListScreen` لایه `vistaGlassSource(conversationsGlassState)` را **فقط دور بدنه لیست اسکرول‌پذیر** (بیرون از `TopAppBar`، `vistaGlassHalo`، `VistaGlassCircleAction` و `VistaMiniPlayerHost`) نگه می‌دارد و `conversationsGlassState` را با `DisposableEffect` در `VistaShell` ثبت می‌کند.
    *   `VistaShell` در طول فعال بودن یک source ثبت‌شده، `NavHost.vistaGlassSource` بیرونی را غیرفعال می‌کند و `VistaBottomIsland` (`VistaShell.kt:1479`) را مستقیم به `glassState` فرزند متصل می‌نماید. در بازه `110–220ms` crossfade بین تب‌ها، تا قبل از unregister شدن source قبلی یا ثبت source جدید از fallback مطمئن استفاده می‌شود تا نوار پایین حتی برای یک فریم بی‌منبع نشود. وقتی `ConversationListScreen` بیرون از `VistaShell` رندر شود (preview/test)، رفتار فعلی محلی حفظ می‌شود.
5.  **`overscan` مبتنی بر `3σ` و clamp هر ضلع:**
    *   جایگزینی سقف‌های ثابت `14px` ([خط ۳۰۲](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L302)) و `12px` ([خط ۴۸۶](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L486)) با `ceil(3f * convertRadiusToSigma(scaledBlurPx))` (استفاده مجدد از `convertRadiusToSigma` موجود در `VistaGlass.kt`) و clamp جداگانه هر ضلع به حاشیه موجود داخل `state.layer` (`overscanTop = 0` در هالوی بالا، `left = right = 0` در نوارهای تمام‌عرض).
    *   به‌جای `overscan: Float` اسکالر، عبور افست `(overscanLeft, overscanTop)` به `buildLiquidGlassRenderEffect` و شیدر `LIQUID_GLASS_AGSL`.
6.  **کش سایه per-modifier، کش `ColorMatrix`، Power Save زنده و لاگ AGSL:**
    *   **سایه (`BlurMaskFilter`):** ضبط ترسیم سایه فعلی داخل یک `GraphicsLayer` به‌ازای هر modifier (بازضبط فقط هنگام تغییر `size`، `shape`، `shadowPx`، `layoutDirection` یا `isDark` — بدون کش LRU سراسری).
    *   **`ColorMatrix` / `ColorMatrixColorFilter`:** کش در یک map ثابت keyed به `saturation`.
    *   **Power Save زنده:** ثبت `BroadcastReceiver` برای `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED` با `ContextCompat.registerReceiver(..., ContextCompat.RECEIVER_NOT_EXPORTED)` داخل `DisposableEffect` همراه با خواندن اولیه `isPowerSaveMode` و `runCatching { unregisterReceiver }` در `onDispose`.
    *   **لاگ AGSL:** جایگزینی `runCatching` بی‌صدا با `Log.w` یک‌باره در نشست به‌ازای هر نسخه شیدر (`AtomicBoolean`).
    *   **Origin مبتنی بر draw-phase:** افزودن پارامتر اختیاری `translationOffsetProvider: () -> Offset = { Offset.Zero }` به `vistaGlass` و `vistaGlassHalo` تا هنگام حرکت کامپوزر با `graphicsLayer { translationY }`, افست نمونه‌برداری backdrop در `onDrawBehind` دقیقاً به‌روز باشد.

### ۴. Wave 3 — ایزوله‌سازی IME، پنل ایموجی و حذف هات‌اسپات‌های لیست

```text
MessageDetailScreen (۰ recompose ریشه در فریم‌های میانی انیمیشن IME)
  ├── LazyColumn(reverseLayout = true)
  │     ├── contentPadding.bottom = restingComposerChromeHeightPx (در onStart آپدیت یک‌باره به target)
  │     └── Modifier.graphicsLayer { translationY = ... }  ← جابه‌جایی فریم‌های میانی بر اساس WindowInsetsAnimationCompat
  ├── Floating Scroll-to-Bottom FAB
  │     └── Modifier.graphicsLayer { translationY = -effectiveBottomInsetPx }
  ├── ComposerGlassHost (vistaGlassHalo.matchParentSize() فقط دور نوار کامپوزر)
  │     └── Modifier.graphicsLayer { translationY = -effectiveBottomInsetPx }
  │         + translationOffsetProvider = { Offset(0f, -effectiveBottomInsetPx) }
  └── BottomInsetSlot (بیرون از vistaGlassHalo — ارتفاع 0 حین IME باز، برابر composerPanelHeightDp هنگام EmojiPanel)
```

*   **قرارداد واحد IME روی API 24–36:**
    1.  خارج کردن `Spacer(Modifier.height(imeBottomDp))` و `EmojiPanel` از درون `Box` دارای `vistaGlassHalo.matchParentSize()` (`ChatScreens.kt:3109, 3344`).
    2.  حذف خواندن `WindowInsets.ime`، `WindowInsets.isImeVisible` و `WindowInsets.navigationBars` از ریشه `MessageDetailScreen` (شامل دو محل `ChatScreens.kt:3254-3256` و `3313` — این دو محل از یک holder/callback وضعیت لحظه‌ای IME می‌خوانند).
    3.  **API 30–36 (`WindowInsetsAnimationCompat.Callback` روی `LocalView.current`):**
        *   `onStart(animation, bounds)`: ثبت یک‌باره `contentPadding.bottom` هدف (`restingComposerChromeHeightPx + bounds.upperBound.bottom`) — حذف کامل re-measure هر فریم لیست و حفظ دسترسی به قدیمی‌ترین پیام‌ها در چت بلند و چت کوتاه.
        *   `onProgress`: آپدیت یک `MutableFloatState` خوانده‌شده **فقط در فاز `graphicsLayer`** (`effectiveBottomInsetPx = max(imeInsetPx, emojiPanelHeightPx)`).
        *   `onEnd`: همگام‌سازی یک‌باره وضعیت نهایی و مدیریت لغو انیمیشن ناشی از gesture بازگشت پیش‌بینانه در API 35–36.
    4.  **API 24–29:** اعمال تغییر تک‌پله‌ای ارتفاع با `effectiveBottomInsetPx = max(imeInsetPx, emojiPanelHeightPx)` تا دوطبقه شدن `EmojiPanel + IME` رخ ندهد.
    5.  **رشد غیر-IME کامپوزر:** `restingComposerChromeHeightPx` همچنان از `onSizeChanged` خودِ `ComposerGlassHost` (بدون `Spacer` کیبورد) آپدیت می‌شود تا چندخطی شدن متن، بنر ریپلای و پیش‌نمایش ضمیمه روی پیام‌های آخر را نپوشانند.
    6.  **پنل ایموجی:** clamp ارتفاع `composerPanelHeightDp` به `[220.dp, screenHeightDp * 0.55f]` با مقدار پیش‌فرض `280.dp` در اولین باز شدن قبل از ثبت کیبورد؛ جایگزینی `LaunchedEffect(isImeOpen, imeBottomDp.value)` + `delay(80)` با یک `snapshotFlow` واحد پس از پایدار شدن وضعیت انیمیشن (`isImeAnimating == false`).
*   **حذف هات‌اسپات‌های واقعی لیست (`ChatScreens.kt`):**
    *   خط `2514–2521` (`floatingDateEpochMillis`): حذف `visibleItemsInfo.map { it.index }` و استفاده از حلقه `firstOrNull`.
    *   خط `2663`: پیش‌محاسبه `messageKeys` روی `ChatMessageRenderItem` به‌جای `renderItem.messages.map(Message::stableKey)` درون `itemsIndexed`.
    *   خط `2702`: حذف ساخت `animateColorAsState` برای تک‌تک آیتم‌ها؛ فعال‌سازی هایلایت فقط روی آیتم منطبق با `highlightedMessageKey`.
    *   خط `3386`: جایگزینی `onGloballyPositioned` برای `headerHeightDp` با `onSizeChanged`.
    *   خط `3394`: `remember(state.messages, selectedMessageKeys)` (تأیید اینکه `selectedMessageKeys` یک `Set` است).
    *   خطوط `7198` و `7317`: حذف `.blur(animateDpAsState)` روی مدیا در لیست؛ روی API 31+ نمایش **یک** تصویر Coil با یک لایه ثابت `Modifier.blur(24.dp)` که فقط با `graphicsLayer { alpha }` محو می‌شود (بدون درخواست Coil تکراری)، و روی API 24–30 یک scrim نیمه‌شفاف روی تصویر تا `Modifier.blur` بدون اثر نماند.

--------------------------------------------------------------------------------

## Alternatives Considered

### Alternative A: حذف یا تخت‌سازی Liquid Glass (`VistaGlass`)
*   **مزایا:** حذف کامل هزینه GPU بلور و شیدر در تمام دستگاه‌ها.
*   **معایب:** از بین بردن هویت بصری اصلی برنامه.
*   **دلیل رد:** `Rejected by author`: حفظ ظاهر Liquid Glass قید طراحی است و فقط پیاده‌سازی آن بهینه می‌شود.

### Alternative B: فریز کردن بلور حین اسکرول/IME یا `downsampleFactor = 6f`
*   **مزایا:** کاهش مصرف fill-rate در لحظه حرکت سریع.
*   **معایب:** ghost mismatch، پرش بصری هنگام توقف، و اعوجاج بلوکی لبه‌ها در شیدر تفاضل‌محدود meniscus (`11.dp` در مقیاس `1/6`).
*   **دلیل رد:** `Rejected by author`: بهینه‌سازی ساختاری (`saveLayer`، early-out شیدر، حذف ضبط تو در تو و همگام‌سازی Vsync) بدون کاهش کیفیت بصری انجام می‌شود.

### Alternative C: کتابخانه‌های خارجی (`Haze`، `Paging 3`، `kotlinx-collections-immutable`)
*   **مزایا:** الگوی آماده برای بلور یا صفحه‌بندی.
*   **معایب:** `dependencyLocking` روی همه ۱۶ ماژول فعال است؛ Strong Skipping در Kotlin `2.0.21` + Compose BOM `2024.12.01` فعال است؛ و `Haze` کنترل شیدر AGSL فعلی را ندارد.
*   **دلیل رد:** `Rejected by author`: بهینه‌سازی با صفر وابستگی جدید انجام می‌شود.

### Alternative D: ساخت `VistaGlassPerfFlags.kt` و `HALO_FADE_AGSL` و انیمیشن‌های تزئینی جدید در فاز ۱
*   **مزایا:** امکان مقایسه دو مسیر در یک باینری و جلوه‌های بصری اضافه.
*   **معایب:** دو برابر شدن مسیرهای رندر، پیچیدگی تست، تعارض `Swipe-to-Reply` با predictive-back و انحراف از هدف حذف جَنک واقعی.
*   **دلیل رد:** `Rejected by author`: حذف برای ساده‌سازی فاز ۱ (کامیت‌های مجزا و یک خط لوله واحد `1/4×` برای API 31+ کافی هستند).

### Alternative E: مقایسه دستی ۳۷ فیلدی و کش LRU سراسری سایه
*   **مزایا:** حذف `old.copy(...)` و به اشتراک‌گذاری سایه بین دکمه‌های هم‌اندازه.
*   **معایب:** ریسک از قلم افتادن ستون جدید در `MessageEntity` و پیچیدگی تعریف کلید/eviction برای پیل‌های متغیراندازه.
*   **دلیل رد:** `Rejected by author`: اصلاح یک‌خطی `replyToContentCiphertext` و `GraphicsLayer` سایه per-modifier ساده‌تر و امن‌ترند.

### Alternative F: `LIMIT 50–80` فوری روی `observeMessages`، ستون `seq` در ScyllaDB و `:baselineprofile` در فاز ۱
*   **مزایا:** کاهش تعداد ردیف‌های خوانده‌شده و تولید پروفایل AOT.
*   **معایب:** `ChatDatabase` دارای `exportSchema = false` است و ۶ فیچر فعلی (`firstUnreadMessageId`، `pinnedMessages`، پرش به پیام قدیمی، `contracts`، `sprintRoom`، مرز گروه) به کل لیست وابسته‌اند؛ `messages_v2.go` ستون `seq` ندارد؛ و `:baselineprofile` روی ۱۲ variant پیش از تثبیت Waves 1–3 بی‌فایده است.
*   **دلیل رد:** `Rejected by author`: موکول به Wave 4 پس از trace واقعی روی دستگاه فیزیکی.

--------------------------------------------------------------------------------

## Risks & Mitigations

| ریسک | احتمال / اثر | راهکار کاهش ریسک |
| :--- | :--- | :--- |
| **عدم نمایش درست گلوگاه‌های GPU روی امولاتور** | بالا / بالا | اتکای موقت به معیارهای پروکسی (`gfxinfo`، حذف `saveLayer`، حذف ضبط تو در تو، صفر recompose ریشه) در فاز ۱ + ثبت گیت اجباری گوشی فیزیکی میان‌رده پیش از انتشار نهایی. |
| **پرش یک‌فریمی `VistaBottomIsland` حین crossfade تب‌ها** | متوسط / متوسط | شمارش ارجاع و fallback موقت به source خروجی تا پایان ثبت source جدید در `VistaShell`. |
| **تعارض `onStart` در `WindowInsetsAnimationCompat` با predictive back در API 35–36** | متوسط / بالا | همگام‌سازی یک‌باره وضعیت نهایی در `onEnd` (هم برای اتمام و هم لغو انیمیشن) و تست هر دو سناریوی بستن کامل و رها کردن نیمه‌کاره. |
| **از دست رفتن پیام‌های خوش‌بینانه در `bind(canonical.id)`** | متوسط / بالا | نگه‌داری `optimisticPendingMessages` keyed به شناسه منطقی چت و پاک‌سازی فقط هنگام تغییر به چت نامرتبط یا تغییر حساب. |
| **عدم امکان بازیابی Keystore پس از reset قفل صفحه** | پایین / بالا | پاک کردن `cachedSessionCredsKey` روی `InvalidKeyException` / `UnrecoverableKeyException` و پاک‌سازی امن `sessionPrefs` در خطای encrypt. |
| **حجم بالای پیام‌ها در چت‌های چند‌هزارتایی بدون `LIMIT`** | متوسط / متوسط | ثبت زمان `observeMessages` پس از Wave 1؛ در صورت نیاز، فعال‌سازی `exportSchema = true` و پنجره‌بندی `LIMIT` در Wave 4. |

--------------------------------------------------------------------------------

## Non-Functional Requirements

### Security & Privacy
*   **ایزوله‌سازی چندحسابی:** خواندن، رمزگشایی، نوشتن و `clear()` کش توکن سشن (`cachedSessionCredsKey` + `(rawEncryptedToken, decryptedToken)`) تحت یک قفل `@Synchronized` واحد انجام می‌شوند تا تداخل TOCTOU و ارسال توکن حساب A روی درخواست حساب B ممکن نباشد. `recoveredAccounts` و وضعیت‌های `MessagesViewModel` در تغییر حساب پاک می‌شوند.
*   **رمزنگاری در حال استراحت و لاگ:** هیچ تغییری در رمزنگاری `ChatDatabase` و E2EE اعمال نمی‌شود و متن ساده توکن یا پیام هرگز در `Log.w` ثبت نمی‌شود.

### Performance & Latency
*   **اهداف پروکسی روی امولاتور (`betaDirectBenchmark`):**
    *   `0` بار recompose ریشه `MessageDetailScreen` در فریم‌های میانی باز/بسته شدن کیبورد.
    *   `0` فراخوانی `toDomain(cipher)` در `observeMessages` روی تیک آپلود رسانه یا نوشتن در گفتگوی دیگر (شامل چت دارای ریپلای).
    *   `0` فراخوانی `toDomain(cipher)` در `observeConversations` روی پکت `typing`.
    *   `0` فراخوانی `nativeCanvas.saveLayer` در `vistaGlassHalo`.
    *   گزارش جهت‌دار (informational) زمان `RenderThread` / `DrawFrame` از `adb shell dumpsys gfxinfo ir.coffevista.vista_native.beta framestats` در مقایسه Wave 0 در برابر Waves 1–3.
*   **اهداف نهایی دستگاه فیزیکی (پس از اتصال):** `60Hz`: `p95 ≤ 16.6ms`؛ `90Hz`: `p95 ≤ 11.1ms`؛ `120Hz`: `p95 ≤ 8.3ms`؛ نرخ فریم janky `< 5%`؛ باز کردن چت کش‌شده `p50 ≤ 150ms`، `p95 ≤ 300ms`.

### Compatibility & RTL
*   **API 31+:** `LIQUID_GLASS_AGSL` (فقط API 33+، با early-out داخلی) و خط لوله واحد `1/4×` Offscreen Masked `GraphicsLayer` در `vistaGlassHalo`؛ انیمیشن پیوسته IME با `WindowInsetsAnimationCompat.Callback` روی API 30–36 (با هندل predictive back در API 35–36).
*   **API 24–30:** fallback شفاف با crescent ریم‌ها و `drawRect(fallbackBrush)`، تغییر ارتفاع تک‌پله‌ای IME، و scrim نیمه‌شفاف روی مدیا به‌جای `.blur()`.
*   **RTL:** حفظ ترتیب گوشه‌ها (`rRB, rRT, rLB, rLT`) در `LIQUID_GLASS_AGSL` و تست اسکرین‌شات RTL روی `ConversationListScreen`، `MessageDetailScreen` و `VistaShell`.

### Rollout & Rollback
*   هر موج (`Wave 0`، `Wave 1`، `Wave 2`، `Wave 3`) به‌ترتیب و به‌صورت کامیت/PR مستقل ادغام می‌شود؛ پایان هر موج قابل کامپایل و تست است. به دلیل نبود تغییر schema دیتابیس، بازگشت به کامیت قبل هیچ ریسک ناسازگاری schema داده ندارد.

--------------------------------------------------------------------------------

## Future Improvements (Wave 4 — پس از اندازه‌گیری واقعی)

*   فعال‌سازی `exportSchema = true` و انتقال `ChatDatabase` به `:core:database` (یا تنظیم `room.schemaLocation` در `:feature:chat`).
*   افزودن ایندکس `chat_conversation(accountId, peerId)`، اصلاح `NOT EXISTS` در `chat_tombstone` و پنجره‌بندی `LIMIT` در `observeMessages` (پس از رفع ۶ پیش‌نیاز `firstUnreadMessageId`، `pinnedMessages`، پرش به پیام قدیمی، `contracts`/`sprintRoom` و sentinel مرز گروه/تاریخ).
*   ارزیابی حافظه میانی per-row `scan`/`HashMap` برای `toDomain(cipher)` در صورت مشاهده گلوگاه در trace.
*   بهینه‌سازی `AndroidKeystoreChatContentCipher` (کلید کش O(1) مقاوم به برخورد به‌جای `contentHashCode` و `sizeOf` برای `LruCache`).
*   تفکیک هماهنگ‌کننده‌های پس‌زمینه از `MessagesViewModel` و بررسی `PolicyAwareInternalCallFactory` / `BoundedRetryInterceptor` / `fetchMessagesV2` در `vista-backend`.
*   افزودن ماژول `:baselineprofile` و `JankStats` پروداکشن و PR جداگانه برای micro-interactions فنری تزئینی.

--------------------------------------------------------------------------------

## Detailed Implementation Plan

### Target Files to Create/Modify

#### Wave 0 — Measurement Harness

1.  **`app/build.gradle.kts`** (Modify)
    *   **Type / Scope:** Gradle Build Configuration (`buildTypes`, lines `162–182`)
    *   **Proposed Changes:** افزودن `create("benchmark")` با `initWith(getByName("release"))`، `isDebuggable = false`، `isMinifyEnabled = true`، `isShrinkResources = true`، `matchingFallbacks += "release"` و `signingConfig = signingConfigs.getByName("debug")` بدون افزودن `applicationIdSuffix` (تا `betaDirectBenchmark` با `applicationId = ir.coffevista.vista_native.beta` ساخته شود).
2.  **`app/src/benchmark/AndroidManifest.xml`** (Create)
    *   **Type / Scope:** Android Manifest Overlay
    *   **Proposed Changes:** افزودن `xmlns:tools` و `<profileable android:shell="true" tools:targetApi="29" />` درون `<application>` برای `Perfetto` و `dumpsys gfxinfo`.

#### Wave 1 — Data, Crypto, Session, Coil & Atomic `downloadsFlow` Cutover

3.  **`feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/local/ChatDatabase.kt`** (Modify)
    *   **Type / Scope:** Room DAO (بدون تغییر schema و `version = 8`)
    *   **Proposed Changes:** تعریف `data class TransferProgressRow(val clientId: String, val progress: Float, val state: String)` و افزودن کوئری `observeTransfers(accountId: String, conversationId: String): Flow<List<TransferProgressRow>>` با شرط `WHERE accountId = :accountId AND conversationId = :conversationId AND state IN ('QUEUED', 'UPLOADING') ORDER BY createdAtEpochMillis DESC`. نگه‌داشتن `updateMessageTransfer` صرفاً برای تغییر حالت‌های گسسته.
4.  **`feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/domain/repository/ChatRepository.kt`** (Modify)
    *   **Type / Scope:** Domain Repository Interface
    *   **Proposed Changes:** افزودن `fun observeTransferProgress(conversationId: String): Flow<Map<String, TransferProgressRow>> = flowOf(emptyMap())` (بدنه پیش‌فرض برای جلوگیری از شکستن test fake ها).
5.  **`feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt`** (Modify)
    *   **Type / Scope:** Chat Repository Implementation
    *   **Proposed Changes:**
        *   **`observeMessages` (`lines 716–727`):** افزودن مقایسه nullable روی `replyToContentCiphertext` در `distinctUntilChanged` با استفاده از `old.copy(contentCiphertext = new.contentCiphertext, replyToContentCiphertext = new.replyToContentCiphertext) == new` (بدون مقایسه دستی ۳۷ فیلدی).
        *   **آپلود مدیا (`lines 2735, 2955, 2972`):** حذف `dao.advanceMessageTransferProgress(...)` در تیک‌های میانی (`line 2972`)؛ حفظ `dao.advanceTransferProgress(...)` روی `chat_transfer`؛ نوشتن `dao.updateMessageTransfer(...)` فقط در انتقال‌های گسسته (`QUEUED`، `UPLOADING` در شروع `line 2955`، `CANCELLED` `line 2735`، `FAILED` و `COMPLETE`).
        *   **`observeConversations` (`lines 227–260`):** حذف `scope.launch { purgeDuplicateConversations(accountId) }` از `line 230` (حفظ فراخوانی‌های `refreshConversations`/`createConversation` در خطوط `176, 329, 478, 580`)؛ انتقال `row.toDomain(cipher)` همراه با `distinctUntilChanged` روی `lastMessageCiphertext` به قبل از `combine(..., typing)`.
        *   **`mediaDownloader.recover` (`lines 175, 710, 742`):** نگهداری مجموعه `recoveredAccounts = ConcurrentHashMap.newKeySet<String>()` و پاک‌سازی آن در `clear`/خروج از حساب.
        *   **Trace:** در صورت نیاز به trace همگام در map غیـر-`suspend`، استفاده از `if (android.os.Trace.isEnabled()) { try { beginSection(...) } finally { endSection() } }` (هرگز دور `suspend fun decrypt`).
6.  **`feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/messages/MessagesViewModel.kt`** (Modify)
    *   **Type / Scope:** Presentation ViewModel
    *   **Proposed Changes:**
        *   **`bind()` (`lines 198–218`):** حفظ ۵ فیلد `init` (`currentUserId`, `currentUserDisplayName`, `settingsPreferences`, `connectionTransport`, `savedGifs`) فقط در صورت تطابق با `sessionStore?.read()?.userId`؛ پاک‌سازی/لغو وضعیت‌های چت قبلی (`failedContractActions`, `inFlightDuelPreviews`, `autoDownloadAttemptedKeys`, `loadedGroupId`, `searchJob`, `gifSearchJob`)؛ مدیریت `optimisticPendingMessages` طوری که فراخوانی بازگشتی `bind(canonical.id)` (`line 303`) آن‌ها را حذف نکند.
        *   **`conversationObserver` (`lines 245–267`):** ادغام دو `mutableState.update` برای چت‌های محرمانه.
        *   **`forwardTargetsObserver` (`lines 284–289`):** تبدیل به اشتراک تنبل با `startObservingForwardTargets()` / `stopObservingForwardTargets()`.
        *   **`downloadsFlow` و `transferProgressFlow` (`lines 294–299, 957, 964`):** حذف `downloads` از `MessagesUiState`، تعریف `downloadsFlow: StateFlow<Map<String, DownloadTask>>`، `completedDownloadUrisFlow: StateFlow<Map<String, String>>` و `transferProgressFlow: StateFlow<Map<String, TransferProgressRow>>`؛ به‌روزرسانی `evaluateAutoDownloads()` برای خواندن `downloadsFlow.value` و فراخوانی آن فقط در تغییر وضعیت گسسته (با مقایسه `prevDownloadStates`).
7.  **`feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt`** (Modify — بخش Wave 1 برای سبز ماندن بیلد)
    *   **Type / Scope:** Chat ViewModel-to-Screen Wiring
    *   **Proposed Changes:** به‌روزرسانی امضای `MessageDetailRoute` (`lines 1700–1790`)، `MessageDetailScreen` (`lines 1794–1866`)، `MediaAlbumBubble` (`line 2778–2780`) و `MessageBubble` (`line 2830–2837`) برای دریافت `downloadsFlow`، `completedDownloadUrisFlow` و `transferProgressFlow`؛ اتصال `voiceQueue`/`musicQueue` (`line 2164`) و `activeMediaList` (`line 4437`) به `completedDownloadUrisFlow`؛ انتخاب per-`messageId`/per-`clientId` با `distinctUntilChanged` داخل حباب‌ها؛ و فراخوانی `startObservingForwardTargets()` / `stopObservingForwardTargets()` در باز/بسته شدن شیت فوروارد.
8.  **`app/src/main/java/ir/coffevista/vista_native/VistaApplication.kt`** (Modify)
    *   **Type / Scope:** App Infrastructure / Session Credentials, DeviceMetadata & Coil
    *   **Proposed Changes:**
        *   **`lines 72–86` (`cachedDeviceMetadata`):** sanitize کردن ۵ رشته هدر دستگاه یک بار هنگام ساخت `DeviceMetadata`.
        *   **`lines 96–138, 211–230`:** قفل `@Synchronized` واحد روی `cachedSessionCredsKey: SecretKey?` و جفت `(rawEncryptedToken, decryptedToken)` در خواندن، مهاجرت، `saveSessionCredentials()` (حفظ نوع بازگشتی `Unit` و پاک‌سازی امن prefs هنگام خطای encrypt + ثبت `Log.w` یک‌باره) و `clear()`. حذف `KEY_SESSION_USER_ID` در مقدار تهی/خالی؛ invalidate کلید کش‌شده روی `InvalidKeyException` / `UnrecoverableKeyException`.
        *   **`line 155` (`newImageLoader`, `lines 146–156`):** حذف `.crossfade(true)` سراسری.
9.  **`core/network/src/main/java/ir/coffevista/vista_native/core/network/InternalAuthorizationInterceptor.kt`** (Modify)
    *   **Type / Scope:** OkHttp Interceptor
    *   **Proposed Changes:** حذف sanitize تکراری روی `DeviceMetadata` (و کش یک‌باره fallback مقادیر `Build.*` در زمان `meta == null`)؛ حذف `?.` اضافه روی `deviceIdProvider` غیر-null (`line 39`)؛ ثبت `Log.w` یک‌باره در نشست هنگام خطای `runCatching(accessTokenProvider::accessToken)` (`line 105`) بدون لاگ کردن مقدار توکن.

#### Wave 2 — `VistaGlass` Single-Path Optimization

10. **`core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt`** (Modify)
    *   **Type / Scope:** Optical Rendering Engine
    *   **Proposed Changes:**
        *   **`VistaGlassState` (`lines 98–104`):** جایگزینی throttle `15L` ms با پرچم `dirty` و `Choreographer.getInstance().postFrameCallback` تک‌باره خود-غیرفعال‌شونده.
        *   **`rememberVistaGlassBlurSupported` (`lines 159–167`):** ثبت `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED` با `ContextCompat.registerReceiver(..., ContextCompat.RECEIVER_NOT_EXPORTED)` درون `DisposableEffect`، خواندن اولیه وضعیت و `runCatching { unregisterReceiver }` در `onDispose`.
        *   **`shadowPaint` (`lines 241–254, 381–393`):** ضبط سایه در یک `GraphicsLayer` به‌ازای هر modifier (بازضبط فقط روی تغییر `size`, `shape`, `shadowPx`, `layoutDirection`, `isDark`).
        *   **`overscan` (`lines 302, 486`):** جایگزینی `14px`/`12px` با `ceil(3f * convertRadiusToSigma(scaledBlurPx))` با clamp جداگانه هر ضلع به مرز `state.layer` و ارسال افست `(overscanLeft, overscanTop)` به `buildLiquidGlassRenderEffect` / شیدر.
        *   **`vistaGlassHalo` (`lines 460–626`):** حذف `nativeCanvas.saveLayer` تمام‌عرض و پیاده‌سازی یک مسیر واحد `1/4×` برای همه API 31+ با دو `GraphicsLayer` کوچک: `blurLayer` (فقط blur + saturation) و `maskLayer` (`CompositingStrategy.Offscreen` شامل `drawLayer(blurLayer)` + `tint` + `BlendMode.DstIn`).
        *   **`buildLiquidGlassRenderEffect` (`lines 699–777, 804–806`):** کش `ColorMatrix`/`ColorMatrixColorFilter` بر اساس `saturation`، لاگ `Log.w` یک‌باره در نشست برای خطای `RuntimeShader`، و افزودن `translationOffsetProvider: () -> Offset = { Offset.Zero }` به `vistaGlass` و `vistaGlassHalo`.
        *   **`LIQUID_GLASS_AGSL` (`lines 839–859`):** افزودن شرط early-out روی `sdRaw <= -thickness` با inline کردن محاسبه `ign`.
        *   **Trace:** افزودن `if (android.os.Trace.isEnabled())` around synchronous `vistaGlassSource` / `vistaGlassHalo` sections.
        *   **RTL:** تأیید ترتیب گوشه‌های `radius` (`rRB, rRT, rLB, rLT`) در `LayoutDirection.Rtl`.
11. **`feature/shell/src/main/java/ir/coffevista/vista_native/features/shell/VistaShell.kt`** (Modify)
    *   **Type / Scope:** App Shell & Glass Source Registration
    *   **Proposed Changes:** افزودن `LocalVistaGlassSourceRegistrar` با شمارش ارجاع route محور و اتصال `VistaBottomIsland` (`line 1479`) به `glassState` ثبت‌شده فرزند (با fallback امن در `110–220ms` crossfade تب‌ها) و غیرفعال کردن `NavHost.vistaGlassSource` بیرونی (`lines 463–518`) هنگام فعال بودن source فرزند. سایر تب‌ها (`Feed`, `Search`, `Profile`, `Services`) بدون تغییر می‌مانند.

#### Wave 3 — IME Isolation & Chat List Hotspot Cleanup

12. **`feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/ChatScreens.kt`** (Modify)
    *   **Type / Scope:** Chat UI (`ConversationListScreen` و `MessageDetailScreen`)
    *   **Proposed Changes:**
        *   **`ConversationListScreen` (`lines 514–680`):** ثبت `conversationsGlassState` (محدود به بدنه لیست اسکرول‌پذیر، بیرون از `TopAppBar`/`VistaMiniPlayerHost`) در `LocalVistaGlassSourceRegistrar` `VistaShell` با `DisposableEffect`؛ حفظ رفتار محلی وقتی بیرون از `VistaShell` رندر می‌شود.
        *   **ایزوله‌سازی IME در `MessageDetailScreen` (`lines 2016–2047, 2647, 3109, 3254–3256, 3313, 3344`):** خارج کردن `Spacer(Modifier.height(imeBottomDp))` و `EmojiPanel` از درون `vistaGlassHalo.matchParentSize()`؛ حذف خواندن `WindowInsets.ime`/`isImeVisible`/`navigationBars` از ریشه (و به‌روزرسانی دو محل `3254–3256` و `3313`)؛ نصب `WindowInsetsAnimationCompat.Callback` (تنظیم یک‌باره `contentPadding.bottom` هدف در `onStart`، جابه‌جایی `graphicsLayer` در فریم‌های میانی همراه با `translationOffsetProvider` روی شیشه کامپوزر، همگام‌سازی در `onEnd` شامل لغو predictive back در API 35–36)؛ رفتار تک‌پله‌ای با `max(imeInsetPx, emojiPanelHeightPx)` روی API 24–29؛ حفظ `restingComposerChromeHeightPx` برای رشد غیر-IME؛ و `snapshotFlow` واحد برای ذخیره `composerPanelHeightDp` با clamp `[220.dp, screenHeightDp * 0.55f]` و پیش‌فرض `280.dp`.
        *   **پاک‌سازی هات‌اسپات‌های لیست:** `floatingDateEpochMillis` (`lines 2514–2521`) بدون `.map`, کش `messageKeys` روی `ChatMessageRenderItem` (`line 2663`), حذف `animateColorAsState` هر آیتم (`line 2702`), `onSizeChanged` برای `headerHeightDp` (`line 3386`), `remember(state.messages, selectedMessageKeys)` (`line 3394`), و جایگزینی `.blur(animateDpAsState)` (`lines 7198, 7317`) با یک تصویر Coil + لایه بلور ثابت با `alpha` روی API 31+ و scrim نیمه‌شفاف روی API 24–30.

#### Unit & Regression Tests (Create)

13. **`feature/chat/src/test/java/ir/coffevista/vista_native/features/chat/ObserveMessagesDiffTest.kt`** (Create)
    *   **Type / Scope:** Unit Test
    *   **Proposed Changes:** تست `distinctUntilChanged` در `observeMessages` روی: (۱) تغییر `contentCiphertext`، (۲) تغییر `replyToContentCiphertext` غیر-null، (۳) آرایه‌های بایت هم‌مقدار با رفرنس متفاوت (بدون `toDomain`)، و (۴) تغییر فیلدهای اسکالر (`status`, `isPinned`, `deletedAtEpochMillis`).
14. **`feature/chat/src/test/java/ir/coffevista/vista_native/features/chat/MessagesViewModelBindTest.kt`** (Create)
    *   **Type / Scope:** Unit Test
    *   **Proposed Changes:** تأیید این‌که (۱) سوییچ چت A → B در همان حساب ۵ فیلد `currentUserId`، `currentUserDisplayName`، `settingsPreferences`، `connectionTransport` و `savedGifs` را حفظ می‌کند، (۲) تغییر حساب آن‌ها را ریست می‌کند، (۳) `optimisticPendingMessages` چت A به B نشت نمی‌کند ولی در `bind(canonical.id)` همان چت حفظ می‌شود، (۴) تیک‌های `downloadsFlow` باعث emit جدید `state.messages` یا اجرای `evaluateAutoDownloads()` نمی‌شوند، و (۵) `forwardTargetsObserver` فقط بین `startObservingForwardTargets()` و `stopObservingForwardTargets()` فعال است.
15. **`feature/chat/src/test/java/ir/coffevista/vista_native/features/chat/ObserveConversationsTypingTest.kt`** (Create)
    *   **Type / Scope:** Unit Test
    *   **Proposed Changes:** تأیید این‌که پکت جدید روی `typing` بدون تغییر جدول مکالمات `0` بار `cipher.decrypt` صدا می‌زند، و تغییر `lastMessageCiphertext` فقط در صورت تغییر محتوا رمزگشایی را فعال می‌کند.

### Verification Plan

*   **Compilation / Build:**
    *   `./gradlew :feature:chat:compileDebugKotlin :core:designsystem:compileDebugKotlin :feature:shell:compileDebugKotlin :core:network:compileDebugKotlin :app:compileBetaDirectBenchmarkKotlin`
    *   `git diff -- '*lockfile*'` (تأیید نبود تغییر ناخواسته در lockfileها).
*   **Unit Tests:**
    *   `./gradlew :feature:chat:testDebugUnitTest` (عبور تمام تست‌های جدید و موجود).
*   **Emulator Proxy Benchmarks (`betaDirectBenchmark`):**
    *   نصب `:app:installBetaDirectBenchmark` و مقایسه Wave 0 در برابر Waves 1، 2 و 3 با:
        *   `adb shell dumpsys gfxinfo ir.coffevista.vista_native.beta framestats` در اسکرول `ConversationListScreen`، اسکرول `MessageDetailScreen`، چرخه کامل IME و سوییچ تب.
        *   بررسی `Perfetto` برای slice های همگام `vistaGlassSource` و `vistaGlassHalo`، تأیید `0` فراخوانی `nativeCanvas.saveLayer` در هالو، تأیید `0` ریکامپوز ریشه روی IME (با debug counter در `MessageDetailScreen` حین تست)، و تأیید تست واحد برای `0` فراخوانی `toDomain` روی آپلود/typing.
*   **Visual & Cross-Tab Regression Checklist (Light + Dark + RTL):**
    *   مقایسه کنار هم اسکرین‌شات‌های Liquid Glass (Wave 0 در برابر Wave 2) در حالت ثابت، وسط اسکرول، کیبورد باز و پنل ایموجی.
    *   تست چت کوتاه (۲ پیامی)، چت بلند (۵۰۰ پیامی)، تایپ چندخطی، بنر ریپلای و لغو gesture بازگشت روی IME.
    *   تست تغییر زنده Power Save Mode در حین باز بودن چت و سوییچ تب.
    *   تست smoke روی تب‌های `Feed`، `Search`، `Profile`، `Services` و نماهای `Reels`/`Stories` (حفظ رفتار Coil و `VistaGlass`).
*   **Follow-up Physical Device Gate:** پس از اتصال یک گوشی میان‌رده اندروید ۱۲–۱۴، ثبت `gfxinfo` برای تأیید نهایی بودجه `p95 ≤ 16.6ms (60Hz) / 11.1ms (90Hz) / 8.3ms (120Hz)` و `< 5% jank`.

--------------------------------------------------------------------------------

<!-- Provenance: Indicates initial structural drafting via EGM. -->

*Drafted with EGM*
