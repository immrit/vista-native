# بازطراحی و ارتقای حرفه‌ای قابلیت قول‌نامه دیجیتال ویستا (Vista Seal Pro)

**Type:** feature | ui | security | refactor
**Status:** done
**Progress:** `[██████████] 100%`
**Scope:** `E:\vista-backend` (Go + PostgreSQL) · `E:\vista-web` (Next.js) · `E:\vista_native` (Android Kotlin/Compose)

---

## هدف و مسئله (Problem / Goal)

تبدیل نسخه اولیه (MVP) قابلیت «قول‌نامه رمزنگاری‌شده با Ed25519» در چت ویستا به یک سامانه **حرفه‌ای، قابل اتکا، ایمن، قابل چاپ رسمی و هم‌زبان با طراحی مونوکروم و تحریریه‌ای فعلی ویستا**، شامل:

1. رفع کامل باگ‌های حیاتی و شکاف‌های امنیتی/منطقی نسخه فعلی (از جمله کرش قطعی صفحه وب و ریدایرکت اشتباه به لاگین).
2. افزودن **کد رهگیری رسمی یکتا (`VST-1405-XXXX-XXXX`)** با قابلیت استعلام عمومی در وب.
3. افزودن چرخه کامل **فسخ توافقی (اقاله با امضای دوطرفه Ed25519)**، لغو پیش از امضا، مخالفت با فسخ و اعلام اختلاف.
4. ساخت **نسخه وب امنیتی، نمایشی و قابل چاپ رسمی A4** مجهز به واترمارک امنیتی ضدجعل، QR Code برداری (SVG)، کد رهگیری، هش `SHA-256` و راستی‌آزمایی زنده امضای Ed25519 (با مدل دسترسی دوگانه تا متن محرمانه توافق برای افراد متفرقه فاش نشود).
5. بازطراحی کامل رابط کاربری اندروید و وب مطابق زبان طراحی بومی و مونوکروم فعلی ویستا (حذف گرادیان‌های تند و ظاهر مصنوعی) + تعاملی کردن کامل چت وب.

---

## بخش ۱ — کالبدشکافی و اشکالات نسخه فعلی (Audit)

بررسی مستقیم کد در هر سه مخزن نشان داد که نسخه فعلی **۹ مشکل فنی، امنیتی و UX مشخص** دارد:

| # | مشکل | ارجاع دقیق در کد | اثر واقعی |
|---|---|---|---|
| ۱ | **کرش قطعی صفحه وب `/verify-seal/[id]`** | `E:\vista-backend\internal\chat\contracts.go:530-544` و `E:\vista-web\src\app\verify-seal\[id]\page.tsx:209,223` | بک‌اند فیلدهای `party_a_id`، `party_b_id`، `conversation_id`، `terms`، امضاها و نام طرفین را برنمی‌گرداند؛ صفحه وب روی `data.party_a_id.slice(0, 8)` کرش می‌کند و راستی‌آزمایی سمت کلاینت (`WebCrypto`) اصلاً اجرا نمی‌شود. |
| ۲ | **بسته بودن دسترسی عمومی لینک استعلام** | `E:\vista-web\src\lib\auth\routes.ts:1-11,87-101` | مسیر `/verify-seal` در `PUBLIC_PATH_PREFIXES` و `shouldHideAppShell` قرار ندارد؛ هر کاربر مهمان یا اسکن‌کننده QR مستقیم به `/auth` ریدایرکت می‌شود. |
| ۳ | **نبود مکانیزم فسخ قرارداد** | `E:\vista-backend\internal\chat\contracts.go:357-376` (به‌ویژه خط `366`) | پس از رفتن قرارداد به وضعیت `sealed`، هیچ اندپوینت یا جریان UI برای فسخ، اقاله، مخالفت با فسخ یا اعلام اختلاف وجود ندارد. |
| ۴ | **نبود کد رهگیری خوانا و نسخه چاپی A4** | `E:\vista-backend\db\migrations\000027_chat_micro_contracts.up.sql:1-25` و `E:\vista-web\src\app\verify-seal\[id]\page.tsx` | فقط UUID خام نمایش داده می‌شود؛ کد رهگیری رسمی، استایل `@media print`، واترمارک امنیتی و QR Code در صفحه وب وجود ندارد. |
| ۵ | **هاردکد شدن نام «شما» و باگ `currentUserId` خالی** | `E:\vista_native\feature\chat\src\main\java\ir\coffevista\vista_native\features\chat\presentation\ChatScreens.kt:2068-2070,3952` و `MicroContractBubble.kt:95` | `partyAName = "شما"` در گوشی طرف مقابل هم «شما» نشان داده می‌شود. همچنین در چت‌های خالی `myAccountId` خالی است و شرط `currentUserId.isBlank()` در `MicroContractBubble.kt:95` دکمه «امضا و مهر کردن» را اشتباهاً به خود فرستنده نمایش می‌دهد! |
| ۶ | **اسپم شدن حباب‌های تکراری در چت و همگام نبودن وب** | `E:\vista_native\feature\chat\src\main\java\ir\coffevista\vista_native\features\chat\data\repository\OfflineFirstChatRepository.kt:1785-1791` و `E:\vista-web\src\components\chat\MessageBubble.tsx:195-198,528-529` | هر تغییر وضعیت (امضا/تکمیل/رد) یک پیام کامل جدید می‌فرستد بدون فشرده‌سازی فریم‌های قبلی به خط رویداد. در وب هم `resolveLatestStates` پیاده نشده و حباب‌های قبلی همیشه با وضعیت قدیمی باقی می‌مانند. |
| ۷ | **بلعیده شدن بی‌صدای خطای ثبت در سرور (`runCatching`)** | `E:\vista_native\feature\chat\src\main\java\ir\coffevista\vista_native\features\chat\data\repository\OfflineFirstChatRepository.kt:1752-1784` | اگر API بک‌اند خطا دهد یا مهاجرت DB اجرا نشده باشد، خطا بلعیده می‌شود، پیام در چت نمایش داده می‌شود ولی در PostgreSQL رکوردی وجود ندارد و لینک استعلام `404` می‌دهد. |
| ۸ | **تعاملی نبودن نسخه وب چت** | `E:\vista-web\src\components\chat\MicroContractCard.tsx:1-128` | در چت وب فقط یک کارت نمایشی وجود دارد؛ امکان ساخت، امضای متقابل، تکمیل یا درخواست/تأیید فسخ وجود ندارد. |
| ۹ | **ناهمخوانی UI با زبان طراحی جدید ویستا** | `MicroContractBubble.kt:113-150` و `E:\vista-web\src\app\verify-seal\[id]\page.tsx:119` | استفاده از هدر گرادیانی تند (`Emerald` / `ViuBlue`) و رنگ‌های سرمه‌ای هاردکدشده (`#0D1017`، `#14171E`، `#171A21`) به‌جای پالت مونوکروم/تحریریه‌ای بومی `MaterialTheme.colorScheme` و پشتیبانی کامل Light/Dark. |

> **نکته دامنه وب:** در `E:\vista-web\src\lib\seo.ts:3` دامنه اصلی `https://cafevista.ir` و در `next.config.ts` دامنه API برابر `api.coffevista.ir` است. لینک‌های QR و نمایش وب باید با همان دامنه canonical (`https://cafevista.ir/verify-seal/...`) هماهنگ بمانند.

---

## بخش ۲ — معماری و راهکارهای پیشنهادی (Design & Solutions)

### ۲.۱ کد رهگیری رسمی و سیستم استعلام (`VST-1405-XXXX-XXXX`)

- **ساختار کد رهگیری:**
  - فرمت: `VST-<سال شمسی ۴ رقمی>-<۴ کاراکتر Base32 ایمن>-<۳ کاراکتر + رقم کنترل>` (مثال: `VST-1405-K7M4-P9Q2`)
  - حذف کامل کاراکترهای مشابه و خطاساز (`0 / O / 1 / I / L`) برای خوانایی دقیق روی کاغذ و وارد کردن دستی.
  - یکتایی در سطح دیتابیس با ستون `tracking_code TEXT UNIQUE NOT NULL`.
- **پشتیبانی از لینک‌های قبلی:** اندپوینت و صفحه وب هم `tracking_code` (مثل `VST-1405-K7M4-P9Q2`) و هم `UUID` قدیمی را پشتیبانی می‌کنند.
- **دو مسیر عمومی وب:**
  - `/verify-seal` ← صفحه استعلام عمومی با کادر وارد کردن کد رهگیری و راهنمای اصالت‌سنجی.
  - `/verify-seal/[code]` ← صفحه نتیجه استعلام و نمایش/چاپ سند.

---

### ۲.۲ چرخه کامل وضعیت‌ها و پروتکل فسخ توافقی (اقاله Ed25519)

برای حفظ اعتبار حقوقی و رمزنگاری‌شده، یک قرارداد **مهرشده (`sealed`)** نباید با یک کلیک یا حذف یک‌طرفه ناپدید شود؛ بنابراین **فسخ با امضای دیجیتال دوطرفه (اقاله)** روی یک payload کانونیکال مستقل انجام می‌شود:

```text
vista-seal-terminate:v1|<contract_id>|<tracking_code>|<payload_sha256>|<requester_id>|<reason_sha256>|<requested_at_iso>
```

```mermaid
stateDiagram-v2
    [*] --> pending: ایجاد و امضای طرف اول (Ed25519)
    pending --> withdrawn: انصراف طرف اول پیش از امضا
    pending --> rejected: رد توسط طرف دوم (با دلیل)
    pending --> expired: گذشتن مهلت اعتبار پیش از امضا
    pending --> sealed: امضای متقابل طرف دوم (Ed25519)

    sealed --> completed: تأیید انجام توسط هر دو طرف
    sealed --> termination_requested: درخواست فسخ با دلیل و امضای Ed25519
    sealed --> disputed: ثبت اعلام اختلاف (عدم توافق / گذشت سررسید)

    termination_requested --> terminated: تأیید اقاله توسط طرف دوم (امضای Ed25519)
    termination_requested --> sealed: مخالفت طرف دوم با فسخ یا انصراف درخواست‌دهنده
    termination_requested --> disputed: ارجاع به اختلاف پس از رد فسخ

    disputed --> terminated: توافق بعدی و امضای اقاله دوطرفه
    disputed --> completed: حل اختلاف و تأیید انجام دوطرفه

    withdrawn --> [*]
    rejected --> [*]
    expired --> [*]
    completed --> [*]
    terminated --> [*]
```

**قوانین کلیدی:**
- **لغو پیش از امضا (`withdrawn`):** فرستنده می‌تواند پیش از امضای طرف دوم پیشنهاد را پس بگیرد.
- **رد پیشنهاد (`rejected`):** طرف دوم می‌تواند با دلیل اختیاری/اجباری پیشنهاد را رد کند.
- **درخواست فسخ (`termination_requested`):** هر یک از دو طرف می‌تواند روی قرارداد `sealed` با ذکر دلیل اجباری و **امضای Ed25519 روی payload اقاله** درخواست فسخ ثبت کند.
- **تأیید اقاله (`terminated`):** فقط طرف مقابل با **امضای Ed25519 دوم** روی همان payload اقاله آن را نهایی می‌کند. سند اصلی هرگز حذف نمی‌شود و الحاقیه فسخ به آن پیوست می‌گردد.
- **مخالفت یا انصراف از فسخ:** وضعیت به `sealed` برمی‌گردد و کل ماجرا در **تاریخچه رویدادها (`chat_contract_events`)** باقی می‌ماند.
- **اعلام اختلاف (`disputed`):** در صورت رد فسخ یا گذشت سررسید بدون تأیید انجام، هر یک از طرفین می‌تواند وضعیت «اختلاف ثبت‌شده» را با دلیل ثبت کند تا در استعلام وب و نسخه چاپی به‌صورت شفاف مشخص باشد.
- **جدول Audit Trail (`chat_contract_events`):** ثبت تغییرناپذیر هر رویداد (`created`, `signed`, `withdrawn`, `rejected`, `expired`, `completion_marked`, `completed`, `termination_requested`, `termination_confirmed`, `termination_rejected`, `termination_cancelled`, `disputed`) همراه با زمان دقیق سرور، بازیگر، دلیل و امضای Ed25519.

---

### ۲.۳ نسخه وب امنیتی، نمایشی و قابل چاپ رسمی A4 (Dual-Mode Security)

برای اینکه هم از نشت متن خصوصی قرارداد جلوگیری شود و هم کاربر از چت موبایل/وب به‌راحتی نسخه رسمی قابل چاپ بگیرد، دو سطح دسترسی طراحی می‌شود:

#### حالت ۱ — استعلام عمومی امن (بدون نیاز به لاگین)
- مسیر: `/verify-seal` و `/verify-seal/[code]`
- هدف: اعتبارسنجی پرینت کاغذی یا کد رهگیری توسط هر شخص ثالث.
- اطلاعات قابل نمایش:
  - **هشدار وضعیت لحظه‌ای:** اگر کسی پرینت قدیمی یک قرارداد فسخ‌شده را اسکن کند، بلافاصله بنر برجسته **«این سند در تاریخ X به صورت دوطرفه فسخ شده است»** نمایش داده می‌شود.
  - کد رهگیری رسمی (`VST-1405-...`)، عنوان کلی (یا عنوان کوتاه)، نام نمایشی طرفین (بدون ایمیل/شماره/شناسه داخلی)، وضعیت تأیید امضای Ed25519، اثرانگشت کلید عمومی، هش `SHA-256` و تایم‌لاین خلاصه.
  - **ابزار بررسی محلی هش فایل/متن:** بدون ارسال فایل به سرور، مرورگر هش را محاسبه و با سند ثبت‌شده مقایسه می‌کند.
- **امنیت حریم خصوصی:** متن کامل تعهدات (`terms`) و جزئیات خصوصی/مبلغ دقیق برای افراد متفرقه نمایش داده **نمی‌شود** (مگر اینکه یکی از دو طرف با سشن معتبر یا توکن موقت وارد شده باشد).

#### حالت ۲ — سند رسمی کامل و نسخه چاپی A4 (مخصوص طرفین قرارداد)
- **ورود از چت وب:** احراز خودکار از طریق سشن `HttpOnly` موجود.
- **ورود از چت اندروید (بدون نیاز به لاگین مجدد در مرورگر):**
  - اپلیکیشن اندروید اندپوینت `POST /v1/chat/contracts/{id}/web-view-token` را صدا می‌زند.
  - سرور یک **توکن امن، تصادفی و یکبارمصرف/کوتاه‌مدت (اعتبار ۱۵ دقیقه)** متصل به همان کاربر و همان قرارداد صادر می‌کند (در Redis یا جدول/HMAC).
  - اندروید لینک `https://cafevista.ir/verify-seal/{trackingCode}?vt={token}` را با `CustomTabsIntent` / مرورگر باز می‌کند.
- **طراحی نسخه چاپی رسمی A4 (`@media print`):**
  1. حذف کامل نویگیشن، دکمه‌ها و کروم وب هنگام چاپ (`print:hidden`)؛ ابعاد استاندارد `A4` با `@page { size: A4 portrait; margin: 14mm; }`.
  2. حاشیه امنیتی مونوکروم، سربرگ رسمی **Vista Seal**، شماره رهگیری، تاریخ و ساعت دقیق شمسی صدور پرینت.
  3. **واترمارک امنیتی مورب پس‌زمینه** حاوی کد رهگیری + وضعیت سند:
     - برای سند معتبر: `VISTA SEAL • VST-1405-XXXX-XXXX`
     - برای سند فسخ‌شده: واترمارک بزرگ و واضح **`فسخ‌شده — اقاله دوطرفه`** روی کل صفحه تا نسخه قدیمی قابل سوءاستفاده نباشد.
     - برای سند دارای اختلاف: `دارای اختلاف ثبت‌شده`
  4. **جدول مشخصات طرفین:** نام کامل، `@username`، وضعیت تیک تأیید ویستا و اثرانگشت کوتاه کلید عمومی Ed25519.
  5. **متن کامل تعهدات:** عنوان، دسته‌بندی، مبلغ با ارقام فارسی/حروف یا برچسب توافق، تاریخ سررسید شمسی، نام و هش `SHA-256` پیوست (در صورت وجود).
  6. **کادر دوگانه امضای دیجیتال:** تاریخ و ساعت دقیق شمسی امضای هر طرف + نتیجه بررسی سرور + نتیجه بررسی زنده مرورگر با `WebCrypto Ed25519`.
  7. **کادر الحاقیه فسخ/اختلاف** (در صورت وجود): دلیل، زمان، و امضاهای دوطرفه اقاله.
  8. **جدول تاریخچه وقایع (Audit Log)** با برچسب زمانی شمسی.
  9. **فوتر ضدجعل:** **QR Code برداری SVG** (بدون تاری در چاپ روی کاغذ، بدون وابستگی سنگین) متصل به لینک استعلام آنلاین کد رهگیری + هش `SHA-256` کامل سند و جمله راهنمای راستی‌آزمایی.

---

### ۲.۴ قابلیت‌های کاربردی جدید در ساخت و مدیریت

- **الگوهای آماده سریع (Quick Templates):**
  - پروژه / فریلنس (موضوع، تحویل، مراحل بازبینی، مبلغ)
  - خرید و فروش (کالا/خدمات، وضعیت تحویل، شرایط مرجوعی)
  - امانت / قرض (مبلغ یا وسیله، تاریخ بازگشت)
  - توافق آزاد
- **تقویم سررسید شمسی واقعی:** چیپ‌های سریع (فردا، ۳ روز، ۱ هفته، ۲ هفته، ۱ ماه، بدون سررسید) + امکان انتخاب تاریخ دلخواه شمسی + فرمت خودکار مبالغ فارسی.
- **پیوست فایل مرجع واقعی (Attachment Hash):** امکان انتخاب عکس/PDF هنگام ثبت قول‌نامه و محاسبه هش `SHA-256` فایل روی دستگاه و درج آن داخل payload امضاشده (بدون اجبار به آپلود فایل حجیم).
- **مرحله پیش‌نمایش و تأیید قبل از امضا (Review → Biometric Sign):** جلوگیری از امضای تصادفی؛ کاربر ابتدا خلاصه حقوقی سند و کد رهگیری/هش پیش‌نمایش را می‌بیند، سپس با بیومتریک/پین امضا می‌کند.
- **نوار دسترسی سریع بالای چت:** اگر در مکالمه قرارداد در انتظار امضا یا در انتظار پاسخ به درخواست فسخ وجود داشته باشد، یک نوار باریک و تمیز مونوکروم بالای چت با دکمه پرش/اقدام نمایش داده می‌شود.
- **بایگانی «قول‌نامه‌های من»:** دسترسی به فهرست تمام قراردادها با فیلتر وضعیت (`همه`، `در انتظار`، `فعال`، `فسخ‌شده`، `تکمیل‌شده`، `اختلاف`) در صفحه `/contracts` وب و از منوی چت اندروید.

---

### ۲.۵ زبان طراحی و UX (هماهنگ با طراحی مونوکروم و تحریریه‌ای فعلی ویستا)

- **پالت بومی بدون ظاهر AI-generated:**
  - اندروید: استفاده صرف از `MaterialTheme.colorScheme` (`surface`، `surfaceVariant`، `outlineVariant`، `onSurface`، `onSurfaceVariant`) و رنگ‌های معنایی ملایم فقط برای وضعیت‌های کلیدی (سبز خیلی ملایم برای مهر تأیید، قرمز/کهربایی ملایم برای فسخ/انتظار).
  - وب: پشتیبانی کامل از **Light و Dark Mode** با استایل مونوکروم تمیز مشابه اسناد رسمی و پیام‌رسان‌های مدرن (حذف کامل پس‌زمینه سرمه‌ای ثابت `#0D1017` و گرادیان‌های نئونی).
- **حذف اسپم کارت‌های تکراری در چت (اندروید و وب):**
  - پیام اصلی قول‌نامه همیشه با **جدیدترین وضعیت تأییدشده** آپدیت می‌شود.
  - پیام‌های رویداد بعدی (`signed`, `completed`, `termination_requested`, `terminated`, `rejected`, `disputed`) به صورت یک **پیل خطی ظریف (Event Pill)** نمایش داده می‌شوند (مثال: `سارا این قول‌نامه را امضا و مهر کرد • ۱۴:۲۳` با دکمه لمسی رفتن به سند اصلی).
- **چت وب کاملاً تعاملی:**
  - تولید و نگهداری امن کلید خصوصی **Ed25519 غیرقابل استخراج (`extractable: false`)** در IndexedDB از طریق `WebCrypto API` (با fallback و پیام شفاف در مرورگرهای قدیمی که Ed25519 را پشتیبانی نمی‌کنند).
  - مودال‌های تمیز ساخت قرارداد (`CreateContractModal`) و درخواست/تأیید فسخ (`TerminateContractModal`) در چت وب.

---

## بخش ۳ — نقشه تغییرات فایل‌به‌فایل

### ۱) بک‌اند (`E:\vista-backend`)

- **مهاجرت جدید:** `db/migrations/000030_chat_contracts_pro.up.sql` و `.down.sql`
  - افزودن ستون‌ها به `chat_contracts`:
    - `tracking_code TEXT UNIQUE NOT NULL` (با backfill رکوردهای قبلی)
    - `category TEXT NOT NULL DEFAULT 'general'`
    - `party_a_name TEXT NOT NULL DEFAULT ''`, `party_b_name TEXT NOT NULL DEFAULT ''`
    - `attachment_name TEXT NOT NULL DEFAULT ''`
    - `rejection_reason TEXT NOT NULL DEFAULT ''`
    - `termination_requested_by UUID`, `termination_reason TEXT NOT NULL DEFAULT ''`, `termination_requested_at TIMESTAMPTZ`
    - `termination_canonical_payload TEXT NOT NULL DEFAULT ''`
    - `termination_req_pubkey TEXT`, `termination_req_signature TEXT`
    - `termination_confirm_pubkey TEXT`, `termination_confirm_signature TEXT`
    - `terminated_at TIMESTAMPTZ`
    - `disputed_by UUID`, `dispute_reason TEXT NOT NULL DEFAULT ''`, `disputed_at TIMESTAMPTZ`
    - `expires_at TIMESTAMPTZ`
  - ایجاد جدول `chat_contract_events` (شناسه، `contract_id`، `actor_id`، `event_type`، `reason`، `pubkey`، `signature`، `created_at`) با ایندکس `(contract_id, created_at ASC)`.
- **`internal/chat/contracts.go` و `internal/chat/handlers.go`:**
  - تولیدگر کد رهگیری یکتا با سال شمسی و رقم کنترل.
  - خواندن امن نام/یوزرنیم/تیک تأیید طرفین از جدول `profiles`.
  - پیاده‌سازی کامل `BuildTerminationCanonicalPayload` و اندپوینت‌های جدید:
    - `POST /v1/chat/contracts/{id}/withdraw`
    - `POST /v1/chat/contracts/{id}/terminate/request`
    - `POST /v1/chat/contracts/{id}/terminate/confirm`
    - `POST /v1/chat/contracts/{id}/terminate/reject`
    - `POST /v1/chat/contracts/{id}/terminate/cancel`
    - `POST /v1/chat/contracts/{id}/dispute`
    - `POST /v1/chat/contracts/{id}/web-view-token`
    - `GET /v1/chat/contracts/{id}/events`
  - ارتقای `GET /v1/public/verify-seal/{codeOrId}`:
    - پذیرش هم `tracking_code` و هم `UUID`.
    - Rate Limit ضد اسکن کورکورانه.
    - حالت دوگانه: پاسخ **عمومی امن** (بدون `terms` محرمانه) یا پاسخ **کامل با `events` و امضاها** در صورت احراز طرفین از طریق JWT یا `?vt=<token>`.
- **`internal/chat/contracts_test.go`:**
  - تست‌های کامل کد رهگیری، ماشین وضعیت فسخ/مخالفت/انصراف/اختلاف، اعتبارسنجی Ed25519 روی اقاله، و جداسازی سطح دسترسی عمومی/خصوصی در `verify-seal`.

### ۲) وب (`E:\vista-web`)

- **`src/lib/auth/routes.ts`:** افزودن `/verify-seal` به `PUBLIC_PATH_PREFIXES`، `shouldHideAppShell` و `shouldHideMobileNav`.
- **`src/lib/chat/microContract.ts`:** ارتقای مدل داده، پشتیبانی از وضعیت‌های جدید، `resolveLatestContractStates`، `buildTerminationCanonicalPayloadWeb` و تولیدگر کد/متن رویداد.
- **`src/lib/chat/contractIdentityWeb.ts` (جدید):** مدیریت کلید Ed25519 غیرقابل استخراج در IndexedDB برای امضا در چت وب.
- **`src/components/contracts/QrCodeSvg.tsx` (جدید):** تولیدگر QR Code برداری SVG برای وضوح چاپ A4.
- **`src/components/contracts/OfficialContractDocument.tsx` (جدید):** قالب سند رسمی مونوکروم با حالت نمایش صفحه و `@media print` دقیق A4، واترمارک امنیتی، کادر دوگانه امضا، الحاقیه اقاله و تایم‌لاین وقایع.
- **`src/app/verify-seal/page.tsx` (جدید):** صفحه عمومی استعلام با کد رهگیری.
- **`src/app/verify-seal/[id]/page.tsx` (بازنویسی کامل):** اتصال به API دوگانه جدید (با پشتیبانی از `?vt=` و سشن HttpOnly)، رفع کرش `party_a_id`، اجرای واقعی WebCrypto Ed25519، ابزار بررسی محلی هش فایل/متن و دکمه چاپ A4.
- **`src/app/contracts/page.tsx` (جدید):** بایگانی «قول‌نامه‌های من» با فیلتر وضعیت و دسترسی سریع به چاپ/فسخ.
- **`src/components/chat/MicroContractCard.tsx` (بازطراحی):** طراحی مونوکروم تحریریه‌ای، Event Pill برای فریم‌های تغییر وضعیت، و دکمه‌های تعاملی (امضا، تکمیل، درخواست/تأیید فسخ، مشاهده/چاپ).
- **`src/components/chat/MessageBubble.tsx` و `VirtualizedMessageList.tsx`:** پیاده‌سازی `resolveLatestContractStates` برای جلوگیری از نمایش وضعیت‌های کهنه در چت وب.
- **`src/components/chat/CreateContractModal.tsx` و `TerminateContractModal.tsx` (جدید):** مودال‌های ساخت و فسخ قرارداد در چت وب.

### ۳) اندروید (`E:\vista_native`)

- **`feature/chat/.../domain/model/MicroContract.kt`:**
  - افزودن `trackingCode`، `category`، `attachmentName`، `eventAction`، `rejectionReason`، فیلدهای کامل فسخ و اختلاف و متدهای `buildTerminationCanonicalPayload` / `verifyTerminationReq` / `verifyTerminationConfirm`.
  - حفظ سازگاری کامل با JSON قراردادهای قدیمی (v1) با مقدار پیش‌فرض فیلدهای جدید.
- **`feature/chat/.../data/remote/ChatApi.kt`، `domain/repository/ChatRepository.kt`، `data/repository/OfflineFirstChatRepository.kt`:**
  - افزودن اندپوینت‌های جدید (`withdraw`, `terminate/*`, `dispute`, `web-view-token`, `events`).
  - **رفع باگ بلعیدن خطا (`runCatching`):** نمایش خطای واقعی به کاربر هنگام ناموفق بودن ثبت روی سرور و جلوگیری از تولید لینک `404`.
  - همگام‌سازی `trackingCode` صادرشده از سرور روی پیام ذخیره‌شده.
- **`feature/chat/.../presentation/components/MicroContractBubble.kt` (بازطراحی کامل):**
  - طراحی مونوکروم تحریریه‌ای با `MaterialTheme.colorScheme` (کاملاً هماهنگ با لایت و دارک مود ویستا).
  - رندر فریم‌های تغییر وضعیت به‌صورت **Event Pill** ظریف به‌جای تکرار کارت کامل.
  - رفع باگ `currentUserId.isBlank()` که دکمه امضا را به فرستنده نشان می‌داد.
- **`feature/chat/.../presentation/components/CreateMicroContractSheet.kt` (ارتقای اساسی):**
  - الگوهای آماده، تقویم/انتخابگر سررسید شمسی، فرمت خودکار مبالغ فارسی، پیوست فایل مرجع با هش `SHA-256` و گام پیش‌نمایش پیش از امضای بیومتریک.
- **`feature/chat/.../presentation/components/TerminateMicroContractSheet.kt` (جدید):**
  - شیت رسمی ثبت درخواست فسخ، تأیید/رد اقاله با دلیل و امضای Ed25519 + امکان اعلام اختلاف.
- **`feature/chat/.../presentation/components/MicroContractReceiptSheet.kt` (تبدیل به شیت جامع جزئیات/رسید):**
  - کد رهگیری رسمی، QR Code، وضعیت تأیید زنده، تایم‌لاین کامل رویدادها، دکمه **«نسخه چاپی رسمی در وب»** (دریافت `vt` و باز کردن لینک در مرورگر با `CustomTabsIntent` / `ACTION_VIEW`) و دکمه‌های فسخ/اختلاف.
- **`feature/chat/.../presentation/ChatScreens.kt` و `MessagesViewModel.kt`:**
  - رفع باگ هاردکد `partyAName = "شما"` (ارسال نام واقعی پروفایل کاربر) و اصلاح استخراج `myAccountId` از سشن.
  - افزودن نوار دسترسی سریع بالای چت برای قراردادهای فعال/نیازمند اقدام.
  - سیم‌کشی کامل عملیات لغو، فسخ، تأیید/رد فسخ، اعلام اختلاف و باز کردن نسخه چاپی وب.

---

## بخش ۴ — برنامه اجرا (Phases)

### Phase 1 — Investigate & Audit
- [x] بررسی پیاده‌سازی فعلی در `E:\vista-backend`، `E:\vista-web` و `E:\vista_native`
- [x] استخراج ۹ مشکل فنی/امنیتی/UX با ارجاع دقیق `file:line`
- [x] بررسی مسیرهای عمومی وب، ساختار جدول `profiles` و آخرین شماره migration (`000029`)
- [x] تدوین گزارش و طرح معماری `docs/plans/2026-12-20-vista-seal-contracts-overhaul.md`

### Phase 2 — Backend (`E:\vista-backend`)
- [x] ایجاد migration `000030_chat_contracts_pro` (ستون‌های کد رهگیری، فسخ، اختلاف و جدول `chat_contract_events`)
- [x] پیاده‌سازی کد رهگیری یکتا، خواندن امن نام طرفین و ماشین وضعیت کامل (لغو، اقاله دوطرفه Ed25519، رد/انصراف فسخ، اختلاف)
- [x] پیاده‌سازی `web-view-token`، اندپوینت `events` و حالت دوگانه امن `GET /v1/public/verify-seal/{codeOrId}` با Rate Limit
- [x] افزودن و اجرای تست‌های `internal/chat/contracts_test.go`

### Phase 3 — Web (`E:\vista-web`)
- [x] باز کردن دسترسی عمومی `/verify-seal` در `src/lib/auth/routes.ts`
- [x] ارتقای `microContract.ts` + ایجاد `contractIdentityWeb.ts` (کلید Ed25519 در IndexedDB) و `QrCodeSvg.tsx` (`qrCodeMatrix.ts`)
- [x] ساخت صفحه جستجوی `/verify-seal` و بازنویسی `/verify-seal/[id]` + `OfficialContractDocument.tsx` (امنیتی + چاپی A4 با واترمارک و WebCrypto verify)
- [x] ساخت صفحه بایگانی `/contracts`
- [x] بازطراحی مونوکروم `MicroContractCard.tsx`، فشرده‌سازی Event Pill در `MessageBubble.tsx` و افزودن `CreateContractModal.tsx` و `TerminateContractModal.tsx`

### Phase 4 — Android (`E:\vista_native`)
- [x] ارتقای مدل `MicroContract.kt` (کد رهگیری، دسته‌بندی، اقاله، اختلاف، سازگاری با v1)
- [x] ارتقای `ChatApi.kt`، `ChatRepository.kt` و `OfflineFirstChatRepository.kt` + رفع `runCatching` بی‌صدا
- [x] بازطراحی مونوکروم `MicroContractBubble.kt` با Event Pill و رفع باگ `currentUserId`
- [x] ارتقای `CreateMicroContractSheet.kt` (الگوها، تاریخ شمسی، پیوست `SHA-256`، پیش‌نمایش قبل از امضا)
- [x] ایجاد `TerminateMicroContractSheet.kt` و ارتقای `MicroContractReceiptSheet.kt` (تایم‌لاین + دکمه نسخه چاپی وب با `vt`)
- [x] رفع باگ `partyAName = "شما"`، افزودن نوار دسترسی سریع بالای چت (`ActiveContractQuickStrip`) و سیم‌کشی کامل در `ChatScreens.kt` و `MessagesViewModel.kt`

### Phase 5 — Verify
- [x] اجرای `go test -v ./internal/chat/...` (۵/۵ تست پاس) و `go build ./...` (exit 0) در `E:\vista-backend`
- [x] اجرای `npm run type-check` (exit 0)، `npx jest tests/unit/microContract.test.ts` (۴/۴ تست پاس شامل دیکد برگشتی QR با `jsQR`) و `DISABLE_PWA_BUILD=1 NEXT_DIST_DIR=.next-verify npm run build` (تولید کامل ۷۱ صفحه) در `E:\vista-web`
- [x] اجرای `.\gradlew.bat :feature:chat:testDebugUnitTest --tests "ir.coffevista.vista_native.features.chat.domain.model.MicroContractTest" :feature:chat:compileDebugKotlin` (`BUILD SUCCESSFUL`) در `E:\vista_native`
- [x] بررسی RTL، Light/Dark Theme و `@media print` A4 روی تمام فایل‌های ایجاد/ویرایش‌شده

---

## تصمیمات و یادداشت‌ها (Decisions & Notes)

- **تست‌های اجراشده:**
  - **Backend (`E:\vista-backend`):** `TestTrackingCodeGenerationAndValidation`, `TestBuildContractCanonicalPayloadAndEd25519Verify`, `TestBuildTerminationCanonicalPayloadAndDualEd25519Verify`, `TestContractViewTokenValidation`, `TestVerifySealDualModePrivacyIsolation` همگی **PASS** (`0.154s`) + `go build ./...` موفق.
  - **Web (`E:\vista-web`):** `tsc --noEmit` بدون خطا، Jest `tests/unit/microContract.test.ts` **4/4 PASS** (شامل راستی‌آزمایی ماتریس `qrCodeMatrix.ts` با `jsQR`)، بیلد Next.js 15 موفق (`/contracts`, `/verify-seal`, `/verify-seal/[id]`). پوشه موقت `.next-verify` و خط موقت `tsconfig.json` پاکسازی شدند.
  - **Android (`E:\vista_native`):** `:feature:chat:compileDebugKotlin` و `:feature:chat:testDebugUnitTest` (`MicroContractTest`) **BUILD SUCCESSFUL** (۲m۲۲s).
- **نکته استقرار:** مهاجرت `000030_chat_contracts_pro.up.sql` آماده اجراست و علاوه بر آن `ensureContractProSchema` در بک‌اند به‌صورت ایمن و تک‌باره (`sync.Once` + `IF NOT EXISTS`) ستون‌ها و جدول `chat_contract_events` را تضمین می‌کند.
- **نکته QR:** انکودر ISO/IEC 18004 برداری SVG بدون هیچ پکیج خارجی در `src/lib/contracts/qrCodeMatrix.ts` پیاده‌سازی و با `jsQR` راستی‌آزمایی شد.
- **نکته هشدار جزئی اندروید:** دو هشدار deprecation روی `Icons.Rounded.Undo` در `MicroContractBubble.kt` وجود دارد که بدون اثر بر اجرا هستند (در صورت تمایل می‌توان به `Icons.AutoMirrored.Rounded.Undo` تغییر داد).
