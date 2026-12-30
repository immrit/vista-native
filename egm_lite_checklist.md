# گزارش ممیزی جامع باگ‌های میان‌مخزنی — EGM (Phase 1 + Phase 1.5: Critique Pause)

> **BLUF:** در ممیزی جامع Elephant-Goldfish (Phase 1 + Phase 1.5 + بازبینی‌های Wave 1A/1B/2A/2B/3A/3B/4 + Sibling-Pattern Sweep + hotfixهای زنده `NEW-53..55`) مجموعاً **259 ردیف ثبت‌شده** (**258 یافته یکتا** پس از ادغام `NEW-59 == WEB-09`) وجود دارد (**18 Critical**، **115 High**، **105 Medium** و **21 Low**). **242 ردیف** (**241 یکتا**) اصلاح و بازبینی شده (`[x]`) و **17 مورد** (شامل HOLD/partial/deferred) باقی‌مانده است (`[ ]`).

---

**وضعیت فاز:** **Wave 3B + Wave 4 + Goldfish Diff Reviews 1 & 2 + APK Release Rebuild/Re-Smoke کامل (`242 / 259` ردیف `[x]` — `17` باقی‌مانده؛ `241 / 258` یکتا)** | تغییرات Wave 3B/4 محلی و آماده بررسی پیش از commit/push/deploy
**تاریخ:** 2026-12-30
**مخازن بررسی‌شده:**
- `vista-backend` (`E:\vista-backend`)
- `vista-web` (`E:\vista-web`)
- `vista-manager` (`E:\vista-manager`)
- `vista_native` (`E:\vista_native`)

## خلاصه آماری یافته‌ها

| گروه / مخزن | Critical | High | Medium | Low | جمع |
| --- | ---: | ---: | ---: | ---: | ---: |
| Cross-Repo / Architecture (`ARCH`) — Phase 1 | 0 | 2 | 1 | 1 | 4 |
| `vista-backend` (`BE`) — Phase 1 | 2 | 4 | 7 | 1 | 14 |
| `vista-web` (`WEB`) — Phase 1 | 2 | 5 | 6 | 1 | 14 |
| `vista-manager` (`MGR`) — Phase 1 | 0 | 6 | 7 | 4 | 17 |
| `vista_native` — Contracts & Network (`AND`) — Phase 1 | 0 | 5 | 4 | 1 | 10 |
| `vista_native` — Runtime, Concurrency & Security (`ANDR`) — Phase 1 | 1 | 6 | 7 | 2 | 16 |
| **جمع فرعی Phase 1** | **5** | **28** | **32** | **10** | **75** |
| Design System & UI/UX Parity (`UX`) — Phase 1.5 | 2 | 11 | 4 | 1 | 18 |
| Ecosystem Sync & Single Source of Truth (`SYNC`) — Phase 1.5* | 2 | 9 | 3 | 0 | 14 |
| Schema, Migrations & Data Lifecycle (`DATA`) — Phase 1.5 | 3 | 8 | 7 | 0 | 18 |
| Domains, Security Config & Dependencies (`INFRA`) — Phase 1.5 | 2 | 6 | 9 | 1 | 18 |
| Performance & Network Resilience (`PERF`) — Phase 1.5 | 1 | 9 | 8 | 0 | 18 |
| Observability, Logging & Test Gaps (`OBS`) — Phase 1.5 | 1 | 11 | 4 | 0 | 16 |
| **جمع فرعی Phase 1.5** | **11** | **54** | **35** | **2** | **102** |
| Wave 1A Review Discoveries (`NEW-01..12`) | 0 | 5 | 7 | 0 | 12 |
| Sibling-Pattern Sweep & Pre-Exec (`NEW-13..33`) | 0 | 4 | 12 | 5 | 21 |
| Wave 1B Review & Proxy Check (`NEW-34..42`) | 1 | 6 | 2 | 0 | 9 |
| Wave 2A Review Discoveries (`NEW-43..52`) | 0 | 3 | 6 | 1 | 10 |
| Phase 2 Live Hotfix Discoveries (`NEW-53..55`) | 1 | 1 | 1 | 0 | 3 |
| Wave 2B Review Discoveries (`NEW-56..71`) | 0 | 8 | 5 | 3 | 16 |
| Wave 3A Review Discoveries (`NEW-72..82`) | 0 | 6 | 5 | 0 | 11 |
| **مجموع کل (ردیف ثبت‌شده)** | **18** | **115** | **105** | **21** | **259** |
| **اصلاح‌شده در Wave 1A..4 + Hotfix (`[x]`)** | **17** | **112** | **92** | **21** | **242** |
| **باقی‌مانده / HOLD / Partial (`[ ]`)** | **1** | **3** | **13** | **0** | **17** |

*\*نکته deduplication: موارد `SYNC-02` (معادل `WEB-01`: `payment_url` vs `url`) و `SYNC-04` (معادل `INFRA-02`: placeholderهای `assetlinks.json` و `apple-app-site-association`) برای جلوگیری از تکرار حذف شدند و ارجاع متقابل آن‌ها در موارد اصلی حفظ شده است.*

## نقشه معماری و مرزهای اعتماد (Elephant Map)

- **API Gateway & Proxies:** کلاینت `vista-web` از طریق `src/app/api/backend/[...path]/route.ts` و پنل `vista-manager` از طریق `src/app/api/backend/[...path]/route.ts` به `vista-backend` متصل می‌شوند؛ `vista_native` به‌صورت مستقیم با OkHttp (`@InternalApi` + `PolicyAwareInternalCallFactory`) و با TLS pinning به `vista-backend` وصل می‌شود.
- **Auth & Token Scopes:** `vista-backend` توکن‌های JWT با الگوریتم `HS256` و claimهای `typ` (`access`)، `scope` (`""` کامل، `"game"` برای WebView بازی، `"ai"` برای Vista AI)، `did` (`VerifiedDeviceID`) و `sid` (`SessionID`) صادر می‌کند. در مسیر `/ws` از `VerifiedDeviceID` استفاده می‌شود اما در Secret Chat همچنان fallback به `X-Device-ID` وجود دارد (`BE-06`).
- **Four-Eyes & RBAC Trust Boundary:** پنل `vista-manager` مجوزها را بر پایه `rbacRole`/`permissions` و kill-switchهای `system/service.go` مدیریت می‌کند، اما میان نام کلیدهای `approvals.go` (`MGR-01`)، تعریف صفحات `navConfig.ts` (`MGR-09`, `MGR-10`) و منطق `UnassignRBACRole`/`requireModGame` (`BE-12`) ناهماهنگی جدی وجود دارد.
- **Data Stores & Sync:** PostgreSQL منبع حقیقت کاربران/پست‌ها/تراکنش‌ها/قراردادها است؛ ScyllaDB پیام‌های چت را نگه می‌دارد؛ Redis برای rate limit، قفل‌ها، revocation و pub/sub WebSocket استفاده می‌شود؛ و `vista_native` از Room به‌همراه `DatabaseFieldCipher` و `ChatE2EEService` (SharedPreferences + Android Keystore) استفاده می‌کند.
- **Error Envelope:** سه قالب ناسازگار خطا در `vista-backend` وجود دارد (`errorResponse` آبجکتی، `writeFeatureDisabled` با `error` رشته‌ای، و `PROFILE_INCOMPLETE` بدون کلید `error`).

---

## 1. باگ‌های معماری و میان‌مخزنی (`ARCH`)

- [x] **ARCH-01 [High] `[W2A-REVIEW: CONFIRMED]`** — ترتیب اشتباه `corsMiddleware` و `loggingMiddleware` در زنجیره middleware
  - **Repo:** `vista-backend` (اثرگذار بر `vista-web` و `vista-manager`)
  - **File:** [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L140-L148)
  - **Symbol:** `Server.RoutesWithModules`
  - **Category:** Architecture / StateSync
  - **Root Cause:** `corsMiddleware` و `loggingMiddleware` درون `bodySizeMiddleware`، `banMiddleware`، `featureMiddleware` و `maintenanceMiddleware` قرار گرفته‌اند؛ بنابراین هنگام رد شدن درخواست (از جمله preflight `OPTIONS`) با وضعیت 403/413/503، هیچ هدر CORS برگردانده نمی‌شود و درخواست‌های مسدودشده نیز لاگ نمی‌شوند. کلاینت‌های مرورگر به‌جای دریافت JSON خطای `maintenance_mode` یا `FEATURE_DISABLED` یا `banned` با خطای opaque CORS مواجه می‌شوند و `SystemControlGate` علت واقعی را نمی‌بیند.
  - **Verification Steps:** حالت `maintenance_mode` یا یک feature flag را فعال/غیرفعال کنید و از مرورگر یا `curl` با هدر `Origin: https://cafevista.ir` و متد `OPTIONS` یا `GET` به یک endpoint غیر از system status درخواست بزنید؛ عدم وجود هدر `Access-Control-Allow-Origin` در پاسخ 503/403 تأیید می‌شود.

- [ ] **ARCH-02 [Medium]** — ناهماهنگی ساختار JSON خطا در `vista-backend`
  - **Repo:** `vista-backend` (اثرگذار بر هر ۳ کلاینت)
  - **File:** [middleware.go](file:///E:/vista-backend/internal/httpapi/middleware.go#L105-L115), [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L698-L709)
  - **Symbol:** `Server.RequireAuth`, `writeFeatureDisabled`
  - **Category:** Contract
  - **Root Cause:** پاسخ‌های استاندارد خطا دارای ساختار `{"error":{"code":"...","message":"..."}}` هستند، اما `writeFeatureDisabled` مقدار `error` را به‌صورت رشته (`"feature_disabled"`) برمی‌گرداند و `PROFILE_INCOMPLETE` اصلاً کلید `error` ندارد (`{"code":"PROFILE_INCOMPLETE","message":"..."}`). این ناسازگاری باعث شکست پارسرهای تک‌قالب در کلاینت‌ها می‌شود.
  - **Verification Steps:** با یک کاربر با `profile_completed=false` یک endpoint محافظت‌شده را صدا بزنید و همچنین یک درخواست به فیچر غیرفعال‌شده بزنید؛ سه قالب JSON متفاوت برای خطا مشاهده می‌شود.

- [x] **ARCH-03 [High] `[REVIEW: CONFIRMED]`** — درخواست health watcher به مسیر ناموجود `/health` به‌جای `/healthz`
  - **Repo:** `vista-manager` ↔ `vista-backend`
  - **File:** [alertEngine.ts](file:///E:/vista-manager/src/lib/server/alerts/alertEngine.ts#L244-L283) | Counterpart: [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L193-L195)
  - **Symbol:** `runApiHealthCheckTick`
  - **Category:** Contract
  - **Root Cause:** `alertEngine.ts` خطوط 248، 260، 277 و 279 به `${base}/health` ارجاع می‌دهند، در حالی که `vista-backend` فقط `/healthz`، `/readyz` و `/metricsz` دارد و هیچ aliasای برای `/health` در `deploy-ubuntu.sh`، `nginx*.conf` یا `docker-compose*.yml` (حتی `vista-docker`) وجود ندارد. (دقت: `vista-ai` واقعاً `/health` دارد و نباید تغییر کند.)
  - **Verification Steps:** مستقیماً `GET /health` را روی `vista-backend` اجرا کنید (پاسخ 404) و `GET /healthz` را اجرا کنید (پاسخ 200).

- [x] **ARCH-04 [Low]** `[W3B/W4-FIXED]` — شکست درخواست‌های بدون بدنه با `Transfer-Encoding: chunked` (`ContentLength == -1`)
  - **Repo:** `vista-backend`
  - **File:** [auth_handlers.go](file:///E:/vista-backend/internal/httpapi/auth_handlers.go#L109-L115), [vista_sso.go](file:///E:/vista-backend/internal/httpapi/vista_sso.go#L245-L255)
  - **Symbol:** `Server.handleLogout`, `Server.handleVistaSSOTicket`
  - **Category:** ErrorHandling
  - **Root Cause:** شرط `if r.ContentLength != 0` در حالت chunked empty body (`ContentLength == -1`) وارد `Decode` می‌شود که `io.EOF` برمی‌گرداند و پاسخ اشتباه 400 `invalid JSON payload` تولید می‌کند.
  - **Verification Steps:** یک درخواست `POST /v1/auth/logout` یا `POST /v1/sso/ticket` با `Transfer-Encoding: chunked` و بدنه خالی ارسال کنید؛ پاسخ 400 دریافت می‌شود.

---

## 2. باگ‌های `vista-backend` (`BE`)

- [x] **BE-01 [Critical] `[REVIEW: CONFIRMED]`** — عدم تطابق تعداد ستون‌ها در `CreateUser` و `scanUser` (شکست کامل ثبت‌نام)
  - **Repo:** `vista-backend`
  - **File:** [repository.go](file:///E:/vista-backend/internal/auth/repository.go#L233-L260), [repository.go](file:///E:/vista-backend/internal/auth/repository.go#L1008-L1052)
  - **Symbol:** `Repository.CreateUser`, `scanUser`
  - **Category:** Data/SQL
  - **Root Cause:** کوئری `CreateUser` در بخش `RETURNING` و `SELECT * FROM inserted_user` تعداد **۱۳ ستون** برمی‌گرداند (شامل `registration_country`)، اما `scanUser` فقط **۱۲ متغیر** به `row.Scan(...)` می‌دهد. بنابراین هر ثبت‌نام جدید (`POST /v1/auth/register` و `POST /v1/auth/verify-otp` برای کاربر جدید) رکوردهای `users` و `profiles` را commit می‌کند و سپس با خطای pgx (`got 13 and 12`) پاسخ 500 می‌دهد و تلاش بعدی با خطای تکراری بودن شماره/ایمیل شکست می‌خورد.
  - **Verification Steps:** روی دیتابیس migrate‌شده یک `POST /v1/auth/register` با ایمیل/شماره جدید بفرستید؛ پاسخ 500 برمی‌گردد در حالی که ردیف در `users` و `profiles` درج شده است.

- [x] **BE-02 [Critical] `[REVIEW: CONFIRMED]`** — استفاده از ستون ناموجود `pr.id` به‌جای `pr.user_id` در جدول `profiles`
  - **Repo:** `vista-backend`
  - **File:** [sprint_rooms.go](file:///E:/vista-backend/internal/chat/sprint_rooms.go#L324-L343), [sprint_rooms.go](file:///E:/vista-backend/internal/chat/sprint_rooms.go#L417-L436)
  - **Symbol:** `Repository.CanViewSprintPost`, `Repository.ListActiveSprintRoomsForViewer`
  - **Category:** Data/SQL
  - **Root Cause:** هر دو کوئری از `JOIN profiles pr ON pr.id = p.user_id` استفاده می‌کنند، اما کلید اصلی جدول `profiles` ستون `user_id` است و ستون `id` وجود ندارد. تمام کوئری‌های Sprint Room با SQLSTATE `42703` (`column pr.id does not exist`) شکست می‌خورند.
  - **Verification Steps:** `GET /v1/chat/sprint-rooms` یا `GET /v1/chat/sprint-rooms/post/<uuid>` را صدا بزنید و خطای 500 (`column pr.id does not exist`) را بررسی کنید.

- [x] **BE-03 [High] `[REVIEW: CONFIRMED]`** — خواندن `full_name` و `username` از جدول اشتباه `profiles` و بلعیدن خطا در قراردادها
  - **Repo:** `vista-backend`
  - **File:** [contracts.go](file:///E:/vista-backend/internal/chat/contracts.go#L690-L730)
  - **Symbol:** `Repository.lookupPartyProfiles`
  - **Category:** Data/SQL
  - **Root Cause:** ستون‌های `full_name` و `username` در جدول `users` قرار دارند نه `profiles`. کوئری `lookupPartyProfiles` با خطا شکست می‌خورد اما `if err != nil { return out }` خطا را بی‌صدا دور می‌ریزد؛ بنابراین اطلاعات `is_verified`، `verification_type`، `username` و `avatar_url` طرفین قرارداد هرگز از دیتابیس پر نمی‌شود.
  - **Verification Steps:** `GET /v1/chat/contracts` یا `GET /v1/public/verify-seal/{code}` را برای یک کاربر دارای تیک تأیید اجرا کنید و نبود اطلاعات واقعی `party_a`/`party_b` را مشاهده کنید.

- [x] **BE-04 [High] `[REVIEW: CONFIRMED]`** — ثبت strike و بن دائمی روی هدر جعلی‌پذیر `X-Device-ID` در `handleResetPasswordSMS`
  - **Repo:** `vista-backend`
  - **File:** [auth_handlers.go](file:///E:/vista-backend/internal/httpapi/auth_handlers.go#L476-L484)
  - **Symbol:** `Server.handleResetPasswordSMS`
  - **Category:** Security
  - **Root Cause:** برخلاف `handleVerifyOTP` که strike را روی `"ip:"+ip` ثبت می‌کند، `handleResetPasswordSMS` هنگام `OTP_LOCKED` مستقیم هدر کنترل‌شده توسط کلاینت `X-Device-ID` را به `banMgr.AddStrike` می‌دهد. مهاجم بدون احراز هویت می‌تواند با ارسال کد اشتباه و قرار دادن `X-Device-ID` قربانی، دستگاه او را به‌صورت دائم بن کند.
  - **Verification Steps:** روی `POST /v1/auth/reset-password-sms` با هدر `X-Device-ID: victim-dev-1` خطای `OTP_LOCKED` بسازید و کلیدهای Redis `sys:ban:strikes:victim-dev-1` و `sys:ban:active:victim-dev-1` را بررسی کنید.

- [x] **BE-05 [High] `[REVIEW: CONFIRMED]`** — ایجاد اعلان دلخواه و ارسال FCM push جعلی از طریق `POST /v1/notifications`
  - **Repo:** `vista-backend`
  - **File:** [service.go](file:///E:/vista-backend/internal/notifications/service.go#L106-L141), [handlers.go](file:///E:/vista-backend/internal/notifications/handlers.go#L53-L63)
  - **Symbol:** `Service.Create`, `Handler.handleNotifications`
  - **Category:** Security
  - **Root Cause:** endpoint قابل‌فراخوانی توسط کاربر عادی فقط لیست ناقصی از `reservedNotificationTypes` را مسدود می‌کند (مواردی مثل `post_admin_edit`، `nearby_match`، `nearby_like`، `nearby_chat_request` و `message_reaction` مسدود نیستند) و هیچ بررسی مالکیت رویداد، وضعیت بلاک یا اعتبارسنجی `deeplink` انجام نمی‌دهد.
  - **Verification Steps:** با یک حساب عادی `POST /v1/notifications` را با `recipient_id` کاربر دیگر، `type: "post_admin_edit"` و `content`/`deeplink` دلخواه ارسال کنید؛ پاسخ 201 و تحویل push/notification تأیید می‌شود.

- [x] **BE-06 [High] `[REVIEW: NEEDS_ADJUSTMENT]`** — استفاده از `appctx.DeviceID` / هدر خام `X-Device-ID` به‌جای `appctx.VerifiedDeviceID` در Secret Chat (خط دقیق `secret_device.go:109`؛ نیازمند اصلاح هم‌زمان `streamWithTicketOrAuth` و ۳ نقطه دیگر در `conversations_v2.go`/`service.go`/`handlers.go`)
  - **Repo:** `vista-backend`
  - **File:** [secret_device.go](file:///E:/vista-backend/internal/chat/secret_device.go#L105-L105), [handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L254-L257), [handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L1174-L1177), [handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L1329-L1332)
  - **Symbol:** `Service.authorizeSecretAccess`, `Handler.handleConversations`, `Handler.handleSSEStream`, `Handler.handleWSStream`
  - **Category:** Security
  - **Root Cause:** برای کنترل اتصال دستگاه به Secret Chat و ارسال رویدادهای آن روی SSE/WS به‌جای `appctx.VerifiedDeviceID` (برگرفته از claim امضاشده `did` در JWT) به `appctx.DeviceID` و هدر خام `X-Device-ID` اتکا می‌شود. در توکن‌های قدیمی بدون claim `did`، جعل هدر `X-Device-ID` قفل دستگاه Secret Chat را دور می‌زند.
  - **Verification Steps:** با یک JWT معتبر فاقد `did` و هدر `X-Device-ID` متعلق به دستگاه متصل به چت محرمانه، `GET /v1/chat/conversations/{id}/messages` و `/v1/chat/ws` را صدا بزنید و دریافت دسترسی به‌جای `403 SECRET_CHAT_DEVICE_MISMATCH` را بررسی کنید.

- [x] **BE-07 [Medium] `[W2A-REVIEW: CONFIRMED]`** — باز شدن بدون قفل (fail-open) و آزادسازی غیراتمی در `acquireWalletLock`
  - **Repo:** `vista-backend`
  - **File:** [shop_service.go](file:///E:/vista-backend/internal/nearby/shop_service.go#L57-L68)
  - **Symbol:** `Service.acquireWalletLock`
  - **Category:** Concurrency
  - **Root Cause:** هنگام رقابت یا خطای Redis (`err != nil || !ok`) تابع یک `unlock` خالی برمی‌گرداند و عملیات بدون قفل ادامه می‌یابد؛ همچنین هنگام unlock کلید را بدون بررسی مالکیت با `Del` حذف می‌کند. (تراکنش‌های SQL با `FOR UPDATE` همچنان جلوی موجودی منفی را می‌گیرند، اما هم‌زمانی بین کسر سکه و اعطای اعتبار در `BuyChatRequestPack` محافظت نمی‌شود.)
  - **Verification Steps:** دو فراخوانی هم‌زمان `acquireWalletLock` برای یک `userID` اجرا کنید؛ فراخوانی دوم فوراً بدون انتظار یا خطا عبور می‌کند.

- [x] **BE-08 [Medium] `[W2A-REVIEW: CONFIRMED]`** — احتمال panic روی `redis == nil` در `DeductCoinsForGame`
  - **Repo:** `vista-backend`
  - **File:** [coins.go](file:///E:/vista-backend/internal/game/coins.go#L48-L65), [game_handlers.go](file:///E:/vista-backend/internal/httpapi/game_handlers.go#L275-L275), [game_handlers.go](file:///E:/vista-backend/internal/httpapi/game_handlers.go#L1103-L1103), [game_handlers.go](file:///E:/vista-backend/internal/httpapi/game_handlers.go#L1153-L1153)
  - **Symbol:** `DeductCoinsForGame`
  - **Category:** Crash
  - **Root Cause:** `r.SetNX(...)` بدون بررسی `r == nil` صدا زده می‌شود، در حالی که سرور هنگام نبود Redis ادامه می‌دهد و handlerهای `chargeMatchSlot`، `handleRespin` و `handleLifeline` وجود `h.redis` را چک نمی‌کنند.
  - **Verification Steps:** در تست واحد `DeductCoinsForGame(ctx, nil, coinSvc, uid, 50)` را اجرا کنید؛ nil-pointer panic رخ می‌دهد.

- [x] **BE-09 [Medium] `[W2A-REVIEW: CONFIRMED]`** — قفل fail-open، unlock غیراتمی و بلعیدن خطای پرداخت جایزه در `awardFinishedMatch`
  - **Repo:** `vista-backend`
  - **File:** [game_handlers.go](file:///E:/vista-backend/internal/httpapi/game_handlers.go#L137-L250)
  - **Symbol:** `GameHandler.awardFinishedMatch`
  - **Category:** Concurrency
  - **Root Cause:** در صورت خطای `SetNX` عملیات بدون قفل ادامه می‌یابد؛ `Del` توکن قفل را چک نمی‌کند؛ و خطاهای `AddCoins`، `AddXP`، `IncrementGameStats` و `incrementMatchMissions` دور ریخته می‌شوند ولی `match.RewardedAt` ثبت می‌شود. این باعث احتمال اعطای دوباره یا از دست رفتن دائمی جایزه می‌شود.
  - **Verification Steps:** خطای موقت در `AddCoins` هنگام پایان مسابقه شبیه‌سازی کنید؛ `match.RewardedAt` همچنان غیرصفر ذخیره می‌شود و retry بعدی جایزه را نمی‌پردازد.

- [x] **BE-10 [Medium] `[W2A-REVIEW: CONFIRMED]`** — شرایط مسابقه TOCTOU در محاسبه هزینه اسلات مسابقه (`chargeMatchSlot`)
  - **Repo:** `vista-backend`
  - **File:** [game_handlers.go](file:///E:/vista-backend/internal/httpapi/game_handlers.go#L255-L279)
  - **Symbol:** `GameHandler.chargeMatchSlot`
  - **Category:** Concurrency
  - **Root Cause:** شمارش مسابقات فعال و ایجاد مسابقه جدید تحت یک قفل/تراکنش اتمی به ازای هر کاربر انجام نمی‌شود. دو درخواست هم‌زمان می‌توانند هر دو `active == 0` ببینند و هر دو با کارمزد صفر ساخته شوند و از `MaxActiveMatches` عبور کنند.
  - **Verification Steps:** دو درخواست هم‌زمان `POST /v1/game/duel/create` برای کاربری با `0` مسابقه فعال ارسال کنید؛ هر دو ممکن است با `feePaid: 0` موفق شوند.

- [x] **BE-11 [Medium] `[W2A-REVIEW: CONFIRMED]`** — نبود rollback هنگام خطای `AddCoins` پس از `ClaimMission`
  - **Repo:** `vista-backend`
  - **File:** [game_handlers.go](file:///E:/vista-backend/internal/httpapi/game_handlers.go#L467-L481)
  - **Symbol:** `GameHandler.handleClaimMission`
  - **Category:** ErrorHandling
  - **Root Cause:** `ClaimMission` در دیتابیس `claimed=true` را commit می‌کند و سپس `AddCoins` به‌صورت جداگانه صدا زده می‌شود. اگر `AddCoins` شکست بخورد، وضعیت مأموریت به‌صورت دائم claimed باقی می‌ماند و کاربر جایزه را دریافت نمی‌کند.
  - **Verification Steps:** پس از موفق شدن `ClaimMission`، خطا در `AddCoins` تزریق کنید و مجدداً `POST /v1/game/missions/claim` را صدا بزنید؛ پاسخ 409 بدون واریز سکه برمی‌گردد.

- [x] **BE-12 [Medium] `[REVIEW: NEEDS_ADJUSTMENT]`** — نبود بررسی مجوز در `requireModGame` و بازنگرداندن `profiles.role` در `UnassignRBACRole` (هیچ مجوز `mod_games_enabled`/`games.*` فعلاً در بک‌اند و پنل وجود ندارد؛ revert نقش باید `AND role = 'moderator'` و با بررسی `subscription_expires_at` باشد)
  - **Repo:** `vista-backend`
  - **File:** [routes.go](file:///E:/vista-backend/internal/admin/routes.go#L147-L188), [rbac.go](file:///E:/vista-backend/internal/admin/rbac.go#L382-L385)
  - **Symbol:** `Handler.RegisterRoutes` (`requireModGame`), `Repository.UnassignRBACRole`
  - **Category:** Security
  - **Root Cause:** `requireModGame` با رشته خالی (`""`) فراخوانی می‌شود که باعث عبور هر moderator با هر نقش محدودی (مثل `finance_analyst`) روی مسیرهای ban/unban بازیکن و تأیید سوالات بازی می‌شود. همچنین `UnassignRBACRole` فقط ردیف `admin_user_roles` را پاک می‌کند اما `profiles.role` را از `'moderator'` برنمی‌گرداند.
  - **Verification Steps:** با نقش `finance_analyst` درخواست `POST /api/v1/admin/game/players/{id}/ban` بزنید؛ سپس `DELETE /api/v1/admin/rbac/assignments/{user_id}` را اجرا کرده و باقی ماندن `profiles.role = 'moderator'` را بررسی کنید.

- [x] **BE-13 [Medium] `[W2A-REVIEW: CONFIRMED]`** — نبود lockout/rate-limit در تأیید حذف حساب و نبود invalidation کش در مسیر legacy
  - **Repo:** `vista-backend`
  - **File:** [deletion.go](file:///E:/vista-backend/internal/auth/deletion.go#L184-L243), [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L223-L226), [middleware.go](file:///E:/vista-backend/internal/httpapi/middleware.go#L122-L128)
  - **Symbol:** `Service.ConfirmAccountDeletion`
  - **Category:** Security
  - **Root Cause:** هیچ شمارنده تلاش ناموفق/قفل برای OTP حذف حساب وجود ندارد و مسیرهای `/account-deletion/confirm` و `/verify-delete-code` فاقد `IPRateLimit` هستند. همچنین `middleware.go` فقط برای `"/account-deletion/"` کش `auth:state:` را پاک می‌کند و `"/verify-delete-code"` را جا انداخته است.
  - **Verification Steps:** بیش از ۱۰ کد اشتباه `otp_code` به `POST /v1/auth/account-deletion/confirm` بفرستید؛ همه `401 OTP_INVALID` بدون lockout برمی‌گردانند.

- [x] **BE-14 [Low]** — اعتماد بی‌قیدوشرط به هدر `X-Real-IP` در `HandleTLSReport`
  - **Repo:** `vista-backend`
  - **File:** [system/handler.go](file:///E:/vista-backend/internal/system/handler.go#L69-L83)
  - **Symbol:** `Handler.HandleTLSReport`
  - **Category:** Security
  - **Root Cause:** بدون بررسی اینکه `RemoteAddr` یک proxy مورد اعتماد است، هدر `X-Real-IP` به‌عنوان کلید rate limit استفاده می‌شود؛ مهاجم می‌تواند با چرخش این هدر محدودیت ۲۰ درخواست در دقیقه را دور بزند.
  - **Verification Steps:** بیش از ۲۰ درخواست به `POST /api/v1/system/tls-report` با مقادیر مختلف `X-Real-IP` ارسال کنید؛ هیچ‌کدام 429 نمی‌گیرند.

---

## 3. باگ‌های `vista-web` (`WEB`)

- [x] **WEB-01 [Critical] `[REVIEW: CONFIRMED]`** — خواندن `data.payment_url` به‌جای `data.url` در خرید اشتراک پریمیوم
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [page.tsx](file:///E:/vista-web/src/app/settings/premium/page.tsx#L105-L119) | Counterpart: [payment/service.go](file:///E:/vista-backend/internal/payment/service.go#L566-L569)
  - **Symbol:** `PremiumPage.handlePurchase`
  - **Category:** Contract
  - **Root Cause:** بک‌اند پاسخ `ZibalRequestResult` را با کلیدهای `track_id` و `url` برمی‌گرداند، اما صفحه `/settings/premium` کلید `payment_url` را می‌خواند. تمام خریدهای اشتراک در وب حتی با موفقیت درگاه Zibal با خطا متوقف می‌شوند.
  - **Verification Steps:** در `/settings/premium` روی یک پلن کلیک کنید؛ پاسخ `POST /api/backend/v1/payment/zibal/request` برابر 200 با `{"track_id":...,"url":"https://gateway.zibal.ir/start/..."}` است اما UI خطای اتصال به درگاه نشان می‌دهد.

- [x] **WEB-02 [Critical] `[REVIEW: CONFIRMED]`** — حذف هدر `X-QR-Poll-Secret` توسط proxy وب (شکست کامل ورود با QR)
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [route.ts](file:///E:/vista-web/src/app/api/backend/%5B...path%5D/route.ts#L129-L174) | Counterpart: [session_handlers.go](file:///E:/vista-backend/internal/httpapi/session_handlers.go#L321-L323), [session/service.go](file:///E:/vista-backend/internal/session/service.go#L1437-L1532)
  - **Symbol:** `copyRequestHeaders`
  - **Category:** Contract
  - **Root Cause:** `sessionService.ts` هدر `X-QR-Poll-Secret` را هنگام poll وضعیت QR ارسال می‌کند اما `copyRequestHeaders` در BFF proxy آن را در allowlist ندارد و حذف می‌کند. بک‌اند به‌طور الزامی این هدر را اعتبارسنجی می‌کند و همیشه `403 QR_POLL_FORBIDDEN` برمی‌گرداند.
  - **Verification Steps:** در `/auth` ورود با QR را باز کنید؛ `POST /api/backend/v1/sessions/qr/create` وضعیت 201 می‌دهد اما `GET /api/backend/v1/sessions/qr/status` با وجود ارسال هدر از مرورگر، همیشه 403 می‌گیرد.

- [x] **WEB-03 [High] `[REVIEW: NEEDS_ADJUSTMENT]`** — خواندن `paymentUrl`/`payment_url` به‌جای `url` در `/api/payment/create` (صفر caller در UI؛ همچنین خطای `message` و اعتبارسنجی `gateway.zibal.ir` جا افتاده)
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [route.ts](file:///E:/vista-web/src/app/api/payment/create/route.ts#L68-L78) | Counterpart: [payment/service.go](file:///E:/vista-backend/internal/payment/service.go#L566-L569)
  - **Symbol:** `POST`
  - **Category:** Contract
  - **Root Cause:** مشابه `WEB-01`، این route به‌جای `payload.url` دنبال `payload.paymentUrl ?? payload.payment_url` می‌گردد و همیشه `paymentUrl: undefined` برمی‌گرداند.
  - **Verification Steps:** با نشست معتبر `POST /api/payment/create` با `{"plan":"monthly"}` ارسال کنید و نبود `paymentUrl` را در پاسخ مشاهده کنید.

- [x] **WEB-04 [High]** — ارسال فیلد `is_admin` به‌جای `make_admin` در تغییر ادمین گروه
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [GroupDetailsSheet.tsx](file:///E:/vista-web/src/components/chat/GroupDetailsSheet.tsx#L360-L375) | Counterpart: [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L1067-L1078)
  - **Symbol:** `handleToggleAdmin`
  - **Category:** Contract
  - **Root Cause:** وب `{ is_admin: !member.is_admin }` می‌فرستد اما Go کلید `make_admin` را decode می‌کند و مقدار آن به‌صورت پیش‌فرض `false` می‌ماند. بنابراین ارتقا به ادمین همیشه کاربر را غیر‌ادمین نگه می‌دارد/عزل می‌کند در حالی که UI به‌صورت optimistic پیام موفقیت نشان می‌دهد.
  - **Verification Steps:** از `GroupDetailsSheet` یک عضو عادی را به مدیر ارتقا دهید؛ پس از رفرش صفحه کاربر همچنان غیر‌ادمین است.

- [x] **WEB-05 [High]** — استفاده از متد `POST` به‌جای `DELETE` برای unpin پیام
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [useMessages.ts](file:///E:/vista-web/src/hooks/useMessages.ts#L502-L512) | Counterpart: [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L395-L406)
  - **Symbol:** `togglePinMessage`
  - **Category:** Contract
  - **Root Cause:** وب برای unpin همچنان `POST /v1/chat/messages/{id}/pin` با بدنه `{ pinned: false }` می‌فرستد، در حالی که بک‌اند بدنه `POST` را نادیده گرفته و همیشه پیام را pin می‌کند (برای unpin متد `DELETE` لازم است).
  - **Verification Steps:** یک پیام پین‌شده را در `ChatWindow` unpin کنید و صفحه را reload کنید؛ پیام همچنان پین باقی می‌ماند.

- [x] **WEB-06 [High]** — مسیر اشتباه هایلایت‌ها (`/v1/stories/highlights` به‌جای `/v1/highlights`)
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [socialApi.ts](file:///E:/vista-web/src/lib/socialApi.ts#L134-L163) | Counterpart: [stories/handlers.go](file:///E:/vista-backend/internal/stories/handlers.go#L34-L35), [stories/handlers.go](file:///E:/vista-backend/internal/stories/handlers.go#L90-L99)
  - **Symbol:** `highlightApi`
  - **Category:** Contract
  - **Root Cause:** درخواست‌ها به `/v1/stories/highlights` در بک‌اند با prefix `/v1/stories/{storyId}` برخورد می‌کنند و `uuid.Parse("highlights")` خطای `400 invalid story id` می‌دهد. توابع `list` و `getStories` خطا را بلعیده و `[]` برمی‌گردانند.
  - **Verification Steps:** پروفایل کاربری با هایلایت را باز کنید و خطای `400 invalid story id` روی `/api/backend/v1/stories/highlights` را ببینید.

- [x] **WEB-07 [High]** — مسیر و متد اشتباه در `blockApi` (`block`, `unblock`, `reportUser`)
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [socialApi.ts](file:///E:/vista-web/src/lib/socialApi.ts#L166-L175) | Counterpart: [profile/handlers.go](file:///E:/vista-backend/internal/profile/handlers.go#L41-L45)
  - **Symbol:** `blockApi.block`, `blockApi.unblock`, `blockApi.reportUser`
  - **Category:** Contract
  - **Root Cause:** وب `/v1/me/block/{id}` (POST/DELETE) و `/v1/me/report-user` را صدا می‌زند اما بک‌اند `/v1/me/block`، `/v1/me/unblock` و `/v1/profiles/report` را ثبت کرده است. بلاک/آنبلاک از صفحه پروفایل و گزارش کاربر از پروفایل و چت با 404/405 شکست می‌خورد. (پس از اصلاح مسیر گزارش باید `WEB-14` نیز اصلاح شود.)
  - **Verification Steps:** در `/profile/[username]` گزینه‌های Block/Unblock/Report را بزنید و پاسخ‌های 404/405 را مشاهده کنید.

- [x] **WEB-08 [Medium]** — مسیر اشتباه درخواست تیک تأیید (`/v1/me/verification-request`)
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [backendApi.ts](file:///E:/vista-web/src/lib/backendApi.ts#L212-L214) | Counterpart: [profile/handlers.go](file:///E:/vista-backend/internal/profile/handlers.go#L59-L59)
  - **Symbol:** `profileApi.requestVerification`
  - **Category:** Contract
  - **Root Cause:** بک‌اند فقط `/v1/me/verify` را ثبت کرده است، اما وب به `/v1/me/verification-request` درخواست می‌زند و همیشه 404 می‌گیرد.
  - **Verification Steps:** از منوی پروفایل خود روی «درخواست تیک تأیید» بزنید و خطای 404 را مشاهده کنید.

- [x] **WEB-09 [Medium]** *(هم‌پوشان با `NEW-59`)* — فراخوانی endpointهای پیاده‌سازی‌نشده mute کاربر و اعلان
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [socialApi.ts](file:///E:/vista-web/src/lib/socialApi.ts#L176-L206)
  - **Symbol:** `blockApi.muteNotifications`, `unmuteNotifications`, `getMutedNotificationUsers`, `muteApi.*`
  - **Category:** Contract
  - **Root Cause:** مسیرهای `/v1/me/mute-notifications*`، `/v1/me/mute/{id}` و `/v1/me/muted-users` در `vista-backend` وجود ندارند. صفحات muted خطا را بلعیده و لیست خالی نمایش می‌دهند.
  - **Verification Steps:** `/settings/notifications/muted` یا `/settings/privacy/muted` را باز کنید و پاسخ 404 را بررسی کنید.

- [ ] **WEB-10 [Medium]** — نبود endpoint `/readers` در بک‌اند و نادیده گرفتن زیرمسیر در `handleMessages`
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [MessageInfoSheet.tsx](file:///E:/vista-web/src/components/chat/MessageInfoSheet.tsx#L28-L36) | Counterpart: [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L340-L341)
  - **Symbol:** `MessageInfoSheet`
  - **Category:** Contract
  - **Root Cause:** `MessageInfoSheet` مسیر `.../messages/{messageId}/readers` را فراخوانی می‌کند، اما `handleConversationByID` زیرمسیر `parts[2:]` را نادیده گرفته و یک صفحه کامل از پیام‌ها را (بدون کلید `readers`) برمی‌گرداند.
  - **Verification Steps:** `MessageInfoSheet` را برای یک پیام خوانده‌شده باز کنید؛ JSON پاسخ شامل لیست پیام‌ها است و UI همیشه «هنوز کسی پیام را نخوانده» نمایش می‌دهد.

- [ ] **WEB-11 [Medium]** — نبود backend برای تمام مسیرهای WebAuthn
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [webAuthn.ts](file:///E:/vista-web/src/lib/webAuthn.ts#L32-L123)
  - **Symbol:** `registerWebAuthn`, `authenticateWebAuthn`
  - **Category:** Contract
  - **Root Cause:** هیچ مسیری برای `/v1/auth/webauthn/*` در `vista-backend` پیاده‌سازی نشده است، بنابراین فعال‌سازی ورود بیومتریک وب در `/settings` و `/auth` همیشه با 404 شکست می‌خورد.
  - **Verification Steps:** در `/settings` روی مرورگر سازگار با WebAuthn گزینه فعال‌سازی را بزنید و پاسخ 404 را ببینید.

- [x] **WEB-12 [Medium]** `[W3B/W4-FIXED]` — مسیر ناموجود `/v1/me/push-subscription` و نادیده گرفتن `res.ok`
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [webPush.ts](file:///E:/vista-web/src/lib/webPush.ts#L34-L65)
  - **Symbol:** `sendSubscriptionToBackend`, `setupPushNotifications`
  - **Category:** ErrorHandling
  - **Root Cause:** `/v1/me/push-subscription` در بک‌اند وجود ندارد و تابع `sendSubscriptionToBackend` مقدار `res.ok` را بررسی نمی‌کند؛ بنابراین `setupPushNotifications` همیشه `true` برمی‌گرداند و UI پیام موفقیت جعلی نمایش می‌دهد.
  - **Verification Steps:** در محیطی که `NEXT_PUBLIC_VAPID_PUBLIC_KEY` تنظیم شده push notification را فعال کنید؛ با وجود 404، پیام «اعلان‌های فشاری فعال شد» نشان داده می‌شود.

- [x] **WEB-13 [Medium]** `[W3B/W4-FIXED]` — تفاوت allowlist آپلود ویدیو (`.mkv` / `video/x-matroska`)
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [uploadService.ts](file:///E:/vista-web/src/lib/uploadService.ts#L24-L28) | Counterpart: [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L545-L546)
  - **Symbol:** `uploadRules.video`
  - **Category:** Contract
  - **Root Cause:** وب `video/x-matroska` (`.mkv`) را مجاز می‌داند اما `normalizeAndValidateUploadContentType` در بک‌اند فقط `mp4/mov/webm` را قبول می‌کند و با `400 UNSUPPORTED_MEDIA_TYPE` رد می‌کند.
  - **Verification Steps:** یک ویدیوی معتبر `.mkv` را از طریق `UploadService.uploadVideo` ارسال کنید و خطای `400 UNSUPPORTED_MEDIA_TYPE` از `/v1/uploads/presign` را مشاهده کنید.

- [x] **WEB-14 [Low]** — جا افتادن `batch` و `report` از `NON_UUID_SUBROUTES` در proxy وب
  - **Repo:** `vista-web` ↔ `vista-backend`
  - **File:** [route.ts](file:///E:/vista-web/src/app/api/backend/%5B...path%5D/route.ts#L24-L25), [route.ts](file:///E:/vista-web/src/app/api/backend/%5B...path%5D/route.ts#L69-L73) | Counterpart: [profile/handlers.go](file:///E:/vista-backend/internal/profile/handlers.go#L30-L45)
  - **Symbol:** `NON_UUID_SUBROUTES`, `validateProxyPath`
  - **Category:** Contract
  - **Root Cause:** پس از `profiles`، کلیدهای غیر-UUID `batch` و `report` در allowlist نیستند؛ بنابراین درخواست به `/api/backend/v1/profiles/batch` یا `/api/backend/v1/profiles/report` در خود proxy با `400 INVALID_ID` رد می‌شود.
  - **Verification Steps:** `POST /api/backend/v1/profiles/report` یا `POST /api/backend/v1/profiles/batch` ارسال کنید و پاسخ `400 INVALID_ID` از Next.js proxy دریافت کنید.

---

## 4. باگ‌های `vista-manager` (`MGR`)

- [x] **MGR-01 [High] `[REVIEW: CONFIRMED]`** — دور زدن تأیید 4-eyes در kill-switchهای اصلی کنترل پنل (خط دقیق `approvals.go:261-278`)
  - **Repo:** `vista-backend` ↔ `vista-manager`
  - **File:** [page.tsx](file:///E:/vista-manager/src/app/dashboard/control-plane/page.tsx#L32-L85) | Counterpart: [approvals.go](file:///E:/vista-backend/internal/admin/approvals.go#L253-L278), [system/service.go](file:///E:/vista-backend/internal/system/service.go#L23-L32)
  - **Symbol:** `USER_KILL_SWITCHES`, `hasKillSwitchDisable`
  - **Category:** Security
  - **Root Cause:** `hasKillSwitchDisable` چهار کلید قدیمی و ناموجود (`posting_enabled`, `explore_enabled`, `search_enabled`, `nearby_enabled`) را به‌جای کلیدهای واقعی (`posts_enabled`, `feed_enabled`, `comments_enabled`, `uploads_enabled`, `payments_enabled`) چک می‌کند (همچنین شرط مرده `|| !ok` در خط 273 دارد). یک ادمین به‌تنهایی می‌تواند پرداخت‌ها یا پست‌گذاری را بدون تأیید نفر دوم خاموش کند.
  - **Verification Steps:** در حالت `ADMIN_FOUR_EYES_MODE=auto|strict` با ۲ ادمین فعال، درخواست `PUT /api/v1/admin/system/features/update` با `{"features":{"payments_enabled":false}}` ارسال کنید؛ به‌جای 202 `pending_approval: true`، فوراً 200 و اعمال فوری مشاهده می‌شود.

- [x] **MGR-02 [High] `[REVIEW: CONFIRMED]`** — فراخوانی endpoint ناموجود `/api/v1/system/bootstrap-status` در هشدار انقضای TLS Pin (خط دقیق `alertEngine.ts:286-329`)
  - **Repo:** `vista-manager` ↔ `vista-backend`
  - **File:** [alertEngine.ts](file:///E:/vista-manager/src/lib/server/alerts/alertEngine.ts#L266-L277) | Counterpart: [system/handler.go](file:///E:/vista-backend/internal/system/handler.go#L40-L47)
  - **Symbol:** `runTlsPinExpiryCheckTick`
  - **Category:** Contract
  - **Root Cause:** در `vista-backend` مسیر `/api/v1/system/bootstrap-status` وجود ندارد (نام صحیح `/api/v1/system/status` است) و تابع روی `!res.ok` به‌صورت بی‌صدا بازمی‌گردد. هشدار انقضای TLS pinning هیچ‌گاه فعال نمی‌شود.
  - **Verification Steps:** `GET /api/v1/system/bootstrap-status` روی بک‌اند (404) و `GET /api/v1/system/status` (200 شامل `tls_pinning`) را مقایسه کنید.

- [x] **MGR-03 [High] `[REVIEW: CONFIRMED]`** — کلید امضای hardcoded برای تأییدهای 4-eyes بازیابی پشتیبان در production
  - **Repo:** `vista-manager`
  - **File:** [restoreApprovals.ts](file:///E:/vista-manager/src/lib/server/backup/restoreApprovals.ts#L29-L34)
  - **Symbol:** `getRecordSigningKey`
  - **Category:** Security
  - **Root Cause:** برخلاف `controlPlaneAuth.ts` که در نبود secret به شکل fail-closed عمل می‌کند، `restoreApprovals.ts` حتی در `NODE_ENV=production` به رشته ثابت `'dev-only-vista-restore-approvals-key'` برمی‌گردد و امکان جعل رکورد تأیید 4-eyes را فراهم می‌کند.
  - **Verification Steps:** با `NODE_ENV=production` و خالی بودن هر دو env var `VISTA_MANAGER_SESSION_SECRET` و `VISTA_BACKUP_ENCRYPTION_PASSPHRASE`، امضا و اعتبارسنجی رکورد با کلید ثابت موفق می‌شود.

- [x] **MGR-04 [High] `[REVIEW: CONFIRMED]`** — شرایط مسابقه و برخورد فایل موقت مشترک در `restoreApprovals.ts` (خطوط دقیق `68-73` و `187-219`)
  - **Repo:** `vista-manager`
  - **File:** [restoreApprovals.ts](file:///E:/vista-manager/src/lib/server/backup/restoreApprovals.ts#L66-L71), [restoreApprovals.ts](file:///E:/vista-manager/src/lib/server/backup/restoreApprovals.ts#L182-L218)
  - **Symbol:** `writeStore`, `consumeApprovedRestore`
  - **Category:** Concurrency
  - **Root Cause:** هیچ mutex یا صفی روی read-modify-write فایل `.restore_approvals.json` وجود ندارد و همه نویسنده‌ها از فایل موقت مشترک `${APPROVALS_FILE}.tmp` استفاده می‌کنند. دو درخواست هم‌زمان restore می‌توانند یک تأیید 4-eyes را دوبار مصرف کنند یا با `ENOENT` روی `fs.rename` شکست بخورند.
  - **Verification Steps:** دو درخواست موازی `POST /api/admin/backup/restore` با یک `approval_id` تأییدشده ارسال کنید؛ هر دو می‌توانند از `consumeApprovedRestore` عبور کنند.

- [x] **MGR-05 [High] `[REVIEW: CONFIRMED]`** — مصرف شدن تأیید 4-eyes پیش از بررسی‌های preflight بازیابی
  - **Repo:** `vista-manager`
  - **File:** [restore/route.ts](file:///E:/vista-manager/src/app/api/admin/backup/restore/route.ts#L48-L52)
  - **Symbol:** `POST`
  - **Category:** ErrorHandling
  - **Root Cause:** `consumeApprovedRestore` قبل از `startRestoreJob` فراخوانی می‌شود. اگر preflight به دلیل `backup_already_running`، `passphrase_required` یا نبود credentials شکست بخورد، تیکت تأیید به‌صورت دائمی در حالت `executed` می‌سوزد.
  - **Verification Steps:** در حالی که یک backup/restore در حال اجرا است، یک restore با `approval_id` معتبر بفرستید؛ پاسخ 409 برمی‌گردد ولی رکورد تأیید `executed` می‌شود.

- [x] **MGR-06 [High] `[REVIEW: CONFIRMED]`** — نبود اعتبارسنجی scheme روی `document_url` در بک‌اند و رندر لینک خام در پنل ادمین
  - **Repo:** `vista-backend` ↔ `vista-manager`
  - **File:** [verification/page.tsx](file:///E:/vista-manager/src/app/dashboard/verification/page.tsx#L419-L424), [moderation/page.tsx](file:///E:/vista-manager/src/app/dashboard/moderation/page.tsx#L782-L784) | Counterpart: [profile/service.go](file:///E:/vista-backend/internal/profile/service.go#L1112-L1117)
  - **Symbol:** `RequestVerification`
  - **Category:** Security
  - **Root Cause:** بک‌اند هیچ بررسی scheme (`http:`/`https:`) روی `document_url` انجام نمی‌دهد و صفحات `/dashboard/verification` و `/dashboard/moderation` بدون `isSafeUrl()` آن را مستقیم در `href` قرار می‌دهند؛ امکان تزریق `javascript:` یا `data:text/html,...` در بستر ادمین وجود دارد.
  - **Verification Steps:** یک درخواست تأیید با `document_url: "javascript:alert(1)"` ثبت کنید و مقدار `href` در DOM صفحات verification/moderation را بررسی کنید.

- [x] **MGR-07 [Medium]** `[W3B/W4-FIXED]` — حذف فیلدهای `rbacRole` و `permissions` هنگام صدور و بررسی نشست Control Plane
  - **Repo:** `vista-manager`
  - **File:** [controlPlaneAuth.ts](file:///E:/vista-manager/src/lib/server/controlPlaneAuth.ts#L145-L162), [admin-token/route.ts](file:///E:/vista-manager/src/app/api/auth/admin-token/route.ts#L173-L180)
  - **Symbol:** `verifyControlPlaneSession`, `POST`
  - **Category:** StateSync
  - **Root Cause:** `admin-token/route.ts` فیلدهای `rbacRole` و `permissions` را به `signControlPlaneSession` نمی‌فرستد و `verifyControlPlaneSession` نیز در خروجی آن‌ها را برنمی‌گرداند؛ در حالت degraded/cached این مقادیر همیشه `undefined` هستند.
  - **Verification Steps:** توکن امضاشده با `rbacRole` و `permissions` را به `verifyControlPlaneSession()` بدهید و `undefined` بودن هر دو فیلد را مشاهده کنید.

- [x] **MGR-08 [Medium]** `[W3B/W4-FIXED]` — شکاف قفل TOCTOU و نوشتن غیراتمی در `backupControl.ts`
  - **Repo:** `vista-manager`
  - **File:** [backupControl.ts](file:///E:/vista-manager/src/lib/server/backup/backupControl.ts#L299-L310), [backupControl.ts](file:///E:/vista-manager/src/lib/server/backup/backupControl.ts#L667-L684), [backupControl.ts](file:///E:/vista-manager/src/lib/server/backup/backupControl.ts#L1063-L1080)
  - **Symbol:** `writeState`, `startBackupJob`, `startRestoreJob`
  - **Category:** Concurrency
  - **Root Cause:** بررسی `state.status === 'running'` قبل از یک `await` و ثبت وضعیت `running` درون promise جداگانه انجام می‌شود و `writeState` بدون mutex/rename مستقیم روی فایل می‌نویسد. دو درخواست هم‌زمان می‌توانند دو orchestrator موازی اجرا کنند.
  - **Verification Steps:** دو درخواست هم‌زمان `POST /api/admin/backup/create` در حالت idle بفرستید؛ هر دو موفق به شروع می‌شوند.

- [ ] **MGR-09 [Medium]** — ناهماهنگی RBAC صفحه `/dashboard/verification` بین پنل و بک‌اند
  - **Repo:** `vista-manager` ↔ `vista-backend`
  - **File:** [navConfig.ts](file:///E:/vista-manager/src/lib/navConfig.ts#L74-L79), [roles/page.tsx](file:///E:/vista-manager/src/app/dashboard/roles/page.tsx#L64-L64) | Counterpart: [admin/routes.go](file:///E:/vista-backend/internal/admin/routes.go#L196-L197), [admin/service.go](file:///E:/vista-backend/internal/admin/service.go#L687-L690)
  - **Symbol:** `navGroups`, `SetUserVerification`
  - **Category:** Contract
  - **Root Cause:** پنل این صفحه را با `mod_verification_enabled` برای moderatorها باز می‌کند اما بک‌اند تمام مسیرهای `/api/v1/admin/verifications*` را صرفاً با `requireAdmin` محدود کرده است.
  - **Verification Steps:** با یک `moderator` دارای `trust_safety_lead` / `mod_verification_enabled` وارد `/dashboard/verification` شوید؛ تمام فراخوانی‌ها 403 می‌گیرند.

- [x] **MGR-10 [Medium]** `[W3B/W4-FIXED]` — نمایش دکمه‌های تغییر/آپلود `/dashboard/app-versions` به moderatorها
  - **Repo:** `vista-manager` ↔ `vista-backend`
  - **File:** [navConfig.ts](file:///E:/vista-manager/src/lib/navConfig.ts#L243-L249) | Counterpart: [admin/routes.go](file:///E:/vista-backend/internal/admin/routes.go#L123-L140)
  - **Symbol:** `navGroups` (`/dashboard/app-versions`)
  - **Category:** Contract
  - **Root Cause:** فقط GET در بک‌اند برای `requireModSystem` مجاز است و تمامی mutationها (از جمله آپلود APK تا 300MB) نیاز به `requireAdmin` دارند، اما UI دکمه‌های ایجاد/آپلود/حذف را محدود نمی‌کند.
  - **Verification Steps:** با moderator دارای `mod_system_enabled` وارد `/dashboard/app-versions` شوید و روی ایجاد/آپلود کلیک کنید؛ پس از ارسال، 403 دریافت می‌شود.

- [x] **MGR-11 [Medium]** `[W3B/W4-FIXED]` — برگرداندن نتیجه جعلی موفق و پاک شدن کل لاگ audit روی یک خط خراب
  - **Repo:** `vista-manager`
  - **File:** [localAudit.ts](file:///E:/vista-manager/src/lib/server/localAudit.ts#L71-L135)
  - **Symbol:** `appendLocalAuditEvent`, `readLocalAuditEvents`
  - **Category:** ErrorHandling
  - **Root Cause:** `result` پیش از `fs.appendFile` مقداردهی می‌شود و در صورت خطای I/O همچنان برگردانده می‌شود. در `readLocalAuditEvents` نیز یک خط خراب JSONL کل آرایه را تخلیه و `{ events: [], chainValid: true }` برمی‌گرداند.
  - **Verification Steps:** یک خط نامعتبر به انتهای `data/control_plane_audit.jsonl` اضافه کنید و `GET /api/admin/audit/local` را صدا بزنید؛ خروجی `events: []` و `chainValid: true` خواهد بود.

- [x] **MGR-12 [Medium]** `[W3B/W4-FIXED]` — رشد نامحدود `failedAttemptsByIp` و نبود audit log برای خروج `break-glass`
  - **Repo:** `vista-manager`
  - **File:** [break-glass/route.ts](file:///E:/vista-manager/src/app/api/auth/break-glass/route.ts#L14-L23), [break-glass/route.ts](file:///E:/vista-manager/src/app/api/auth/break-glass/route.ts#L157-L162)
  - **Symbol:** `failedAttemptsByIp`, `DELETE`
  - **Category:** Security
  - **Root Cause:** map تلاش‌های ناموفق بدون سقف اندازه یا پاکسازی دوره‌ای است (نشت حافظه) و handler `DELETE` نشست break-glass را بدون ثبت رویداد audit پاک می‌کند.
  - **Verification Steps:** خطوط 14-23 و 157-162 فایل `break-glass/route.ts` را بررسی کنید.

- [x] **MGR-13 [Medium]** `[W3B/W4-FIXED]` — درخواست مجدد `GET /api/admin/backup/status` با هر کاراکتر تایپ‌شده
  - **Repo:** `vista-manager`
  - **File:** [backup/page.tsx](file:///E:/vista-manager/src/app/dashboard/backup/page.tsx#L96-L112)
  - **Symbol:** `loadStatus`
  - **Category:** StateSync
  - **Root Cause:** `restoreSource` در آرایه dependency مربوط به `loadStatus` قرار دارد و `useEffect` با هر تغییر `loadStatus` آن را فراخوانی می‌کند؛ هر کلیدی که در input منبع بازیابی تایپ شود یک درخواست کامل به S3 `ListObjectsV2` می‌زند.
  - **Verification Steps:** در `/dashboard/backup` تب Network را باز کرده و ۵ کاراکتر در فیلد منبع restore تایپ کنید؛ ۵ درخواست مجزا ارسال می‌شود.

- [x] **MGR-14 [Low]** `[W3B/W4-FIXED]` — پیام خطای قدیمی ۲۰۰ مگابایت برای سقف واقعی ۳۰۰ مگابایت APK
  - **Repo:** `vista-manager`
  - **File:** [upload/route.ts](file:///E:/vista-manager/src/app/api/admin/app-versions/upload/route.ts#L14-L149)
  - **Symbol:** `MAX_APK_UPLOAD_BYTES`, `POST`
  - **Category:** Contract
  - **Root Cause:** مقدار `MAX_APK_UPLOAD_BYTES` برابر 300MB است اما پیام خطا در خطوط 52 و 147 همچنان «۲۰۰ مگابایت» نمایش می‌دهد.
  - **Verification Steps:** یک درخواست با `Content-Length: 320000000` به `POST /api/admin/app-versions/upload` بفرستید.

- [x] **MGR-15 [Low]** `[W3B/W4-FIXED]` — اشتراک `pollBusyRef` بین SSE و polling و بلعیدن خطا در `refreshContainers`
  - **Repo:** `vista-manager`
  - **File:** [monitoring/page.tsx](file:///E:/vista-manager/src/app/dashboard/monitoring/page.tsx#L225-L234), [monitoring/page.tsx](file:///E:/vista-manager/src/app/dashboard/monitoring/page.tsx#L318-L334)
  - **Symbol:** `refreshContainers`, SSE `useEffect`
  - **Category:** StateSync
  - **Root Cause:** رویدادهای SSE روی هر پیام `setLoading(true)` می‌زنند و `pollBusyRef` مشترک می‌تواند poll دوره‌ای ۵ ثانیه‌ای را گرسنه نگه دارد. خطا در `refreshContainers` نیز لیست را بی‌صدا به `[]` تغییر می‌دهد.
  - **Verification Steps:** خطایی روی `GET /api/admin/infra/containers` شبیه‌سازی کنید و دکمه refresh را بزنید؛ لیست خالی بدون هیچ پیام خطا نمایش داده می‌شود.

- [x] **MGR-16 [Low]** `[W3B/W4-FIXED]` — ناهماهنگی نام متغیر محیطی آدرس بک‌اند در `alertEngine.ts`
  - **Repo:** `vista-manager`
  - **File:** [alertEngine.ts](file:///E:/vista-manager/src/lib/server/alerts/alertEngine.ts#L226-L234)
  - **Symbol:** `getBackendOriginForWatcher`
  - **Category:** Logic
  - **Root Cause:** این تابع فقط `VISTA_API_INTERNAL_URL` و `NEXT_PUBLIC_API_ORIGIN` را می‌خواند و `BACKEND_URL` / `NEXT_PUBLIC_BACKEND_URL` را نادیده می‌گیرد.
  - **Verification Steps:** محیطی با فقط `BACKEND_URL=http://vista-api:8080` بالا بیاورید؛ خروجی تابع به `https://api.coffevista.ir` fallback می‌کند.

- [x] **MGR-17 [Low]** `[W3B/W4-FIXED]` — نگاشت نشدن خطای `passphrase_required` در `/api/admin/backup/create`
  - **Repo:** `vista-manager`
  - **File:** [create/route.ts](file:///E:/vista-manager/src/app/api/admin/backup/create/route.ts#L14-L20)
  - **Symbol:** `POST`
  - **Category:** ErrorHandling
  - **Root Cause:** برخلاف مسیرهای `restore`/`verify`/`drill`، خطای `passphrase_required` به HTTP 503 نگاشت نشده و به‌صورت 500 `backup_start_failed` برمی‌گردد.
  - **Verification Steps:** در حالت `kmsMode === 'passphrase-v2'` و passphrase کوتاه/خالی، `POST /api/admin/backup/create` را فراخوانی کنید.

---

## 5. باگ‌های `vista_native` — قراردادهای شبکه و هم‌زمانی (`AND`)

- [x] **AND-01 [High]** — بن‌بست خودارجاعی (self-deadlock) در OkHttp Dispatcher هنگام refresh هم‌زمان توکن
  - **Repo:** `vista_native`
  - **File:** [InternalAuthenticator.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/InternalAuthenticator.kt#L23-L49), [PolicyAwareInternalCallFactory.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/PolicyAwareInternalCallFactory.kt#L83-L135), [OkHttpAuthRemoteDataSource.kt](file:///E:/vista_native/feature/auth/src/main/java/ir/coffevista/vista_native/features/auth/data/OkHttpAuthRemoteDataSource.kt#L87-L91)
  - **Symbol:** `InternalAuthenticator.authenticate`
  - **Category:** Concurrency
  - **Root Cause:** `OkHttpAuthRemoteDataSource` از همان `@InternalApi` `OkHttpClient` (با `maxRequestsPerHost = 5` پیش‌فرض) استفاده می‌کند. وقتی ۵ درخواست هم‌زمان 401 بگیرند و داخل `synchronized(lock)` منتظر `runBlocking { refreshCoordinator.refresh(...) }` بمانند، درخواست `POST /v1/auth/refresh` پشت آن‌ها در صف می‌ماند و تا انقضای `callTimeout` (۲۲ ثانیه) قفل می‌شود.
  - **Verification Steps:** access token را منقضی کنید (با refresh token معتبر) و هنگام باز شدن اپ حداقل ۵ درخواست موازی `@InternalApi` بفرستید؛ درخواست refresh تا timeout اجرا نمی‌شود.

- [x] **AND-02 [High]** — ارسال کلید `user_id` به‌جای `profile_id` در گزارش کاربر از چت
  - **Repo:** `vista_native` ↔ `vista-backend`
  - **File:** [ChatApi.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/remote/ChatApi.kt#L577-L581) | Counterpart: [profile/service.go](file:///E:/vista-backend/internal/profile/service.go#L192-L196)
  - **Symbol:** `ReportUserRequest`, `ChatApi.reportUser`
  - **Category:** Contract
  - **Root Cause:** `ChatApi` کلید JSON `"user_id"` می‌فرستد اما بک‌اند در `/v1/profiles/report` کلید `"profile_id"` را decode می‌کند. صد درصد گزارش‌های کاربر از صفحه چت با `400 INVALID_USER_ID` شکست می‌خورند.
  - **Verification Steps:** از یک چت خصوصی گزینه Report User را ارسال کنید؛ payload `{"user_id":"..."}` و پاسخ `400 INVALID_USER_ID` مشاهده می‌شود.

- [x] **AND-03 [High]** — خطای deserialization در `PrivacySettingsApi.remove2FA` و نمایش خطای جعلی پس از حذف موفق 2FA
  - **Repo:** `vista_native` ↔ `vista-backend`
  - **File:** [PrivacySettingsApi.kt](file:///E:/vista_native/feature/profile/src/main/java/ir/coffevista/vista_native/features/profile/settings/privacy/PrivacySettingsApi.kt#L32-L33) | Counterpart: [auth/service.go](file:///E:/vista-backend/internal/auth/service.go#L304-L307)
  - **Symbol:** `PrivacySettingsApi.remove2FA`
  - **Category:** Contract
  - **Root Cause:** خروجی `remove2FA` به‌صورت `Response<Map<String, Boolean>>` تعریف شده است اما بک‌اند `{"success":true,"message":"..."}` برمی‌گرداند. مقدار رشته‌ای `message` باعث `SerializationException` می‌شود که در `runCatching` بلعیده شده و UI پس از حذف واقعی 2FA خطا نمایش می‌دهد.
  - **Verification Steps:** 2FA را از `PrivacySettingsViewModel.remove2FA` غیرفعال کنید؛ سرور 200 برمی‌گرداند اما اپ خطا گزارش می‌دهد.

- [x] **AND-04 [High]** — مسیر ناموجود `GET v1/posts/location`
  - **Repo:** `vista_native` ↔ `vista-backend`
  - **File:** [FeedApi.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/data/FeedApi.kt#L54-L58) | Counterpart: [posts/handlers.go](file:///E:/vista-backend/internal/posts/handlers.go#L37-L43)
  - **Symbol:** `FeedApi.getLocationPosts`
  - **Category:** Contract
  - **Root Cause:** مسیر `/v1/posts/location` در بک‌اند ثبت نشده و با `/v1/posts/{postId}` برخورد می‌کند (`uuid.Parse("location")` → `400 invalid post id`). خطا در repository بلعیده می‌شود و فقط پست‌های کش‌شده محلی نمایش داده می‌شوند.
  - **Verification Steps:** به یک صفحه مکان (location feed) بروید و پاسخ `400 invalid post id` روی `GET /v1/posts/location` را بررسی کنید.

- [x] **AND-05 [High]** — مسیر ناموجود `GET v1/stories/location`
  - **Repo:** `vista_native` ↔ `vista-backend`
  - **File:** [StoryApi.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/data/StoryApi.kt#L36-L39) | Counterpart: [stories/handlers.go](file:///E:/vista-backend/internal/stories/handlers.go#L28-L36)
  - **Symbol:** `StoryApi.getStoriesByLocation`
  - **Category:** Contract
  - **Root Cause:** مسیر `/v1/stories/location` در بک‌اند وجود ندارد و با `/v1/stories/{storyId}` برخورد می‌کند (`400 invalid story id`).
  - **Verification Steps:** `LocationFeedScreen` را باز کنید و پاسخ `400 invalid story id` روی `GET /v1/stories/location` را ببینید.

- [x] **AND-06 [Medium]** `[W3B/W4-FIXED]` — حذف فیلدهای `platform` و `device_type` در ثبت توکن FCM به دلیل `encodeDefaults = false`
  - **Repo:** `vista_native` ↔ `vista-backend`
  - **File:** [PushTokenRegistrar.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/notifications/PushTokenRegistrar.kt#L28-L35), [PushTokenRegistrar.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/notifications/PushTokenRegistrar.kt#L124-L126) | Counterpart: [fcm/repository.go](file:///E:/vista-backend/internal/fcm/repository.go#L365-L377)
  - **Symbol:** `FcmTokenRegistrationDto`, `PushTokenRegistrar.registerToken`
  - **Category:** Contract
  - **Root Cause:** `Json.encodeToString` با تنظیمات پیش‌فرض (`encodeDefaults = false`) فقط `{"token":"..."}` می‌فرستد و سرور تمام دستگاه‌های اندروید را با `platform = 'unknown'` و `device_type = 'unknown'` ذخیره می‌کند.
  - **Verification Steps:** پس از لاگین، در دیتابیس کوئری `SELECT platform, device_type FROM user_devices ORDER BY updated_at DESC LIMIT 5;` را اجرا کنید.

- [x] **AND-07 [Medium]** `[W3B/W4-FIXED]` — مجاز بودن فرمت‌های غیرپشتیبانی‌شده (`.heic`, `.bmp`, `.mkv`, `.3gp`, `.m4v`, `.flac`) در کلاینت
  - **Repo:** `vista_native` ↔ `vista-backend`
  - **File:** [ChatUploadPolicy.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/remote/ChatUploadPolicy.kt#L240-L243), [PostMediaUploader.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/data/PostMediaUploader.kt#L324-L339) | Counterpart: [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L462-L503)
  - **Symbol:** `ChatUploadPolicy`, `PostMediaUploader.uploadAudio`
  - **Category:** Contract
  - **Root Cause:** کلاینت این پسوندها را قبول می‌کند اما بک‌اند در `/v1/uploads/presign` آن‌ها را با `400 UNSUPPORTED_MEDIA_TYPE` رد می‌کند.
  - **Verification Steps:** یک فایل `.flac` یا `.heic`/`.mkv` انتخاب و ارسال کنید؛ پاسخ `400 UNSUPPORTED_MEDIA_TYPE` برمی‌گردد.

- [x] **AND-08 [Medium]** `[W3B/W4-FIXED]` — ارسال نشدن `downloadUrl` در آپدیت دستی و ثابت بودن `fileSizeBytes = 0L`
  - **Repo:** `vista_native`
  - **File:** [MainActivity.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista/MainActivity.kt#L625-L638), [VistaUpdateManager.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/update/VistaUpdateManager.kt#L80-L109)
  - **Symbol:** `MainActivity.checkForAppUpdate`, `VistaUpdateManager.openStoreForUpdate`
  - **Category:** Logic
  - **Root Cause:** `fileSizeBytes` به شکل ثابت `0L` پاس داده می‌شود و در بررسی دستی آپدیت، `openStoreForUpdate()` بدون آرگومان `availableUpdate?.downloadUrl` صدا زده می‌شود؛ بنابراین نسخه `direct` به‌جای لینک APK به صفحه اصلی `https://cafevista.ir` می‌رود. همچنین `sha256` دریافتی استفاده نمی‌شود.
  - **Verification Steps:** در بیلد `direct` با `VERSION_CODE` قدیمی‌تر، بررسی دستی آپدیت را بزنید و URI بازشده (`https://cafevista.ir`) را بررسی کنید.

- [x] **AND-09 [Medium]** `[W3B/W4-FIXED]` — بلعیده شدن `CancellationException` و fallback اشتباه به SSE در `OkHttpChatWebSocketFactory`
  - **Repo:** `vista_native`
  - **File:** [ChatRealtime.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/realtime/ChatRealtime.kt#L311-L326)
  - **Symbol:** `OkHttpChatWebSocketFactory.connect`
  - **Category:** Concurrency
  - **Root Cause:** بلوک `catch (t: Throwable)` استثنای `CancellationException` را rethrow نمی‌کند و هنگام لغو اتصال WebSocket یک اتصال SSE جدید باز می‌کند.
  - **Verification Steps:** هنگام انتظار `opened.await()` در `connectWebSocket`، scope مربوط به `ChatRealtimeCoordinator` را cancel کنید و تلاش برای اتصال `/v1/chat/stream` را در لاگ ببینید.

- [x] **AND-10 [Low]** `[W3B/W4-FIXED]` — نبود `encodeDefaults = true` در Retrofit `Json` (حذف کلیدهای پیش‌فرض در تنظیمات JSONB)
  - **Repo:** `vista_native` ↔ `vista-backend`
  - **File:** [InternalNetworkModule.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/InternalNetworkModule.kt#L82-L86) | Counterpart: [profile/repository.go](file:///E:/vista-backend/internal/profile/repository.go#L1147-L1152)
  - **Symbol:** `InternalNetworkModule.provideInternalRetrofit`
  - **Category:** Contract
  - **Root Cause:** در ارسال تنظیمات `/v1/me/privacy` و `/v1/me/notification-settings` که بک‌اند کل ستون JSON را جایگزین می‌کند، کلیدهای برابر با مقدار پیش‌فرض کاتلین حذف می‌شوند.
  - **Verification Steps:** گزینه `push_notifications` را خاموش و دوباره روشن کنید؛ کلید `push_notifications` در JSONB ذخیره نمی‌شود.

---

## 6. باگ‌های `vista_native` — Runtime، Concurrency و امنیت (`ANDR`)

- [x] **ANDR-01 [Critical] `[REVIEW: CONFIRMED]`** — حذف بی‌قیدوشرط کلید خصوصی legacy حتی پس از شکست خاموش `writePrivateKey`
  - **Repo:** `vista_native`
  - **File:** [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L462-L500)
  - **Symbol:** `ChatE2EEService.readPrivateKey`, `writePrivateKey`
  - **Category:** Security / ErrorHandling
  - **Root Cause:** `writePrivateKey` تمام خطاهای رمزنگاری/Keystore را داخل `runCatching` می‌بلعد و `Unit` برمی‌گرداند؛ سپس `readPrivateKey` بدون اطمینان از ذخیره نسخه رمز‌شده، `e2e_priv_$userId` را حذف می‌کند. در `generateAndSaveKeyPair` (خطوط 101-106) نیز کلید عمومی حتی در صورت شکست ذخیره کلید خصوصی نوشته می‌شود که منجر به چرخش خاموش هویت و از دست رفتن دائمی دسترسی به پیام‌های قبلی می‌شود.
  - **Verification Steps:** در تست، خطای موقت در `encryptPrivateKey()` هنگام مهاجرت `e2e_priv_$userId` تزریق کنید؛ هم `e2e_priv_$userId` پاک می‌شود و هم `e2e_priv_enc_$userId` وجود ندارد.

- [x] **ANDR-02 [High] `[REVIEW: NEEDS_ADJUSTMENT]`** — ارسال نشدن `IvParameterSpec(nonce)` در رمزگشایی `decryptLegacyV1` (`minSdk=24` است اما `ChaCha20-Poly1305` بومی اندروید فقط روی API 28+ موجود است؛ Flutter واقعاً `e2ee:v1:` تولید می‌کند)
  - **Repo:** `vista_native`
  - **File:** [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L1169-L1193)
  - **Symbol:** `ChatE2EEService.decryptLegacyV1`
  - **Category:** Security / Logic
  - **Root Cause:** nonce ۱۲بایتی از payload استخراج می‌شود اما به `cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(sharedSecret, "ChaCha20"))` پاس داده نمی‌شود. تمام پیام‌های قدیمی `e2ee:v1:` در رمزگشایی شکست می‌خورند و متن خام رمز‌شده برگردانده می‌شود.
  - **Verification Steps:** یک payload معتبر `e2ee:v1:` با shared secret صحیح به `decryptMessage()` بدهید؛ خروجی همچنان رشته رمز‌شده باقی می‌ماند.

- [x] **ANDR-03 [High] `[REVIEW: CONFIRMED]`** — حذف کلید Keystore و سقوط دائمی به کلید تصادفی درون‌حافظه‌ای در `DatabaseFieldCipher`
  - **Repo:** `vista_native`
  - **File:** [DatabaseFieldCipher.kt](file:///E:/vista_native/core/database/src/main/java/ir/coffevista/vista_native/core/database/security/DatabaseFieldCipher.kt#L36-L86)
  - **Symbol:** `DatabaseFieldCipher.encrypt`, `decrypt`
  - **Category:** ErrorHandling / StateSync
  - **Root Cause:** هر خطای موقت Keystore باعث اجرای `resetAndroidKey()` (پاک شدن دائمی `vista_room_field_key_v1`) و تنظیم دائمی `androidKeystoreUnavailable = true` می‌شود. داده‌های قبلی Room بی‌صدا به `""` تبدیل می‌شوند و داده‌های جدید پس از ری‌استارت اپ غیرقابل بازیابی خواهند بود.
  - **Verification Steps:** روی اولین فراخوانی `encryptWithKey()` یک خطا شبیه‌سازی کنید؛ کلید Keystore حذف می‌شود و داده‌های قبلی `""` خوانده می‌شوند.

- [x] **ANDR-04 [High] `[REVIEW: CONFIRMED]`** — جا ماندن داده‌های حساس کاربر قبلی هنگام خروج از `BiometricLogin`
  - **Repo:** `vista_native`
  - **File:** [AppNavGraph.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/navigation/AppNavGraph.kt#L604-L620)
  - **Symbol:** `VistaApp` (`onUsePasswordOrOtp`)
  - **Category:** Security / StateSync
  - **Root Cause:** دکمه `onUsePasswordOrOtp` به‌جای `performFullAccountWipe()` فقط بخشی از داده‌ها را پاک می‌کند و `chatRepository.clearAccount` (کلیدهای E2EE، دیتابیس چت، کش رسانه رمزگشایی‌شده)، کش استوری/آپلود، `WorkManager` و `VistaAiWebViewRegistry` را پاک نمی‌کند.
  - **Verification Steps:** از صفحه BiometricLogin گزینه `onUsePasswordOrOtp` را بزنید و عدم فراخوانی `chatRepository.clearAccount` و `VistaAiWebViewRegistry.clearForUser` را تأیید کنید.

- [x] **ANDR-05 [High] `[REVIEW: CONFIRMED]`** — انجام نشدن پاکسازی کامل حساب پس از خطای terminal در refresh پس‌زمینه
  - **Repo:** `vista_native`
  - **File:** [DefaultTokenRefresher.kt](file:///E:/vista_native/feature/auth/src/main/java/ir/coffevista/vista_native/features/auth/DefaultTokenRefresher.kt#L29-L31), [SessionRefreshCoordinator.kt](file:///E:/vista_native/feature/auth/src/main/java/ir/coffevista/vista_native/features/auth/SessionRefreshCoordinator.kt#L122-L129)
  - **Symbol:** `DefaultTokenRefresher.refreshToken`, `performRefresh`
  - **Category:** Security / StateSync
  - **Root Cause:** هنگام `UNAUTHORIZED`/`FORBIDDEN`/`ACCOUNT_DISABLED` در `/auth/refresh`، فقط `sessionStore` و workهای حساب پاک می‌شوند و دیتابیس‌های Room، چت، کلیدهای E2EE و کش‌های رسانه روی دیسک باقی می‌مانند.
  - **Verification Steps:** پاسخ 401 از `/auth/refresh` شبیه‌سازی کنید و عدم اجرای `performFullAccountWipe` را بررسی کنید.

- [x] **ANDR-06 [High] `[REVIEW: CONFIRMED]`** — ذخیره متن ساده `group_sender_key` و حذف کلیدهای رمز‌شده روی خطای موقت Keystore
  - **Repo:** `vista_native`
  - **File:** [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L261-L289), [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L471-L476)
  - **Symbol:** `saveGroupSenderKey`, `getGroupSenderKey`, `readPrivateKey`
  - **Category:** Security / ErrorHandling
  - **Root Cause:** اگر رمزنگاری Keystore شکست بخورد، `saveGroupSenderKey` کلید را به‌صورت plaintext در SharedPreferences ذخیره می‌کند؛ و `getGroupSenderKey` و `readPrivateKey` روی هر خطای موقت رمزگشایی، کلید رمز‌شده را پاک می‌کنند.
  - **Verification Steps:** خطای موقت در `encryptGroupSenderKeyForStorage()` و `decryptPrivateKey()` شبیه‌سازی کنید و نوشته‌شدن کلید plaintext یا حذف `e2e_priv_enc_$userId` را ببینید.

- [x] **ANDR-07 [Medium]** `[W3B/W4-FIXED]` — استفاده از هش ۳۲بیتی `contentHashCode()` در کش plaintext بدون تأیید مجدد GCM tag
  - **Repo:** `vista_native`
  - **File:** [AndroidKeystoreChatContentCipher.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/AndroidKeystoreChatContentCipher.kt#L47-L52), [AndroidKeystoreChatContentCipher.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/AndroidKeystoreChatContentCipher.kt#L95-L96)
  - **Symbol:** `AndroidKeystoreChatContentCipher.decrypt`, `cacheKey`
  - **Category:** Security / StateSync
  - **Root Cause:** کلید کش با `ciphertext.contentHashCode()` و بدون escape کردن `:` ساخته می‌شود. در صورت برخورد هش ۳۲بیتی، `decrypt()` مقدار کش‌شده قدیمی را بدون اجرای اعتبارسنجی GCM برمی‌گرداند.
  - **Verification Steps:** دو آرایه با `contentHashCode()` برابر تحت یک `(accountId, conversationId, recordId)` را بررسی کنید؛ فراخوانی دوم بدون `Cipher.doFinal()` پاسخ کش‌شده می‌دهد.

- [x] **ANDR-08 [Medium] `[REVIEW: CONFIRMED]`** — نبود اعتبارسنجی `nonceLength` و `macLength == 16` در رمزگشایی `VE2E_GROUP_V1` و `VE2E1:`/`VE2E2:` (امن برای ادغام با `ANDR-01/02/06`)
  - **Repo:** `vista_native`
  - **File:** [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L425-L449), [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L1138-L1165)
  - **Symbol:** `decryptGroupMessage`, `decryptEnvelope`
  - **Category:** Security
  - **Root Cause:** برخلاف `decryptLegacy`، طول `nonce` و `mac` پیش از `System.arraycopy` و `GCMParameterSpec(mac.size * 8, nonce)` بررسی نمی‌شود (امکان استثنای اندیس یا پذیرش تگ کوتاه‌تر).
  - **Verification Steps:** یک payload با `macLength = 12` یا `nonceLength = 250` بسازید و نبود بررسی مرز پیش از `System.arraycopy` را مشاهده کنید.

- [x] **ANDR-09 [High]** — دسترسی غیرایمن چندرشته‌ای به `typingExpiry` (`mutableMapOf`)
  - **Repo:** `vista_native`
  - **File:** [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L155-L155), [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L3795-L3796), [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L4078-L4083)
  - **Symbol:** `OfflineFirstChatRepository.typingExpiry`, `applyTyping`, `clearAccount`
  - **Category:** Concurrency / Crash
  - **Root Cause:** `typingExpiry` برخلاف `secretAutoDeleteJobs` یک `LinkedHashMap` غیرایمن است و از چند dispatcher در `applyTyping`، jobهای انقضا و `clearAccount` خوانده و تغییر داده می‌شود که خطر `ConcurrentModificationException` دارد.
  - **Verification Steps:** هم‌زمان با دریافت رویدادهای typing مکرر، `clearAccount()` را اجرا کنید و نبود قفل یا `ConcurrentHashMap` در خطوط یادشده را تأیید کنید.

- [x] **ANDR-10 [Medium]** — shutdown زودهنگام `executorService` هنگام چرخش TLS policy
  - **Repo:** `vista_native`
  - **File:** [PolicyAwareInternalCallFactory.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/PolicyAwareInternalCallFactory.kt#L71-L78)
  - **Symbol:** `PolicyAwareInternalCallFactory.currentClient`
  - **Category:** Concurrency / Crash
  - **Root Cause:** رشته‌ای که قبل از جابه‌جایی `holder` رفرنس `current.client` را گرفته است، پس از اجرای `current.client.dispatcher.executorService.shutdown()` می‌تواند با `RejectedExecutionException` هنگام `enqueue()` کرش کند.
  - **Verification Steps:** یک رشته را بین بازگشت `snapshot.client` و `enqueue()` متوقف کرده و revision مربوط به `policyStore` را تغییر دهید.

- [x] **ANDR-11 [Medium]** — نشت اتصال در cancellation، انباشت collector شبکه و غیر-`@Volatile` بودن `activeSocket`
  - **Repo:** `vista_native`
  - **File:** [ChatRealtime.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/realtime/ChatRealtime.kt#L318-L410), [ChatRealtime.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/realtime/ChatRealtime.kt#L439-L512)
  - **Symbol:** `connectWebSocket`, `connectSse`, `ChatRealtimeCoordinator.start`, `activeSocket`
  - **Category:** Concurrency / ErrorHandling
  - **Root Cause:** لغو coroutine در طول `opened.await()` باعث نشت `socket`/`call` و job مدیریت‌نشده `CoroutineScope(Dispatchers.IO)` می‌شود؛ هر بار فراخوانی `start()` پس از `stop()` یک collector جدید برای `networkMonitor.state` اضافه می‌کند؛ و `activeSocket` فاقد `@Volatile` است.
  - **Verification Steps:** حین اتصال SSE، coroutine را لغو کنید و بسته نشدن `call` را بررسی کنید؛ یا دوبار `stop()` و `start()` را بزنید و دو collector موازی را ببینید.

- [x] **ANDR-12 [Medium]** — کرش `NullPointerException` روی `videoUriRaw!!` وقتی فایل موقت ویدیو حذف شده باشد
  - **Repo:** `vista_native`
  - **File:** [PostUploadWorker.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/data/PostUploadWorker.kt#L104-L110)
  - **Symbol:** `PostUploadWorker.doWork`
  - **Category:** Crash
  - **Root Cause:** شرط بیرونی اجازه می‌دهد `videoPath` پر و `videoUriRaw` برابر `null` باشد؛ اگر فایل `videoPath` قبل از اجرای worker پاک شده باشد، شاخه `else` مقدار `videoUriRaw!!` را اجرا و NPE تولید می‌کند.
  - **Verification Steps:** `PostUploadWorker` را با `KEY_IS_VIDEO=true`، یک `KEY_VIDEO_PATH` ناموجود و بدون `KEY_VIDEO_URI` اجرا کنید.

- [x] **ANDR-13 [Medium]** — پرتاب `IllegalStateException` در متدهای `Flow` چت وقتی `sessionProvider.account` برابر `null` است
  - **Repo:** `vista_native`
  - **File:** [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L242-L890), [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L4671-L4671)
  - **Symbol:** `OfflineFirstChatRepository.requireAccount`
  - **Category:** Crash / StateSync
  - **Root Cause:** متدهای `observeConversations`، `observeSuggestedUsers`، `observeMessages`، `observeTransferProgress`، `observeDownloads` و `observeConversation` به‌جای بازگرداندن `emptyFlow()` در زمان خروج هم‌زمان از حساب، استثنای `IllegalStateException` پرتاب می‌کنند.
  - **Verification Steps:** پس از `sessionProvider.clear()` یکی از متدهای یادشده را صدا بزنید.

- [x] **ANDR-14 [Medium]** — بلعیده شدن `CancellationException` و اجرای rollback/cleanup بدون `NonCancellable` در ۶ فایل
  - **Repo:** `vista_native`
  - **File:** [DefaultAuthRepository.kt](file:///E:/vista_native/feature/auth/src/main/java/ir/coffevista/vista_native/features/auth/data/DefaultAuthRepository.kt#L81-L103), [PostUploadWorker.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/data/PostUploadWorker.kt#L229-L233), [OfflineFirstFeedRepository.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/data/OfflineFirstFeedRepository.kt#L209-L236), [OfflineFirstFeedRepository.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/data/OfflineFirstFeedRepository.kt#L510-L528), [VistaUpdateManager.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/update/VistaUpdateManager.kt#L54-L89), [MediaRetentionWorker.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/worker/MediaRetentionWorker.kt#L22-L27), [GameLaunchScreen.kt](file:///E:/vista_native/feature/services/src/main/java/ir/coffevista/vista_native/features/services/ui/game/GameLaunchScreen.kt#L91-L103)
  - **Symbol:** `DefaultAuthRepository.call`, `PostUploadWorker.doWork`, `OfflineFirstFeedRepository.toggleLike`/`toggleSave`, `VistaUpdateManager.checkForUpdate`, `MediaRetentionWorker.doWork`, `GameLaunchScreen`
  - **Category:** Concurrency / ErrorHandling
  - **Root Cause:** استفاده از `catch (Exception/Throwable)` یا `runCatching` در توابع `suspend` بدون rethrow کردن `CancellationException` و اجرای پاکسازی/rollback دیتابیس بدون `withContext(NonCancellable)`.
  - **Verification Steps:** coroutine هر یک از این متدها را در حالت suspend لغو کنید و متوقف شدن cleanup/rollback یا درخواست‌های fallback/retry غیرضروری را مشاهده کنید.

- [x] **ANDR-15 [Low]** `[W3B/W4-FIXED]` — دور زدن فیلتر `..` با percent-encoding در `VistaGameUrlHelper`
  - **Repo:** `vista_native`
  - **File:** [VistaGameUrlHelper.kt](file:///E:/vista_native/core/model/src/main/java/ir/coffevista/vista_native/core/model/navigation/VistaGameUrlHelper.kt#L25-L71)
  - **Symbol:** `VistaGameUrlHelper.sanitizeGameTargetPath`
  - **Category:** Security
  - **Root Cause:** بررسی `contains("..")` پیش از decode شدن `uri.path` انجام می‌شود و `SAFE_ID_REGEX` کاراکتر `.` را مجاز می‌داند.
  - **Verification Steps:** `VistaGameUrlHelper.sanitizeGameTargetPath("/game/match/%2e%2e")` را صدا بزنید؛ به‌جای `null` مقدار `"/game/match/.."` برمی‌گرداند.

- [x] **ANDR-16 [Low]** `[W3B/W4-FIXED]` — ۴ نقص جزئی هم‌زمانی، cache eviction و مستندسازی در `vista_native`
  - **Repo:** `vista_native`
  - **File:** [ActiveSessionLifecycleManager.kt](file:///E:/vista_native/feature/profile/src/main/java/ir/coffevista/vista_native/features/profile/settings/privacy/ActiveSessionLifecycleManager.kt#L42-L132), [ChatNotificationActionReceiver.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/notifications/ChatNotificationActionReceiver.kt#L37-L50), [SessionRefreshCoordinator.kt](file:///E:/vista_native/feature/auth/src/main/java/ir/coffevista/vista_native/features/auth/SessionRefreshCoordinator.kt#L79-L82), [FlutterSessionMigration.kt](file:///E:/vista_native/core/security/src/main/java/ir/coffevista/vista_native/core/security/FlutterSessionMigration.kt#L4-L44)
  - **Symbol:** `ActiveSessionLifecycleManager`, `ChatNotificationActionReceiver`, `SessionRefreshCoordinator`, `FlutterSessionMigration`
  - **Category:** Logic / ErrorHandling / Concurrency
  - **Root Cause:** (1) fallback تکراری روی همان getter؛ (2) ساخت `CoroutineScope` پیگیری‌نشده روی هر broadcast با ریسک ANR نزدیک به 10s؛ (3) حذف عنصر تصادفی از `ConcurrentHashMap` به‌جای قدیمی‌ترین؛ (4) پاک شدن فوری ذخیره legacy Flutter برخلاف KDoc.
  - **Verification Steps:** خطوط ارجاع‌شده در هر چهار فایل را به‌صورت مستقیم بررسی کنید.

---

# Phase 1.5 — کشف نقاط کور عمیق اکوسیستم، UI/UX، داده، زیرساخت، عملکرد و مشاهده‌پذیری

## 7. هم‌ترازی Design System و UI/UX (`UX`)

- [x] **UX-01 [Critical] `[REVIEW: CONFIRMED]`** — تبدیل معکوس و خراب تاریخ شمسی ↔ میلادی (`±621`) در `PersianDateInput` (`date-fns-jalali@4.1.0-0` نصب است؛ تله `toISOString()` در IRST و overflow سال غیرکبیسه!)
  - **Repo(s):** `vista-web`
  - **File:** [PersianDateInput.tsx](file:///E:/vista-web/src/components/ui/PersianDateInput.tsx#L16-L39), [PersianDateInput.tsx](file:///E:/vista-web/src/components/ui/PersianDateInput.tsx#L148-L151) | Counterpart: [MultiStepSignUp.tsx](file:///E:/vista-web/src/components/ui/MultiStepSignUp.tsx#L379-L387)
  - **Symbol:** `persianToGregorian`, `gregorianToPersian`, `PersianDateInput`
  - **Root Cause:** به‌جای کتابخانه نصب‌شده `date-fns-jalali`، از آفست معکوس `year - 621` و `year + 621` بدون محاسبه ماه/روز/کبیسه استفاده شده است و padding آیکون در RTL برعکس (`pr-10` در مقابل آیکون `left-0`) است.
  - **User-Visible Impact:** ورود `1380/01/15` در ثبت‌نام مقدار `0759-01-15` را ذخیره می‌کند و تاریخ `2001-04-04` به‌صورت `2622/04/04` نمایش داده می‌شود؛ متن روی آیکون تقویم می‌افتد.
  - **Verification Steps:** در مرحله ۲ ثبت‌نام (`MultiStepSignUp.tsx`) مقدار `1380/01/15` را وارد کنید و `formData.birthDate` را بررسی کنید.

- [x] **UX-02 [Critical] `[REVIEW: NEEDS_ADJUSTMENT]`** — خراب شدن کامل انکودینگ فارسی (UTF-8 mojibake) در `NearbyPreferencesSheet` (+ BOM در خط 1، `active:scale-98`، safe-area و باگ از دست رفتن `marital_pref`/`status_text`/`hide_distance` در `NEW-35`)
  - **Repo(s):** `vista-web`
  - **File:** [NearbyPreferencesSheet.tsx](file:///E:/vista-web/src/components/nearby/NearbyPreferencesSheet.tsx#L23-L137)
  - **Symbol:** `NearbyPreferencesSheet`
  - **Root Cause:** فایل به‌صورت دوگانه رمزگذاری (double-encoded UTF-8) ذخیره شده است؛ همچنین در خط 135 از کلاس نامعتبر `active:scale-98` (به‌جای `active:scale-[0.98]`) و ارقام لاتین کنار متن فارسی استفاده شده است.
  - **User-Visible Impact:** تمام عناوین، گزینه‌ها، برچسب اسلایدرها، دکمه‌ها و toastهای تنظیمات Nearby کاملاً ناخوانا (`Ø­Ø¯Ø§Ù‚Ù„ Ø³Ù†...`) نمایش داده می‌شوند.
  - **Verification Steps:** صفحه `/nearby` را باز کرده و sheet تنظیمات را نمایش دهید.

- [x] **UX-03 [High] `[REVIEW: CONFIRMED]`** — UTF-8 mojibake در پیام‌های خطای `POST_NOT_FOUND` در `vista-backend`
  - **Repo(s):** `vista-backend` (اثرگذار بر `vista-web` و `vista_native`)
  - **File:** [posts/service.go](file:///E:/vista-backend/internal/posts/service.go#L567-L840) (خطوط 567، 771، 796، 840)
  - **Symbol:** `UpdatePost`, `ToggleLike`, `ToggleSave`, `ReportPost`
  - **Root Cause:** رشته‌های فارسی `POST_NOT_FOUND` به‌صورت double-encoded UTF-8 در کد Go کامیت شده‌اند (`Ù¾Ø³Øª ÛŒØ§Ù Øª Ù†Ø´Ø¯`).
  - **User-Visible Impact:** هنگام لایک/ذخیره/ویرایش/گزارش پست حذف‌شده در Web یا Android، پیام خطای ناخوانا به کاربر نمایش داده می‌شود.
  - **Verification Steps:** یکی از متدهای یادشده را با `post_id` ناموجود فراخوانی کنید و `error.message` را بررسی کنید.

- [x] **UX-04 [High]** `[W3B/W4-FIXED]` — هم‌پوشانی sidebar با محتوای اصلی و تغییر ناقص زبان هنگام انتخاب انگلیسی در `vista-web`
  - **Repo(s):** `vista-web`
  - **File:** [language/page.tsx](file:///E:/vista-web/src/app/settings/language/page.tsx#L11-L16), [I18nProvider.tsx](file:///E:/vista-web/src/components/providers/I18nProvider.tsx#L10-L15), [en.json](file:///E:/vista-web/src/locales/en.json#L1-L17), [globals.css](file:///E:/vista-web/src/app/globals.css#L154-L156), [AppShell.tsx](file:///E:/vista-web/src/components/layout/AppShell.tsx#L62-L62), [MobileBottomNav.tsx](file:///E:/vista-web/src/components/layout/MobileBottomNav.tsx#L55-L55) | Counterpart: [DesktopSidebar.tsx](file:///E:/vista-web/src/components/layout/DesktopSidebar.tsx#L69-L69)
  - **Symbol:** `LanguageSettingsPage`, `I18nProvider`, `AppShell`, `MobileBottomNav`
  - **Root Cause:** فایل‌های ترجمه فقط ۱۱ کلید دارند اما انتخاب انگلیسی `dir="ltr"` می‌گذارد در حالی که `globals.css` مقدار `body { direction: rtl }` را اجبار می‌کند و `AppShell` از `md:mr-rail`/`lg:mr-sidebar` و `MobileBottomNav` از `right:` (فیزیکی) در کنار `start-0` (منطقی) استفاده می‌کنند.
  - **User-Visible Impact:** پس از انتخاب English، sidebar به چپ منتقل می‌شود اما حاشیه `<main>` در راست می‌ماند و sidebar روی محتوا می‌افتد؛ pill منوی پایین موبایل هم معکوس حرکت می‌کند.
  - **Verification Steps:** از `/settings/language` زبان English را انتخاب کرده و `/feed` را در دسکتاپ و موبایل بررسی کنید.

- [x] **UX-05 [High]** `[W3B/W4-FIXED]` — بی‌اثر بودن تنظیم دسترسی‌پذیری «کاهش انیمیشن» (`.reduce-motion`) در `vista-web`
  - **Repo(s):** `vista-web`
  - **File:** [theme/page.tsx](file:///E:/vista-web/src/app/settings/theme/page.tsx#L52-L61), [ThemeInit.tsx](file:///E:/vista-web/src/components/providers/ThemeInit.tsx#L33-L37) | Counterpart: [globals.css](file:///E:/vista-web/src/app/globals.css#L922-L949)
  - **Symbol:** `ThemeSettingsPage`, `ThemeInit`
  - **Root Cause:** UI کلاس `.reduce-motion` را روی `<html>` toggle می‌کند اما صفر قانون CSS برای `.reduce-motion` وجود دارد (فقط `@media (prefers-reduced-motion: reduce)` تعریف شده است).
  - **User-Visible Impact:** فعال کردن «کاهش انیمیشن» در `/settings/theme` هیچ تغییری در انیمیشن‌ها ایجاد نمی‌کند (برخلاف `vista_native` در `VistaTheme.kt:168-174`).
  - **Verification Steps:** گزینه «کاهش انیمیشن» را فعال کنید و باقی ماندن transition/animationها را بررسی کنید.

- [ ] **UX-06 [High]** — یتیم شدن `tailwind.config.js` نسخه v3 و واگرایی کامل پالت برند در `vista-manager`
  - **Repo(s):** `vista-manager` (مقایسه با `vista_native` و `vista-web`)
  - **File:** [tailwind.config.js](file:///E:/vista-manager/tailwind.config.js#L1-L168), [globals.css](file:///E:/vista-manager/src/app/globals.css#L1-L48), [package.json](file:///E:/vista-manager/package.json#L28-L37) | Counterpart: [VistaTokens.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/tokens/VistaTokens.kt#L7-L23), [tailwind.config.ts](file:///E:/vista-web/tailwind.config.ts#L16-L54)
  - **Symbol:** Tailwind v4 `@import "tailwindcss"` vs orphaned v3 config
  - **Root Cause:** پس از ارتقا به Tailwind v4 بدون `@config`، فایل `tailwind.config.js` عملاً بی‌اثر شده و `globals.css` پالت متفاوت Sapphire Blue (`#2563eb`/`#3b82f6`) را به‌جای توکن‌های برند Vista (`Ink`, `Viu Blue`, `Coral`) تعریف می‌کند.
  - **User-Visible Impact:** هویت بصری پنل مدیریت از اپ و وب جدا شده و فایل کانفیگ قدیمی منبع حقیقت گمراه‌کننده است.
  - **Verification Steps:** `globals.css` و `tailwind.config.js` را با `VistaTokens.kt` مقایسه کنید.

- [x] **UX-07 [High]** `[W3B/W4-FIXED]` — بارگذاری فونت `Vazirmatn` از Google Fonts در `vista-manager` به‌جای فونت محلی
  - **Repo(s):** `vista-manager` (مقایسه با `vista-web` و `vista_native`)
  - **File:** [globals.css](file:///E:/vista-manager/src/app/globals.css#L1-L1) | Counterpart: [vista-web globals.css](file:///E:/vista-web/src/app/globals.css#L5-L59), [VistaTheme.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/theme/VistaTheme.kt#L99-L107)
  - **Symbol:** `@import url('https://fonts.googleapis.com/css2?family=Vazirmatn...')`
  - **Root Cause:** برخلاف `vista-web` و `vista_native` که هر ۷ وزن `vazirmatn_*.ttf` را محلی سرو می‌کنند، `vista-manager` به `fonts.googleapis.com` وابسته است (و وزن 900 را هم ندارد).
  - **User-Visible Impact:** در شبکه‌های فیلترشده/محدود یا محیط‌های ایزوله ادمین، بارگذاری فونت معطل یا ناموفق شده و فونت سیستم جایگزین می‌شود.
  - **Verification Steps:** درخواست به `fonts.googleapis.com` را در DevTools مسدود کرده و پنل را باز کنید.

- [x] **UX-08 [High]** `[W3B/W4-FIXED]` — اعمال `letterSpacing` غیرصفر روی تایپوگرافی متصل فارسی در `vista_native`
  - **Repo(s):** `vista_native` (مقایسه با `vista-web`)
  - **File:** [VistaTheme.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/theme/VistaTheme.kt#L121-L136) | Counterpart: [vista-web globals.css](file:///E:/vista-web/src/app/globals.css#L536-L540)
  - **Symbol:** `VistaTypography` / `vistaTextStyle`
  - **Root Cause:** مقادیر `letterSpacing` برابر `-0.4f`، `-0.2f` و `+0.2f` مستقیماً روی `Typography` اصلی با فونت فارسی `Vazirmatn` اعمال شده‌اند، در حالی که حروف متصل فارسی/عربی نیاز به `letterSpacing = 0` دارند.
  - **User-Visible Impact:** کیفیت اتصال حروف و خوانایی تیترها و برچسب‌های ریز در اندروید نسبت به وب افت می‌کند.
  - **Verification Steps:** تیترهای `displayLarge`/`headlineLarge` و `labelSmall` فارسی را در اندروید و وب مقایسه کنید.

- [ ] **UX-09 [High]** — واگرایی توکن‌های `primary`، شدت blur شیشه‌ای و شفافیت halo بین `vista_native` و `vista-web`
  - **Repo(s):** `vista_native`, `vista-web`
  - **File:** [tailwind.config.ts](file:///E:/vista-web/tailwind.config.ts#L21-L82), [globals.css](file:///E:/vista-web/src/app/globals.css#L89-L447) | Counterpart: [VistaTheme.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/theme/VistaTheme.kt#L37-L63), [VistaGlass.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt#L267-L577)
  - **Symbol:** `vista.primary`, `backdropBlur.glass`, `VistaGlassTokens`, `vistaGlassHalo`
  - **Root Cause:** در وب `primary` برابر Viu Blue است (در اندروید `Ink`)؛ blur در وب `28px`/`16px`/`24px` است (در اندروید `9.dp`/`7.dp`/`18.dp`)؛ و halo در وب `0.86` است (در اندروید `0.46f`/`0.44f`).
  - **User-Visible Impact:** ظاهر Vista Glass در وب بسیار کدرتر و با blur سنگین‌تر از اندروید رندر می‌شود و معنای رنگ `primary` بین دو پلتفرم فرق دارد.
  - **Verification Steps:** شفافیت halo نوار ناوبری پایین و pillهای شیشه‌ای را در حالت روشن/تاریک بین Web و Android مقایسه کنید.

- [x] **UX-10 [High]** `[W3B/W4-FIXED]` — غیرفعال کردن pinch-to-zoom در `viewport` وب (نقض WCAG 1.4.4)
  - **Repo(s):** `vista-web`
  - **File:** [layout.tsx](file:///E:/vista-web/src/app/layout.tsx#L22-L28)
  - **Symbol:** `viewport`
  - **Root Cause:** تنظیم `maximumScale: 1, userScalable: false` برای جلوگیری از auto-zoom موبایل اضافه شده، با اینکه `globals.css:172-177` هم‌اکنون `font-size: 16px` را روی inputها اعمال کرده است.
  - **User-Visible Impact:** کاربران کم‌بینا در مرورگر موبایل نمی‌توانند صفحه را بزرگ‌نمایی کنند.
  - **Verification Steps:** تگ `<meta name="viewport">` را در مرورگر بررسی کرده و pinch-zoom را روی موبایل تست کنید.

- [x] **UX-11 [High]** `[W3B/W4-FIXED]` — اجبار پس‌زمینه روشن بنفش (`#F5F1FE !important`) در تمام صفحات `/game/**` هنگام dark mode
  - **Repo(s):** `vista-web`
  - **File:** [globals.css](file:///E:/vista-web/src/app/globals.css#L647-L659), [game/layout.tsx](file:///E:/vista-web/src/app/game/layout.tsx#L11-L33)
  - **Symbol:** `vista-game-root`, `GameLayout`
  - **Root Cause:** قانون‌های CSS بدون هیچ نسخه `.dark` و با `!important` رنگ روشن و متن `#4C1D95` را تحمیل می‌کنند.
  - **User-Visible Impact:** کاربرانی که dark mode دارند هنگام ورود به بازی با صفحه بسیار روشن مواجه می‌شوند.
  - **Verification Steps:** تم تاریک را در `vista-web` فعال کرده و وارد `/game` شوید.

- [x] **UX-12 [High]** `[W3B/W4-FIXED]` — نبود کامل `timeZone: 'Asia/Tehran'` و تقویم صریح `-u-ca-persian` در فرمت زمان وب و پنل ادمین
  - **Repo(s):** `vista-web`, `vista-manager` (مقایسه با `vista_native`)
  - **File:** [formatTime.ts](file:///E:/vista-web/src/lib/utils/formatTime.ts#L43-L93), [microContract.ts](file:///E:/vista-web/src/lib/chat/microContract.ts#L334-L355), [account-deletions/page.tsx](file:///E:/vista-manager/src/app/dashboard/account-deletions/page.tsx#L46-L46), [app-versions/page.tsx](file:///E:/vista-manager/src/app/dashboard/app-versions/page.tsx#L117-L117), [appeals/page.tsx](file:///E:/vista-manager/src/app/dashboard/appeals/page.tsx#L41-L41), [audit/page.tsx](file:///E:/vista-manager/src/app/dashboard/audit/page.tsx#L33-L33) | Counterpart: [PersianTimeUtils.kt](file:///E:/vista_native/core/common/src/main/kotlin/ir/coffevista/vista_native/core/common/PersianTimeUtils.kt#L10-L89)
  - **Symbol:** `formatRelativeTime`, `formatMessageTime`, `formatMessageDate`, `formatJalaliDateTime`, `formatJalaliDateOnly`
  - **Root Cause:** هیچ ارجاعی به `Asia/Tehran` در `vista-web/src` و `vista-manager/src` وجود ندارد؛ همه قالب‌بندی‌ها به منطقه زمانی مرورگر/سیستم‌عامل متکی هستند.
  - **User-Visible Impact:** کاربران یا ادمین‌های متصل با VPN/UTC یا در سفر، ساعت پیام‌ها/audit و مرز «امروز/دیروز» را با اختلاف چندساعته نسبت به اندروید می‌بینند.
  - **Verification Steps:** مرورگر را روی timezone `UTC` بگذارید و زمان یک پیام/audit را با `vista_native` مقایسه کنید.

- [x] **UX-13 [High]** `[W3B/W4-FIXED]` — نمایش پیام‌ها و کدهای خام انگلیسی/HTTP/Go در UI فارسی
  - **Repo(s):** `vista-web`, `vista-manager`, `vista-backend`
  - **File:** [apiClient.ts](file:///E:/vista-web/src/lib/apiClient.ts#L307-L313), [client.ts](file:///E:/vista-manager/src/lib/api/client.ts#L148-L196), [dashboard/layout.tsx](file:///E:/vista-manager/src/app/dashboard/layout.tsx#L77-L77), [app_version_handlers.go](file:///E:/vista-backend/internal/httpapi/app_version_handlers.go#L41-L61), [ban_evasion.go](file:///E:/vista-backend/internal/admin/ban_evasion.go#L161-L366)
  - **Symbol:** `ApiClient.fetch`, `adminFetchJson`, `localAdminFetchJson`, `DashboardLayout`, `handleCheckUpdate`, `handleLatestRelease`
  - **Root Cause:** نبود دیکشنری مرکزی نگاشت کد خطا به فارسی در کلاینت‌ها و ارسال مستقیم `err.Error()` یا `HTTP_500 @ /path` به `toast.error` و صفحه outage.
  - **User-Visible Impact:** کاربران و ادمین‌های فارسی‌زبان پیام‌های فنی انگلیسی (`HTTP error! status: ...`, `invalid_user_id`, خطاهای Go) را مستقیماً در UI می‌بینند.
  - **Verification Steps:** با متوقف کردن بک‌اند، `/dashboard` در `vista-manager` یا یک اکشن خطادار در `vista-web` را تست کنید.

- [x] **UX-14 [Medium]** `[W3B/W4-FIXED]` — چشمک روشن (FOUC) هنگام reload در تم تاریک و بازنویسی لحظه‌ای `localStorage['theme']`
  - **Repo(s):** `vista-manager`, `vista-web`
  - **File:** [ThemeContext.tsx](file:///E:/vista-manager/src/contexts/ThemeContext.tsx#L15-L33), [vista-manager layout.tsx](file:///E:/vista-manager/src/app/layout.tsx#L11-L22), [ThemeInit.tsx](file:///E:/vista-web/src/components/providers/ThemeInit.tsx#L31-L41), [vista-web layout.tsx](file:///E:/vista-web/src/app/layout.tsx#L120-L137)
  - **Symbol:** `ThemeProvider`, `ThemeInit`, `RootLayout`
  - **Root Cause:** نبود اسکریپت inline قبل از hydration برای اعمال کلاس `.dark` و اجرای `Effect 2` روی مقدار اولیه `'light'` در `vista-manager` پیش از اعمال مقدار ذخیره‌شده.
  - **User-Visible Impact:** فلش سفید در هر reload روی dark mode در هر دو اپ وب و بازنویسی لحظه‌ای `localStorage` به `'light'` در `vista-manager`.
  - **Verification Steps:** تم تاریک را فعال کرده و hard refresh بزنید.

- [x] **UX-15 [Medium]** `[W3B/W4-FIXED]` — نقص دسترسی‌پذیری کیبورد و ARIA در مودال‌ها، sheetها و drawer موبایل
  - **Repo(s):** `vista-web`, `vista-manager`
  - **File:** [useFocusTrap.ts](file:///E:/vista-web/src/hooks/useFocusTrap.ts#L24-L41), [MessageInfoSheet.tsx](file:///E:/vista-web/src/components/chat/MessageInfoSheet.tsx#L44-L55), [CommentSheet.tsx](file:///E:/vista-web/src/components/ui/CommentSheet.tsx#L152-L190), [NearbyPreferencesSheet.tsx](file:///E:/vista-web/src/components/nearby/NearbyPreferencesSheet.tsx#L41-L52), [JsonDiffModal.tsx](file:///E:/vista-manager/src/components/ui/JsonDiffModal.tsx#L82-L103), [dashboard/layout.tsx](file:///E:/vista-manager/src/app/dashboard/layout.tsx#L125-L143)
  - **Symbol:** `useFocusTrap`, `MessageInfoSheet`, `CommentSheet`, `NearbyPreferencesSheet`, `JsonDiffModal`, `DashboardLayout`
  - **Root Cause:** `useFocusTrap` از `Escape` و بازگرداندن focus پشتیبانی نمی‌کند و overlayهای دست‌ساز فاقد `role="dialog"`، `aria-modal="true"` و `aria-label` روی دکمه بستن هستند.
  - **User-Visible Impact:** کاربران کیبورد و screen-reader نمی‌توانند مودال‌ها/drawerها را با `Escape` ببندند و دکمه‌های آیکونی بدون نام هستند.
  - **Verification Steps:** هر یک از مودال‌های فهرست‌شده را باز کرده و کلید `Escape` و `Tab` را آزمایش کنید.

- [x] **UX-16 [Medium]** `[W3B/W4-FIXED]` — ناسازگاری ارقام فارسی/لاتین و نبود ایزوله‌سازی `dir="ltr"` روی handle و ایمیل
  - **Repo(s):** `vista-web`
  - **File:** [DesktopSidebar.tsx](file:///E:/vista-web/src/components/layout/DesktopSidebar.tsx#L113-L217), [MobileBottomNav.tsx](file:///E:/vista-web/src/components/layout/MobileBottomNav.tsx#L86-L86), [ForwardMessageModal.tsx](file:///E:/vista-web/src/components/chat/ForwardMessageModal.tsx#L78-L78), [MessageInfoSheet.tsx](file:///E:/vista-web/src/components/chat/MessageInfoSheet.tsx#L66-L66), [settings/page.tsx](file:///E:/vista-web/src/app/settings/page.tsx#L60-L62)
  - **Symbol:** `DesktopSidebar`, `MobileBottomNav`, `ForwardMessageModal`, `MessageInfoSheet`, `SettingsPage`
  - **Root Cause:** نبود helper یکپارچه ارقام فارسی و نبود `<bdi>`/`dir="ltr"` روی `@username` و ایمیل درون کانتینرهای RTL.
  - **User-Visible Impact:** نمایش هم‌زمان عدد فارسی در sidebar دسکتاپ و عدد لاتین در bottom nav موبایل و پرش علامت `@` به سمت اشتباه در RTL.
  - **Verification Steps:** `unreadCount = 5` را در دسکتاپ و موبایل مقایسه کنید و نمایش `@username` را در `/settings` ببینید.

- [x] **UX-17 [Medium]** `[W3B/W4-FIXED]` — نبود padding مربوط به safe-area پایین و استفاده از `vh` به‌جای `dvh` در bottom sheetها
  - **Repo(s):** `vista-web`
  - **File:** [ForwardMessageModal.tsx](file:///E:/vista-web/src/components/chat/ForwardMessageModal.tsx#L89-L91), [MessageInfoSheet.tsx](file:///E:/vista-web/src/components/chat/MessageInfoSheet.tsx#L44-L46), [CommentSheet.tsx](file:///E:/vista-web/src/components/ui/CommentSheet.tsx#L159-L159), [NearbyPreferencesSheet.tsx](file:///E:/vista-web/src/components/nearby/NearbyPreferencesSheet.tsx#L41-L41)
  - **Symbol:** Mobile bottom sheets
  - **Root Cause:** sheetهای پایین صفحه از `var(--effective-safe-bottom)` استفاده نمی‌کنند (`NearbyPreferencesSheet` حتی `max-h-*` هم ندارد).
  - **User-Visible Impact:** در آیفون‌های دارای home indicator یا نوار ابزار پویای مرورگر، دکمه‌ها و محتوای پایین sheetها بریده یا پنهان می‌شوند.
  - **Verification Steps:** این sheetها را در iPhone Safari/PWA بررسی کنید.

- [x] **UX-18 [Low]** `[W3B/W4-FIXED]` — تأخیر نمایش `AppShell` تا پس از hydration و ایجاد CLS در `vista-web`
  - **Repo(s):** `vista-web`
  - **File:** [LayoutWithSidebar.tsx](file:///E:/vista-web/src/app/LayoutWithSidebar.tsx#L83-L91)
  - **Symbol:** `LayoutWithSidebar`
  - **Root Cause:** رندر `AppShell` (sidebar/bottom-nav/margins) تا زمانی که `isHydrated === true` شود متوقف می‌شود.
  - **User-Visible Impact:** پرش محسوسی در چیدمان صفحه (CLS) پس از load اولیه روی دسکتاپ رخ می‌دهد.
  - **Verification Steps:** `/feed` را با Slow 3G در دسکتاپ hard refresh کنید.

---

## 8. همگام‌سازی اکوسیستم و منبع حقیقت واحد (`SYNC`)

*(توجه: موارد تکراری `SYNC-02` = `WEB-01` و `SYNC-04` = `INFRA-02` درج نشده‌اند.)*

- [x] **SYNC-01 [Critical] `[W2A-REVIEW: CONFIRMED]`** — قطع کامل انتشار زنده Control Plane روی `/v1/chat/ws`
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [ws/manager.go](file:///E:/vista-backend/internal/ws/manager.go#L28-L153) | Counterpart: [chat/hub.go](file:///E:/vista-backend/internal/chat/hub.go#L211-L232), [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L198-L857), [chatApi.ts](file:///E:/vista-web/src/lib/chat/chatApi.ts#L95-L95), [SystemControlContext.tsx](file:///E:/vista-web/src/contexts/SystemControlContext.tsx#L222-L228), [ChatRealtime.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/realtime/ChatRealtime.kt#L727-L731)
  - **Symbol:** `PublishControlPlaneEvent`, `ControlPlaneChannel`, `chat.Hub.subscribeToRedis`
  - **Root Cause:** `PublishControlPlaneEvent` روی کانال Redis `system:control_plane` می‌فرستد که فقط `ws.Manager` (`/ws`) گوش می‌دهد، اما هر دو کلاینت وب و اندروید فقط به `chat.Hub` (`/v1/chat/ws`) متصل می‌شوند که فقط `chat:user:<id>` را subscribe می‌کند.
  - **User-Visible Impact:** فعال شدن آنی `maintenance_mode`، kill-switchها، remote config و چرخش TLS pin از `vista-manager` هرگز به‌صورت زنده به کلاینت‌ها نمی‌رسد (تا poll بعدی ۶۰ ثانیه‌ای یا تغییر focus).
  - **Verification Steps:** با اتصال فعال وب/اندروید، `maintenance_mode` را تغییر دهید و نبود رویداد `system_control_updated` روی `/v1/chat/ws` را مشاهده کنید.

- [x] **SYNC-03 [Critical] `[REVIEW: CONFIRMED]`** — دو جدول قیمت پیش‌فرض متضاد در `vista-backend` (اختلاف ۶۰ تا ۶۷٪!)
  - **Repo(s):** `vista-backend`
  - **File:** [payment/repository.go](file:///E:/vista-backend/internal/payment/repository.go#L100-L137) | Counterpart: [payment/pricing.go](file:///E:/vista-backend/internal/payment/pricing.go#L114-L125)
  - **Symbol:** `planForProduct`, `defaultPricing`
  - **Root Cause:** `pricing.go` (نمایش‌داده‌شده در `/v1/payment/subscription-plans`) مبالغ `299,000` / `749,000` / `2,490,000` تومان را برمی‌گرداند، اما `repository.go` (مبلغ کسرشده در Zibal هنگام نبود override در `pricing_config`) مبالغ `100,000` / `280,000` / `1,000,000` تومان را شارژ می‌کند.
  - **User-Visible Impact:** روی محیط‌های تازه یا پیش از ثبت override قیمت، کاربر قیمت حدود ۳ برابر را می‌بیند ولی مبلغ بسیار کمتر در درگاه کسر می‌شود (ضرر مالی مستقیم).
  - **Verification Steps:** بدون ردیف در `pricing_config`، پاسخ `GET /v1/payment/subscription-plans` (299k) و `POST /v1/payment/zibal/request` (`monthly` → 1,000,000 ریال) را مقایسه کنید.

- [x] **SYNC-05 [High]** — شکست کامل ویرایش لحظه‌ای پیام (`EventMessageUpdated`) روی هر دو کلاینت Web و Android
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [chat/service.go](file:///E:/vista-backend/internal/chat/service.go#L2079-L2088) | Counterpart: [useMessages.ts](file:///E:/vista-web/src/hooks/useMessages.ts#L257-L269), [ChatRealtime.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/realtime/ChatRealtime.kt#L159-L163), [ChatApi.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/remote/ChatApi.kt#L507-L511)
  - **Symbol:** `EditMessage`, `useMessages`, `RealtimeEventParser.parse`, `MessageDto`
  - **Root Cause:** `EditMessage` فقط `message_id`, `conversation_id`, `content`, `edited_at` را emit می‌کند (بدون `id`, `sender_id`, `updated_at`). وب `payload.id` و `payload.updated_at` را می‌خواند و اندروید `MessageDto` را بدون مقدار پیش‌فرض decode می‌کند که باعث `SerializationException` و بلعیدن خاموش رویداد می‌شود.
  - **User-Visible Impact:** ویرایش پیام در هیچ‌کدام از دو کلاینت به‌صورت لحظه‌ای دیده نمی‌شود و نیازمند refresh دستی است.
  - **Verification Steps:** یک پیام را از دستگاه اول ویرایش کنید و عدم به‌روزرسانی آنی روی Web و Android را بررسی کنید.

- [x] **SYNC-06 [High]** — نادیده گرفتن `sessionId` در `SessionTerminated` و هندل نشدن `"kicked"` در `vista_native`
  - **Repo(s):** `vista-backend`, `vista_native`
  - **File:** [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L3943-L3949), [ChatRealtime.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/realtime/ChatRealtime.kt#L230-L234) | Counterpart: [chat/service.go](file:///E:/vista-backend/internal/chat/service.go#L1164-L1174), [chat/hub.go](file:///E:/vista-backend/internal/chat/hub.go#L160-L160)
  - **Symbol:** `applyRealtimeEvent`, `RealtimeEventParser.parse`
  - **Root Cause:** اندروید فقط `deviceId` را مقایسه می‌کند (`sessionId` نادیده گرفته می‌شود) و رویداد `"kicked"` را به `Unknown` می‌اندازد.
  - **User-Visible Impact:** خاتمه دادن به نشست هم‌دستگاه دیگر (یا رویداد دارای `device_id` خالی با `session_id` دیگر) باعث خروج اشتباهی و پاک شدن حساب نشست فعلی می‌شود.
  - **Verification Steps:** یک فریم `session_terminated` با `device_id` خالی/مشترک و `session_id` متفاوت ارسال کنید؛ حساب جاری پاک می‌شود.

- [x] **SYNC-07 [High]** — نبود هیچ broadcast زنده‌ای برای pin/unpin پیام و نبود `is_pinned` در `chat.Message`
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [chat/service.go](file:///E:/vista-backend/internal/chat/service.go#L2256-L2320), [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L814-L836), [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L105-L138)
  - **Symbol:** `PinMessage`, `UnpinMessage`, `chat.Message`
  - **Root Cause:** عملیات pin/unpin هیچ رویداد WS/SSE منتشر نمی‌کند و struct پیام اصلاً فیلد `is_pinned` ندارد.
  - **User-Visible Impact:** پین/آنپین کردن پیام روی سایر دستگاه‌ها و شرکت‌کنندگان گروه تا reload کامل نمایش داده نمی‌شود.
  - **Verification Steps:** پیامی را در اندروید پین کنید؛ در کلاینت وب هیچ فریم WS دریافت نمی‌شود.

- [x] **SYNC-08 [High]** — واگرایی شدید کاتالوگ fallback بسته‌های سکه بین بک‌اند، وب و اندروید
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [PricingViewModel.kt](file:///E:/vista_native/feature/profile/src/main/java/ir/coffevista/vista_native/features/profile/settings/pricing/PricingViewModel.kt#L126-L130), [game/store/page.tsx](file:///E:/vista-web/src/app/game/store/page.tsx#L19-L23) | Counterpart: [payment/packages.go](file:///E:/vista-backend/internal/payment/packages.go#L18-L22)
  - **Symbol:** `FALLBACK_PACKAGES`, `coinPackages`, `PricingViewModel.refresh`
  - **Root Cause:** بک‌اند `coins_1000` (29k)، `coins_5000` (129k)، `coins_12000` (249k) دارد؛ fallback اندروید SKUهای ناموجود `coins_100`/`coins_500` و `coins_1000` به قیمت 249k دارد؛ fallback وب قیمت‌ها را ۲.۷ تا ۲.۹ برابر ارزان‌تر (`10k`/`45k`/`90k`) نمایش می‌دهد.
  - **User-Visible Impact:** در صورت اختلال یا تأخیر `/v1/payment/packages`، خریدها با `400 UNKNOWN_PACKAGE` شکست می‌خورند یا قیمت غلط نمایش داده می‌شود.
  - **Verification Steps:** `GET /v1/payment/packages` را مسدود کنید و بسته‌ها را در Web و Android ببینید.

- [x] **SYNC-09 [High]** — حذف بی‌صدای رویدادهای `conversation_cleared`، `group_key_rotate` و `group_join_request` در کلاینت‌ها
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [chatWebSocket.ts](file:///E:/vista-web/src/lib/chat/chatWebSocket.ts#L10-L43), [ChatRealtime.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/realtime/ChatRealtime.kt#L153-L247) | Counterpart: [chat/hub.go](file:///E:/vista-backend/internal/chat/hub.go#L18-L27), [group_join_requests.go](file:///E:/vista-backend/internal/chat/group_join_requests.go#L386-L462)
  - **Symbol:** `VALID_WS_EVENT_TYPES`, `WsFrameSchema`, `RealtimeEventParser.parse`
  - **Root Cause:** وب هر سه رویداد را در `VALID_WS_EVENT_TYPES` ندارد و اندروید `group_join_request` را هندل نمی‌کند.
  - **User-Visible Impact:** پاک کردن چت برای همه در وب اعمال نمی‌شود و درخواست‌های عضویت گروه به‌صورت زنده در پنل ادمین گروه ظاهر نمی‌شوند.
  - **Verification Steps:** چتی را با `for_everyone: true` از اندروید پاک کنید و باز ماندن پیام‌ها در وب را ببینید.

- [x] **SYNC-10 [High]** — نبود broadcast زنده برای تغییرات گروه (`AddGroupMembers`/`SetGroupAdmin`/`UpdateGroupInfo`) و کل `profile.Service`
  - **Repo(s):** `vista-backend`
  - **File:** [chat/service.go](file:///E:/vista-backend/internal/chat/service.go#L2597-L2691), [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L960-L1080), [profile/service.go](file:///E:/vista-backend/internal/profile/service.go#L1-L1304)
  - **Symbol:** `AddGroupMembers`, `SetGroupAdmin`, `UpdateGroupInfo`, `profile.Service`
  - **Root Cause:** هیچ‌یک از این mutationها رویداد WS/SSE (`conversation_updated` یا رویداد پروفایل) منتشر نمی‌کنند.
  - **User-Visible Impact:** تغییر نام/آواتار گروه، اضافه کردن عضو، تغییر ادمین، تغییر پروفایل/حریم خصوصی/تیک تأیید روی سایر دستگاه‌ها تا reload دستی دیده نمی‌شود.
  - **Verification Steps:** نام گروه یا bio پروفایل را در دستگاه A عوض کنید؛ دستگاه B هیچ فریم WS دریافت نمی‌کند.

- [x] **SYNC-11 [High]** — رد کردن تمام query paramها و مسیرهای `/feed`، `/verify-seal/*` و `/sso` در `DeepLinkParser` اندروید
  - **Repo(s):** `vista_native`, `vista-web`
  - **File:** [DeepLinkCoordinator.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/navigation/DeepLinkCoordinator.kt#L148-L199) | Counterpart: [AndroidManifest.xml](file:///E:/vista_native/app/src/main/AndroidManifest.xml#L115-L135), [apple-app-site-association](file:///E:/vista-web/public/.well-known/apple-app-site-association#L7-L15)
  - **Symbol:** `DeepLinkParser.parseVistaWebLink`
  - **Root Cause:** با وجود `pathPattern="/.*"` در manifest، پارسر هر لینکی با query string (حتی `?ref=`/`?utm_source=`) و مسیرهای `/feed`، `/verify-seal/*`، `/contracts` و `/auth/sso`/`/game/sso`/`/sso` را رد می‌کند.
  - **User-Visible Impact:** باز کردن لینک‌های اشتراکی دارای پارامتر یا لینک تأیید مهر قرارداد در اندروید به `DeepLinkFailureScreen` می‌رود.
  - **Verification Steps:** `https://cafevista.ir/post/123?ref=share` یا `https://cafevista.ir/verify-seal/ABC` را به `DeepLinkParser.parse(...)` بدهید.

- [x] **SYNC-12 [High] `[W2A-REVIEW: CONFIRMED]`** — منتشر نشدن `features_updated`، `maintenance_toggled` و `tls_pinning_updated` روی Admin SSE (`StreamManager`)
  - **Repo(s):** `vista-backend`, `vista-manager`
  - **File:** [admin/system_handlers.go](file:///E:/vista-backend/internal/admin/system_handlers.go#L110-L184), [admin/approvals.go](file:///E:/vista-backend/internal/admin/approvals.go#L343-L365) | Counterpart: [admin/handlers.go](file:///E:/vista-backend/internal/admin/handlers.go#L2757-L2809), [useAdminStream.ts](file:///E:/vista-manager/src/hooks/useAdminStream.ts#L12-L65)
  - **Symbol:** `StreamManager.Broadcast`, `HandleSystemUpdateFeatures`, `HandleSystemToggleMaintenance`, `HandleSystemTLSPinning`
  - **Root Cause:** برخلاف `remote_config_updated` که دوگانه (Admin SSE + Client WS) ارسال می‌شود، این سه تغییر فقط به `ws.PublishControlPlaneEvent` فرستاده می‌شوند.
  - **User-Visible Impact:** دو تب/ادمین باز در `vista-manager` تغییرات maintenance، kill-switch و TLS pin یکدیگر را زنده دریافت نمی‌کنند (خطر overwrite).
  - **Verification Steps:** دو تب `vista-manager` باز کنید و در تب ۱ حالت maintenance را تغییر دهید؛ تب ۲ رویداد SSE نمی‌گیرد.

- [x] **SYNC-13 [High]** — سه پیاده‌سازی متناقض `UserTierPolicy.resolve` و نبود برخی capabilityها در Web و Android
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [tiers/policy.go](file:///E:/vista-backend/internal/tiers/policy.go#L92-L148) | Counterpart: [tierPolicy.ts](file:///E:/vista-web/src/lib/tierPolicy.ts#L5-L128), [UserTierPolicy.kt](file:///E:/vista_native/core/model/src/main/kotlin/ir/coffevista/vista_native/core/model/tier/UserTierPolicy.kt#L12-L86)
  - **Symbol:** `tiers.Resolve`, `resolveUserTier`, `UserTierPolicy.resolve`
  - **Root Cause:** بک‌اند `is_verified` را نادیده می‌گیرد و صرفاً با `subscription_expires_at` تیک طلایی نمی‌دهد؛ وب با `subscription_expires_at > now` طلایی می‌دهد؛ اندروید برای تیک آبی/مشکی/طلایی `isVerified == true` را اجباری می‌داند و با هر `subscription_plan` غیرخالی طلایی می‌دهد. وب دو فیلد `max_gallery_images` و `daily_ai_profile_analyses` را ندارد و اندروید `daily_ai_profile_analyses` را ندارد.
  - **User-Visible Impact:** کاربران لبه‌ای در سه پلتفرم محدودیت آپلود/پست/AI و تیک‌های متفاوت می‌بینند.
  - **Verification Steps:** پروفایل `{ verification_type: "blueTick", is_verified: false }` را در هر سه تابع `resolve` تست کنید (`blueTick` در Go/Web در مقابل `NORMAL` در Android).

- [x] **SYNC-14 [Medium]** `[W3B/W4-FIXED]` — ناهماهنگی سقف طول پیام چت (`10000` در وب در مقابل `4000` در بک‌اند)
  - **Repo(s):** `vista-backend`, `vista-web`
  - **File:** [sanitizeMessage.ts](file:///E:/vista-web/src/lib/chat/sanitizeMessage.ts#L3-L8) | Counterpart: [chat/service.go](file:///E:/vista-backend/internal/chat/service.go#L28-L1745)
  - **Symbol:** `MAX_MESSAGE_LENGTH`, `maxMessageLength`
  - **Root Cause:** ثابت `MAX_MESSAGE_LENGTH` در وب `10000` و در بک‌اند `4000` است.
  - **User-Visible Impact:** ارسال پیام ۴۰۰۱ تا ۱۰۰۰۰ کاراکتری در وب در سمت کلاینت قبول اما در سرور رد می‌شود.
  - **Verification Steps:** یک پیام ۵۰۰۰ کاراکتری از `vista-web` ارسال کنید.

- [x] **SYNC-15 [Medium]** `[W3B/W4-FIXED]` — محدودیت کمتر از حد مجاز در کامنت (`1000` vs `2200`) و پاسخ استوری (`500` vs `2000`) در `vista-web`
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [CommentSheet.tsx](file:///E:/vista-web/src/components/ui/CommentSheet.tsx#L248-L417), [StoryViewer.tsx](file:///E:/vista-web/src/components/stories/StoryViewer.tsx#L343-L343) | Counterpart: [comments/service.go](file:///E:/vista-backend/internal/comments/service.go#L138-L206), [stories/service.go](file:///E:/vista-backend/internal/stories/service.go#L25-L428), [CommentRepository.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/data/CommentRepository.kt#L139-L139)
  - **Symbol:** `CommentSheet`, `StoryViewer`, `MAX_COMMENT_LENGTH`, `maxReplyRunes`
  - **Root Cause:** ویژگی `maxLength` به‌صورت hardcoded بسیار پایین‌تر از سقف واقعی بک‌اند/اندروید تنظیم شده است.
  - **User-Visible Impact:** کاربران وب نمی‌توانند کامنت‌های ۱۵۰۰ یا پاسخ استوری ۱۰۰۰ کاراکتری بگذارند.
  - **Verification Steps:** متن ۱۵۰۰ کاراکتری را در کامنت وب و اندروید جای‌گذاری کنید.

- [x] **SYNC-16 [Medium]** `[W3B/W4-FIXED]` — ناهماهنگی قوانین رمز عبور ورود (`6` vs `8`) و رمز 2FA (`4` vs `6`)
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [MultiStepSignUp.tsx](file:///E:/vista-web/src/components/ui/MultiStepSignUp.tsx#L188-L188), [two-factor/page.tsx](file:///E:/vista-web/src/app/settings/privacy/two-factor/page.tsx#L463-L464), [AuthValidation.kt](file:///E:/vista_native/feature/auth/src/main/java/ir/coffevista/vista_native/features/auth/AuthValidation.kt#L33-L60) | Counterpart: [auth/normalize.go](file:///E:/vista-backend/internal/auth/normalize.go#L86-L140), [auth/two_fa.go](file:///E:/vista-backend/internal/auth/two_fa.go#L23-L184)
  - **Symbol:** `validatePassword`, `validateTwoFAPasswordSecret`
  - **Root Cause:** بک‌اند حداقل ۸ کاراکتر + چک نکردن `username` برای رمز ورود و حداقل ۶ کاراکتر برای رمز 2FA دارد؛ وب ۶ و ۴ کاراکتر را مجاز می‌داند و اندروید چک `username` را ندارد.
  - **User-Visible Impact:** اعتبارسنجی کلاینت موفق نشان می‌دهد اما درخواست در سرور با خطای 400 رد می‌شود.
  - **Verification Steps:** رمز ۵ کاراکتری در `/settings/privacy/two-factor` یا ۶ کاراکتری در `MultiStepSignUp` وارد کنید.

---

## 9. طرحواره (Schema)، مهاجرت‌ها و چرخه عمر داده (`DATA`)

- [x] **DATA-01 [Critical] `[REVIEW: CONFIRMED]`** — حذف دائمی تصاویر کاروسل (`image_urls[1..]`) و اسنپ‌شات‌های moderation توسط `StorageGC`
  - **Repo(s):** `vista-backend`
  - **File:** [system/gc.go](file:///E:/vista-backend/internal/system/gc.go#L187-L215) | Counterpart: [posts/repository.go](file:///E:/vista-backend/internal/posts/repository.go#L499-L499), [000013_post_moderation_snapshot.up.sql](file:///E:/vista-backend/db/migrations/000013_post_moderation_snapshot.up.sql#L3-L7), [000019_post_moderation_gallery_snapshot.up.sql](file:///E:/vista-backend/db/migrations/000019_post_moderation_gallery_snapshot.up.sql#L3-L3)
  - **Symbol:** `(*StorageGC).collectReferencedKeys`
  - **Root Cause:** کوئری GC فقط `image_url`, `video_url`, `music_url` را می‌خواند و ستون‌های `image_urls`, `pre_moderation_image_url`, `pre_moderation_image_urls`, `pre_moderation_video_url`, `pre_moderation_music_url` را نادیده می‌گیرد.
  - **User-Visible Impact:** در هر اجرای روزانه `storage-gc`، تصاویر دوم به بعد پست‌های آلبومی و رسانه‌های اسنپ‌شات اعتراضات پس از ۲۴ ساعت برای همیشه از ArvanCloud S3 پاک می‌شوند.
  - **Verification Steps:** یک پست چندتصویری بسازید، `StorageGC.RunNow` را پس از ۲۴ ساعت اجرا کرده و روی `image_urls[1]` درخواست HEAD بزنید (404).

- [x] **DATA-02 [Critical] `[REVIEW: CONFIRMED]`** — شکست اجرای سرور روی دیتابیس خالی Postgres به دلیل تقدم `RunMigrations` بر inline `Migrate()`
  - **Repo(s):** `vista-backend`
  - **File:** [main.go](file:///E:/vista-backend/cmd/api/main.go#L74-L140) | Counterpart: [000003_post_moderation.up.sql](file:///E:/vista-backend/db/migrations/000003_post_moderation.up.sql#L1-L4), `000013`, `000014`, `000018`, `000019`, `000025`
  - **Symbol:** `main`, `database.RunMigrations`
  - **Root Cause:** `db/migrations/*.up.sql` هیچ `CREATE TABLE` برای `posts`، `profiles` و `active_sessions` ندارد اما `000003` به بعد قبل از inline `Migrate()` روی آن‌ها `ALTER TABLE` می‌زنند.
  - **User-Visible Impact:** بالا آوردن `vista-backend` روی هر دیتابیس خالی یا تست DR بلافاصله در migration شماره 3 کرش می‌کند (`relation "posts" does not exist`).
  - **Verification Steps:** روی یک Postgres کاملاً خالی `go run ./cmd/api` را اجرا کنید.

- [x] **DATA-03 [Critical] `[REVIEW: CONFIRMED]`** — استفاده از LWT (`MapScanCAS`) ناسازگار با ScyllaDB 6.1 Tablets در `ClaimSecretPeerDevice`
  - **Repo(s):** `vista-backend`
  - **File:** [repository_extras.go](file:///E:/vista-backend/internal/chat/repository_extras.go#L137-L149) | Counterpart: [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L678-L680)
  - **Symbol:** `(*Repository).ClaimSecretPeerDevice`
  - **Root Cause:** برخلاف `CreateConversation` که به Redis NX lock منتقل شده، `ClaimSecretPeerDevice` همچنان از `IF peer_device_id IN ('', null)` استفاده می‌کند که ScyllaDB 6.1 tablets آن را رد می‌کند.
  - **User-Visible Impact:** اولین باز کردن/پذیرش چت محرمانه توسط دستگاه دوم روی Scylla 6.1 با خطای `LWT is not yet supported with tablets` شکست می‌خورد.
  - **Verification Steps:** روی keyspace دارای tablets در Scylla 6.1 متد `ClaimSecretPeerDevice` را فراخوانی کنید.

- [x] **DATA-04 [High] `[REVIEW: CONFIRMED]`** — اجرای `UPDATE profiles SET username / full_name` (ستون‌های ناموجود) با بلعیدن خطا
  - **Repo(s):** `vista-backend`
  - **File:** [ecosystem_controls.go](file:///E:/vista-backend/internal/admin/ecosystem_controls.go#L855-L860) | Counterpart: [profile/repository.go](file:///E:/vista-backend/internal/profile/repository.go#L106-L119)
  - **Symbol:** `(*Handler).HandleAdminUpdateUserProfile`
  - **Root Cause:** `username` و `full_name` در جدول `users` هستند نه `profiles`؛ هر دو `Exec` با SQLSTATE `42703` شکست می‌خورند و با `_, _ =` نادیده گرفته می‌شوند.
  - **User-Visible Impact:** ثبت خطای مکرر در لاگ Postgres با هر ویرایش نام/نام‌کاربری توسط ادمین و مخفی ماندن خطاهای واقعی DB.
  - **Verification Steps:** `PATCH /api/v1/admin/users/:id/profile` را با `username` و `full_name` بزنید و لاگ Postgres را ببینید.

- [x] **DATA-05 [High] `[W2A-REVIEW: CONFIRMED]`** — ناقص بودن پاکسازی حذف حساب کاربری (عدم حذف Scylla، S3، Redis و جداول محتوا)
  - **Repo(s):** `vista-backend`
  - **File:** [deletion_repository.go](file:///E:/vista-backend/internal/auth/deletion_repository.go#L228-L415), [main.go](file:///E:/vista-backend/cmd/api/main.go#L1118-L1138) | Counterpart: [user_purge.go](file:///E:/vista-backend/internal/chat/user_purge.go#L15-L76)
  - **Symbol:** `(*Repository).purgeDeletionRequest`
  - **Root Cause:** `chatPurger`، `objectDeleter` و `redisCleaner` فقط به `inactive_account` وصل شده‌اند و هرگز در `StartAccountDeletionWorker` اجرا نمی‌شوند.
  - **User-Visible Impact:** پس از اتمام دوره ۱۴ روزه حذف حساب داوطلبانه، پیام‌های Scylla، کلیدهای E2EE، فایل‌های S3، پست‌ها، استوری‌ها، توکن‌های FCM و کلیدهای Redis همچنان باقی می‌مانند.
  - **Verification Steps:** پس از `RunAccountDeletionRetentionSweep` جدول‌های `user_devices`، `posts`، `e2ee_prekey_bundles` و Scylla `conversations_by_user` را کوئری بزنید.

- [x] **DATA-06 [High] `[W2A-REVIEW: CONFIRMED]`** — نشت رسانه و حذف تاریخچه مالی `transactions` در `inactive_account.go`
  - **Repo(s):** `vista-backend`
  - **File:** [inactive_account.go](file:///E:/vista-backend/internal/auth/inactive_account.go#L152-L308) | Counterpart: [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L478-L489), `000027`, `000028`, `000030`
  - **Symbol:** `CollectUserMediaURLs`, `PurgeUserPostgresAccount`, `extractObjectKeyFromMediaURL`
  - **Root Cause:** مسیرهای `covers/`، `notes/`، `videos/`، `verification/` و ستون‌های `image_urls`/`pre_moderation_*` و جداول `chat_contracts`/`post_sprint_rooms`/`user_seal_identities` جا افتاده‌اند؛ جدول ناموجود `public.system_settings` کوئری می‌شود؛ و `DELETE FROM transactions` سوابق مالی را پاک می‌کند.
  - **User-Visible Impact:** نشت اسناد هویتی KYC و فایل‌های S3، باقی ماندن رکوردهای یتیم و از بین رفتن تاریخچه حسابداری پرداخت‌ها.
  - **Verification Steps:** `extractObjectKeyFromMediaURL("https://cdn.example.com/verification/<uid>/id.jpg")` را اجرا کنید (خروجی `""`) و خط 202 فایل را ببینید.

- [x] **DATA-07 [High] `[W2A-REVIEW: NEEDS_ADJUSTMENT]`** — drift نام ریشه‌های S3 (`backgrounds/` به‌جای `covers/` و نبود `notes/` و `releases/`)
  - **Repo(s):** `vista-backend`
  - **File:** [object_key.go](file:///E:/vista-backend/internal/storage/object_key.go#L8-L17), [system/gc.go](file:///E:/vista-backend/internal/system/gc.go#L16-L25), [stories/service.go](file:///E:/vista-backend/internal/stories/service.go#L290-L290) | Counterpart: [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L479-L489), [system_handlers.go](file:///E:/vista-backend/internal/admin/system_handlers.go#L446-L446)
  - **Symbol:** `knownObjectRoots`, `managedStorageRoots`, `validateStoryMediaOwnership`
  - **Root Cause:** تغییر نام `backgrounds` → `covers` و افزودن `notes/` و `releases/` به آرایه‌های مشترک منتقل نشده و `services_hub_banners.image_url` و `app_versions.object_key` در GC جمع‌آوری نمی‌شوند.
  - **User-Visible Impact:** فایل‌های یتیم `covers/`، `notes/` و `releases/` هیچ‌گاه پاک نمی‌شوند و بررسی مالکیت/URL در story دچار خطا می‌شود.
  - **Verification Steps:** یک کلید یتیم تحت `covers/<uid>/test.jpg` بسازید و خروجی `isManagedStorageKey` را بررسی کنید (`false`).

- [x] **DATA-08 [High] `[W2A-REVIEW: CONFIRMED]`** — مقایسه اشتباه `UUID = ANY(text[])`، scan غیرایمن و `ALLOW FILTERING` در `group_ranking_job.go`
  - **Repo(s):** `vista-backend`
  - **File:** [group_ranking_job.go](file:///E:/vista-backend/internal/system/group_ranking_job.go#L70-L162) | Counterpart: [profile/repository.go](file:///E:/vista-backend/internal/profile/repository.go#L106-L114)
  - **Symbol:** `(*GroupRankingJob).run`
  - **Root Cause:** `[]string` (به‌عنوان `text[]`) به `WHERE user_id = ANY($1)` (ستون `UUID`) پاس داده می‌شود، `role` به `string` غیرایمن scan می‌شود و خطا با `if err == nil` بلعیده می‌شود. همچنین هر ۱۰ دقیقه `ALLOW FILTERING` روی Scylla می‌زند.
  - **User-Visible Impact:** صفر شدن خاموش `premium_count`/`verified_count` در رتبه‌بندی گروه‌های برتر (`vista:top_groups`) و فشار دوره‌ای روی Scylla.
  - **Verification Steps:** `SELECT role FROM profiles WHERE user_id = ANY(ARRAY['<uuid>']::text[])` را در `psql` اجرا کنید (`operator does not exist: uuid = text`).

- [x] **DATA-09 [High] `[W2A-REVIEW: CONFIRMED]`** — اسکن ناقص `LIMIT 1000 ALLOW FILTERING` در `ClearConversationForEveryone`
  - **Repo(s):** `vista-backend`
  - **File:** [repository_extras.go](file:///E:/vista-backend/internal/chat/repository_extras.go#L782-L795) | Counterpart: [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L315-L319)
  - **Symbol:** `(*Repository).ClearConversationForEveryone`
  - **Root Cause:** در نبود `meta` و reverse index، فقط ۱۰۰۰ ردیف اول دلخواه `direct_conversations_by_pair` اسکن می‌شود.
  - **User-Visible Impact:** با بیش از ۱۰۰۰ چت دونفره، نشانگر `direct_conversations_by_pair` ممکن است به یک گفتگوی پاک‌شده اشاره باقی بماند.
  - **Verification Steps:** بیش از ۱۰۰۰ ردیف seed کرده و `ClearConversationForEveryone` را با `meta == nil` تست کنید.

- [x] **DATA-10 [High] `[REVIEW: CONFIRMED]`** — nullable بودن `city_name`/`province_name` در migration `000015` در برابر scan به `string` در Go
  - **Repo(s):** `vista-backend`
  - **File:** [nearby/repository.go](file:///E:/vista-backend/internal/nearby/repository.go#L224-L391) | Counterpart: [000015_add_city_province_to_nearby.up.sql](file:///E:/vista-backend/db/migrations/000015_add_city_province_to_nearby.up.sql#L1-L2)
  - **Symbol:** `(*Repository).GetLocation`, `(*Repository).Discover`
  - **Root Cause:** migration `000015` شرط `NOT NULL` ندارد ولی inline `Migrate()` دارد (و `ADD COLUMN IF NOT EXISTS` بی‌اثر است)؛ کوئری‌ها بدون `COALESCE` به `string` scan می‌کنند.
  - **User-Visible Impact:** یک مقدار `NULL` در این ستون‌ها کل `Discover` و `GetLocation` را با خطای scan متوقف می‌کند.
  - **Verification Steps:** روی یک ردیف فعال `nearby_locations` مقدار `city_name = NULL` قرار داده و `GET /v1/nearby/discover` را صدا بزنید.

- [x] **DATA-11 [High] `[W2A-REVIEW: CONFIRMED]`** — تداخل `USING TIMESTAMP` صریح با ساعت پیش‌فرض Scylla روی `conversations_by_user`
  - **Repo(s):** `vista-backend`
  - **File:** [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L1639-L1645) | Counterpart: [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L1388-L1914), [repository_extras.go](file:///E:/vista-backend/internal/chat/repository_extras.go#L849-L849)
  - **Symbol:** `(*Repository).upsertConversationForUserWithMessage`
  - **Root Cause:** `upsertConversationForUserWithMessage` از `USING TIMESTAMP lastMessageAt.UnixMicro()` استفاده می‌کند اما `MarkRead`، `UpdateConversationFlag` و `SetConversationStatus` از writetime سرور استفاده می‌کنند (برخورد LWW).
  - **User-Visible Impact:** تغییر pin/archive/mute/read یا پیش‌نمایش آخرین پیام در صورت کوچک‌ترین اختلاف ساعت به‌صورت بی‌صدا بازنویسی یا دور انداخته می‌شود.
  - **Verification Steps:** گفتگو را پین کنید (writetime T+2s) و سپس upsert را با `lastMessageAt = T` اجرا کنید.

- [x] **DATA-12 [Medium]** `[W3B/W4-FIXED]` — استفاده از `LIMIT` روی `conversations_by_user` با clustering کلید تصادفی UUID
  - **Repo(s):** `vista-backend`
  - **File:** [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L491-L500) | Counterpart: [admin/service.go](file:///E:/vista-backend/internal/admin/service.go#L996-L1101)
  - **Symbol:** `(*Repository).ListConversations`
  - **Root Cause:** `conversations_by_user` بر اساس `conversation_id` (UUID) مرتب است نه `last_message_at`؛ `LIMIT` پیش از sort در Go یک زیرمجموعه تصادفی برمی‌گرداند.
  - **User-Visible Impact:** در میز پشتیبانی و نمایش گفتگوهای کاربر در پنل ادمین، تردهای جدید ممکن است از لیست حذف شوند.
  - **Verification Steps:** برای حساب پشتیبانی با تعداد گفتگو بیشتر از `limit`، `admin/service.go:996` را بررسی کنید.

- [x] **DATA-13 [Medium]** `[W3B/W4-FIXED]` — ناقص بودن rollback در `000020_notification_fast_path.down.sql`
  - **Repo(s):** `vista-backend`
  - **File:** [000020_notification_fast_path.down.sql](file:///E:/vista-backend/db/migrations/000020_notification_fast_path.down.sql#L1-L3) | Counterpart: [000020_notification_fast_path.up.sql](file:///E:/vista-backend/db/migrations/000020_notification_fast_path.up.sql#L1-L51)
  - **Symbol:** migration `000020_notification_fast_path`
  - **Root Cause:** فایل `down.sql` فقط ۳ index را حذف می‌کند و جداول `notification_jobs` و `suggestion_digest_runs` و ۳ index دیگر را باقی می‌گذارد.
  - **User-Visible Impact:** شکست تست rollback/re-up مهاجرت‌ها و باقی ماندن جداول اضافه.
  - **Verification Steps:** `up.sql` و سپس `down.sql` را اجرا کنید و باقی ماندن جداول را در `psql` ببینید.

- [ ] **DATA-14 [Medium]** — تکثیر ردیف‌های seed در `000008_services_hub.up.sql` و drift بین SQL migration و inline `Migrate()`
  - **Repo(s):** `vista-backend`
  - **File:** [000008_services_hub.up.sql](file:///E:/vista-backend/db/migrations/000008_services_hub.up.sql#L33-L38), [nearby/repository.go](file:///E:/vista-backend/internal/nearby/repository.go#L52-L108), [serviceshub/repository.go](file:///E:/vista-backend/internal/serviceshub/repository.go#L53-L63)
  - **Symbol:** `services_hub_sections`, `nearby_reports`, `services_hub_settings`
  - **Root Cause:** `ON CONFLICT DO NOTHING` بدون unique constraint غیر از PK بی‌اثر است و چند جدول/ستون جدید فقط در Go تعریف شده‌اند و migration فایل ندارند.
  - **User-Visible Impact:** اجرای مجدد `000008` تعداد رکوردها را دو برابر می‌کند و `db/migrations/` منعکس‌کننده schema واقعی تولید نیست.
  - **Verification Steps:** `000008_services_hub.up.sql` را دوبار اجرا کنید (۴ ردیف → ۸ ردیف).

- [ ] **DATA-15 [Medium]** — نبود foreign key روی جداول جدید Postgres (`e2ee_*`, `chat_contracts`, `post_sprint_rooms`, `transactions`, ...)
  - **Repo(s):** `vista-backend`
  - **File:** [e2ee_prekeys.go](file:///E:/vista-backend/internal/chat/e2ee_prekeys.go#L89-L105), [initiation_policy.go](file:///E:/vista-backend/internal/chat/initiation_policy.go#L265-L282), [000027_chat_micro_contracts.up.sql](file:///E:/vista-backend/db/migrations/000027_chat_micro_contracts.up.sql#L1-L25), [000028_post_sprint_rooms.up.sql](file:///E:/vista-backend/db/migrations/000028_post_sprint_rooms.up.sql#L1-L16), [payment/repository.go](file:///E:/vista-backend/internal/payment/repository.go#L31-L40), [contracts.go](file:///E:/vista-backend/internal/chat/contracts.go#L610-L616)
  - **Symbol:** `MigratePostgresPreKeys`, `MigratePostgresPairGates`, `chat_contracts`, `post_sprint_rooms`, `transactions`, `user_seal_identities`
  - **Root Cause:** حذف کاربر/پست به پاکسازی دستی در هر pipeline وابسته است (که طبق `DATA-05`/`DATA-06` ناقص است).
  - **User-Visible Impact:** ایجاد رکوردهای یتیم پس از حذف کاربر یا پست.
  - **Verification Steps:** خروجی `\d+ chat_contracts` و `\d+ e2ee_prekey_bundles` را در `psql` بررسی کنید.

- [ ] **DATA-16 [Medium]** — فعال بودن `fallbackToDestructiveMigration` در هر دو دیتابیس Room و نبود `exportSchema` در `ChatDatabase`
  - **Repo(s):** `vista_native`
  - **File:** [ChatDataModule.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/di/ChatDataModule.kt#L68-L69), [ChatDatabase.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/local/ChatDatabase.kt#L996-L996), [DatabaseModule.kt](file:///E:/vista_native/core/database/src/main/java/ir/coffevista/vista_native/core/database/DatabaseModule.kt#L37-L38)
  - **Symbol:** `provideChatDatabase`, `provideFoundationDatabase`, `ChatDatabase`
  - **Root Cause:** fallback مخرب در DI تولید فعال است، `ChatDatabase` مقدار `exportSchema = false` دارد و فایل `6.json` در `VistaFoundationDatabase` غایب است.
  - **User-Visible Impact:** کوچک‌ترین خطای مهاجرت یا downgrade نسخه به‌صورت بی‌صدا کل پیش‌نویس‌ها، صف آفلاین outbox، آپلودهای ناتمام و tombstoneهای کاربر را پاک می‌کند.
  - **Verification Steps:** خطوط ارجاع‌شده و پوشه `core/database/schemas/` را بررسی کنید.

- [ ] **DATA-17 [Medium]** — نبود کلید idempotency در ایجاد پست/کامنت/استوری/موزیک و نبود `UNIQUE` در جداول گزارش و cleanup استوری
  - **Repo(s):** `vista-backend`, `vista_native`
  - **File:** [posts/handlers.go](file:///E:/vista-backend/internal/posts/handlers.go#L54-L68), [posts/repository.go](file:///E:/vista-backend/internal/posts/repository.go#L408-L417), [comments/repository.go](file:///E:/vista-backend/internal/comments/repository.go#L69-L78), [profile/repository.go](file:///E:/vista-backend/internal/profile/repository.go#L202-L211), [stories/repository.go](file:///E:/vista-backend/internal/stories/repository.go#L170-L179), [stories/service.go](file:///E:/vista-backend/internal/stories/service.go#L352-L358)
  - **Symbol:** `handlePosts`, `ReportPost`, `DeleteStory`
  - **Root Cause:** برخلاف `chat` و `payment`، درخواست‌های ثبت محتوا `Idempotency-Key` نمی‌پذیرند، جداول گزارش `UNIQUE` ندارند و `DeleteStory` هیچ فایل S3 یا job GC ندارد.
  - **User-Visible Impact:** تلاش مجدد در شبکه ناپایدار محتوا و گزارش‌های تکراری می‌سازد و فایل‌های استوری حذف‌شده تا ابد در S3 می‌مانند.
  - **Verification Steps:** دو درخواست یکسان `POST /v1/posts/report` ارسال کنید (۲ ردیف درج می‌شود) و `DELETE /v1/stories/:id` را بررسی کنید.

- [x] **DATA-18 [Medium]** `[W3B/W4-FIXED]` — پاک نشدن متادیتای نقل‌قول و فوروارد در `deleteMessageV2`
  - **Repo(s):** `vista-backend`
  - **File:** [messages_v2.go](file:///E:/vista-backend/internal/chat/messages_v2.go#L101-L110) | Counterpart: [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L1160-L1178)
  - **Symbol:** `(*Repository).deleteMessageV2`
  - **Root Cause:** کوئری حذف نرم v2 ستون‌های `reply_to_content`، `reply_to_sender_name` و `forwarded_from_sender_name` را برخلاف نسخه v1 خالی نمی‌کند.
  - **User-Visible Impact:** متن نقل‌قول‌شده و نام فرستنده پیام حذف‌شده در `messages_by_conversation_v2` و بکاپ‌های Scylla باقی می‌ماند.
  - **Verification Steps:** یک پیام reply/forward را برای همه حذف کنید و ستون‌های یادشده را در `messages_by_conversation_v2` کوئری بزنید.

---

## 10. دامنه‌ها، تنظیمات امنیتی، Build Flavorها و وابستگی‌ها (`INFRA`)

- [x] **INFRA-01 [Critical] `[REVIEW: NEEDS_ADJUSTMENT]`** — نبود `env_file` و جا افتادن **۳۶ متغیر یکتا** (نه ۱۷ مورد) از `docker-compose.yml` در `vista-backend`؛ نباید از `env_file: .env` خام استفاده شود
  - **Repo(s):** `vista-backend`
  - **File:** [docker-compose.yml](file:///E:/vista-backend/docker-compose.yml#L22-L120) | Counterpart: [tls_pinning.go](file:///E:/vista-backend/internal/system/tls_pinning.go#L67-L67), [payment/service.go](file:///E:/vista-backend/internal/payment/service.go#L148-L154), [config.go](file:///E:/vista-backend/internal/config/config.go#L146-L224)
  - **Symbol:** `api.environment`
  - **Root Cause:** `docker-compose.yml` فاقد `env_file:` است و کلیدهای `TLS_POLICY_SIGNING_PRIVATE_KEY`، `MYKET_ACCESS_TOKEN`، `MYKET_PACKAGE_NAME`، `ARVAN_PUBLIC_BASE_URL`، `WS_ALLOWED_ORIGINS`، `SCYLLA_REPLICATION_FACTOR` و ۱۱ متغیر دیگر را تزریق نمی‌کند.
  - **User-Visible Impact:** حتی در صورت تنظیم در `.env` سرور، سیاست TLS pinning بدون امضا صادر می‌شود، خرید Myket خطای `503 myket_not_configured` می‌دهد و `SCYLLA_REPLICATION_FACTOR` روی `1` می‌ماند.
  - **Verification Steps:** `docker compose -f E:\vista-backend\docker-compose.yml config` را اجرا کرده و نبود کلیدهای بالا را بررسی کنید.

- [ ] **INFRA-02 [Critical] `[REVIEW: NEEDS_ADJUSTMENT]`** `[PARTIAL: Android Release+Debug SHA-256 injected; pending Bazaar SHA-256 & Apple TEAM_ID]` — کامیت شدن مقادیر placeholder در `assetlinks.json` و `apple-app-site-association` (نام beta دقیقاً `ir.coffevista.vista_native.beta` است؛ مسیر `/payment/callback` باید به `apple-app-site-association` اضافه شود) *(`"/payment/callback"` به AASA اضافه شد؛ تزریق SHA-256 fingerprintهای واقعی و `TEAM_ID` هنگام deploy باز است.)*
  - **Repo(s):** `vista-web`, `vista_native`
  - **File:** [assetlinks.json](file:///E:/vista-web/public/.well-known/assetlinks.json#L9-L25), [apple-app-site-association](file:///E:/vista-web/public/.well-known/apple-app-site-association#L6-L6) | Counterpart: [AndroidManifest.xml](file:///E:/vista_native/app/src/main/AndroidManifest.xml#L118-L137), [PricingViewModel.kt](file:///E:/vista_native/feature/profile/src/main/java/ir/coffevista/vista_native/features/profile/settings/pricing/PricingViewModel.kt#L424-L424)
  - **Symbol:** `sha256_cert_fingerprints`, `appID`, `ZIBAL_MOBILE_CALLBACK_URL`
  - **Root Cause:** رشته‌های `REPLACE_WITH_*_SHA256_FINGERPRINT` و `TEAM_ID.ir.coffevista.vista` بدون جایگزینی build/CI داخل `public/.well-known/` قرار گرفته‌اند.
  - **User-Visible Impact:** اعتبارسنجی Android App Links، iOS Universal Links و بازگشت خودکار از پرداخت Zibal موبایل (`https://cafevista.ir/payment/callback`) به اپ بومی کاملاً شکست می‌خورد `[⚠️ UNVERIFIED]` (مگر اینکه روی سرور به‌صورت دستی بازنویسی شده باشد).
  - **Verification Steps:** `curl -sf https://cafevista.ir/.well-known/assetlinks.json` را بررسی کنید و همچنین `adb shell pm get-app-links ir.coffevista.vista`.

- [ ] **INFRA-03 [High]** — اجرای تولید با تنظیمات dev ScyllaDB (`--developer-mode 1 --memory 400M`) توسط `deploy-ubuntu.sh`
  - **Repo(s):** `vista-backend`
  - **File:** [deploy-ubuntu.sh](file:///E:/vista-backend/scripts/deploy-ubuntu.sh#L217-L218), [docker-compose.yml](file:///E:/vista-backend/docker-compose.yml#L162-L186)
  - **Symbol:** `$DOCKER_CMD up -d --build`
  - **Root Cause:** اسکریپت deploy فایل `docker-compose.prod.yml` را با `-f` اضافه نمی‌کند و پرچم‌های dev از فایل پایه فعال می‌مانند.
  - **User-Visible Impact:** خطر OOM، افت شدید کارایی و آسیب به داده ScyllaDB در تولید `[⚠️ UNVERIFIED]`.
  - **Verification Steps:** روی سرور `docker inspect vista-scylladb --format '{{.Config.Cmd}}'` را بررسی کنید `[⚠️ UNVERIFIED]`.

- [x] **INFRA-04 [High]** `[W3B/W4-FIXED]` — کامیت شدن override موقت `vista.isolatedBuildDir=true` (`closure-run4`) و شکست CI اندروید
  - **Repo(s):** `vista_native`
  - **File:** [gradle.properties](file:///E:/vista_native/gradle.properties#L25-L26), [build.gradle.kts](file:///E:/vista_native/build.gradle.kts#L8-L22), [android-ci.yml](file:///E:/vista_native/.github/workflows/android-ci.yml#L68-L83)
  - **Symbol:** `vista.isolatedBuildDir`, `vista.isolatedBuildOutput`
  - **Root Cause:** خروجی build به `.gradle/closure-run4/<module>` تغییر مسیر داده شده اما GitHub Actions همچنان `app/build/outputs/` را با `if-no-files-found: error` جستجو می‌کند.
  - **User-Visible Impact:** workflow مربوط به CI در بررسی R8 و آپلود artifact شکست می‌خورد.
  - **Verification Steps:** `./gradlew :app:properties | grep buildDir` را اجرا کنید.

- [x] **INFRA-05 [High]** `[W3B/W4-FIXED]` — خرابی کامل اسکریپت `scripts/backup.sh` و ذخیره plaintext سکرت‌ها
  - **Repo(s):** `vista-backend`
  - **File:** [backup.sh](file:///E:/vista-backend/scripts/backup.sh#L13-L68)
  - **Symbol:** `vista-scylla`, `vista`, `redis-cli SAVE`, `S3_BUCKET`
  - **Root Cause:** نام کانتینر (`vista-scylla` vs `vista-scylladb`)، keyspace (`vista` vs `vista_chat`)، نبود رمز Redis، مسیر `.env` منسوخ، bucket متفاوت (`vista-backups` vs `vista-bkup`)، کامنت شدن `s3cmd put` و نبود رمزنگاری.
  - **User-Visible Impact:** تهیه بکاپ‌های ناقص بدون Scylla/Redis و بدون آپلود خارجی، همراه با ذخیره فایل‌های `.env` رمزنشده روی دیسک.
  - **Verification Steps:** خطوط 13، 29-35، 40، 47-50 و 68 را با `docker-compose.yml` مقایسه کنید.

- [x] **INFRA-06 [High] `[REVIEW: CONFIRMED]`** — آسیب‌پذیری `CVE-2025-30204` در `github.com/golang-jwt/jwt/v5 v5.2.1` و قدیمی بودن پشته Go (لازم است `go mod tidy && go mod vendor` اجرا شود)
  - **Repo(s):** `vista-backend`
  - **File:** [go.mod](file:///E:/vista-backend/go.mod#L8-L84)
  - **Symbol:** `golang-jwt/jwt/v5`, `jwt/v4`, `firebase.google.com/go/v4`, `google.golang.org/api`, `grpc`, `pgx/v5`, `go-redis/v9`
  - **Root Cause:** نسخه `v5.2.1` در برابر مصرف حافظه/DoS روی هدر Bearer خراب آسیب‌پذیر است (اصلاح در `v5.2.2`) و نسخه `v4` نیز به‌صورت غیرمستقیم همراه وابستگی‌های قدیمی وجود دارد.
  - **User-Visible Impact:** خطر DoS بدون احراز هویت و نبود اصلاحات امنیتی upstream در درایورهای DB/Firebase/gRPC.
  - **Verification Steps:** دستور `govulncheck ./...` را در `E:\vista-backend` اجرا کنید.

- [x] **INFRA-07 [High]** `[W3B/W4-FIXED]` — خاموش بودن گیت‌های TypeScript و ESLint در build تولید `vista-web` و drift وابستگی با `vista-manager`
  - **Repo(s):** `vista-web`, `vista-manager`
  - **File:** [next.config.ts](file:///E:/vista-web/next.config.ts#L49-L56), [vista-web package.json](file:///E:/vista-web/package.json#L33-L51), [vista-manager package.json](file:///E:/vista-manager/package.json#L21-L39)
  - **Symbol:** `eslint.ignoreDuringBuilds`, `typescript.ignoreBuildErrors`, `next-pwa`
  - **Root Cause:** خطاهای TypeScript و ESLint در build نادیده گرفته می‌شوند؛ `next-pwa@5.6.0` متروکه است و نسخه‌های Tailwind (v3 vs v4)، Jest (29 vs 30) و `@types/react` بین دو اپ واگرا شده‌اند.
  - **User-Visible Impact:** ورود خطاهای تایپ و runtime به Docker تولید `vista-web` و ریسک ناسازگاری service worker با Next.js 15 / React 19.
  - **Verification Steps:** در `E:\vista-web` دستورات `npm run type-check; npm run lint` را اجرا کنید.

- [x] **INFRA-08 [High]** `[W3B/W4-FIXED]` — ایمیج تک‌مرحله‌ای Go SDK در `vista-backend` و نبود `HEALTHCHECK` در Dockerfiles
  - **Repo(s):** `vista-backend`, `vista-web`, `vista-manager`
  - **File:** [vista-backend Dockerfile](file:///E:/vista-backend/Dockerfile#L4-L29), [vista-web Dockerfile](file:///E:/vista-web/Dockerfile#L38-L66), [vista-manager Dockerfile](file:///E:/vista-manager/Dockerfile#L27-L48), [vista-manager docker-compose.yml](file:///E:/vista-manager/docker-compose.yml#L1-L43)
  - **Symbol:** `FROM golang:1.24-alpine`, `HEALTHCHECK`
  - **Root Cause:** ایمیج نهایی Go کل کامپایلر، `vendor/` و سورس‌کد را نگه می‌دارد؛ هیچ Dockerfileای `HEALTHCHECK` ندارد و `vista-manager` اصلاً route سلامت (`/api/health`) ندارد.
  - **User-Visible Impact:** سطح حمله گسترده‌تر، ایمیج حجیم و عدم تشخیص خودکار از کار افتادن `vista-manager`.
  - **Verification Steps:** سه `Dockerfile` و `vista-manager/docker-compose.yml` را بررسی کنید.

- [ ] **INFRA-09 [Medium]** `[PARTIAL: ZIBAL_ALLOWED_HOSTS & NEXT_PUBLIC_APP_URL defaults added; broad api.coffevista.ir rename deferred]` — پراکندگی و تضاد دامنه‌های `cafevista.ir`، `coffevista.ir`، `localhost` و `vista.me`
  - **Repo(s):** `vista-backend`, `vista-web`, `vista_native`
  - **File:** [deploy.yml](file:///E:/vista-web/.github/workflows/deploy.yml#L34-L40), [PostCard.tsx](file:///E:/vista-web/src/components/ui/PostCard.tsx#L200-L200), [seo.ts](file:///E:/vista-web/src/lib/seo.ts#L4-L4), [env.ts](file:///E:/vista-web/src/lib/env.ts#L18-L18), [vista-backend docker-compose.yml](file:///E:/vista-backend/docker-compose.yml#L93-L94), [AndroidManifest.xml](file:///E:/vista_native/app/src/main/AndroidManifest.xml#L153-L153)
  - **Symbol:** `NEXT_PUBLIC_APP_URL`, `ZIBAL_ALLOWED_HOSTS`, `vista.me`
  - **Root Cause:** مهاجرت ناتمام از `coffevista.ir` به `cafevista.ir`؛ پیش‌فرض `ZIBAL_ALLOWED_HOSTS` در `docker-compose.yml` فاقد `cafevista.ir` است و `deploy.yml` نسخه/دامنه قدیمی دارد.
  - **User-Visible Impact:** رد شدن callbackهای پرداخت Zibal از `cafevista.ir` و ناسازگاری لینک‌های اشتراک/SEO.
  - **Verification Steps:** `git grep -nE "cafevista\.ir|coffevista\.ir|vista\.me"` را در مخازن اجرا کنید.

- [x] **INFRA-10 [Medium]** `[W3B/W4-FIXED]` — پورت منسوخ `8443` در `images.remotePatterns` در `vista-web`
  - **Repo(s):** `vista-web`
  - **File:** [next.config.ts](file:///E:/vista-web/next.config.ts#L17-L32)
  - **Symbol:** `images.remotePatterns[0].port`
  - **Root Cause:** `api.coffevista.ir` روی پورت 443 سرو می‌شود اما allowlist بهینه ساز تصویر پورت `8443` را اجباری کرده است.
  - **User-Visible Impact:** `next/image` بهینه‌سازی تصاویر از `https://api.coffevista.ir/...` را رد می‌کند.
  - **Verification Steps:** جستجوی `8443` در کل `E:\vista-web`.

- [ ] **INFRA-11 [Medium]** — wildcard گسترده `*.coffevista.ir` / `*.cafevista.ir` پیش از بررسی `WS_ALLOWED_ORIGINS`
  - **Repo(s):** `vista-backend`
  - **File:** [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L817-L839), [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L1502-L1516)
  - **Symbol:** `isAllowedCORSOrigin`, `isAllowedOrigin`
  - **Root Cause:** قبول بی‌قیدوشرط تمام زیردامنه‌ها با `Access-Control-Allow-Credentials: true` و نادیده گرفتن `WS_ALLOWED_ORIGINS` در `router.go`.
  - **User-Visible Impact:** هر زیردامنه قدیمی/آسیب‌پذیر می‌تواند درخواست credentialed و WebSocket معتبر باز کند.
  - **Verification Steps:** عدم استفاده از `s.config.AllowedWSOrigins` در `corsMiddleware` را بررسی کنید.

- [x] **INFRA-12 [Medium]** `[W3B/W4-FIXED]` — نبود هدرهای امنیتی پایه روی پاسخ‌های API در `vista-backend`
  - **Repo(s):** `vista-backend`
  - **File:** [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L146-L146)
  - **Symbol:** middleware chain
  - **Root Cause:** فقط یک خط در کل کد (`chat/handlers.go:1267`) هدر `nosniff` تنظیم می‌کند و بقیه به Nginx واگذار شده‌اند.
  - **User-Visible Impact:** در دسترسی مستقیم یا تغییر proxy، هدرهای `nosniff`, `HSTS`, `X-Frame-Options` و `Referrer-Policy` غایب هستند `[⚠️ UNVERIFIED]`.
  - **Verification Steps:** `curl -sI https://api.coffevista.ir/healthz` را بررسی کنید `[⚠️ UNVERIFIED]`.

- [x] **INFRA-13 [Medium]** `[W3B/W4-FIXED]` — تضاد هدرهای امنیتی بین `next.config.ts`، `middleware.ts` و `nginx.cafevista.conf`
  - **Repo(s):** `vista-web`
  - **File:** [next.config.ts](file:///E:/vista-web/next.config.ts#L5-L17), [middleware.ts](file:///E:/vista-web/src/middleware.ts#L40-L64), [nginx.cafevista.conf](file:///E:/vista-web/nginx.cafevista.conf#L4-L219)
  - **Symbol:** `CSP`, `HSTS`, `X-Frame-Options`, `Permissions-Policy`
  - **Root Cause:** TTL متفاوت HSTS (2y vs 1y)، تضاد `SAMEORIGIN` vs `frame-ancestors 'none'`، بستن دوربین/میکروفون/مکان در Nginx برخلاف Next، افتادن هدرها در `location /_next/static/` و وجود `'unsafe-inline'`.
  - **User-Visible Impact:** اختلال بالقوه در دسترسی دوربین/میکروفون/مکان روی `cafevista.ir` و تضعیف محافظت XSS.
  - **Verification Steps:** هدرهای خروجی سه فایل یادشده را کنار هم مقایسه کنید.

- [x] **INFRA-14 [Medium]** `[W3B/W4-FIXED]` — واگرایی نام متغیرهای محیطی برای FCM، Vista AI و S3 در `vista-backend`
  - **Repo(s):** `vista-backend`
  - **File:** [diagnostics.go](file:///E:/vista-backend/internal/system/diagnostics.go#L339-L432), [system/service.go](file:///E:/vista-backend/internal/system/service.go#L298-L330), [fcm/config.go](file:///E:/vista-backend/internal/fcm/config.go#L33-L33), [vista_sso.go](file:///E:/vista-backend/internal/httpapi/vista_sso.go#L163-L163), [backup.go](file:///E:/vista-backend/internal/system/backup.go#L246-L250)
  - **Symbol:** `FIREBASE_CREDENTIALS_PATH` vs `FCM_KEY_PATH`, `VISTA_AI_API_KEY` vs `VISTA_AI_INTERNAL_KEY`, `S3_*` vs `ARVAN_*`
  - **Root Cause:** متغیرها در یک `config.go` متمرکز نشده‌اند.
  - **User-Visible Impact:** گزارش غلط `not_configured` در diagnostics برای FCM، شکست SSO در نبود کلید معادل و رد شدن بی‌صدای آپلود بکاپ legacy.
  - **Verification Steps:** نام متغیرها را در فایل‌های یادشده grep کنید.

- [x] **INFRA-15 [Medium]** `[W3B/W4-FIXED]` — جا افتادن متغیرهای کنترل پنل و break-glass از `.env.production.example` در `vista-manager`
  - **Repo(s):** `vista-manager`
  - **File:** [.env.production.example](file:///E:/vista-manager/.env.production.example#L1-L62), [controlPlaneAuth.ts](file:///E:/vista-manager/src/lib/server/controlPlaneAuth.ts#L25-L237)
  - **Symbol:** `VISTA_MANAGER_SESSION_SECRET`, `VISTA_BREAK_GLASS_SECRET`, `VISTA_BREAK_GLASS_TOTP_SECRET`
  - **Root Cause:** کلیدهای اجباری در قالب env تولید مستند نشده‌اند و در نبودشان `vista_cp_session` بی‌صدا غیرفعال می‌شود.
  - **User-Visible Impact:** از کار افتادن خاموش نشست cached کنترل پنل و break-glass روی استقرارهای جدید.
  - **Verification Steps:** کلیدهای بالا را در `.env.production.example` جستجو کنید (صفر نتیجه).

- [ ] **INFRA-16 [Medium]** `[PARTIAL: Retrofit/Kotlin R8 keep rules added; poolakey flavor split deferred]` — گنجاندن SDK بازار در همه flavorها، نبود fail-closed امضای release و R8 rules ناقص Retrofit
  - **Repo(s):** `vista_native`
  - **File:** [feature/profile/build.gradle.kts](file:///E:/vista_native/feature/profile/build.gradle.kts#L49-L49), [feature/services/build.gradle.kts](file:///E:/vista_native/feature/services/build.gradle.kts#L42-L42), [app/build.gradle.kts](file:///E:/vista_native/app/build.gradle.kts#L15-L185), [proguard-rules.pro](file:///E:/vista_native/app/proguard-rules.pro)
  - **Symbol:** `libs.poolakey`, `injectedRelease`
  - **Root Cause:** `poolakey` به flavor بازار محدود نشده، نبود `signingConfig` مانع موفقیت release نمی‌شود و keep ruleهای عمومی برای رابط‌های Retrofit ثبت نشده است.
  - **User-Visible Impact:** بایت‌کد غیرضروری بازار در APK مایکت/direct و ریسک صدور APK بدون امضا یا خطای R8 در آینده.
  - **Verification Steps:** `./gradlew :app:dependencies --configuration productionDirectReleaseRuntimeClasspath | grep -i poolakey`.

- [x] **INFRA-17 [Medium]** `[W3B/W4-FIXED]` — کلید پیش‌فرض `TLS_POLICY_PUBLIC_KEY`، عبور build مایکت با کلید RSA خالی، mirror خارجی و GH Actions بدون SHA
  - **Repo(s):** `vista_native`
  - **File:** [app/build.gradle.kts](file:///E:/vista_native/app/build.gradle.kts#L101-L341), [FoundationModule.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/core/di/FoundationModule.kt#L45-L46), [settings.gradle.kts](file:///E:/vista_native/settings.gradle.kts#L19-L19), [android-ci.yml](file:///E:/vista_native/.github/workflows/android-ci.yml#L17-L105)
  - **Symbol:** `MYKET_RSA_PUBLIC_KEY`, `TLS_POLICY_PUBLIC_KEY`, `maven.aliyun.com`
  - **Root Cause:** نبود fail-closed وقتی `MYKET_RSA_PUBLIC_KEY` خالی است و استفاده از تگ شناور (`@v4`) در CI اندروید.
  - **User-Visible Impact:** امکان انتشار نسخه مایکت با اعتبارسنجی خرید شکسته و ریسک supply-chain در CI.
  - **Verification Steps:** خطوط ارجاع‌شده را بررسی کنید.

- [x] **INFRA-18 [Low]** `[W3B/W4-FIXED]` — `engines.node` قدیمی، ایمیج‌های بدون digest و نبود build-arg برای `NEXT_PUBLIC_AI_APP_URL`
  - **Repo(s):** `vista-backend`, `vista-web`, `vista-manager`
  - **File:** [vista-web package.json](file:///E:/vista-web/package.json#L6-L8), [Dockerfile](file:///E:/vista-web/Dockerfile#L1-L4), [sso/page.tsx](file:///E:/vista-web/src/app/auth/sso/page.tsx#L22-L22), [.env.production.example](file:///E:/vista-web/.env.production.example#L7-L7)
  - **Symbol:** `engines.node`, `NEXT_PUBLIC_AI_APP_URL`
  - **Root Cause:** اعلام Node 18 (EOL)، ایمیج‌های بدون `@sha256:` و پاس ندادن `NEXT_PUBLIC_AI_APP_URL` در build (fallback SSR به `http://localhost:3090`).
  - **User-Visible Impact:** غیرقابل‌تکرار بودن build و fallback نادرست SSR در جریان SSO.
  - **Verification Steps:** `Dockerfile` و `sso/page.tsx:9-23` را بررسی کنید.

---

## 11. عملکرد و مقاومت در برابر شبکه ناپایدار (`PERF`)

- [x] **PERF-01 [Critical]** — ضرب دکارتی `LEFT JOIN likes × LEFT JOIN comments` در کوئری‌های اصلی فید و پست
  - **Repo(s):** `vista-backend`
  - **File:** [posts/repository.go](file:///E:/vista-backend/internal/posts/repository.go#L856-L1096), [posts/repository.go](file:///E:/vista-backend/internal/posts/repository.go#L1363-L1398)
  - **Symbol:** `queryRankedFeed`, `GetFollowingFeed`, `GetUserPosts`, `SearchPostsByHashtag`
  - **Root Cause:** join هم‌زمان دو جدول ۱-به-چند پیش از `GROUP BY p.id` تعداد ردیف‌ها را به `M × N` ضرب می‌کند؛ همچنین جستجوی متن با `ILIKE '%...'` فاقد trigram index است.
  - **User-Visible Impact:** جهش شدید CPU/RAM در Postgres و timeout فید روی پست‌های محبوب (مثلاً ۱۰۰۰ لایک × ۵۰۰ کامنت = ۵۰۰٬۰۰۰ ردیف برای یک پست).
  - **Verification Steps:** `EXPLAIN (ANALYZE, BUFFERS)` روی یک پست پربازدید اجرا کنید.

- [x] **PERF-02 [High]** — انجام I/O مسدودکننده Redis (`Subscribe`/`Close`) درون قفل سراسری `Hub.mu`
  - **Repo(s):** `vista-backend`
  - **File:** [chat/hub.go](file:///E:/vista-backend/internal/chat/hub.go#L154-L230)
  - **Symbol:** `Hub.SubscribeWithSession`, `subscribeToRedis`, `unsubscribe`
  - **Root Cause:** نگه داشتن `sync.RWMutex` نوشتاری روی عملیات شبکه Redis و ایجاد یک subscription Redis به ازای هر کاربر (برخلاف `ws.Manager` که از یک `PSubscribe` استفاده می‌کند).
  - **User-Visible Impact:** هر افت سرعت Redis کل subscribe/unsubscribe و fan-out چت تمام کاربران نود را متوقف می‌کند.
  - **Verification Steps:** تأخیر 500ms روی Redis تزریق کرده و اتصالات هم‌زمان SSE را بنچمارک کنید.

- [x] **PERF-03 [High]** — نبود index روی `blocked_users(blocked_user_id)` (sequential scan در بررسی بلاک دوطرفه)
  - **Repo(s):** `vista-backend`
  - **File:** [profile/repository.go](file:///E:/vista-backend/internal/profile/repository.go#L154-L160)
  - **Symbol:** `blocked_users`
  - **Root Cause:** `blocked_users_blocker_idx` روی `(user_id)` با پیشوند PK تکراری است، اما جهت معکوس `(blocked_user_id)` هیچ indexای ندارد.
  - **User-Visible Impact:** اسکن خطی جدول در فید، جستجو، کامنت، منشن و هوش مصنوعی با رشد تعداد بلاک‌ها.
  - **Verification Steps:** `EXPLAIN ANALYZE SELECT user_id FROM blocked_users WHERE blocked_user_id = $1`.

- [x] **PERF-04 [High]** — نبود index روی کلیدهای خارجی `reports`، `story_replies`، `story_reports` و `story_question_answers`
  - **Repo(s):** `vista-backend`
  - **File:** [posts/repository.go](file:///E:/vista-backend/internal/posts/repository.go#L408-L417), [stories/repository.go](file:///E:/vista-backend/internal/stories/repository.go#L159-L198)
  - **Symbol:** `reports`, `story_replies`, `story_reports`, `story_question_answers`
  - **Root Cause:** هیچ index ثانویه‌ای روی `post_id`، `reported_user_id`، `story_id`، `owner_id` یا `status` تعریف نشده است.
  - **User-Visible Impact:** اسکن کامل جدول در تحلیل پست، بررسی گراف گزارش‌ها، حذف استوری و صف moderation.
  - **Verification Steps:** با 50k ردیف در `reports`، `EXPLAIN ANALYZE` روی `SELECT COUNT(*) FROM reports WHERE post_id = $1` اجرا کنید.

- [x] **PERF-05 [High]** — طوفان نوشتن/حذف ترتیبی n-gram در Scylla، goroutineهای بدون سقف و N+1 در `SearchMessages`
  - **Repo(s):** `vista-backend`
  - **File:** [repository_extras.go](file:///E:/vista-backend/internal/chat/repository_extras.go#L874-L1084), [chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L991-L1212)
  - **Symbol:** `IndexMessageWithTTL`, `PurgeMessageSearchIndex`, `SearchMessages`, `runDetachedIndexTask`
  - **Root Cause:** حلقه ترتیبی صدها کوئری Scylla به ازای هر پیام داخل goroutineهای بدون worker pool، انتخاب تصادفی `grams[0]` از map و فراخوانی ترتیبی `GetMessageByID` برای هر کاندیدا.
  - **User-Visible Impact:** فشار شدید نوشتن/خواندن روی Scylla، جهش goroutineها در اوج چت و جستجوی کند و غیرقطعی.
  - **Verification Steps:** ۱۰۰ پیام ۲۰۰ کاراکتری ارسال/حذف کرده و تعداد کوئری‌های Scylla و goroutineها را بسنجید.

- [x] **PERF-06 [High]** — دریافت بدون سقف لابی بازی و حلقه‌های N+1 با `GetMatch`
  - **Repo(s):** `vista-backend`
  - **File:** [redis_match.go](file:///E:/vista-backend/internal/game/redis_match.go#L1694-L1895)
  - **Symbol:** `GetActiveMatchesForPlayer`, `GetLobbyMatches`
  - **Root Cause:** `ZRangeByScore` بدون `Count` و سپس حلقه ترتیبی `GetMatch` (برخلاف خط 1969 که از `MGet` استفاده می‌کند).
  - **User-Visible Impact:** افزایش خطی تأخیر `/v1/game/lobby` و `/v1/game/active-matches` با رشد تعداد بازی‌های باز.
  - **Verification Steps:** ۵۰۰ مسابقه در Redis قرار داده و تعداد دستورهای Redis را هنگام فراخوانی لابی اندازه بگیرید.

- [x] **PERF-07 [Medium] `[W2A-REVIEW: NEEDS_ADJUSTMENT]`** — قطع شدن SSE پنل ادمین هر ۹۰ ثانیه به دلیل پاک نکردن `SetWriteDeadline`
  - **Repo(s):** `vista-backend`
  - **File:** [admin/stream.go](file:///E:/vista-backend/internal/admin/stream.go#L59-L98), [main.go](file:///E:/vista-backend/cmd/api/main.go#L1108-L1108)
  - **Symbol:** `admin.Handler.HandleAdminStream`
  - **Root Cause:** `main.go` مقدار `WriteTimeout: 90s` دارد و برخلاف `chat/handlers.go:1201`، در `admin/stream.go` فراخوانی `SetWriteDeadline(time.Time{})` انجام نمی‌شود.
  - **User-Visible Impact:** قطع و وصل شدن دائمی جریان زنده `vista-manager` هر ۹۰ ثانیه و از دست رفتن رویدادها در فاصله reconnect.
  - **Verification Steps:** در تب Network پنل ادمین، عمر اتصال `/api/backend/api/v1/admin/stream` را مشاهده کنید (~90s).

- [x] **PERF-08 [Medium]** — رشد نامحدود حافظه در mapهای `twoFALocalFallback` هنگام اختلال Redis
  - **Repo(s):** `vista-backend`
  - **File:** [two_fa.go](file:///E:/vista-backend/internal/auth/two_fa.go#L736-L816)
  - **Symbol:** `twoFALocalFallback`
  - **Root Cause:** هیچ پاکسازی TTL یا سقف اندازه‌ای برای `attempts`, `used`, `cooldown` تعریف نشده است.
  - **User-Visible Impact:** رشد بی‌وقفه حافظه تا OOM در اختلال‌های طولانی Redis.
  - **Verification Steps:** با `rdb == nil` توابع fallback را با کلیدهای یکتا صدا زده و رشد mapها را بررسی کنید.

- [x] **PERF-09 [High]** `[W3B/W4-FIXED]` — فیلتر سمت کلاینت ۵۰ پست رتبه‌بندی‌شده، نبود `AbortController` و درخواست تکراری در `/explore`
  - **Repo(s):** `vista-web`
  - **File:** [explore/page.tsx](file:///E:/vista-web/src/app/explore/page.tsx#L100-L146)
  - **Symbol:** `performSearch`, `fetchPopularPosts`, `handleSearch`
  - **Root Cause:** جستجو `explore(50)` را روی کل سرور می‌زند و سپس فیلتر می‌کند؛ `handleSearch` هم مستقیم `performSearch` می‌زند و هم با `router.push` باعث اجرای مجدد `useEffect` می‌شود؛ هیچ `AbortController`ای ندارد.
  - **User-Visible Impact:** دو برابر شدن بار شبکه/سرور روی هر جستجو، نتایج ناقص و بازنویسی نتایج جدید با پاسخ قدیمی.
  - **Verification Steps:** در تب Network روی `/explore` یک عبارت جستجو کرده و تکرار دوگانه درخواست‌ها را ببینید.

- [x] **PERF-10 [High]** `[W3B/W4-FIXED]` — بازسازی آبجکت و callbackهای `AuthProvider` در هر render
  - **Repo(s):** `vista-web`
  - **File:** [useAuth.tsx](file:///E:/vista-web/src/hooks/useAuth.tsx#L565-L617)
  - **Symbol:** `useAuthState`, `AuthProvider`
  - **Root Cause:** مقدار context بدون `useMemo` و حدود ۱۲ تابع بدون `useCallback` در هر render دوباره ساخته می‌شوند.
  - **User-Visible Impact:** هر تغییر `refreshing`/`loading`/`error` باعث re-render تمام مصرف‌کنندگان `useAuth()` در کل اپ می‌شود.
  - **Verification Steps:** با React DevTools Profiler روی `/feed` تابع `refreshProfile()` را صدا بزنید.

- [x] **PERF-11 [Medium]** `[W3B/W4-FIXED]` — لیست فید بدون مجازی‌سازی با تایمر `setInterval` و `IntersectionObserver` مجزا به ازای هر کارت
  - **Repo(s):** `vista-web`
  - **File:** [PostCard.tsx](file:///E:/vista-web/src/components/ui/PostCard.tsx#L64-L73), [feed/page.tsx](file:///E:/vista-web/src/app/feed/page.tsx#L42-L113)
  - **Symbol:** `PostHeaderTimeOrMusic`, `PostVisibilityTracker`, `FeedList`
  - **Root Cause:** N تایمر ۳.۸ ثانیه‌ای مستقل (حتی وقتی کارت خارج از دید یا تب پنهان است) و N آبزرور روی یک لیست کاملاً بدون virtualization.
  - **User-Visible Impact:** مصرف CPU/باتری بالا و افت فریم در اسکرول‌های طولانی فید.
  - **Verification Steps:** ۵ صفحه پست دارای موزیک اسکرول کرده و renderهای هر ۳.۸ ثانیه را در Profiler ببینید.

- [x] **PERF-12 [Medium]** `[W3B/W4-FIXED]` — polling تهاجمی ۲ تا ۵ ثانیه‌ای در صفحات بازی بدون `document.hidden` یا `AbortController`
  - **Repo(s):** `vista-web`
  - **File:** [play/page.tsx](file:///E:/vista-web/src/app/game/play/%5BmatchId%5D/page.tsx#L48-L74), [match/page.tsx](file:///E:/vista-web/src/app/game/match/%5BmatchId%5D/page.tsx#L51-L81), [lobby/page.tsx](file:///E:/vista-web/src/app/game/lobby/page.tsx#L50-L75), [game/page.tsx](file:///E:/vista-web/src/app/game/page.tsx#L107-L111)
  - **Symbol:** `fetchMatch`, `fetchAll`, `fetchActiveMatches`
  - **Root Cause:** نبود توقف در پس‌زمینه، نبود `inFlightRef` و نبود cancel هنگام unmount.
  - **User-Visible Impact:** انباشت درخواست‌ها روی شبکه کند، مصرف باتری و تشدید فشار `PERF-06` روی Redis.
  - **Verification Steps:** در `/game/lobby` با شبکه Slow 3G تب را عوض کرده و ادامه polling هر ۵ ثانیه را ببینید.

- [x] **PERF-13 [Medium]** `[W3B/W4-FIXED]` — نبود `AbortController`، sequence guard و پاکسازی timer هنگام unmount در `SmartTextarea`
  - **Repo(s):** `vista-web`
  - **File:** [SmartTextarea.tsx](file:///E:/vista-web/src/components/ui/SmartTextarea.tsx#L58-L105)
  - **Symbol:** `SmartTextarea`, `fetchSuggestions`
  - **Root Cause:** پاسخ‌های خارج از ترتیب autocomplete بدون بررسی درخواست آخر مستقیماً `setSuggestions` می‌زنند و `debounceRef` پاک نمی‌شود.
  - **User-Visible Impact:** پرش پیشنهادهای منشن/هشتگ قدیمی روی تایپ سریع در شبکه ناپایدار.
  - **Verification Steps:** دو عبارت `@` سریع تایپ کنید که اولی دیرتر پاسخ دهد.

- [x] **PERF-14 [Medium]** `[W3B/W4-FIXED]` — نبود `AbortController` و محافظ پاسخ کهنه در جدول‌های Users و Audit پنل ادمین
  - **Repo(s):** `vista-manager`
  - **File:** [users/page.tsx](file:///E:/vista-manager/src/app/dashboard/users/page.tsx#L121-L147), [audit/page.tsx](file:///E:/vista-manager/src/app/dashboard/audit/page.tsx#L69-L94)
  - **Symbol:** `UsersPage.load`, `AuditPage.load`
  - **Root Cause:** با اینکه `adminFetchJson` از `signal` پشتیبانی می‌کند، این دو صفحه آن را ارسال نمی‌کنند.
  - **User-Visible Impact:** نمایش ردیف‌های صفحه یا فیلتر قبلی زیر هدر فیلتر جدید (خطر انجام عملیات دسته‌جمعی روی کاربر اشتباه).
  - **Verification Steps:** پاسخ صفحه ۰ را ۲ ثانیه به تأخیر بیندازید و سریع به صفحه ۱ بروید.

- [x] **PERF-15 [Medium]** `[W3B/W4-FIXED]` — polling هشت‌ثانیه‌ای بدون `document.hidden` و dependency اشتباه `config` در `/dashboard/games`
  - **Repo(s):** `vista-manager`
  - **File:** [games/page.tsx](file:///E:/vista-manager/src/app/dashboard/games/page.tsx#L261-L272)
  - **Symbol:** `GamesDashboard`
  - **Root Cause:** polling پس‌زمینه متوقف نمی‌شود و قرار دادن `config` در dependency باعث اجرای مجدد fetch تب فعال می‌شود.
  - **User-Visible Impact:** درخواست‌های اضافه روی تب‌های پنهان و تداخل درخواست‌ها.
  - **Verification Steps:** تب `/dashboard/games` را در پس‌زمینه رها کنید و درخواست هر ۸ ثانیه را ببینید.

- [x] **PERF-16 [High]** `[W3B/W4-FIXED]` — جمع‌آوری غیرمشروط `VistaAudioPlayer.position` با فرکانس ۲۰ هرتز در همه حباب‌های صوتی غیرفعال
  - **Repo(s):** `vista_native`
  - **File:** [VistaAudioPlayer.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/audio/VistaAudioPlayer.kt#L80-L94), [VoicePlayerBubble.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/components/VoicePlayerBubble.kt#L152-L155), [MusicPlayerBubble.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/audio/MusicPlayerBubble.kt#L151-L152), [SharedPostCard.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/components/SharedPostCard.kt#L466-L467), [VistaPostMusicBubble.kt](file:///E:/vista_native/core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/component/VistaPostMusicBubble.kt#L104-L105)
  - **Symbol:** `VistaAudioPlayer.position`, `VoicePlayerBubble`, `MusicPlayerBubble`, `SharedPostMusicCard`, `VistaPostMusicBubble`
  - **Root Cause:** تمام حباب‌های صوتی و موزیک حتی در حالت `isActive == false` با `collectAsState()` (نه `collectAsStateWithLifecycle`) به جریان ۵۰ میلی‌ثانیه‌ای وصل می‌شوند.
  - **User-Visible Impact:** با پخش یک ویس یا موزیک، تمام حباب‌های غیرفعال صفحه ۲۰ بار در ثانیه recompose می‌شوند (افت فریم و مصرف شدید باتری).
  - **Verification Steps:** در Layout Inspector با نمایش تعداد recomposition، یک ویس را در چت دارای ۸+ حباب صوتی پخش کنید.

- [x] **PERF-17 [High]** `[W3B/W4-FIXED]` — رشد بی‌سقف و بدون پاکسازی کش‌ها و mutexهای `OfflineFirstChatRepository`
  - **Repo(s):** `vista_native`
  - **File:** [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L160-L169), [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L3800-L5027)
  - **Symbol:** `messageFetchMutexes`, `reactionMutexes`, `duelPreviewCache`, `blockStatusCache`
  - **Root Cause:** `reactionMutexes` و `messageFetchMutexes` هرگز پاک نمی‌شوند؛ `duelPreviewCache` هیچ TTL/سقف یا پاکسازی خروج ندارد؛ `blockStatusCache` در طول نشست سقف ندارد.
  - **User-Visible Impact:** رشد مستمر heap در نشست‌های طولانی و ماندن `duelPreviewCache` بین تغییر حساب‌ها.
  - **Verification Steps:** صدها پیام/دوئل را باز کرده و با heap dump باقی ماندن این mapها را پس از logout تأیید کنید.

- [x] **PERF-18 [Medium]** `[W3B/W4-FIXED]` — فراخوانی `chunked(3)` بدون `remember` و نبود `key` در لیست‌های Explore و media picker
  - **Repo(s):** `vista_native`
  - **File:** [SearchScreens.kt](file:///E:/vista_native/feature/search/src/main/java/ir/coffevista/vista_native/features/search/ui/SearchScreens.kt#L768-L770), [ChatMediaPickerPanel.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/components/ChatMediaPickerPanel.kt#L545-L943), [ChatAttachmentReviewSheet.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/presentation/components/ChatAttachmentReviewSheet.kt#L1873-L1873)
  - **Symbol:** `ExploreGrid`, `ChatMediaPickerPanel`
  - **Root Cause:** تخصیص مجدد لیست‌های سطری در هر recomposition و استفاده از index صرف به‌جای کلید پایدار.
  - **User-Visible Impact:** اختلال در بازاستفاده slotهای Compose، انیمیشن‌ها و پایداری اسکرول هنگام pagination.
  - **Verification Steps:** در Layout Inspector صفحه Search/Explore را حین pagination بررسی کنید.

---

## 12. مشاهده‌پذیری (Observability)، لاگ‌گذاری و شکاف‌های پوشش تست (`OBS`)

- [x] **OBS-01 [High]** — قطع کامل انتشار `X-Request-ID` در `vista-web`، `vista-manager` و `vista_native`
  - **Repo(s):** `vista-backend`, `vista-web`, `vista-manager`, `vista_native`
  - **File:** [vista-web proxy route.ts](file:///E:/vista-web/src/app/api/backend/%5B...path%5D/route.ts#L132-L271), [adminSessionProxy.ts](file:///E:/vista-manager/src/lib/server/adminSessionProxy.ts#L76-L156), [ai-hub route.ts](file:///E:/vista-manager/src/app/api/ai-hub/%5B...path%5D/route.ts#L127-L134), [InternalAuthorizationInterceptor.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/InternalAuthorizationInterceptor.kt#L32-L119)
  - **Symbol:** `copyRequestHeaders`, `buildAdminBackendHeaders`, `proxyVistaAi`, `InternalAuthorizationInterceptor.intercept`
  - **Root Cause:** هیچ‌یک از proxyها/routeهای مستقیم (`payment/create`, `payment/verify`, `messages/send`) یا interceptor اندروید هدر `X-Request-ID` را تولید یا فوروارد نمی‌کنند و `ai-hub` همواره UUID جدید می‌سازد.
  - **User-Visible Impact:** غیرممکن بودن ردیابی end-to-end رخدادها بین کلاینت → BFF → Go backend → AI hub.
  - **Verification Steps:** درخواست با `X-Request-ID: test-123` از طریق `/api/backend/...` بفرستید و لاگ بک‌اند را بررسی کنید.

- [x] **OBS-02 [High]** — بی‌استفاده بودن `appctx.RequestID` در کل کد پایین‌دستی `vista-backend`
  - **Repo(s):** `vista-backend`
  - **File:** [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L585-L609), [context.go](file:///E:/vista-backend/internal/appctx/context.go#L14-L41), [admin/repository.go](file:///E:/vista-backend/internal/admin/repository.go#L3324-L3329), [socialai/service.go](file:///E:/vista-backend/internal/socialai/service.go#L345-L351)
  - **Symbol:** `requestIDMiddleware`, `appctx.RequestID`, `Repository.WriteAudit`
  - **Root Cause:** در کل کد Go فقط ۳ خط (همگی در `router.go`) به `RequestID` ارجاع می‌دهند؛ لاگ‌های سرویس‌ها، `admin_audit_log`، workerهای FCM، `socialai` و JSON خطاها فاقد `request_id` هستند.
  - **User-Visible Impact:** حتی با داشتن `X-Request-ID` از کاربر نمی‌توان آن را به لاگ داخلی یا audit DB متصل کرد.
  - **Verification Steps:** `Select-String -Pattern 'appctx\.RequestID|X-Request-ID'` در فایل‌های Go غیر از `vendor`.

- [x] **OBS-03 [High]** — نشت خام `err.Error()` در **۹۷ نقطه** پاسخ HTTP 500 در `internal/admin`
  - **Repo(s):** `vista-backend`
  - **File:** [admin/handlers.go](file:///E:/vista-backend/internal/admin/handlers.go#L2870-L2872), [ecosystem_controls.go](file:///E:/vista-backend/internal/admin/ecosystem_controls.go#L64-L237), [game_admin.go](file:///E:/vista-backend/internal/admin/game_admin.go#L32-L215), [content_studio.go](file:///E:/vista-backend/internal/admin/content_studio.go#L90-L162), [approvals.go](file:///E:/vista-backend/internal/admin/approvals.go#L291-L543)
  - **Symbol:** `writeError`
  - **Root Cause:** نبود sanitizer مرکزی خطا در `internal/admin` (برخلاف `writeAuthError` در `auth_handlers.go:602-611`).
  - **User-Visible Impact:** افشای نام جدول/constraintهای Postgres، آدرس‌های داخلی و جزئیات کوئری در پاسخ API ادمین بدون لاگ ساختاریافته سمت سرور.
  - **Verification Steps:** جستجوی regex برای `writeError(..., 500|StatusInternalServerError, ...err.Error())` در `internal/admin`.

- [x] **OBS-04 [High]** — ثبت شماره موبایل خام کاربران و ادمین‌ها در لاگ‌های `auth/service.go`
  - **Repo(s):** `vista-backend`
  - **File:** [auth/service.go](file:///E:/vista-backend/internal/auth/service.go#L1818-L1987) (خطوط 1818، 1858، 1871، 1917، 1973، 1987)
  - **Symbol:** `sendOTPServiceMessage`, `deliverPhoneOTPViaSMS`, `issueAdminPhoneOTP`, `issuePhoneOTP`
  - **Root Cause:** فراخوانی مستقیم `log.Printf("... for %s: %v", phone, err)` بدون تابع ماسک کردن PII.
  - **User-Visible Impact:** نشت شماره تلفن کاربران و ادمین‌ها در stdout و سیستم‌های تجمیع لاگ هنگام خطای OTP/SMS.
  - **Verification Steps:** خطوط 1815 تا 1990 فایل `internal/auth/service.go` را بخوانید.

- [x] **OBS-05 [High]** — لاگ کردن بدنه خام پاسخ‌های Bazaar/Myket/SocialAI با `fmt.Printf`/`log.Printf` و دور زدن `slog`
  - **Repo(s):** `vista-backend`
  - **File:** [payment/service.go](file:///E:/vista-backend/internal/payment/service.go#L110-L497), [socialai/service.go](file:///E:/vista-backend/internal/socialai/service.go#L354-L373)
  - **Symbol:** `getBazaarAccessToken`, `bazaarGet`, `socialai` HTTP client
  - **Root Cause:** استفاده گسترده از `fmt.Printf`/`log.Printf` بدون redaction که هم `slog.NewJSONHandler` و هم `system.GlobalLogBuffer` را دور می‌زند (`payment`: 10 vs 3؛ `auth`: 21 vs 0؛ `fcm`: 15 vs 0؛ `intelligence`: 13 vs 0؛ `socialai`: 5 vs 0).
  - **User-Visible Impact:** احتمال نشت توکن/رسید در stdout و دیده نشدن رویدادهای مهم auth/payment/FCM در لاگ JSON و diagnostic ring buffer.
  - **Verification Steps:** خطوط `payment/service.go:360-370, 490-505` و `socialai/service.go:350-380` را بررسی کنید.

- [x] **OBS-06 [Medium]** — نبود redaction در `RingBufferLogHandler` و لاگ مسیر فایل کلید FCM در startup
  - **Repo(s):** `vista-backend`
  - **File:** [logger.go](file:///E:/vista-backend/internal/system/logger.go#L45-L68), [diagnostics.go](file:///E:/vista-backend/internal/system/diagnostics.go#L714-L715), [main.go](file:///E:/vista-backend/cmd/api/main.go#L135-L135)
  - **Symbol:** `RingBufferLogHandler.Handle`, `GlobalLogBuffer`
  - **Root Cause:** کپی بدون فیلتر همه attributeها در بافر ۲۰۰تایی که در endpoint diagnostics نمایش داده می‌شود.
  - **User-Visible Impact:** هر attribute حساس آتی یا فعلی مستقیم در پنل diagnostics نمایان می‌شود؛ مسیر داخلی کلید Firebase هم در لاگ ثبت می‌شود.
  - **Verification Steps:** `logger.go:45-70` و `main.go:130-137` را بررسی کنید.

- [x] **OBS-07 [High]** — دور ریختن بی‌صدای خطاها در `WriteAudit`، `cluster_ban`، `InsertContractEvent` و `RecordTLSPinReport`
  - **Repo(s):** `vista-backend`
  - **File:** [admin/repository.go](file:///E:/vista-backend/internal/admin/repository.go#L3324-L3329), [ban_evasion.go](file:///E:/vista-backend/internal/admin/ban_evasion.go#L396-L402), [contracts.go](file:///E:/vista-backend/internal/chat/contracts.go#L1096-L1595), [system/handler.go](file:///E:/vista-backend/internal/system/handler.go#L92-L92)
  - **Symbol:** `Repository.WriteAudit`, cluster-ban handler, `InsertContractEvent`, `HandleTLSReport`
  - **Root Cause:** استفاده از `_, _ =` روی عملیات امنیتی، audit و telemetry بدون لاگ یا بازگرداندن خطا.
  - **User-Visible Impact:** گم شدن ردپای audit، نمایش موفقیت کاذب بن گروهی حتی در صورت شکست اجرا، و از دست رفتن گزارش‌های خطای TLS pinning.
  - **Verification Steps:** هر چهار محدوده خط را بررسی کنید.

- [x] **OBS-08 [High]** — نبود middleware بازیابی از panic (`recover()`) در `router.go` و متریک‌های بسیار محدود `/metricsz`
  - **Repo(s):** `vista-backend`
  - **File:** [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L146-L355)
  - **Symbol:** `RoutesWithModules`, `handleMetrics`
  - **Root Cause:** هیچ `recover()` در لایه HTTP نیست و `/metricsz` فقط ۶ شاخص حافظه/goroutine دارد (بدون نرخ خطا، latency، عمق صف FCM، خطای Redis/DB یا OpenTelemetry/Prometheus).
  - **User-Visible Impact:** هر panic در handler بدون `request_id` و لاگ ساختاریافته اتصال را قطع می‌کند و هشداردهی روی افت کیفیت تولید غیرممکن است.
  - **Verification Steps:** جستجوی `recover` در `internal/httpapi/router.go` و بررسی lines 320-355.

- [x] **OBS-09 [High]** `[W3B/W4-FIXED]` — گزارش‌دهنده کرش محلی و بی‌مصرف `VistaCrashReporter` و redaction ناقص لاگ اندروید
  - **Repo(s):** `vista_native`
  - **File:** [VistaCrashReporter.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/crash/VistaCrashReporter.kt#L13-L102), [VistaApplication.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/VistaApplication.kt#L175-L175), [SecureLogger.kt](file:///E:/vista_native/core/common/src/main/kotlin/ir/coffevista/vista_native/core/common/SecureLogger.kt#L43-L57), [FoundationModule.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/core/di/FoundationModule.kt#L143-L144)
  - **Symbol:** `VistaCrashReporter`, `RedactingLogger`
  - **Root Cause:** فایل `crash_reports.log` هیچ‌گاه خوانده یا آپلود نمی‌شود (`recordNonFatal` صفر caller دارد، Crashlytics/Sentry وجود ندارد)؛ الگوی redaction شامل ایمیل، OTP، کوکی، کلید E2EE و session token نیست و `RedactingLogger` فقط در یک فایل استفاده شده است.
  - **User-Visible Impact:** کرش‌ها و خطاهای تولید اندروید کاملاً برای تیم نامرئی هستند.
  - **Verification Steps:** جستجوی `VistaCrashReporter`، `recordNonFatal` و `Crashlytics` در `E:\vista_native`.

- [x] **OBS-10 [Medium]** `[W3B/W4-FIXED]` — لاگ مستقیم URLهای احتمالاً امضاشده در `Log.w/e` و بلعیدن خاموش خطای refresh/E2EE در `vista_native`
  - **Repo(s):** `vista_native`
  - **File:** [VistaFeedVideoPlayer.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/ui/components/VistaFeedVideoPlayer.kt#L203-L203), [MusicPickerBottomSheet.kt](file:///E:/vista_native/feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/MusicPickerBottomSheet.kt#L206-L232), [InternalAuthenticator.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/InternalAuthenticator.kt#L42-L42), [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L115-L1123)
  - **Symbol:** `VistaFeedVideoPlayer`, `InternalAuthenticator.authenticate`, `ChatE2EEService.decryptLegacyV1`
  - **Root Cause:** دور زدن `SecureLogger` و بلعیدن خطاهای حیاتی بدون هیچ لاگ یا telemetry.
  - **User-Visible Impact:** نشت query tokenهای امضاشده در logcat و مخفی ماندن علت واقعی شکست refresh یا رمزگشایی.
  - **Verification Steps:** خطوط ارجاع‌شده را بررسی کنید.

- [x] **OBS-11 [Medium]** `[W3B/W4-FIXED]` — راه‌اندازی نشدن Sentry در `vista-web`/`vista-manager` و `.catch(() => {})` روی backup/optimizer
  - **Repo(s):** `vista-web`, `vista-manager`
  - **File:** [env.ts](file:///E:/vista-web/src/lib/env.ts#L28-L28), [messages/send/route.ts](file:///E:/vista-web/src/app/api/messages/send/route.ts#L63-L63), [payment/callback/page.tsx](file:///E:/vista-web/src/app/payment/callback/page.tsx#L31-L110), [backupControl.ts](file:///E:/vista-manager/src/lib/server/backup/backupControl.ts#L1183-L1710), [serverOptimizer.ts](file:///E:/vista-manager/src/lib/server/optimizer/serverOptimizer.ts#L47-L70)
  - **Symbol:** `NEXT_PUBLIC_SENTRY_DSN`, `PaymentCallbackPage`, `backupControl`, `serverOptimizer`
  - **Root Cause:** `NEXT_PUBLIC_SENTRY_DSN` فقط تعریف شده و هرگز init نشده؛ ۴ `console.log` دیباگ در callback پرداخت باقی مانده؛ ۶۱/۴۴ `console.*` خام و `.catch(() => {})` روی پاکسازی کانتینر/فایل بکاپ و audit.
  - **User-Visible Impact:** دید صفر روی خطاهای کلاینت/BFF، نشت کانتینرهای drill و از بین رفتن خاموش schedule/audit.
  - **Verification Steps:** جستجوی `sentry` در `vista-web/src` و `\.catch\(\(\) => \{\}\)` در `vista-manager/src/lib/server`.

- [x] **OBS-12 [Medium]** `[W3B/W4-FIXED]` — برگرداندن مستقیم `err.message` در HTTP 500 و لاگ نکردن در `/api/admin/backup/approvals`
  - **Repo(s):** `vista-manager`
  - **File:** [backup/approvals/route.ts](file:///E:/vista-manager/src/app/api/admin/backup/approvals/route.ts#L46-L52)
  - **Symbol:** `POST` (`/api/admin/backup/approvals`)
  - **Root Cause:** پیام خطاهای پیش‌بینی‌نشده بدون ثبت در لاگ سرور مستقیماً در پاسخ 500 بازگردانده می‌شوند.
  - **User-Visible Impact:** نشت بالقوه مسیر فایل/خطاهای داخلی بدون ردپای لاگ سرور.
  - **Verification Steps:** خطوط 40 تا 53 فایل را بررسی کنید.

- [x] **OBS-13 [Critical]** `[W3B/W4-FIXED]` — شکاف بحرانی پوشش تست در `vista-backend` (صفر تست روی دقیق‌ترین نقاط شکست Phase 1)
  - **Repo(s):** `vista-backend`
  - **File:** [auth/repository.go](file:///E:/vista-backend/internal/auth/repository.go#L233-L233), [auth_handlers.go](file:///E:/vista-backend/internal/httpapi/auth_handlers.go#L449-L449), `internal/notifications/*`, `internal/ratelimit/*`, `internal/serviceshub/*`, `internal/music/*`, `internal/admin/{approvals,ban_evasion,content_studio,ecosystem_controls,game_admin}.go`
  - **Symbol:** `CreateUser`, `handleResetPasswordSMS`, `notifications.Handler.handleNotifications`, `WriteAudit`
  - **Root Cause:** از ۶۸ فایل تست Go، دقیقاً **۰** تست برای `CreateUser`، `ResetPasswordSMS`، `handleResetPasswordSMS` و کل پکیج `internal/notifications` (و `serviceshub`/`music`/`ratelimit`/`infra`/`cmd/api`) وجود دارد.
  - **User-Visible Impact:** باگ‌های SQL scan، authz و ban framing بدون هیچ سدی به تولید می‌رسند.
  - **Verification Steps:** `Select-String 'CreateUser|ResetPasswordSMS|handleResetPasswordSMS'` در `E:\vista-backend\**\*_test.go` (صفر نتیجه).

- [x] **OBS-14 [High]** `[W3B/W4-FIXED]` — ۱۰ تست `it.todo` و نبود تست route برای proxy/payment/2FA در `vista-web`
  - **Repo(s):** `vista-web`
  - **File:** [security-tests.test.ts](file:///E:/vista-web/tests/security/security-tests.test.ts#L26-L38), [messaging-flow.test.ts](file:///E:/vista-web/tests/integration/messaging-flow.test.ts#L7-L9)
  - **Symbol:** `Security Tests`, `Messaging Flow Integration Tests`
  - **Root Cause:** تمام تست‌های auth/CSRF/rate-limit و پیام‌رسانی فقط `it.todo` هستند و صفر تست برای `/api/backend/[...path]`، `/api/payment/*`، `/payment/callback`، `remove2FA` و `X-Request-ID` وجود دارد.
  - **User-Visible Impact:** رگرسیون در خرید Zibal، ورود QR و قراردادهای DTO بدون هشدار وارد تولید می‌شود.
  - **Verification Steps:** فایل‌های تست یادشده را بررسی کنید.

- [x] **OBS-15 [High]** `[W3B/W4-FIXED]` — صفر تست روی DR backup، `hasKillSwitchDisable`، `localAudit` و refresh هم‌زمان در `vista-manager`
  - **Repo(s):** `vista-manager`
  - **File:** `src/lib/server/backup/{restoreApprovals,backupControl}.ts`, `src/lib/server/localAudit.ts`, `src/lib/server/adminSessionProxy.ts`
  - **Symbol:** `restoreApprovals`, `hasKillSwitchDisable`, `backupControl`, `refreshAdminSessionSingleFlight`
  - **Root Cause:** با وجود ۶۱ تست خوب روی `adminAuth`/`safetyPolicy`، هیچ تستی برای ۴ حوزه پرخطر DR و kill-switch وجود ندارد.
  - **User-Visible Impact:** باگ‌های concurrency، کلید ثابت و ناهماهنگی کلیدهای 4-eyes بدون مانع وارد تولید می‌شوند.
  - **Verification Steps:** جستجوی `restoreApproval|hasKillSwitchDisable|killSwitch|X-Request-ID|localAudit` در `E:\vista-manager\src\**\*.test.*`.

- [x] **OBS-16 [High]** `[W3B/W4-FIXED]` — صفر تست روی `InternalAuthenticator`، `decryptLegacyV1`، خرابی Keystore و `VistaCrashReporter` در `vista_native`
  - **Repo(s):** `vista_native`
  - **File:** `core/network/src/test/`, [ChatE2EEServiceSecurityTest.kt](file:///E:/vista_native/feature/chat/src/test/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEServiceSecurityTest.kt#L1-L249), [DatabaseFieldCipherTest.kt](file:///E:/vista_native/core/database/src/test/kotlin/ir/coffevista/vista_native/core/database/security/DatabaseFieldCipherTest.kt#L1-L43), [VistaCrashReporter.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/crash/VistaCrashReporter.kt)
  - **Symbol:** `InternalAuthenticator`, `ChatE2EEService.decryptLegacyV1`, `DatabaseFieldCipher`, `VistaCrashReporter`
  - **Root Cause:** ۱۵۹ فایل تست عمدتاً helperهای خالص را می‌سنجند و سناریوهای stateful بحرانی (۵ درخواست 401 هم‌زمان، مهاجرت کلید E2EE، خطای Keystore) بدون تست مانده‌اند.
  - **User-Visible Impact:** بن‌بست OkHttp، از دست رفتن کلیدهای E2EE و خرابی رمزگشایی legacy بدون کشف شدن به تولید می‌روند.
  - **Verification Steps:** جستجوی `InternalAuthenticator|InternalAuthorizationInterceptor|decryptLegacyV1|VistaCrashReporter` در `src/test/`.

---

## برنامه اجرایی پیشنهادی (Wave 1 → Wave 4)

برای کاهش ریسک و رفع سریع‌ترین خطرات واقعی (جلوگیری از از دست رفتن داده، ضرر مالی، شکست کامل جریان‌های اصلی و شکاف‌های امنیتی)، اجرای اصلاح‌ها در ۴ موج پیشنهاد می‌شود:

### Wave 1 — توقف خونریزی، امنیت حیاتی و جریان‌های کاملاً شکسته (P0 / Stop-the-Bleeding)
1. **داده و ثبت‌نام / چت (`vista-backend`):** `BE-01` (CreateUser 13 vs 12)، `BE-02` (sprint_rooms `pr.id`)، `BE-03` (contracts `lookupPartyProfiles`)، `DATA-01` (`StorageGC` حذف کاروسل/اسنپ‌شات!)، `DATA-02` (bootstrap دیتابیس خالی)، `DATA-03` (`ClaimSecretPeerDevice` بدون LWT)، `DATA-04` (admin profile `UPDATE profiles`)، `DATA-10` (nearby `NULL` scan).
2. **پرداخت، احراز هویت و App Links (`vista-backend` + `vista-web` + `vista_native`):** `SYNC-03` (یکسان‌سازی جدول قیمت پیش‌فرض ۶۰٪ ارزان‌تر!)، `WEB-01` + `WEB-03` (`url` vs `payment_url`)، `WEB-02` (`X-QR-Poll-Secret` در proxy)، `INFRA-01` (`docker-compose.yml` env_file/vars)، `INFRA-02` (`assetlinks.json`/`apple-app-site-association`).
3. **E2EE و کلیدها (`vista_native`):** `ANDR-01` (حذف کلید legacy)، `ANDR-02` (`IvParameterSpec` در `decryptLegacyV1`)، `ANDR-03` (ریست Keystore در `DatabaseFieldCipher`)، `ANDR-06` (plaintext sender key)، `ANDR-04` + `ANDR-05` (full wipe در BiometricLogin و terminal refresh).
4. **امنیت فوری (`vista-backend` + `vista-manager`):** `MGR-01` (`hasKillSwitchDisable` کلیدهای واقعی)، `MGR-03`/`04`/`05` (`restoreApprovals` secret + lock + preflight order)، `BE-04` (`handleResetPasswordSMS` IP strike)، `BE-05` (`POST /v1/notifications` authz)، `BE-06` (`VerifiedDeviceID` در Secret Chat)، `MGR-06` (`document_url` scheme check)، `INFRA-06` (ارتقای `jwt/v5` به `>= v5.2.2`).
5. **باگ‌های UI کاملاً خراب:** `UX-01` (`PersianDateInput` `±621`!)، `UX-02` (`NearbyPreferencesSheet` mojibake)، `UX-03` (`POST_NOT_FOUND` mojibake).

### Wave 2 — قراردادهای میان‌مخزنی، Sync زنده و هم‌زمانی (P1 / Ecosystem Parity)
1. **زنجیره CORS/Control Plane و Admin SSE:** `ARCH-01` (ترتیب `corsMiddleware`/`loggingMiddleware`)، `ARCH-03` + `MGR-02` (`/healthz` و `/api/v1/system/status`)، `SYNC-01` (انتشار `system:control_plane` روی `chat.Hub`)، `SYNC-12` (دوگانه‌سازی broadcast به `StreamManager`)، `PERF-07` (پاک کردن `SetWriteDeadline` در `admin/stream.go`).
2. **قراردادهای چت، پروفایل، بازی و اندروید:** `AND-01` (OkHttp self-deadlock)، `AND-02` (`profile_id`), `AND-03` (`remove2FA`), `AND-04`/`05` (مسیرهای `/location` — تصمیم با شما)، `WEB-04` (`make_admin`), `WEB-05` (`DELETE` unpin), `WEB-06` (`/v1/highlights`), `WEB-07` + `WEB-14` (block/report + `NON_UUID_SUBROUTES`), `WEB-08` (`/v1/me/verify`).
3. **همگام‌سازی لحظه‌ای چنددستگاهی:** `SYNC-05` (`EditMessage` payload)، `SYNC-06` (`sessionId` در `SessionTerminated` + `kicked`)، `SYNC-07` (pin/unpin broadcast)، `SYNC-08` (fallback سکه)، `SYNC-09` (`conversation_cleared`, `group_key_rotate`, `group_join_request`)، `SYNC-10` (group/profile events)، `SYNC-11` (`DeepLinkParser` query/paths)، `SYNC-13` (یکسان‌سازی `UserTierPolicy`).
4. **Concurrency و چرخه عمر داده:** `BE-07`..`BE-13`، `ANDR-09`..`ANDR-14`، `DATA-05`/`06`/`07`/`08`/`09`/`11`.

### Wave 3 — عملکرد، زیرساخت، UI/UX و مشاهده‌پذیری (P2 / Scale, Hardening & Polish)
1. **عملکرد:** `PERF-01` (رفع Cartesian JOIN فید!)، `PERF-02` (`Hub.mu` و `PSubscribe`)، `PERF-03`/`04` (indexهای گم‌شده)، `PERF-05` (n-gram worker pool و search)، `PERF-06` (`MGet` لابی بازی)، `PERF-09`/`10`/`11`/`12`/`13`/`14`/`15`/`16`/`17`/`18`.
2. **زیرساخت و CI:** `INFRA-03` (`deploy-ubuntu.sh -f docker-compose.prod.yml`)، `INFRA-04` (`closure-run4` در `gradle.properties`)، `INFRA-05` (بازنویسی/حذف `backup.sh`)، `INFRA-07` (فعال‌سازی TS/ESLint build gates)، `INFRA-08` (multi-stage Go Dockerfile + `HEALTHCHECK`)، `INFRA-09`..`INFRA-18`.
3. **UI/UX و بومی‌سازی:** `UX-04`..`UX-18` (LTR layout، `.reduce-motion`، فونت محلی `vista-manager`، پالت و توکن‌های شیشه، `letterSpacing: 0` در فارسی، `Asia/Tehran`، `viewport` zoom، dark mode بازی، ارقام و `<bdi>`، safe-area و ARIA).
4. **مشاهده‌پذیری و امنیت لاگ:** `OBS-01` (`X-Request-ID` end-to-end)، `OBS-02` (استفاده در Go)، `OBS-03` (پاکسازی ۹۷ نقطه `err.Error()`)، `OBS-04`/`05`/`06` (redaction شماره تلفن و پاسخ‌های خام)، `OBS-07` (Audit/ban error handling)، `OBS-08` (`recover()` middleware و metrics)، `OBS-09`/`10`/`11`/`12`.

### Wave 4 — تست‌های رگرسیون، هم‌سانی و پاکسازی نهایی (P3 / Test Guardrails & Low Cleanup)
1. **تست‌های ضد-رگرسیون (`OBS-13`..`OBS-16`):** نوشتن تست واقعی برای `CreateUser`، `sprint_rooms`، `contracts`، `POST /v1/notifications`، `handleResetPasswordSMS`، `hasKillSwitchDisable`، `restoreApprovals`، `Zibal` web checkout، `QR` proxy header، `InternalAuthenticator` (۵ درخواست 401 هم‌زمان)، `ChatE2EEService` (`decryptLegacyV1` + migration) و `DatabaseFieldCipher`.
2. **موارد Low و باقی‌مانده:** `ARCH-02`/`04`، `BE-14`، `MGR-07`..`MGR-17`، `AND-06`..`AND-10`، `ANDR-07`/`08`/`15`/`16`، `SYNC-14`..`16`، `DATA-12`..`18`، `WEB-09`..`13`.

---

## 13. گزارش بازبینی مستقل Goldfish روی Wave 1A (`23` مورد)

> **خلاصه وضعیت:** `20 CONFIRMED | 3 NEEDS_ADJUSTMENT | 0 FALSE_POSITIVE` — تمامی ۲۳ مورد به‌صورت خواندنی و با ۳ بازرس ایزوله مستقیم روی سورس‌کد راستی‌آزمایی شدند. هیچ سورس‌کدی تغییر نکرده است.

### جدول نتایج و مرز دقیق اصلاح امن

| ID | وضعیت | خطوط دقیق / اصلاح‌شده | ریسک پنهان در اصلاح | مرز دقیق اصلاح پیشنهادی |
| --- | --- | --- | --- | --- |
| `BE-01` | `CONFIRMED` | `auth/repository.go:234-264, 1008-1052` | تغییر `scanUser` به ۱۳ ستون هر ۵ caller دیگر را می‌شکند! (`registration_country` در `auth.Migrate` نیست) | فقط `registration_country` را از `RETURNING` در `CreateUser` حذف کنید (در `INSERT` بماند) |
| `BE-02` | `CONFIRMED` | `chat/sprint_rooms.go:330, 422` | `JOIN` داخلی پست‌های بدون profile را پنهان می‌کند | تغییر به `LEFT JOIN profiles pr ON pr.user_id = p.user_id` |
| `BE-03` | `CONFIRMED` | `chat/contracts.go:709-729` | جهت join مهم است؛ همچنین client-supplied `party_*_name` در `CreateContract` پس از رفع overwrite می‌شود | `FROM users u LEFT JOIN profiles p ON p.user_id = u.id WHERE u.id = ANY($1)` + لاگ کردن خطای query/scan/`rows.Err()` |
| `BE-04` | `CONFIRMED` | `httpapi/auth_handlers.go:476-484` | ریسک NAT/CGNAT مشترک (مطابق رفتار فعلی `handleVerifyOTP`) | آینه‌سازی `handleVerifyOTP`: strike روی `"ip:" + ExtractClientIP(r)` |
| `BE-05` | `CONFIRMED` | `notifications/handlers.go:52-62`, `service.go:106-141` | غلط املایی واقعی `"post_edited_by_admin"` به‌جای `"post_admin_edit"`؛ بررسی لاگ تولید برای کلاینت Flutter قدیمی توصیه می‌شود | حذف `http.MethodPost` از `handleNotifications` (پاسخ 405)، fail-close کردن `Service.Create` و اصلاح `"post_admin_edit"` |
| `BE-06` | `NEEDS_ADJUSTMENT` | `secret_device.go:109` (نه 105)، `handlers.go:154, 219-227, 254-257, 1174-1177, 1329-1332`، `conversations_v2.go:292, 389`، `service.go:486` | **مهم:** `streamWithTicketOrAuth` اصلاً `WithVerifiedDeviceID` نمی‌گذارد! تغییر ۴ خط اولیه SSE/WS تیکت‌دار را می‌شکند؛ JWT قدیمی بدون `did` در Secret Chat خطای 403 می‌گیرد | اصلاح هم‌زمان تمام نقاط فوق + بررسی `hub.SubscribeWithSession` با `deviceID=""` و ارسال `X-Device-ID` هنگام login وب |
| `BE-12` | `NEEDS_ADJUSTMENT` | `admin/routes.go:147, 165-185`, `admin/rbac.go:382-385` | هیچ کلید `mod_games_enabled`/`games.*` در بک‌اند و `vista-manager` وجود ندارد؛ revert بدون شرط نقش `admin` یا `premium` را خراب می‌کند | `UnassignRBACRole` داخل تراکنش + `uuid.Parse` + `WHERE user_id=$1 AND role='moderator'` با `CASE` برای `premium`/`normal`؛ تصمیم بین افزودن `mod_games_enabled`/`games.moderate` یا بازاستفاده از `mod_moderation_enabled` |
| `DATA-01` | `CONFIRMED` | `system/gc.go:187-215` | `pre_moderation_image_urls` nullable است (`COALESCE(..., '{}')`)؛ وابسته به اعمال migrationها (`DATA-02`) | افزودن `image_urls` و ۴ ستون `pre_moderation_*` با `COALESCE` برای آرایه‌ها |
| `DATA-02` | `CONFIRMED` | `cmd/api/main.go:75` → بعد از `142` | امن برای inline `Migrate()` و DB زنده (`schema_migrations`)؛ توجه: `recoverDirtyMigration` فقط نسخه‌های 22 و 23 را خودکار بازیابی می‌کند | انتقال `database.RunMigrations` دقیقاً به بعد از `postsRepository.Migrate(ctx)` |
| `DATA-03` | `CONFIRMED` | `chat/repository_extras.go:137-177` | `acquireDirectPairLock` وقتی `r.redis == nil` قفل نمی‌گیرد و `(nil, nil)` می‌دهد! | Redis NX lock **به‌همراه** fallback درون‌پروسه‌ای (`sync.Mutex`) + re-read و handling `gocql.ErrNotFound` |
| `DATA-04` | `CONFIRMED` | `admin/ecosystem_controls.go:827-880` | خطای `users.full_name` و همه ۴ `UPDATE profiles` هم بلعیده می‌شوند! خط 851 همه خطاها را 409 برمی‌گرداند | حذف خطوط 855 و 860 + validate UUID و بازگرداندن خطا روی تمام `UPDATE`های باقی‌مانده |
| `DATA-10` | `CONFIRMED` | `nearby/repository.go:224, 339-340` | ریسک صفر با `COALESCE` | `COALESCE(city_name, '')` و `COALESCE(province_name, '')` + migration اختیاری backfill و `SET NOT NULL` |
| `MGR-01` | `CONFIRMED` | `admin/approvals.go:261-278` (نه 253) | حفظ منطق `false -> false` لازم است تا تغییر کلید نامرتبط 4-eyes کاذب نسازد؛ همچنین `executeRunbook` کل 4-eyes را دور می‌زند | ۹ کلید `system.Feature*` واقعی + `if prev, had := before[k]; !had || prev` + تست واحد |
| `MGR-02` | `CONFIRMED` | `alertEngine.ts:286-329` | ساختار `payload.tls_pinning.expires_at` با Go هم‌خوان است، اما `pinning.mode === 'off'` چک نمی‌شود (هشدار کاذب) | تغییر URL به `/api/v1/system/status` + رد کردن `mode === 'off'` + حذف فیلدهای مرده `data`/`active_pins` |
| `MGR-03` | `CONFIRMED` | `restoreApprovals.ts:29-35`, `.env.production.example`, `approvals/route.ts:15,51`, `restore/route.ts:68` | `VISTA_MANAGER_SESSION_SECRET` در `.env.production.example` نیست؛ `GET /approvals` بدون `try/catch` است؛ رکوردهای قدیمی با کلید ثابت invalidate می‌شوند (TTL 24h) | fail-closed در production با `throw` + مستندسازی env + `try/catch` و نگاشت به 503 |
| `MGR-04` | `CONFIRMED` | `restoreApprovals.ts:68-73, 187-219` | `readStore` روی هر خطایی (حتی JSON خراب) `[]` برمی‌گرداند و تاریخچه را می‌سوزاند! `slice(0,100)` ممکن است رکورد فعال را بیندازد | mutex `withStoreLock` + فایل tmp یکتا با cleanup در خطا + بازگرداندن `[]` فقط روی `ENOENT` |
| `MGR-05` | `CONFIRMED` | `backup/restore/route.ts:48-51`, `backupControl.ts:1059-1089` | انتقال ساده بعد از `startRestoreJob` race condition می‌سازد؛ `startRestoreJob` هم race داخلی روی `running` دارد | الگوی دو‌فازی `reserve -> start -> finalize/release` درون قفل + گارد هم‌زمان در `startRestoreJob` |
| `MGR-06` | `CONFIRMED` | `profile/service.go:1112-1117`, `verification/page.tsx:419`, `moderation/page.tsx:782` | `isSafeUrl('')` مقدار `true` می‌دهد؛ باید `http:` را در غیر-production مجاز گذاشت (کلاینت‌ها همیشه URL کامل `http(s)://` می‌فرستند) | بررسی `url.Parse` (`https` در prod / `http|https` در dev + host) و گارد `url && isSafeUrl(url, false)` در UI |
| `ARCH-03` | `CONFIRMED` | `alertEngine.ts:248, 260, 277, 279` | `/healthz` و `/readyz` در prod بدون بررسی DB/Redis پاسخ 200 می‌دهند (فقط liveness)؛ `/health` مربوط به `vista-ai` دست نخورد | تغییر `/health` به `/healthz` در ۴ خط یادشده `alertEngine.ts` |
| `INFRA-01` | `NEEDS_ADJUSTMENT` | `vista-backend/docker-compose.yml` (`api.environment`) | تعداد واقعی **۳۶ متغیر یکتا** (۱۳ تا در `config.go` + ۲۴ تا در `os.Getenv` با ۱ هم‌پوشانی)؛ `env_file: .env` ساده روی CI/compose v1 می‌شکند و سکرت‌های هاست را نشت می‌دهد | فوروارد صریح متغیرهای لازم داخل `api.environment` (و نگه‌داشتن `DEV_ALLOW_OPEN_SSO`/`PAYMENT_ALLOW_TEST_TOKENS` در خارج یا `false`) |
| `INFRA-06` | `CONFIRMED` | `go.mod:14`, `go.sum:109-110`, `vendor/modules.txt:196-198` | **مهم:** `Dockerfile` از `GOFLAGS="-mod=vendor"` استفاده می‌کند؛ بدون `vendor/` بیلد Docker فوراً می‌شکند | ارتقا به `>= v5.2.2` + `go mod tidy && go mod vendor` + تأیید `go build -mod=vendor ./cmd/api` |
| `UX-03` | `CONFIRMED` | `internal/posts/service.go:567, 771, 796, 840` | هیچ mojibake دیگری در `internal/posts/*.go` یافت نشد؛ بدون ریسک جانبی | جایگزینی هر ۴ رشته با معادل صحیح UTF-8 فارسی |
| `SYNC-03` | `CONFIRMED` | `payment/repository.go:100-137`, `payment/pricing.go:114-125` | اگر `pricing_config` در تولید خالی باشد، تغییر پیش‌فرض مبلغ Zibal را ~۲.۵ تا ۳ برابر بالا می‌برد | یکپارچه‌سازی `defaultPricing` و `planForProduct` **پس از تأیید قیمت نهایی توسط شما** |

### بررسی قطعی فراخوان‌های `POST /v1/notifications` (`BE-05`)

- **`vista_native`:** **خیر** — `NotificationApi.kt` فقط `GET`، `POST .../read-all`، `POST .../{id}/read` و `DELETE` دارد. هیچ فراخوانی به `POST /v1/notifications` در کل `app/core/data/feature` وجود ندارد.
- **`vista-web`:** **خیر** — `src/lib/socialApi.ts:221-238` فقط `GET`، `read-all` و `read` دارد.
- **`vista-manager`:** **خیر** — فقط `/api/v1/admin/notifications/*` و `/api/v1/admin/users/{id}/notifications` را صدا می‌زند.
- **`vista-backend`:** **خیر** — کدهای داخلی Go مستقیماً `CreateInternal*` را صدا می‌زنند.
- **نتیجه:** حذف `POST /v1/notifications` (پاسخ 405) برای همه ۴ مخزن فعلی بدون ریسک است (فقط بررسی لاگ دسترسی تولید برای اطمینان از نبود کلاینت قدیمی Flutter توصیه می‌شود).

### باگ‌های High/Medium جدید کشف‌شده حین بازبینی Wave 1A

- [x] **NEW-01 [High]** — `E:\vista-backend\internal\admin\approvals.go:441-525`: **TOCTOU اجرای دوباره تأیید 4-eyes** در `HandleApprovalByID` (نبود `UPDATE ... SET status = 'executing' WHERE id = $1 AND status = 'pending'` اتمی).
- [x] **NEW-02 [High]** — `E:\vista-backend\internal\admin\handlers.go:1875-1917`: **دور زدن 4-eyes توسط `executeRunbook`** (تغییر مستقیم `maintenance_mode` و غیرفعال کردن kill-switchها بدون بررسی `IsFourEyesEnforced`).
- [x] **NEW-03 [High]** — `E:\vista-backend\internal\chat\contracts.go:1255,1285,1314,1410,1457,1488,1522,1560`: نبود شرط `AND status = ...` در تمام transitionهای `UPDATE chat_contracts` (احتمال double-sign/reject پس از seal) و پذیرش `req.ID` از کلاینت + بلعیدن `expires_at` نامعتبر در `CreateContract`. *(اصلاح پس از diff review: پذیرش UUID معتبر کلاینت با محافظ `23505 -> 409 CONTRACT_ID_EXISTS` برای حفظ سازگاری امضای `PartyASignature` در کلاینت‌های Web و Android.)*
- [x] **NEW-04 [High]** — `E:\vista-backend\internal\admin\game_admin.go:44-333`: نبود هیچ `h.service.audit(...)` روی cancel/refund، force_finish/payout، تغییر config، ban/unban بازیکن و تغییر سکه.
- [x] **NEW-05 [High]** — `E:\vista-backend\internal\admin\ecosystem_controls.go:851,859,863,866,869,872`: بلعیده شدن خطای DB در ۵ `UPDATE` از ۶ مورد در `HandleAdminUpdateUserProfile` و بازگرداندن `{"updated": true}`.
- [ ] **NEW-06 [Medium]** — `E:\vista-backend\internal\storage\service.go:93-95` + `internal\admin\repository.go:4013`: آپلود اسناد KYC با `ObjectCannedACLPrivate` در حالی که پنل ادمین URL خام بدون امضا دریافت می‌کند (یا 403 می‌دهد یا باکت ACL را نادیده می‌گیرد و اسناد عمومی‌اند!).
- [x] **NEW-07 [Medium]** — `E:\vista-backend\internal\httpapi\auth_handlers.go:123-125`: fallback به `appctx.DeviceID` در `handleLogout` (برای توکن بدون `did`، هدر جعلی `X-Device-ID` می‌تواند `MarkLoggedOut` دستگاه دیگری را صدا بزند).
- [x] **NEW-08 [Medium]** — `E:\vista-backend\internal\chat\sprint_rooms.go:582, 750, 754, 809, 900`: نبود nil guard روی `repo`/`scylla` و اضافه نکردن کاربر به گروه در `CreateOrJoinPostSprintRoom` هنگام وجود اتاق فعال.
- [x] **NEW-09 [Medium]** — `E:\vista-backend\internal\payment\pricing.go:35-37`: `GetAllPricing` خطای DB را می‌بلعد و بی‌صدا `defaultPricing()` برمی‌گرداند.
- [x] **NEW-10 [Medium]** — `E:\vista-manager\src\lib\server\backup\restoreApprovals.ts:37-48, 75-77`: `signRecord` فیلدهای `reason`/`reviewNote`/`executedAt`/`*Email` را امضا نمی‌کند و `isRestoreFourEyesEnforced` با `VISTA_RESTORE_FOUR_EYES=auto` در `.env.production.example` هم‌خوان نیست.
- [x] **NEW-11 [Medium]** — `E:\vista-backend\internal\system\gc.go:339-358`: اسکن کامل بدون صفحه‌بندی روی `messages_by_id` و `conversation_metadata` در ScyllaDB (و بررسی نشدن `messages_by_conversation_v2`).
- [x] **NEW-12 [Medium] `[W2A-REVIEW: CONFIRMED (stream RBAC)]`** — `E:\vista-backend\internal\admin\rbac.go:349-385` + `routes.go:246`: نبود تراکنش و بلعیده شدن خطا در `AssignRBACRole`؛ نبود `uuid.Parse` در `UnassignRBACRole`؛ *(per-event RBAC filter در `admin/stream.go` نیز در Wave 2A اجرا شد.)*

---

## 14. خط مبنای Git، Sibling-Pattern Sweep و ۴ بررسی پیش از اجرا (Pre-Exec)

### خط مبنای Git هر ۴ مخزن (فایل‌های uncommitted پیشین)

| مخزن | شاخه | Commit (`HEAD`) | `git status --short` |
| --- | --- | --- | --- |
| `E:\vista-backend` | `main` | `7d394af` | `(clean)` |
| `E:\vista-web` | `main` | `fe1eb0d` | `(clean)` |
| `E:\vista-manager` | `main` | `5f8080f` | `(clean)` |
| `E:\vista_native` | `main` | `95e1d506` | `?? egm_lite_checklist.md` |

### خلاصه نتایج Sibling-Pattern Sweep (فراگیر روی تمام ۴ مخزن)

| الگوی بررسی‌شده | دامنه / حجم اسکن | وضعیت | موارد جدید |
| --- | --- | --- | --- |
| SQL `SELECT`/`RETURNING` vs `row.Scan` arity | `373` کوئری استاتیک PG + `8` داینامیک در `vista-backend/internal/**` | پاک (`373/373` و `8/8`) | **0** |
| ارجاع SQL به `profiles.{id,username,full_name}` | تمام `.go` و `.sql` در `vista-backend` | پاک (غیر از `BE-02`, `BE-03`, `DATA-04`) | **0** |
| اسکن ستون nullable به primitive غیر-pointer در Go | `226` ستون nullable در ۱۳ پکیج `vista-backend` | **۶ مورد جدید** (`NEW-13..18`) | **6** |
| الگوهای ScyllaDB LWT (`IF `, `CAS`, `MapScanCAS`, `ScanCAS`) | کل فایل‌های `.go` غیر از `vendor` | فقط `DATA-03` وجود دارد | **0** |
| مسیرهای GC/delete/purge بدون `pre_moderation_*`/`covers/`/`notes/`/`releases/`/`verification/` | `system/gc*`, `posts/`, `stories/`, `auth/*`, `admin/`, `app_versions.go` | **۲ مورد جدید** (`NEW-19..20`)؛ موارد `inactive_account.go`/`gc.go` قبلاً در `DATA-06`/`DATA-07` ثبت شده‌اند | **2** |
| اعتماد به هدرهای خام `X-Device-ID` / `X-Real-IP` / `X-Forwarded-For` | تمام ۴ مخزن | **۴ مورد جدید** (`NEW-21..24`) + نکته `vista-web` (`NEW-32`) | **4** |
| کلیدهای hardcoded fallback فعال در production | تمام ۴ مخزن | پاک (تنها مورد `MGR-03` `restoreApprovals.ts:29-35` است) | **0** |
| UTF-8 mojibake (`Ù¾`, `Ø§`, `Ø³`, `ÛŒ`, `Ø`, `Ã`, `â€`) | `1,628` فایل اصلی + `63` فایل کانفیگ/مستند در ۴ مخزن | فقط `UX-02` و `UX-03` قبلاً ثبت‌شده | **0** |
| Unsanitized dynamic `href=`/`src=`/`window.open`/`dangerouslySetInnerHTML` | `467` فایل در `vista-web\src` و `vista-manager\src` | **۷ مورد جدید** (`NEW-25..31`) | **7** |
| نکات پیش از اجرا (`BE-06` client & `MGR-06` storage scheme) | `vista-web`, `vista-backend` | **۲ مورد جدید** (`NEW-32..33`) | **2** |

### یافته‌های جدید تأییدشده (`NEW-13..33`)

- [x] **NEW-13 [High]** — `vista-backend`: اسکن ستون nullable `users.username` به `string` در FCM digest
  - **File:** [digest.go](file:///E:/vista-backend/internal/fcm/digest.go#L363-L439) (خطوط 363-391، 404-439)
  - **Snippet:**
    ```go
    SELECT u.id::text, u.username, u.full_name, COALESCE(p.avatar_url, '')
    if err := rows.Scan(&item.UserID, &item.Username, &item.FullName, &item.AvatarURL); err != nil {
    ```
  - **Root Cause:** هر کاربر یا نویسنده فعال دارای `username IS NULL` باعث شکست کل کوئری suggestion digest می‌شود.

- [x] **NEW-14 [Medium]** `[W3B/W4-FIXED]` — `vista-backend`: اسکن `admin_audit_log.admin_user_id` (`ON DELETE SET NULL`) به `string`
  - **File:** [pagination_filters.go](file:///E:/vista-backend/internal/admin/pagination_filters.go#L285-L333)
  - **Snippet:** `a.admin_user_id::text,` → `&item.AdminID` (`AuditLog.AdminID string`)
  - **Root Cause:** پس از حذف هر کاربر ادمین، صفحه‌بندی `GetAuditLogsPaged` با خطای NULL-to-string متوقف می‌شود.

- [x] **NEW-15 [Medium]** `[W3B/W4-FIXED]` — `vista-backend`: اسکن `game_questions.author_name` nullable به `string`
  - **File:** [game/repository.go](file:///E:/vista-backend/internal/game/repository.go#L79-L97)
  - **Snippet:** `SELECT id, category_id, text, options, correct_option_index, author_name` → `&q.AuthorName`
  - **Root Cause:** DDL فقط `DEFAULT 'ویستا'` دارد بدون `NOT NULL`.

- [x] **NEW-16 [Low]** `[W3B/W4-FIXED]` — `vista-backend`: ستون‌های `game_profiles.{wins,losses,ties,total_matches}` بدون `NOT NULL`/`COALESCE`
  - **File:** [game/repository.go](file:///E:/vista-backend/internal/game/repository.go#L407-L417)
  - **Snippet:** `.Scan(&p.UserID, &p.DisplayName, &p.AvatarURL, &p.Wins, &p.Losses, &p.Ties, &p.TotalMatches, &categoryStatsRaw)`

- [x] **NEW-17 [Low]** `[W3B/W4-FIXED]` — `vista-backend`: کوتاه‌مدار شدن scan `existingExpires` وقتی `profiles.subscription_plan` برابر `NULL` است
  - **File:** [payment/repository.go](file:///E:/vista-backend/internal/payment/repository.go#L280-L289)
  - **Snippet:** `_ = tx.QueryRow(ctx, "SELECT subscription_plan, subscription_expires_at FROM profiles WHERE user_id = $1", userID).Scan(&existingPlan, &existingExpires)`

- [x] **NEW-18 [Low]** `[W3B/W4-FIXED]` — `vista-backend`: `app_versions.created_at` بدون `NOT NULL` در DDL، اسکن به `time.Time`
  - **File:** [admin/analytics.go](file:///E:/vista-backend/internal/admin/analytics.go#L845-L857)
  - **Snippet:** `SELECT version_code, version_name, COALESCE(file_size_bytes, 0), created_at` → `&latestCreated`

- [x] **NEW-19 [Medium]** — `vista-backend`: `GetMediaURLs`/`DeletePost` ستون‌های `pre_moderation_*` را حذف نمی‌کند
  - **File:** [posts/repository.go](file:///E:/vista-backend/internal/posts/repository.go#L808-L815), [posts/service.go](file:///E:/vista-backend/internal/posts/service.go#L487-L520)
  - **Snippet:** `SELECT image_url, video_url, music_url, COALESCE(image_urls, '{}') FROM posts WHERE id=$1`

- [x] **NEW-20 [Medium]** `[W3B/W4-FIXED]` — `vista-backend`: `DeleteAppVersion` فایل APK (`object_key`) را از storage پاک نمی‌کند
  - **File:** [app_versions.go](file:///E:/vista-backend/internal/system/app_versions.go#L126-L130)
  - **Snippet:** `func (s *Service) DeleteAppVersion(ctx context.Context, id int64) error { query := "DELETE FROM app_versions WHERE id = $1"; _, err := s.pgPool.Exec(ctx, query, id); return err }`

- [x] **NEW-21 [Medium]** — `vista-backend`: اعتماد `chat.resolveClientIP` به `X-Forwarded-For`/`X-Real-IP` بدون بررسی `isTrustedProxyRemoteAddr`
  - **File:** [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L1428-L1474)
  - **Snippet:**
    ```go
    if xff := strings.TrimSpace(r.Header.Get("X-Forwarded-For")); xff != "" {
        ...
    if xri := strings.TrimSpace(r.Header.Get("X-Real-IP")); xri != "" { return xri }
    ```

- [x] **NEW-22 [Medium]** — `vista-backend`: اعتماد `session.ExtractClientIP` به `XFF`/`X-Real-IP` خارج از `if trustedProxy` (تغذیه `otp_registration_proof.go`)
  - **File:** [session/geo.go](file:///E:/vista-backend/internal/session/geo.go#L555-L596), [otp_registration_proof.go](file:///E:/vista-backend/internal/auth/otp_registration_proof.go#L23-L30)
  - **Snippet:**
    ```go
    if xff := strings.TrimSpace(r.Header.Get("X-Forwarded-For")); xff != "" { ... }
    // otp_registration_proof.go:
    deviceID := strings.TrimSpace(appctx.DeviceID(ctx))
    ```

- [x] **NEW-23 [Medium]** — `vista-backend`: fallback به `appctx.DeviceID` خام در `auth.Logout` و دور زدن لغو نشست در `session.revokeDeviceTokens`
  - **File:** [auth/service.go](file:///E:/vista-backend/internal/auth/service.go#L1546-L1554), [session/service.go](file:///E:/vista-backend/internal/session/service.go#L1198-L1204)
  - **Snippet:**
    ```go
    if callerDevice := appctx.DeviceID(ctx); callerDevice != "" && callerDevice == targetDeviceID {
        return
    }
    ```

- [x] **NEW-24 [Low]** `[W3B/W4-FIXED]` — `vista-backend`: بررسی legacy هدر خام `X-Device-ID` در `banMiddleware` (پس از بررسی IP)
  - **File:** [router.go](file:///E:/vista-backend/internal/httpapi/router.go#L635-L641)
  - **Snippet:** `if deviceID := strings.TrimSpace(r.Header.Get("X-Device-ID")); deviceID != "" {`

- [x] **NEW-25 [High]** — `vista-manager`: لینک خام `m.media_url` از پیام کاربران بدون اعتبارسنجی scheme در صفحه بررسی کاربر
  - **File:** [users/[id]/page.tsx](file:///E:/vista-manager/src/app/dashboard/users/%5Bid%5D/page.tsx#L1614-L1614)
  - **Snippet:** `<a href={m.media_url} target="_blank" rel="noreferrer" className="underline">دریافت فایل پیوست</a>`

- [x] **NEW-26 [High]** — `vista-manager`: لینک خام `src.url` از خروجی AI/RAG بدون `isSafeHttpUrl` در `AiPlaygroundTab`
  - **File:** [AiPlaygroundTab.tsx](file:///E:/vista-manager/src/components/dashboard/ai-hub/AiPlaygroundTab.tsx#L453-L453)
  - **Snippet:** `<a href={src.url} target="_blank" rel="noreferrer" className="text-orange-500 hover:underline">`

- [x] **NEW-27 [High] `[REVIEW: CONFIRMED]`** — `vista-web`: لینک‌های پویای بدون اعتبارسنجی در صفحه Services Hub (و عبور `//host`)
  - **File:** [services/page.tsx](file:///E:/vista-web/src/app/services/page.tsx#L205-L286) (خطوط 205، 209، 224، 282، 286)
  - **Snippet:**
    ```tsx
    <a key={b.id} href={b.link} target="_blank" rel="noopener noreferrer" className="block">{inner}</a>
    <Link key={svc.key} href={svc.href} ...>
    ```

- [x] **NEW-28 [Medium]** — `vista-manager`: نبود اعتبارسنجی scheme روی `download_url` هنگام ذخیره و نمایش نسخه‌های APK
  - **File:** [app-versions/page.tsx](file:///E:/vista-manager/src/app/dashboard/app-versions/page.tsx#L450-L453), [app-versions/page.tsx](file:///E:/vista-manager/src/app/dashboard/app-versions/page.tsx#L1019-L1019)
  - **Snippet:** `<a href={v.download_url} target="_blank" rel="noopener noreferrer" ...>`

- [x] **NEW-29 [Medium] `[REVIEW: CONFIRMED]`** — `vista-web`: نبود `sanitizeUrl` روی لینک‌های دانلود `bazaarUrl`/`directUrl` (از API و `sessionStorage`)
  - **File:** [AndroidAppDownloadBanner.tsx](file:///E:/vista-web/src/components/ui/AndroidAppDownloadBanner.tsx#L117-L243) (خطوط 117، 130، 233، 243)
  - **Snippet:** `<a href={directUrl} target="_blank" rel="noopener noreferrer" download ...>`

- [x] **NEW-30 [Medium] `[REVIEW: CONFIRMED]`** — `vista-web`: نبود `sanitizeUrl` روی `announcement.cta_url` و `routeBanner.link_url` در `SystemControlGate`
  - **File:** [SystemControlGate.tsx](file:///E:/vista-web/src/components/providers/SystemControlGate.tsx#L103-L147) (خطوط 103، 147)
  - **Snippet:** `<Link href={announcement.cta_url} ...>` و `<Link href={routeBanner.link_url} ...>`

- [x] **NEW-31 [Low] `[WEB: CONFIRMED]`** — `vista-manager` + `vista-web`: عبور آدرس‌های protocol-relative (`//external-host` و `/\external-host`) از شرط `startsWith('/')` *(هر دو بخش `vista-manager` در Wave 1A و `vista-web` `navigationSlots.ts` در Wave 1B اصلاح شدند.)*
  - **File:** [configValidation.ts](file:///E:/vista-manager/src/lib/validation/configValidation.ts#L20-L20), [navigationSlots.ts](file:///E:/vista-web/src/lib/navigationSlots.ts#L100-L102)
  - **Snippet:** `if (allowRelativeRoute && (s.startsWith('/') || lower.startsWith('vista://')))` / `if (raw.startsWith('/')) { return { href: raw } }`

- [x] **NEW-32 [Medium] `[REVIEW: NEEDS_ADJUSTMENT]`** — `vista-web`: نبود `try/catch` دور `localStorage` در `useAuth.getDeviceId` (`CONFIRMED`) و فوروارد نشدن `X-Device-ID`/`X-Session-ID` در `DELETE /api/auth/token` (`DISPROVED` — از claimهای JWT `jti`/`did`/`sid` revoke انجام می‌شود)
  - **File:** [useAuth.tsx](file:///E:/vista-web/src/hooks/useAuth.tsx#L130-L138), [token/route.ts](file:///E:/vista-web/src/app/api/auth/token/route.ts#L146-L155)
  - **Root Cause:** در صورت مسدود بودن `localStorage`، `getDeviceId()` استثنا پرتاب می‌کند و `DELETE /api/auth/token` هنگام logout هدرهای دستگاه/نشست را به بک‌اند نمی‌فرستد.

- [ ] **NEW-33 [Medium]** — `vista-backend`: اجباری نبودن `https://` روی `ARVAN_ENDPOINT` و اعتبارسنجی نشدن `ARVAN_PUBLIC_BASE_URL` در `StorageConfig.validate()`
  - **File:** [config.go](file:///E:/vista-backend/internal/config/config.go#L295-L324)
  - **Root Cause:** در تولید اگر `ARVAN_ENDPOINT` یا `ARVAN_PUBLIC_BASE_URL` با `http://` تنظیم شوند، `objectURL()` خروجی غیرامن `http://` برای `document_url` تولید می‌کند (و در `docker-compose.yml` هم `ARVAN_PUBLIC_BASE_URL` پاس داده نمی‌شود).

### نتایج ۴ بررسی پیش از اجرا (Pre-Exec Checks)

1. **بررسی A (`BE-01` + `DATA-02`):**
   - هر ۱۵ متد inline `Migrate()` بررسی شد — **هیچ خطای سختی** در صورت انتقال `database.RunMigrations` به بعد از `postsRepository.Migrate(ctx)` (`main.go:142`) رخ نمی‌دهد. تنها نکته: `fcmRepository.Migrate` با شرط `to_regclass('public.user_devices') IS NOT NULL` افزودن `session_id`/`device_id` را skip می‌کند، اما `000024_bind_fcm_tokens_to_sessions.up.sql` بلافاصله همان ستون‌ها و indexها را می‌سازد.
   - `users.registration_country` در مسیر بوت `main.go` **تضمین‌شده** قبل از `CreateUser` ایجاد می‌شود (در `profileRepository.Migrate` خط 229)، اما در `authRepository.Migrate` تنها وجود ندارد (اگر تستی فقط `authRepository.Migrate` را اجرا کند، `CreateUser` به ستون `registration_country` و جدول `profiles` نیاز دارد).
2. **بررسی B (`INFRA-01` — `os.LookupEnv` vs `os.Getenv`):**
   - **صفر** فراخوانی `os.LookupEnv` در کل `vista-backend` (غیر از `vendor`) وجود دارد! همه **۳۷ متغیر** بررسی‌شده از `os.Getenv` استفاده می‌کنند (یا با `strings.TrimSpace` در `config.getEnv*`، که `""` را معادل unset می‌گیرد). تنها استثنا `S3_ENDPOINT`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_BUCKET`, `S3_REGION` در `internal/system/backup.go:246-250` هستند که `TrimSpace` ندارند (`""` ایمن است، ولی فقط مقدار whitespace-only به‌عنوان غیرخالی دیده می‌شود). بنابراین استفاده از `${VAR:-}` در `docker-compose.yml` هیچ مقدار پیش‌فرضی را خراب نمی‌کند.
3. **بررسی C (`BE-06` — Ticket SSE/WS و ارسال `X-Device-ID` توسط کلاینت‌ها):**
   - `handleIssueStreamTicket` (`chat/handlers.go:154`) مقدار خام `appctx.DeviceID` را در تیکت Redis ذخیره می‌کند (نه `VerifiedDeviceID`).
   - `streamWithTicketOrAuth` (`chat/handlers.go:221-222`) مقدار `appctx.WithVerifiedDeviceID` را تنظیم نمی‌کند.
   - `handleSSEStream` (`1174-1183`) و `handleWSStream` (`1329-1338`) صراحتاً به هدر خام `X-Device-ID` fallback می‌کنند.
   - `hub.SubscribeWithSession` با `deviceID == ""` کرش نمی‌کند، ولی رویدادهای دارای `TargetDeviceID != ""` (مثل Secret Chat) برای مشترک بدون `deviceID` **drop** می‌شوند.
   - `vista_native` **همیشه** `X-Device-ID` می‌فرستد (`InternalAuthorizationInterceptor.kt:40-47`).
   - `vista-web` در `login`/`register`/`verify-otp`/`2fa/verify`/`qr/approve`/`refresh` هدر `X-Device-ID` را می‌فرستد (با ریسک `NEW-32` وقتی `localStorage` بسته باشد یا در `DELETE /api/auth/token`).
4. **بررسی D (`MGR-06` — `https://` در production برای `document_url`):**
   - فعلاً **تضمین‌شده نیست**: `StorageConfig.validate()` فقط `url.ParseRequestURI` می‌زند و `ARVAN_PUBLIC_BASE_URL` نه اعتبارسنجی می‌شود نه در `docker-compose.yml` پاس داده می‌شود. `RequestVerification` هم هیچ بررسی scheme/host/prefix ندارد و `vista_native` خروجی `presign.objectUrl` را بدون بررسی `https://` ارسال می‌کند.

---

## 15. گزارش بازبینی مستقل Goldfish روی Wave 1B (`18` مورد) و بررسی سازگاری Wave 1A

> **خلاصه وضعیت Wave 1B:** `13 CONFIRMED | 5 NEEDS_ADJUSTMENT | 0 FALSE_POSITIVE` (زیربخش `DELETE /api/auth/token` در `NEW-32` رد شد). هیچ سورس‌کدی تغییر نکرده است.

### جدول نتایج Wave 1B و مرز دقیق اصلاح

| ID | وضعیت | ریسک پنهان / نکته کلیدی | مرز دقیق اصلاح و تست رگرسیون |
| --- | --- | --- | --- |
| `WEB-01` | `CONFIRMED` | `game/store/page.tsx` و `vista_native` از `url` استفاده می‌کنند — `ZibalRequestResult` را تغییر ندهید | `settings/premium/page.tsx:110-121`: خواندن `data.url \|\| data.payment_url` + حفظ گارد `https://gateway.zibal.ir` + تست |
| `WEB-02` | `CONFIRMED` | `X-QR-Poll-Secret` تنها هدر سفارشی حذف‌شده در `copyRequestHeaders` است | `api/backend/[...path]/route.ts`: فوروارد `x-qr-poll-secret` فقط روی `v1/sessions/qr/status` + تست |
| `WEB-03` | `NEEDS_ADJUSTMENT` | `api/payment/create/route.ts` صفر caller دارد، `message` را گم می‌کند و `gateway.zibal.ir` را چک نمی‌کند | حذف route مرده **یا** اصلاح `payload.url` + `payload.message` + اعتبارسنجی `gateway.zibal.ir` + تست |
| `UX-01` | `CONFIRMED` | `newDate(1380,0,15).toISOString()` در IRST **۱ روز عقب** می‌افتد (`2001-04-03T19:30Z`) و `1380/12/30` به `1381/01/01` سرریز می‌کند | استفاده از `date-fns-jalali@4.1.0-0` با getterهای محلی + round-trip validation + تست کبیسه/مرز سال |
| `UX-02` | `NEEDS_ADJUSTMENT` | علاوه بر mojibake/BOM/`active:scale-98`، ارسال ناقص باعث پاک شدن `status_text`/`marital_pref`/`hide_distance` می‌شود (`NEW-35`) | بازنویسی UTF-8 بدون BOM + `active:scale-[0.98]` + safe-area/max-h + حفظ فیلدهای existing |
| `INFRA-02` | `NEEDS_ADJUSTMENT` | نام beta دقیقاً `ir.coffevista.vista_native.beta` است؛ نباید fingerprint ساختگی نوشت | تزریق fingerprint واقعی/TEAM_ID هنگام deploy + افزودن `"/payment/callback"` به `apple-app-site-association` |
| `NEW-27` | `CONFIRMED` | قبل از استفاده از `sanitizeUrl` باید bypass `/\` در `NEW-36` بسته شود | sanitize کردن `b.link`، `svc.href`، `sec.route \|\| sec.url` + fallback امن + تست |
| `NEW-29` | `CONFIRMED` | `sessionStorage` cache نیز بدون اعتبارسنجی خوانده می‌شود | sanitize در `useLatestAndroidRelease` (fetch و cache) و render site + تست cache مسموم |
| `NEW-30` | `CONFIRMED` | بدون نیاز به دستکاری `BrandedLogo.tsx` (قبلاً امن است) | wrap کردن `cta_url`/`link_url` با `sanitizeUrl(..., { allowBlob: false })` + `<Link>` فقط برای `/` |
| `NEW-31` | `CONFIRMED` | `navigationSlots.ts:100-107` هم `//` و `/\` و هم `http://` در prod را رد نمی‌کند | ارجاع به `sanitizeUrl` اصلاح‌شده پس از نگاشت `vista://` + تست |
| `NEW-32` | `NEEDS_ADJUSTMENT` | `DELETE /api/auth/token` با claimهای JWT `jti`/`did`/`sid` کار می‌کند (`DISPROVED`) | فقط `try/catch` دور `localStorage` در `getDeviceId()` (برگرداندن `next` حتی در خطای `setItem`) |
| `ANDR-01` | `CONFIRMED` | `ChatE2EEAndroidKeystoreTest` خطای `IllegalStateException` روی کلید legacy خراب را assert می‌کند؛ `.apply()` غیرقطعی است | تغییر `writePrivateKey` به return/throw با `.commit()`، ذخیره هم‌زمان `e2e_pub_*` و عدم بلعیدن استثنا در `getOrGenerateKeyPair` |
| `ANDR-02` | `NEEDS_ADJUSTMENT` | Flutter واقعاً `e2ee:v1:` تولید می‌کند؛ `minSdk=24` است ولی `ChaCha20-Poly1305` بومی اندروید API 28+ است | افزودن `IvParameterSpec(nonce)` (API 28+) + تصمیم بین fallback خالص Kotlin برای API 24-27 یا خطای صریح |
| `ANDR-03` | `CONFIRMED` | تست‌های JVM (`DatabaseFieldCipherTest`) نیاز به fallback دارند و `AEADBadTagException` انتظار `""` دارد | محدود کردن `fallbackKey()` فقط به نبود provider (`AndroidKeyStore == null`)؛ ممنوعیت `resetAndroidKey()` روی خطای موقت |
| `ANDR-04` | `CONFIRMED` | `localDatabaseWiper` فقط `VistaFoundationDatabase` را پاک می‌کند نه `ChatDatabase` | پاس دادن `userId` واقعی قبل از clear به `performFullAccountWipe(userId, runBeforeClear=true)` |
| `ANDR-05` | `CONFIRMED` | **صفر** collector روی `SignedOut` پاکسازی کامل انجام نمی‌دهد؛ `SessionRefreshCoordinator` قبل از return مقدار `sessionStore` را پاک می‌کند | فراخوانی `reportSessionTerminated(true)` قبل از `signOut()` یا پاس دادن صریح `accountId` به wipe coordinator (شامل `NEW-37`) |
| `ANDR-06` | `CONFIRMED` | مهاجرت خواندنی از کلیدهای legacy قبلی حفظ شود | حذف fallback نوشتن plaintext در `saveGroupSenderKey` + تفکیک خطای موقت Keystore از `KeyPermanentlyInvalidatedException` + `.commit()` |
| `ANDR-08` | `CONFIRMED` | Android/Flutter/Web همگی nonce 12B و MAC 16B می‌فرستند (۱۰۰٪ سازگار) | بررسی `nonceLength in 12..16`, `macLength == 16` و bounds check + `GCMParameterSpec(128, nonce)` |

### بررسی‌های متقابل Wave 1A

- **`NEW-03` (`CreateContract`):** **PASS** — هر دو کلاینت `vista-web` و `vista_native` هیچ `expires_at` نمی‌فرستند، `due_at` را با ثانیه کامل UTC RFC3339 می‌فرستند، UUID معتبر در `req.ID` می‌فرستند و تمام شرط‌های `AND status = ...` با منطق UI مطابقت دارند.
- **`BE-06` (`VerifiedDeviceID`):** **CONDITIONAL PASS** — جریان عادی هر دو کلاینت کار می‌کند؛ اما توکن‌های قدیمی پیش از deploy که `did` ندارند خطای `400 DEVICE_ID_REQUIRED` / `403 SECRET_CHAT_DEVICE_MISMATCH` می‌گیرند (کلاینت‌ها فقط روی `401` auto-refresh می‌کنند).
- **`ArvanCloud -> Nginx -> Docker` (`BE-04`):** **CRITICAL BLOCKER (`NEW-34`)** — قبل از deploy روی تولید حتماً باید اصلاح شود!

### یافته‌های جدید کشف‌شده در بازبینی Wave 1B (`NEW-34..42`)

- [x] **NEW-34 [Critical]** — `vista-backend` + `vista-web`: خطر **بن دائمی IP لبه ArvanCloud یا BFF/Docker** پشت `ArvanCloud -> Nginx -> Docker`
  - **File:** [middleware.go](file:///E:/vista-backend/internal/httpapi/middleware.go#L241-L285), [deploy-ubuntu.sh](file:///E:/vista-backend/scripts/deploy-ubuntu.sh#L244-L253), [nginx.cafevista.conf](file:///E:/vista-web/nginx.cafevista.conf#L165-L392), [vista-web proxy route.ts](file:///E:/vista-web/src/app/api/backend/%5B...path%5D/route.ts#L139-L151), [docker-compose.yml](file:///E:/vista-backend/docker-compose.yml#L134-L134)
  - **Root Cause:** نه Nginx و نه `httpapi.ExtractClientIP` هدر `Ar-Real-Ip` را با `set_real_ip_from <ArvanCloud CIDRs>` پردازش نمی‌کنند؛ بنابراین walking راست‌به‌چپ `X-Forwarded-For` به IP عمومی لبه ArvanCloud می‌رسد (و در `vista-web` بدون `TRUSTED_PROXY_HEADERS=true` به IP سرور BFF/Docker می‌رسد) و ۵ خطای OTP/reset آن را به‌صورت دائم روی کل سرویس بن می‌کند (`ban.go:71-85`). همچنین `TRUSTED_PROXY_COUNT` در `docker-compose.yml:134` هیچ readerای در کد Go ندارد.

- [x] **NEW-35 [High]** — `vista-web` + `vista-backend`: پاک شدن خاموش `status_text`، `marital_pref` و `hide_distance` هنگام ذخیره تنظیمات Nearby از وب
  - **File:** [NearbyPreferencesSheet.tsx](file:///E:/vista-web/src/components/nearby/NearbyPreferencesSheet.tsx#L28-L28), [nearbyApi.ts](file:///E:/vista-web/src/lib/nearbyApi.ts#L43-L50), [nearby/repository.go](file:///E:/vista-backend/internal/nearby/repository.go#L253-L271)
  - **Root Cause:** کلاینت وب فقط ۴ فیلد را می‌فرستد اما `UpsertPreferences` هر ۳ ستون دیگر را هم به‌صورت غیرمشروط بازنویسی می‌کند.

- [x] **NEW-36 [High]** — `vista-web`: bypass آدرس‌های `/\evil.com` در تابع مشترک `sanitizeUrl`
  - **File:** [sanitize.ts](file:///E:/vista-web/src/lib/validation/sanitize.ts#L5-L7)
  - **Root Cause:** فقط `trimmed.startsWith('//')` مسدود است و `trimmed.startsWith('/\\')` عبور می‌کند. باید پیش از استفاده در `NEW-27/29/30/31` اصلاح شود.

- [x] **NEW-37 [High]** — `vista_native`: `ChatSessionRefreshModule` روی `TerminalSession` بدون پاکسازی کامل حساب (`performFullAccountWipe`) خروج می‌دهد
  - **File:** [ChatSessionRefreshModule.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/ChatSessionRefreshModule.kt#L35-L38)

- [x] **NEW-38 [High]** — `vista_native`: بازتولید خاموش هویت امضای Ed25519 در `getOrGenerateSigningKeyPair` روی خطای موقت Keystore (شکست TOFU pin)
  - **File:** [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L901-L926)

- [x] **NEW-39 [High]** — `vista_native`: ریست خاموش VE2E5 ratchet به گام ۰ در `loadOrInitRatchetState` روی خطای موقت Keystore
  - **File:** [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L844-L875)

- [x] **NEW-40 [High]** — `vista_native`: حذف بی‌قیدوشرط `e2e_otpk_priv_enc_*` در `consumeOneTimePreKeyPrivate` حتی پس از خطای موقت رمزگشایی
  - **File:** [ChatE2EEService.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/security/ChatE2EEService.kt#L944-L952)

- [x] **NEW-41 [Medium]** — `vista_native`: نقص bounds check در `decryptLegacy` (`1195-1215`)، پاک نشدن حساب در `StartupDestination.Authentication` (`AppNavGraph.kt:449`)، پاک نشدن `ChatDatabase` در `LocalDatabaseWiper` وقتی `userId` خالی است، و تطابق substring `key.contains(accountId)` + پاک کردن پیشوندهای سراسری در `clearAccountKeys` (`999-1015`).

- [x] **NEW-42 [Medium]** — `vista-web`: دسترسی‌های `localStorage`/`sessionStorage` بدون `try/catch` در `useAuth.tsx:174,189-216` و `payment/callback/page.tsx:66,95`؛ و یادداشت rollout `BE-06` (نبود auto-refresh روی `400 DEVICE_ID_REQUIRED`/`403 SECRET_CHAT_DEVICE_MISMATCH`). *(storage guardها در Wave 1B اصلاح شدند؛ بخش auto-refresh برای `BE-06` در Wave 2B روی `vista-web` و `vista_native` پیاده‌سازی و تایید شد.)*

---

## تصمیم‌های باز باقی‌مانده (موج‌های بعدی / HOLD)

1. **موارد HOLD سرور زنده:**
   - `INFRA-03`: به دلیل RAM محدود VPS (`1.9Gi` / `625Mi` آزاد)، تغییر فلگ‌های ScyllaDB متوقف است.
   - `NEW-06`: منتظر بررسی توزیع schemeهای واقعی جدول `verification_requests` در سرور زنده.
   - `NEW-33`: منتظر بررسی مقادیر زنده `ARVAN_ENDPOINT` و `ARVAN_PUBLIC_BASE_URL` پیش از اجباری کردن `https://` در `StorageConfig.validate()`.
2. **Endpointهای پیاده‌سازی‌نشده (`AND-04`/`AND-05`, `WEB-09`..`WEB-12`):** برای `/posts/location`، `/stories/location`، `mute`، `readers`، `webauthn` و `push-subscription`، تصمیم بین پیاده‌سازی در `vista-backend` یا غیرفعال/حذف در UI کلاینت‌ها.
3. **پیکربندی باقی‌مانده سرور `[⚠️ UNVERIFIED]`:** وضعیت واقعی `assetlinks.json` (`INFRA-02`)، هدرهای امنیتی `api.coffevista.ir` (`INFRA-12`) و وضعیت DNS دامنه‌های `cafevista.ir`/`coffevista.ir`/`ai.*`.
4. **یکسان‌سازی دامنه، برند و مجوز بازی:** آیا `cafevista.ir` دامنه اصلی نهایی است؟ آیا `vista-manager` به پالت `VistaTokens` منتقل شود؟ و در موج بعدی `mod_games_enabled` / `games.moderate` جایگزین گیت موقت `requireAdmin` روی `requireModGame` شود؟
5. **نکته باقیمانده `NEW-12`:** افزودن فیلترینگ per-event RBAC داخل `HandleAdminStream` (`internal/admin/stream.go`).

*(تصمیم‌های پاسخ‌داده‌شده Wave 1A یعنی `SYNC-03`/`NEW-09`، `BE-05`، `ARCH-03`/`MGR-02` و `BE-12` موقت اجرا و از این فهرست پاک شدند.)*

---

### 🔍 Assumption Lifecycle Legend:
- `[⚠️ UNVERIFIED]`: Siloed external contract. Requires indisputable evidence to verify.
- `[⏳ ACK]`: Acknowledged assumption. Factual evidence unavailable; risk accepted and opaque-box empirical test strictly scheduled.

---

## 16. نتایج ممیزی زنده Read-Only سرور (`srv9595978964`) و اجرای Wave 1B

*(کاملاً پاکسازی‌شده — هیچ secret، مقدار `.env`، ایمیل، تلفن، محتوای پیام یا URL کامل ثبت نشده است.)*

### منابع و کانتینرها
- **Host:** `srv9595978964` | **RAM:** `1.9Gi` total (`611Mi` available، `652Mi / 2.0Gi` swap) | **Disk `/`:** `53G / 67G` (`79%`، `15G` free)
- **کانتینرهای فعال Vista (۱۰/۱۰):** `vista-web`، `vista-manager`، `vista-api`، `vista-ai-web`، `vista-ai`، `vista-redis`، `vista-autoheal`، `vista-docker-proxy`، `vista-postgres`، `vista-scylladb`
- **`/var/www/vista-backend` Compose:** `docker compose -f docker-compose.yml config --quiet` → **`COMPOSE_CONFIG_OK`**

### `vista-postgres` (`vista` / `vista`)
- `schema_migrations`: موجود، **`version = 30`، `dirty = false`**
- ستون‌های هدف (۸/۸ موجود): `posts.image_urls` (`ARRAY`, `NOT NULL`)؛ `posts.pre_moderation_{image_url,image_urls,video_url,music_url}`، `users.registration_country` و `nearby_locations.{city_name,province_name}` همگی `nullable = YES`
- **`NEW-06` (`verification_requests`):** **`0 rows`** (هیچ URL قدیمی `http://` یا `https://` وجود ندارد — کد فعلاً `HOLD` مانده است)
- **Orphans:** `post_sprint_rooms_orphan_post = 0`، `posts_orphan_user = 0`، `chat_contracts` (`party_a_id`, `party_b_id`) = `0`
- **Incomplete profiles:** `users_incomplete_total = 236`، `users_incomplete_no_session (active_sessions) = 214`
- **یکپارچگی `users`/`profiles`:** `users_total = 563`، `profiles_total = 563`، `users_without_profile = 0`، `profiles_without_user = 0`، `dup_username = 0`، `dup_email = 0`، `dup_phone = 0`
- **Indexها:** `blocked_users` فقط PK `(user_id, blocked_user_id)` و `blocked_users_blocker_idx (user_id)` دارد (نیازمند ایندکس معکوس `blocked_user_id` در موج بعدی)؛ `reports`، `story_highlights`، `story_question_answers`، `story_replies` و `story_reports` فقط PK دارند.

### `vista-scylladb` و `vista-redis`
- **`vista-scylladb` (`vista_chat`):** ۲۲ جدول موجود؛ در ۵۰۰ خط آخر لاگ: **`oom=0 lwt=0 err=0`** (بدون table scan / `ALLOW FILTERING`).
- **`vista-redis`:** `PING=PONG`، `DBSIZE=268`، `used_memory_human=1.74M`، `maxmemory_human=512.00M`، `maxmemory_policy=allkeys-lru`، `mem_fragmentation_ratio=1.61`، `evicted_keys=0`، `rejected_connections=0`.

### وضعیت Env Booleanها، `NEW-33` و `NEW-34` (Nginx)
- **`vista-api`:** `ARVAN_ENDPOINT=SET` (**`SCHEME=https`**)، `ARVAN_PUBLIC_BASE_URL=UNSET` (`SCHEME=empty`)، `TLS_POLICY_SIGNING_PRIVATE_KEY=UNSET`، `TRUSTED_PROXY_COUNT=UNSET`، `TRUSTED_PROXY_HEADERS=UNSET`، `MYKET_ACCESS_TOKEN=UNSET`، `WS_ALLOWED_ORIGINS=UNSET`، `ADMIN_FOUR_EYES_MODE=UNSET`؛ ۵۰۰/۱۰۰۰ خط آخر لاگ: **`panic=0 status_5xx=0 sqlstate_42703=0`** (`raw_42703=1` غیرمرتبط با SQLSTATE).
- **`vista-manager`:** `VISTA_MANAGER_SESSION_SECRET=SET_LEN_OK` (`>= 32` chars)، `VISTA_RESTORE_FOUR_EYES=UNSET`.
- **`vista-web`:** **`TRUSTED_PROXY_HEADERS=UNSET`** (تایید زنده مسیر Path B برای `NEW-34`).
- **Nginx (`NEW-34`):** ماژول `with-http_realip_module` کامپایل شده است اما **`NO_REALIP_MATCHES`** در `/etc/nginx/` وجود دارد؛ همه سایت‌های Vista (`api.coffevista.ir`، `cafevista.ir`، `web.cafevista.ir`، `mydash.coffevista.ir`، `ai.cafevista.ir`) فعلاً `X-Real-IP $remote_addr` و `X-Forwarded-For $proxy_add_x_forwarded_for` می‌فرستند و `Ar-Real-Ip`/`set_real_ip_from` ندارند.

### خلاصه تغییرات محلی Wave 1B + `NEW-34`/`NEW-35` (بدون commit/push/deploy)
- **`vista-backend`:** پکیج جدید `internal/clientip/` (حفاظت `ClassifyProtectedIP`، `IsTrustedProxyPeer`، `TRUSTED_PROXY_COUNT`، `TRUSTED_CDN_CIDRS` و `Ar-Real-Ip`)، گارد `ban.go`، template در `scripts/deploy-ubuntu.sh`، و `PreferencesPatch` جزئی در `internal/nearby/`؛ `BE_TEST_EXIT=0 BE_BUILD_EXIT=0`.
- **`vista-web`:** ۱۶ فایل ویرایش‌شده + `src/lib/payment/` + `tests/unit/wave1b.test.ts` (رفع `NEW-36/27/29/30/31/32/42`، `WEB-01/02/03`، `UX-01/02`، `NEW-34`/`NEW-35` و افزودن `/payment/callback` به AASA)؛ `tsc --noEmit` exit `0`، `11/11` suites (`72` passed) + `wave1b.test.ts` (`14/14` passed)، `next build` exit `0` (`71/71` pages).
- **`vista_native`:** ۹ فایل اصلی + ۳ فایل تست (`ANDR-01..06/08`، `NEW-37..41`)؛ Gradle `BUILD SUCCESSFUL in 11m 41s` — **393/393 تست پاس** (`:core:database` 8، `:core:network` 22، `:feature:auth` 36، `:feature:chat` 313، `:app:testProductionDirectDebugUnitTest` 14).
- **بازبینی diff:** به‌دلیل خطای سهمیه `429` روی subagentها، بازبینی خط‌به‌خط diff روی تغییرات هر سه مخزن به‌صورت مستقیم انجام شد (موارد `NEW-34` Nginx comment، `PersianDateInput.tsx` local getters، `ChatE2EEService.kt` transient vs `KeyPermanentlyInvalidatedException` همگی بررسی شدند).
---

## 17. گزارش بازبینی مستقل Goldfish روی Wave 2A (`17` مورد)

> **خلاصه وضعیت Wave 2A:** **`15 CONFIRMED | 2 NEEDS_ADJUSTMENT (PERF-07, DATA-07) | 0 FALSE_POSITIVE`**. هیچ سورس‌کدی تغییر نکرده است.

### جدول نتایج Wave 2A و مرز دقیق اصلاح

| ID | وضعیت | نکته کلیدی / مرز دقیق اصلاح و ریسک پنهان |
| --- | --- | --- |
| `ARCH-01` | `CONFIRMED` | انتقال `loggingMiddleware` + `corsMiddleware` بلافاصله بعد از `requestIDMiddleware` امن است؛ `IPRateLimit` روی routeهاست (bypass نمی‌شود)، `OPTIONS` کد `204` برمی‌گرداند و `bodySizeMiddleware` داخل CORS می‌ماند (`413` هم هدر CORS می‌گیرد). |
| `SYNC-01` | `CONFIRMED` | یک اشتراک node-wide روی `system:control_plane` در `chat.Hub` (نه per-user!). shape فعلی `ws.PublishControlPlaneEvent` هم‌اکنون با `vista-web` (`SystemControlContext.tsx`) و `vista_native` (`ChatRealtime.kt`) ۱۰۰٪ سازگار است؛ افزودن `event_id` و `occurred_at` برای dedup توصیه می‌شود. |
| `SYNC-12` | `CONFIRMED` | ۵ فراخوانی `ws.PublishControlPlaneEvent` در `system_handlers.go:110,152,184` و `approvals.go:383,405` باید هم‌زمان `StreamManager.Broadcast` (با nil-guard) را هم صدا بزنند. |
| `PERF-07` | `NEEDS_ADJUSTMENT` | افزودن `SetWriteDeadline(time.Time{})` در `admin/stream.go` به‌تنهایی **بی‌صدا شکست می‌خورد (`http.ErrNotSupported`)** چون `statusRecorder` (`router.go:79-111`) و `gzipResponseWriter` (`gzip.go:34-114`) متد `Unwrap() http.ResponseWriter` ندارند (`NEW-43`). هدر `X-Accel-Buffering: no` هم اضافه شود. |
| `NEW-12` | `CONFIRMED` | نگاشت دقیق per-event در `admin/stream.go`: `approval_requested` و `tls_pinning_updated` فقط `admin`؛ `report_updated` → `moderation.write`/`mod_moderation_enabled`؛ `user_status_changed`/`user_banned` → `users.moderate`/`mod_users_enabled`؛ `incident`/`remote_config_updated`/`features_updated`/`maintenance_toggled` → `system.read`/`mod_system_enabled`. |
| `BE-07` | `CONFIRMED` | جایگزینی `acquireWalletLock` با پکیج مشترک `internal/redislock` (fail-closed + Lua unlock)؛ `BuyChatRequestPack` فاقد قفل SQL پیش از کسر سکه است. |
| `BE-08` | `CONFIRMED` | `coins.go:59` روی `r == nil` panic می‌دهد؛ `main.go:93-98` با `redisClient == nil` به بوت ادامه می‌دهد. guard روی `r == nil` الزامی است. |
| `BE-09` | `CONFIRMED` | استفاده از `internal/redislock` + بررسی خطاهای `AddCoins`/`AddXP`/`IncrementGameStats`/missions پیش از ثبت `match.RewardedAt` (بدون پرداخت دوبل یا از دست رفتن جایزه). |
| `BE-10` | `CONFIRMED` | قفل `game:slot_lock:<userID>` باید **هر دو** `chargeMatchSlot` و create/join بعدی را بپوشاند (در هر ۴ caller: خطوط `717,757,801,1221`) با ترتیب قفل ثابت. |
| `BE-11` | `CONFIRMED` | `ClaimMission` و `AddCoins` داخل یک تراکنش Postgres اجرا شوند (یا `UnclaimMission` جبرانی با `context.Background()` روی خطا). |
| `BE-13` | `CONFIRMED` | `IPRateLimit` روی `/account-deletion/confirm` و `/verify-delete-code` با گارد Wave 1B `clientip`/`ban.go` امن است؛ lockout ۵ خطا باید روی `userID`/`requestID` (نه IP) کلید شود و `"/verify-delete-code"` به invalidation در `middleware.go:122-128` اضافه شود. |
| `DATA-05` | `CONFIRMED` | اتصال hookهای `chatPurger`/`objectDeleter`/`redisCleaner` (شامل `auth:state:`، `presence:user:` و `chat:unread:`) به حذف داوطلبانه *پس از* commit Postgres؛ حفظ ردیف anonymized `users` و `transactions` (بدون FK) و `chat_contracts`. |
| `DATA-06` | `CONFIRMED` | جدول واقعی **`system_configs`** است (نه `system_settings`!)؛ `DELETE FROM transactions` در `inactive_account.go:202` **حذف شود**؛ خطاهای `execIfTableExists` برگردانده شوند (`NEW-45`)؛ `CollectUserMediaURLs` و strict root extractor کامل شوند (بدون fallback خطرناک `segments[1:]` و بدون `releases/`). |
| `DATA-07` | `NEEDS_ADJUSTMENT` | بخش `posts.image_urls` و `pre_moderation_*` قبلاً در Wave 1A (`DATA-01`/`NEW-19`) اصلاح شده است! باقیمانده: افزودن `covers/`، `notes/` و `releases/` به `storage.knownObjectRoots`/`gc.go`/`stories/service.go` — **هشدار CRITICAL:** افزودن `services_hub_banners.image_url` و `app_versions.object_key` به `collectReferencedKeys` در همان commit الزامی است تا APKهای زنده حذف نشوند! |
| `DATA-08` | `CONFIRMED` | ارسال `[]uuid.UUID` با `ANY($1::uuid[])` + `COALESCE` + لاگ خطا؛ روی Scylla `400M` به‌جای `ALLOW FILTERING` از جدول سبک `public_groups_by_bucket` (یا backfill یکباره) استفاده شود. |
| `DATA-09` | `CONFIRMED` | بدتر از چک‌لیست: `pair_key` فقط `userA:userB` است و `strings.Contains(pairKey, conversationID.String())` هرگز match نمی‌شود! حذف کامل `ALLOW FILTERING` و استفاده از `directPairKey(u, peer)` + `FindDirectConversation` فقط وقتی `*existingID == conversationID && !isSecret` (بدون LWT). |
| `DATA-11` | `CONFIRMED` | حذف `USING TIMESTAMP ?` از `repository.go:1642-1647`؛ برای ردیف جدید `INSERT` و برای ردیف موجود `UPDATE` هدفمند فقط روی ستون‌های summary/message (بدون بازنویسی `is_pinned`/`is_archived`/`is_muted`/`status`/`peer_device_id`) + گارد out-of-order روی `lastMessageAt` (بدون LWT). |

### پکیج قفل مشترک پیشنهادی (`internal/redislock`)
- یک `releaseScript` اتمی Lua (`GET == ARGV[1] -> DEL`) با UUID token و timeout آزادسازی `2s` روی `context.Background()`.
- fail-closed روی خطای Redis (`ErrLockUnavailable`) و timeout (`ErrLockBusy`)؛ مدیریت صریح `r == nil` (یا fail-closed یا striped mutex).
- جایگزین قفل‌های شکسته `nearby/shop_service.go` و `httpapi/game_handlers.go` (و قابل استفاده در `game/coins.go` و `game/redis_match.go`).

### یافته‌های جدید کشف‌شده در بازبینی Wave 2A (`NEW-43..52`)

- [x] **NEW-43 [High]** — `vista-backend`: نبود `Unwrap() http.ResponseWriter` در `statusRecorder` (`internal/httpapi/router.go:79-111`) و `gzipResponseWriter` (`internal/httpapi/gzip.go:34-114`) که تمام فراخوانی‌های `http.NewResponseController(w).SetWriteDeadline(...)` را بی‌صدا با `http.ErrNotSupported` می‌شکند (`admin/stream.go`، `chat/handlers.go:1195`، `admin/system_handlers.go:516-518`).
- [x] **NEW-44 [High]** — `vista-backend`: `internal/chat/user_purge.go:173-178` هنگام پاک کردن secret chat نشانگر `direct_conversations_by_pair` چت مستقیم غیرمخفی را حذف می‌کند (و یک `DELETE` تکراری متقارن هم دارد).
- [x] **NEW-45 [High]** — `vista-backend`: `internal/auth/inactive_account.go:199-210` خطاهای `execIfTableExists` را داخل تراکنش فعال Postgres می‌بلعد و خطای واقعی را پشت `25P02` پنهان می‌کند.
- [x] **NEW-46 [Medium]** — `vista-backend`: فراخوانی `s.StreamManager.Broadcast(...)` بدون بررسی `!= nil` در `internal/admin/service.go:222,871,876`.
- [x] **NEW-47 [Medium]** — `vista-manager`: `src/components/dashboard/AdminAlertsBell.tsx:66-70` به دنبال `type === 'report'` و `'support'` است اما بک‌اند فقط `'report_updated'` می‌فرستد.
- [x] **NEW-48 [Medium]** — `vista-backend`: بلعیدن بی‌صدای خطای refund (`_, _ = ...AddCoins(...)`) در `internal/httpapi/game_handlers.go:122,726,766,810,1230`، `internal/nearby/shop_service.go:158` و `internal/nearby/shop_repository.go:200,210,229`.
- [x] **NEW-49 [Medium]** — `vista-backend`: ستون‌های `system_configs.updated_by` و `broadcasts.created_by` در `internal/admin/repository.go:598-603,647` فاقد `ON DELETE SET NULL` هستند (FK violation `23503`).
- [x] **NEW-50 [Medium]** — `vista-backend`: `ClearConversationForEveryone` (`internal/chat/repository_extras.go:795-799`) فقط جدول v1 (`messages_by_conversation`) را پاک می‌کند و پیام‌های v2-only را جا می‌گذارد.
- [x] **NEW-51 [Medium]** — `vista-backend`: `internal/system/group_ranking_job.go:122,191` خطاهای `memberIter.Close()` و `j.redis.Set(...)` را می‌بلعد.
- [x] **NEW-52 [Low]** — `vista-backend`: هدر `Access-Control-Allow-Headers` در `internal/httpapi/router.go:814` فاقد `X-QR-Poll-Secret`، `If-Match` و `X-Request-ID` است.

### خلاصه اجرای Wave 2A (`exec` + Post-Fix Goldfish Diff Review)
- **`vista-backend`:** پکیج `internal/redislock`، `ARCH-01`/`NEW-52`، `NEW-43`/`PERF-07` (`Unwrap()` + `SetWriteDeadline`)، `SYNC-01`/`SYNC-12`/`NEW-12`/`NEW-46`، `BE-07..11`/`BE-13`/`NEW-48`، `DATA-05..09`/`DATA-11`/`NEW-44`/`NEW-45`/`NEW-49`/`NEW-50`/`NEW-51` و migration `000031_system_configs_broadcasts_fk_set_null.{up,down}.sql` (دارای `to_regclass` guard).
- **Post-Fix Goldfish fixes (`1 [P0]`, `2 [P1]`, `5 [P2]`):** guard `to_regclass` در `000031`، reload تازه‌سازی `match` + بررسی خطای `SaveMatch` در `awardFinishedMatch`، `context.WithoutCancel` در refundهای `nearby` + لاگ خطا، خطای `to_regclass` fail-closed + خروج `releases/` از `managedStorageRoots` در `gc.go`، جمع‌آوری `media_url` فقط برای `sender_id == userID` در `user_purge.go`، reconnect loop در `ws/manager.go`، re-`ZAdd` در `redis_match.go`، و `alertSeq`/`dismissedSeq` یکنوا در `AdminAlertsBell.tsx`.
- **تاییدها:** `BE_BUILD=0 BE_TEST=0` (تمام ۱۱ پکیج + `BE_FINAL_BUILD=0 BE_FINAL_TEST=0`) و `MGR_TSC=0 MGR_TEST=0 MGR_BUILD=0`.

---

## گزارش دیپلوی مرحله‌ای و راستی‌آزمایی زنده (`srv9595978964` — 2026-12-29)

- **سرویس‌های دیپلوی‌شده (تک‌به‌تک، بدون `--build` موازی، بدون تغییر `vista-scylladb`/`vistanet-postgres`/`vista-redis`):**
  - `vista-api` (`vista-backend`, rollback tag: `vista-api:pre-w2a-rollback`): `healthy`، `schema_migrations=31:dirty=false`، `000031` FKs (`confdeltype='n'`)، `public_groups_by_bucket` ایجاد شد، `[storage-gc] deleted=0 skipped=291 errors=0 referenced=443 scanned=291`، `panic=0`، `sql_42703=0`، `s5xx_like=0`، `golang-jwt/jwt/v5 v5.2.3`.
  - `vista-manager` (rollback tag: `vista-manager:pre-w2a-rollback`): `running` (`45/45` صفحه، `Ready in 418ms`)، `MGR-03` unauth `GET /api/admin/backup/approvals` و `POST /api/admin/backup/restore` → `401`، `VISTA_MANAGER_SESSION_SECRET=SET_LEN_OK`، `reportUpdated=1`، `oldBootstrap=0`.
  - `vista-web` (rollback tag: `vista-web:pre-w2a-rollback`): `healthy` (`71/71` صفحه، PWA build فعال، `TRUSTED_PROXY_HEADERS=true`، `TRUSTED_CDN_PROVIDER=arvancloud`، `Ready in 255ms`)، ۶ مسیر SSR همگی `200` با `next_err_markers=0`، `zibalUrlCheck=2`، `jalaliLib=1`، `old621=0`، `mojibake=0`، `unsafeHref=0`، `SERVICES_HTML_UNSAFE_HREFS=0`.
  - Nginx `NEW-34` Real-IP: `/etc/nginx/snippets/arvancloud-realip.conf` با ۱۴ رنج رسمی IPv4 از `https://www.arvancloud.ir/en/ips.txt` (`real_ip_header Ar-Real-Ip;`)، `nginx -t` موفق و reload شد.
- **بکاپ‌ها:** `/root/vista-backups/20261229T151701Z/` (`vista.dump` `5,412,976` B، `727` TOC entries، کانفیگ‌های Nginx و `.env` با `chmod 600`). `/root/vista-deploy-stage` پاک‌سازی شد.
- **وضعیت منابع و پایداری:** تمام ۱۵ کانتینر `running` با `restarts=0` (`vistanet-postgres` دست‌نخورده)، `781Mi` RAM آزاد (`Swap: 753Mi / 2.0Gi`)، `14G` دیسک آزاد (`81%`).
- **Redis & Postgres:** `PING=PONG`، `DBSIZE=276`، `used_memory_human=1.78M`، `evicted_keys=0`، `rejected_connections=0`، `SYS_BAN_KEYS=16` (برابر baseline `16`). `pricing_config` دقیقاً برابر مقادیر canonical. `users=552, profiles=552, posts=236` (پس از `BEGIN..ROLLBACK` روی `BE-01` بدون تغییر).
- **موارد باز / محدودیت‌های تاییدنشده (صادقانه):**
  - `go test -mod=vendor -race`: `SKIPPED_RAM_LIMIT` (`CGO_ENABLED=0` در Windows / `1.9Gi` RAM روی VPS).
  - تست نگه‌داشتن SSE بیش از `95s` روی `/v1/chat/stream` و `/api/v1/admin/stream`: `BLOCKED_NEEDS_AUTH_TOKEN`.
  - `DATA-08` `BackfillPublicGroups`: هنوز CLI مستقلی برای اجرای `BackfillPublicGroups(ctx, scylla, 100, 100*time.Millisecond)` وجود ندارد.
  - `INFRA-02`: `/payment/callback` روی AASA زنده است (`200`)، اما `TEAM_ID` و SHA-256 fingerprintهای `assetlinks.json` هنوز placeholder هستند.
  - `SCYLLA_REPLICATION_FACTOR=3` در `.env` سرور روی کلاستر تک‌نود `--developer-mode 1` فعال است (`INFRA-03` HOLD).

### یافته‌های جدید کشف‌شده در ممیزی زنده Phase 2 (`NEW-53..55`) — همگی اصلاح، دیپلوی و تایید شدند

- [x] **NEW-53 [Critical]** — `vista-backend` (commit `eb353c0`): ستون `user_agent` در جدول زنده `active_sessions` وجود نداشت (`active_sessions_has_user_agent = f`). در [deletion_repository.go](file:///E:/vista-backend/internal/auth/deletion_repository.go#L299-L316) به `snapshotAndDeactivateActiveSessions` استخراج شد که `COALESCE(device_info->>'user_agent', '')` را می‌خواند و تمام خطاهای `to_regclass`/`Query`/`Scan`/`Err`/`UPDATE` را fail-closed برمی‌گرداند. در تولید تایید شد: `[account-deletion-gc] auto_purged=1 expired_legal_archives=0` (`cancelled=1`, `completed=1`, `scheduled=3`، صفر `25P02`).
- [x] **NEW-54 [High]** — `vista-web` (commit `fc618c8`): `/sw.js`، `/manifest.webmanifest` و `/^\/workbox-[A-Za-z0-9_-]+\.js$/` به `isStaticAsset` در [middleware.ts](file:///E:/vista-web/src/middleware.ts#L12-L37) و هدر `Cache-Control: no-cache, no-store, must-revalidate` برای `/sw.js` به [next.config.ts](file:///E:/vista-web/next.config.ts#L89-L95) اضافه شدند. در تولید تایید شد: `cafevista.ir` و `web.cafevista.ir` برای `/sw.js` و `/workbox-f52fd911.js` و `/manifest.json` همگی `HTTP/2 200` برمی‌گردانند، `/manifest.webmanifest` `404` (فایل واقعی `manifest.json` است) و `/feed` و `/workbox-a/secret` همچنان `307 -> /auth`.
- [x] **NEW-55 [Medium]** — `vista-backend` (env زنده): ۱۴ رنج رسمی ArvanCloud از `/etc/nginx/snippets/arvancloud-realip.conf` در `/var/www/vista-backend/.env` (`TRUSTED_CDN_CIDRS`, `chmod 600`، بکاپ در `/root/vista-backups/pre-hotfix-20261229T155533Z/`) ثبت شد و داخل `vista-api` تایید شد (`TRUSTED_CDN_CIDRS=SET`, `TRUSTED_PROXY_COUNT=1`).

- **یادداشت backlog برای Phase 3/4 (بدون تغییر در این hotfix):** ارسال بدنه `17MB` روی `POST /v1/auth/login` به‌جای `413` پاسخ `400 invalid JSON payload` برمی‌گرداند (همراه هدرهای کامل CORS).
- **بکاپ و Rollback تصاویر hotfix:** `vista-api:pre-hotfix-rollback`، `vista-web:pre-hotfix-rollback` (همچنان کنار `*:pre-w2a-rollback`).
- **واقعیت ScyllaDB `vista_chat` RF:** `DESCRIBE KEYSPACE vista_chat` تایید کرد replication factor واقعی روی سرور `datacenter1: '1'` است (برخلاف مقدار `SCYLLA_REPLICATION_FACTOR=3` در `.env` سرور؛ هیچ تغییری اعمال نشد).

---

## بازبینی Wave 2B (Read-Only Goldfish Review — 26 مورد + `NEW-56..71`)

*خلاصه Verdictها:* **`24 CONFIRMED`** | **`2 NEEDS_ADJUSTMENT`** (`SYNC-06`, `SYNC-11`) | **`0 FALSE_POSITIVE`**. *(نکته: Reviewer 1 به‌اشتباه متدهای `storyApi.getViewers`/`react` و `backendApi.getFollowers`/`getFollowing` را جای `WEB-06`/`WEB-07` بررسی کرد؛ با تطبیق با چک‌لیست واقعی، `WEB-06` (`highlightApi` در `socialApi.ts:134-164`) و `WEB-07` (`blockApi` در `socialApi.ts:166-175`) هر دو `CONFIRMED` هستند و بدون تکرار ثبت شدند.)*

| ID | وضعیت | مرز دقیق اصلاح و ریسک پنهان / تست لازم |
| --- | --- | --- |
| `WEB-04` | `CONFIRMED` | `GroupDetailsSheet.tsx:364`: ارسال `{ make_admin: !member.is_admin }` به‌جای `{ is_admin }`. بک‌اند (`chat/handlers.go:1068-1077`) تغییر نکند (سازگاری با `ChatApi.kt:605`). تست: assert بدنه `POST .../admin`. |
| `WEB-05` | `CONFIRMED` | `useMessages.ts:506`: برای unpin متد `DELETE` و برای pin متد `POST` (بدون بدنه) فراخوانی شود (`chat/handlers.go:395-405`). تست: `POST`/`DELETE` و وضعیت `GET .../pinned`. |
| `WEB-06` | `CONFIRMED` | `socialApi.ts:134-164` (`highlightApi`): مسیرها از `/v1/stories/highlights...` به `/v1/highlights` و `/v1/highlights/users/{id}` (`stories/handlers.go:34-35`) اصلاح شوند. |
| `WEB-07` | `CONFIRMED` | `socialApi.ts:166-175` (`blockApi`): استفاده از `POST /v1/me/block`, `POST /v1/me/unblock` (با `{ target_user_id }`), و `POST /v1/profiles/report` (با `{ profile_id, reason }`). وابسته به `WEB-14` (`'report'` در `NON_UUID_SUBROUTES`). |
| `WEB-08` | `CONFIRMED` | `backendApi.ts:212-214`: تغییر به `/v1/me/verify` (`profile/handlers.go:59`) **و** به‌روزرسانی `ProfileTabsUI.tsx:298,327` برای ارسال `{ category, document_url, notes? }` (بک‌اند `VERIFICATION_REQUIRED_FIELDS` برمی‌گرداند). |
| `WEB-14` | `CONFIRMED` | `vista-web/src/app/api/backend/[...path]/route.ts:23`: افزودن `'batch'` و `'report'` به `NON_UUID_SUBROUTES`. پیش‌نیاز `WEB-07`! |
| `AND-04` | `CONFIRMED` | `/v1/posts/location` در بک‌اند وجود ندارد و جدول `posts` (`repository.go:360-377`) **ستون و ایندکس `location` ندارد** (`INSERT` مقدار `input.Location` را دور می‌ریزد). توصیه: غیرفعال/پنهان کردن در Android یا migration جدید + endpoint. |
| `AND-05` | `CONFIRMED` | `/v1/stories/location` در بک‌اند وجود ندارد و جدول `stories` (`repository.go:125-148`) **ستون و ایندکس `location` ندارد**. توصیه: غیرفعال/پنهان کردن در Android تا زمان پیاده‌سازی schema/index. |
| `SYNC-05` | `CONFIRMED` | `chat/service.go:2041-2050` (`EditMessage`): افزودن فیلدهای canonical `id`, `message_id`, `conversation_id`, `sender_id`, `message_type`, `content`, `created_at`, `edited_at`, `updated_at` (هم‌اکنون در وب `payload.id` و در Android `MessageDto` required fields بی‌صدا drop می‌شود). |
| `SYNC-07` | `CONFIRMED` | `is_pinned` روی `Message` وجود ندارد و `Pin`/`Unpin` رویداد زنده نمی‌فرستند. **بدون LWT (Scylla 6.1 tablets)!** اصلاح `UnpinMessage` (`NEW-61`) + hydrate کردن `is_pinned` در `ListMessages`/`GetPinnedMessages` + انتشار رویداد زنده. |
| `SYNC-08` | `CONFIRMED` | همگام‌سازی fallback سکه‌ها در `PricingViewModel.kt:125-130` (`coins_100`/`coins_500` نامعتبر و `coins_1000=249000`!) و `game/store/page.tsx:19-23` (`NEW-62`) با `pricing_config` زنده (`coins_1000=29000`, `coins_5000=129000 (+500)`, `coins_12000=249000 (+2000)`). |
| `SYNC-09` | `CONFIRMED` | افزودن `conversation_cleared`, `group_key_rotate`, `group_join_request` به `VALID_WS_EVENT_TYPES` / `WsFrameSchema` در `chatWebSocket.ts:10-44` + هندل `conversation_cleared` در `useMessages.ts`؛ افزودن `RealtimeEvent.GroupJoinRequest` به `ChatRealtime.kt` و `OfflineFirstChatRepository.kt`. |
| `SYNC-10` | `CONFIRMED` | افزودن publish رویداد در `AddGroupMembers`, `SetGroupAdmin`, `UpdateGroupInfo` (و `JoinGroupByInvite`) با هزینه `O(participants)` (بدون طوفان `N×M`). از fan-out جهانی در `profile/service.go:UpdateProfile` پرهیز شود. |
| `SYNC-13` | `CONFIRMED` | ناهماهنگی منطق `is_verified`/`subscription_plan`/`subscription_expires_at` + کلیدهای JSON در وب (`NEW-60`) + نبود `dailyAiProfileAnalyses` در Android. یک truth table canonical واحد با تست مشترک Go/TS/Kotlin تعریف شود. |
| `AND-01` | `CONFIRMED` | `InternalAuthenticator.kt:31-48` → `DefaultTokenRefresher.kt:21-26` → `OkHttpAuthRemoteDataSource.kt:88-92` روی همان `PolicyAwareInternalCallFactory` deadlock می‌شود. **نکته حیاتی:** استفاده از `OkHttpClient.newBuilder()` تنها کافی نیست چون `Dispatcher` را به اشتراک می‌گذارد؛ کلاینت auth/refresh باید **`Dispatcher()` مستقل** (با اشتراک `PolicyTrustManager`/`SSLContext` و بدون `authenticator`) داشته باشد! |
| `AND-02` | `CONFIRMED` | `ChatApi.kt:578`: تغییر `@SerialName("user_id")` به `@SerialName("profile_id")` در `ReportUserRequest` (تطبیق با `profile/service.go:196-200`). |
| `AND-03` | `CONFIRMED` | `PrivacySettingsApi.kt:32-33`: تغییر خروجی `remove2FA` از `Response<Map<String, Boolean>>` به `Response<TwoFAMessageDto>` (موجود در `TwoFactorApi.kt:93-96`). همچنین `NEW-67` (`CancellationException`). |
| `SYNC-06` | `NEEDS_ADJUSTMENT` | `OfflineFirstChatRepository.kt:3943-3949` فیلد `event.sessionId` را نادیده می‌گیرد و `ChatRealtime.kt:138-145,227-231` فیلد `target_session_id`/`target_device_id` را نمی‌خواند. **تعدیل CRITICAL:** رویداد `"kicked"` (`chat/hub.go:278-285`) هنگام عبور از `MaxConnectionsPerUser=10` **با targetهای خالی** ارسال می‌شود؛ نباید `"kicked"` به `clearAccount`/logout نگاشت شود (`NEW-64` در وب)! |
| `SYNC-11` | `NEEDS_ADJUSTMENT` | `DeepLinkCoordinator.kt:148-199`: اجازه دادن فقط به tracking paramهای allowlistشده (`utm_*`, `ref`, `source`, `share`) و دور ریختن آن‌ها روی مسیرهای supported؛ **`game/sso?ticket=` و `?token=secret` همچنان باید `Rejected` بمانند**! برای `/verify-seal/*`، `/contracts` و `/auth/sso` یا فیلتر `AndroidManifest.xml` محدودتر شود یا به مرورگر پاس داده شود. |
| `ANDR-09` | `CONFIRMED` | `OfflineFirstChatRepository.kt:155,3795-3796,4076-4083`: تبدیل `typingExpiry` به `ConcurrentHashMap<String, Job>()` و استفاده از `remove(key, selfJob)`. همزمان با `NEW-66` (`typing.update`). |
| `ANDR-10` | `CONFIRMED` | `PolicyAwareInternalCallFactory.kt:64-81`: حذف فراخوانی همزمان `executorService.shutdown()` حین rotation تا `RejectedExecutionException` رخ ندهد (threadهای idle در OkHttp پس از 60s بسته می‌شوند). |
| `ANDR-11` | `CONFIRMED` | `ChatRealtime.kt:330-432,449,506-518,567-576`: cleanup روی cancel در `opened.await()`، structured scope در `connectSse`، افزودن `@Volatile` به `activeSocket` و ذخیره/cancel کردن `networkMonitorJob` در `stop()`. |
| `ANDR-12` | `CONFIRMED` | `PostUploadWorker.kt:104-110`: حذف `videoUriRaw!!` و جایگزینی با بررسی null و خطای تمیز `FileNotFoundException`. |
| `ANDR-13` | `CONFIRMED` | `OfflineFirstChatRepository.kt:242,387,739,766,775,890`: جایگزینی `requireAccount().accountId` در ۶ متد `Flow` با `sessionProvider.account.value?.accountId ?: return flowOf(...)`. |
| `ANDR-14` | `CONFIRMED` | ۶ فایل (`DefaultAuthRepository.kt:81-103`, `PostUploadWorker.kt:229-233`, `OfflineFirstFeedRepository.kt:209-236,508-527`, `VistaUpdateManager.kt:54-89`, `MediaRetentionWorker.kt:22-27`, `GameLaunchScreen.kt:91-103`): بازپرتاب `CancellationException` + `withContext(NonCancellable)` روی cleanup/rollback. *(تصحیح شماره خط: `toggleLike`/`toggleSave` در `500-528` هستند نه `209-236`.)* |
| `NEW-42` | `CONFIRMED` | بک‌اند (`BE-06`) آماده است. **پیش‌نیاز Android: `AND-01`.** طراحی loop-proof: retry حداکثر ۱ بار روی `400 DEVICE_ID_REQUIRED` یا `403 SECRET_CHAT_DEVICE_MISMATCH`؛ در Android اگر JWT فعلی `"did"` غیرخالی دارد refresh انجام نشود؛ در وب `deviceClaimRefreshedOnce` در حافظه + single-flight `refreshAuthCookies()` و skip روی `/v1/auth/*` و نبود `device_id`. |

### یافته‌های جدید کشف‌شده در بازبینی Wave 2B (`NEW-56..71`)

- [x] **NEW-56 [High]** — `vista-web`: `groupApi.updateInvite` ([groupApi.ts](file:///E:/vista-web/src/lib/groupApi.ts#L118-L120), [GroupDetailsSheet.tsx](file:///E:/vista-web/src/components/chat/GroupDetailsSheet.tsx#L301-L321)) از `PATCH` با `{ invite_code, invite_enabled }` استفاده می‌کند اما بک‌اند (`chat/handlers.go:1078-1114`) فقط `GET`/`POST` با `{ enabled }` می‌پذیرد (`405`).
- [x] **NEW-57 [High]** — `vista-web`: [GroupDetailsSheet.tsx](file:///E:/vista-web/src/components/chat/GroupDetailsSheet.tsx#L123) اکشن‌های creator-only (`delete-group`, `toggle-admin`) را برای همه ادمین‌ها نمایش می‌دهد در حالی که بک‌اند (`chat/service.go:2686-2691,2830-2834`) `ensureGroupCreator` (`403`) اعمال می‌کند.
- [x] **NEW-58 [High]** — `vista-backend` / `vista-web`: `ListGroupMembers` (`chat/service.go:349-355,2589-2607`) فیلدهای `username`/`avatar` را خالی برمی‌گرداند و [GroupDetailsSheet.tsx](file:///E:/vista-web/src/components/chat/GroupDetailsSheet.tsx#L220-L221) دنبال `full_name`, `username`, `avatar_url` می‌گردد.
- [x] **NEW-59 [High]** *(هم‌پوشان با `WEB-09` — بدون double-counting)* — `vista-web`: متدهای `blockApi.muteNotifications`/`unmuteNotifications`/`getMutedNotificationUsers` و `muteApi` در [socialApi.ts](file:///E:/vista-web/src/lib/socialApi.ts#L176-L203) مسیرهایی (`/v1/me/mute-notifications`, `/v1/me/mute/{id}`, `/v1/me/muted-users`) را صدا می‌زنند که در `vista-backend` وجود ندارند.
- [x] **NEW-60 [High]** — `vista-web`: ناهماهنگی نام کلیدهای JSON در [tierPolicy.ts](file:///E:/vista-web/src/lib/tierPolicy.ts#L141-L145) و `types.ts:27-30` (`can_upload_music` vs `can_post_music`, `max_video_duration_seconds` vs `max_video_seconds`, `search_priority_rank` vs `search_priority`).
- [x] **NEW-61 [High]** — `vista-backend`: `UnpinMessage` ([chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L1226-L1244)) تمام `pinned_at`های گفتگو را بدون فیلتر `message_id` اسکن می‌کند و به ازای هر unpin تعداد N tombstone غیرضروری می‌سازد.
- [x] **NEW-62 [High]** — `vista-web`: قیمت‌های fallback سکه در [game/store/page.tsx](file:///E:/vista-web/src/app/game/store/page.tsx#L19-L23) حدود ۳ برابر کمتر از `pricing_config` زنده هستند (`10000/45000/90000` vs `29000/129000/249000`).
- [x] **NEW-63 [Medium]** — `vista_native`: [PricingViewModel.kt](file:///E:/vista_native/feature/profile/src/main/java/ir/coffevista/vista_native/features/profile/settings/pricing/PricingViewModel.kt#L120-L141) با جایگزین کردن بی‌قیدوشرط لیست hardcoded در خطا، `errorMessage` عدم دسترسی به کاتالوگ را unreachable می‌کند.
- [x] **NEW-64 [High]** — `vista-web`: [chatWebSocket.ts](file:///E:/vista-web/src/lib/chat/chatWebSocket.ts#L251-L262) رویداد `"kicked"` (`MaxConnectionsPerUser=10` با targetهای خالی در `chat/hub.go:280`) را معادل `session_terminated`/`force_logout` می‌گیرد و باعث خروج اجباری کاذب کاربر می‌شود.
- [x] **NEW-65 [Medium]** — `vista_native`: [PolicyAwareInternalCallFactory.kt](file:///E:/vista_native/core/network/src/main/java/ir/coffevista/vista_native/core/network/PolicyAwareInternalCallFactory.kt#L38-L55) از همان `Dispatcher` REST (`maxRequestsPerHost=5`) برای `newWebSocket` و `newStreamCall` استفاده می‌کند (SSE یک اسلات میزبان را دائماً اشغال می‌کند).
- [x] **NEW-66 [Medium]** — `vista_native`: `applyTyping` در [OfflineFirstChatRepository.kt](file:///E:/vista_native/feature/chat/src/main/java/ir/coffevista/vista_native/features/chat/data/repository/OfflineFirstChatRepository.kt#L4076-L4083) مقدار `typing.value` را غیراتمی به‌روز می‌کند (نیاز به `typing.update { ... }`).
- [x] **NEW-67 [Medium]** — `vista_native`: [PrivacySettingsViewModel.kt](file:///E:/vista_native/feature/profile/src/main/java/ir/coffevista/vista_native/features/profile/settings/privacy/PrivacySettingsViewModel.kt#L232-L234) با `runCatching` داخل `viewModelScope.launch` خطای `CancellationException` را در `remove2FA` می‌بلعد.
- [x] **NEW-68 [Medium]** — `vista_native`: [DeepLinkCoordinator.kt](file:///E:/vista_native/app/src/main/java/ir/coffevista/vista_native/navigation/DeepLinkCoordinator.kt#L157-L164) در مسیر `payment/callback` رشته خام `uri.rawQuery` را بدون allowlist پارامترهای درگاه (`trackId`, `success`, `status`, `orderId`) عبور می‌دهد.
- [x] **NEW-69 [Low]** — `vista-web`: import تکراری `sanitizeUuid` در [chatApi.ts](file:///E:/vista-web/src/lib/chat/chatApi.ts#L6) (خط 6 و 75).
- [x] **NEW-70 [Low]** — `vista-web`: [chatWebSocket.ts](file:///E:/vista-web/src/lib/chat/chatWebSocket.ts#L252-L253) fallback به `data?.session_id` و `data?.device_id` را بررسی نمی‌کند.
- [x] **NEW-71 [Low]** — `vista-backend` / `vista_native`: [chat/handlers.go](file:///E:/vista-backend/internal/chat/handlers.go#L1224) برای `"kicked"` و `"session_terminated"` هر دو close code `4001` می‌فرستد و `ChatRealtime.onClosed` فیلدهای `code`/`reason` را نادیده می‌گیرد.


### خلاصه اجرای Wave 2B (`exec` + Post-Fix Goldfish Diff Reviews)
- **`vista-backend`:** `SYNC-05`, `SYNC-07`/`NEW-61` (بدون Scylla LWT), `SYNC-10` (`O(participants)`), `NEW-58` (`users LEFT JOIN profiles`), `NEW-71` (close code `4002` برای `kicked` vs `4001` برای `session_terminated`), و `SYNC-13` (`tiers.Resolve`).
  - **تاییدها:** `go build -mod=vendor -o NUL ./cmd/api` (`0`) و `go test -mod=vendor -count=1` روی ۹ پکیج (`0`)؛ پس از اصلاح ۲ مورد `[P1]` (`roleFetcher` برای `role="premium"`/expired `goldTick` و `JoinGroupByInvite` برای preview) و ۱ مورد `[P2]` (`LIMIT 200` در `listPinnedMessageIDs`)، بیلد و تست `internal/chat` و `internal/tiers` دوباره سبز شد (`BE_REVIEW_FIX_BUILD=0 BE_REVIEW_FIX_TEST=0`).
- **`vista-web`:** `WEB-04..09/14`, `NEW-56..60/62/64/69/70`, `SYNC-07/08/09/13`, `NEW-42`.
  - **تاییدها:** `npm run type-check` (`0`)، `npx jest --runInBand` (**13/13 suite، 98 passed، 10 todo، 0 failed**)، بیلد `DISABLE_PWA_BUILD=1 NEXT_DIST_DIR=.next-wave2b` (`71/71` صفحه، `tsconfig.json` بازیابی شد). Reviewer 1 مورد `[P0]`/`[P1]` در وب پیدا نکرد (تنها یادداشت `[P2]` روی `deviceClaimRefreshedOnce` که همچنان با `refreshInFlight` coalesce می‌شود).
- **`vista_native`:** `AND-01..05`, `NEW-42`, `NEW-63/65/66/67/68/71`, `SYNC-06/08/09/11/13`, `ANDR-09..14`.
  - **تاییدها:** ۷۰۷ تست واحد در ۸ ماژول سبز (`0 failures`). پس از اصلاح ۲ مورد `[P1]` (`onClosing` با `AtomicBoolean` در `ChatRealtime.kt` و cancel کردن `sseJob` + بازپرتاب `CancellationException` در `connectSse`) و ۴ مورد `[P2]` (`response.request.header` در `DeviceIdentityRecoveryInterceptor.kt`، شرط `fromCloseFrame` در `shouldTerminateSession`، حذف ۳ fetch دورریخته‌شده در `GroupJoinRequest`، و retry inline در تب سکه `PricingScreen.kt`)، تست‌های `:core:network`، `:feature:chat` و `:feature:profile` دوباره سبز شدند (`ANDR_REVIEW_RERUN_EXIT=0`).
- **هم‌پوشانی ثبت‌شده:** `NEW-59` == `WEB-09` (بدون double-counting در آمار یکتا: `247` یافته یکتا، `137` اصلاح‌شده، `110` باقی‌مانده).
- **به‌روزرسانی وضعیت Git/Server:** هیچ SSH، commit، push یا deploy در Wave 2B انجام نشده است.


---

## بازبینی Wave 3A (Read-Only Goldfish Review — 17 مورد + `NEW-72..82`)

*خلاصه Verdictها:* **`17 CONFIRMED`** | **`0 NEEDS_ADJUSTMENT`** | **`0 FALSE_POSITIVE`** *(هر دو Reviewer متوالی؛ بدون ویرایش سورس‌کد، بدون SSH/commit/push/deploy).*

| ID | وضعیت | مرز دقیق اصلاح و ریسک VPS (`1.9Gi` RAM / Scylla `400M`) |
| --- | --- | --- |
| `PERF-01` | `CONFIRMED` | علاوه بر ۴ متد اعلام‌شده، **`GetPost` (647-648) و `GetSavedPosts` (1827-1828)** در `posts/repository.go` و ۵ کوئری در `admin/repository.go` (`NEW-75`) هم ضرب دکارتی دارند. برای ۵ کوئری: CTE `paged` پیش از شمارش + scalar subquery؛ برای `queryRankedFeed`: `candidate_posts` + `like_counts`/`comment_counts` scoped با `WHERE post_id IN (SELECT id FROM candidate_posts)` + `EXISTS`. **`pg_trgm` فعلاً اختیاری/deferred بماند.** |
| `PERF-02` | `CONFIRMED` | `chat/hub.go`: `Close()` (166-179)، `SubscribeWithSession()` (301) و `unsubscribe()` (322) هنوز I/O Redis را داخل `h.mu.Lock()` انجام می‌دهند. جایگزینی با یک `PSubscribe(h.controlCtx, "chat:user:*", ControlPlaneChannel)` (الگوی `ws.Manager:112`) و حذف `redisSubs` per-user؛ فقط swap pointer زیر قفل و `Close()` بیرون قفل. |
| `PERF-03` | `CONFIRMED` | `blocked_users` فقط `PK(user_id, blocked_user_id)` و `blocked_users_blocker_idx(user_id)` دارد؛ افزودن `blocked_users_blocked_user_idx (blocked_user_id, user_id)` در migration `000032_*`. |
| `PERF-04` | `CONFIRMED` | هیچ index ثانویه‌ای روی `reports`, `story_replies`, `story_reports`, `story_question_answers` وجود ندارد؛ افزودن ۱۱ index با نام‌های دقیق verified شده در یک migration برگشت‌پذیر `000032_perf_missing_indexes.{up,down}.sql` با `to_regclass` guard (بدون `CONCURRENTLY` داخل `DO $$` / transaction `golang-migrate`). |
| `PERF-05` | `CONFIRMED` | `ListGroupSummaries` (`repository_extras.go:341-380`) هنوز `ALLOW FILTERING` + N+1 دارد (**پیش‌نیاز: `NEW-73` در `CreateGroup`**)؛ `SearchMessages:1252` باید به `getMessagesByIDs` دسته‌ای (چانک ۵۰) تغییر کند؛ `ClearConversationForEveryone` (846, 905) نیاز به `.PageSize(250)` + بررسی `bErr` + semaphore `4-6` دارد. |
| `PERF-06` | `CONFIRMED` | `redis_match.go:1859` (`GetLobbyMatches`) فاقد `Count` cap و دچار N+1 `GetMatch` است؛ استخراج helper `loadMatchesBatch` (`MGet` با `batchSize=200`) + `Offset: 0, Count: 200` در `GetLobbyMatches` و استفاده مجدد در `scanAllMatches` و `GetActiveMatchesForPlayer`. |
| `PERF-08` | `CONFIRMED` | `two_fa.go:736-816`: `attempts` اصلاً TTL ندارد و هیچ sweep/cap برای `attempts`/`used`/`cooldown` وجود ندارد؛ افزودن TTL ۱۰ دقیقه‌ای روی `attempts`، تابع `sweepTwoFALocalFallbackLocked` (سقف `10_000`) و حذف `attempts[tokenHash]` در `consumeTwoFactorToken`. (همراه `NEW-74` fail-closed/fallback.) |
| `NEW-11` | `CONFIRMED` | `system/gc.go:447-465` (شماره خطوط جابه‌جاشده بعد از Wave 1A/2A): اسکن `messages_by_id` و `conversation_metadata` بدون `.PageSize(250)` و **نبود کامل اسکن `messages_by_conversation_v2`**. هر سه به‌صورت ترتیبی با `.PageSize(250)` + چک `ctx.Err()`. |
| `OBS-01` | `CONFIRMED` | قطع انتشار `X-Request-ID` در `vista-web` proxy (`route.ts:127-194`), `vista-manager` (`adminSessionProxy.ts:75-156` + `ai-hub:136-142` که همیشه UUID جدید می‌سازد), `vista_native` (`InternalAuthorizationInterceptor.kt`) و `socialai/service.go`. قاعده واحد: validate با `^[A-Za-z0-9._-]{8,64}$` + `.set` (نه `.append`) + افزودن `Access-Control-Expose-Headers: X-Request-ID` در CORS (`NEW-81`). |
| `OBS-02` | `CONFIRMED` | فقط ۴ خط در کل Go به `RequestID` ارجاع می‌دهند؛ افزودن inject خودکار در `slog` handler برای `*Context` + درج `metadata.request_id` در `admin/service.go:audit`/`RecordAuditEvent` (بدون migration DB) + هدر `X-Request-ID` در outbound `socialai`. |
| `OBS-03` | `CONFIRMED` | تعداد دقیق فعلی در `internal/admin`: **۱۱۷ فراخوانی `writeError(..., err.Error())`** (`98×500`, `14×400`, `2×503`, `2×502`, `1×404`) + ۱۰ کاربرد دیگر. افزودن `writeInternalError(w, r, code, publicMsg, err)` با لاگ کامل سمت سرور + `request_id` و پیام امن فارسی (حفظ validation errorهای `errBadInput`/`ErrRemoteConfigInvalid`/`ValidateQuestionInput`). |
| `OBS-04` | `CONFIRMED` | دقیقاً ۶ خط در `internal/auth/service.go` (`1818, 1858, 1871, 1917, 1973, 1987`) شماره موبایل خام را با `log.Printf` ثبت می‌کنند (و از طریق Go 1.24 `slog.Default` داخل `GlobalLogBuffer` ادمین دیده می‌شود!). افزودن `maskPhone` (`***1234`) و مهاجرت به `slog.*Context`. |
| `OBS-05` | `CONFIRMED` | `internal/payment`: ۸ `fmt.Printf` (`service.go:110,366,473,485,492,497,503`, `handlers.go:96,129`)؛ `socialai`: ۵ `log.Printf` (خط `375` تا ۴۰۰ rune بدنه خام). جایگزینی با `slog.*Context` و **حذف/unwrap `*url.Error` روی `bazaarGet:485`** (`NEW-78`). |
| `OBS-06` | `CONFIRMED` | `system/logger.go:53-56` همه attributeها را بدون redaction در ring buffer کپی می‌کند و `cmd/api/main.go:131` مسیر کلید FCM را لاگ می‌زند. افزودن `redactAttr` کلیدمحور (بازگشتی برای groupها؛ حفظ `status_code`/`app_version_code`/`duration_ms`/`path`/`method` برای `analyzeRouteHotspots`) + اصلاح `WithAttrs`/`WithGroup` (`NEW-80`). |
| `OBS-07` | `CONFIRMED` | `admin/repository.go:3324-3329` (`WriteAudit`), `ban_evasion.go:396-403` (`NEW-79`), `chat/contracts.go` (`872` + ۱۱ فراخوانی `InsertContractEvent`: `1107,1249,1291,1321,1355,1400,1475,1522,1567,1608,1648`) و `system/handler.go:75-99` (`Expire` بدون چک خطا + `Decode` + `RecordTLSPinReport`). |
| `OBS-08` | `CONFIRMED` | صفر `recover()` در `internal/httpapi`. افزودن `recoverMiddleware` **بین `corsMiddleware` و `deviceIDMiddleware`** (با re-panic کردن `http.ErrAbortHandler`، track `wroteHeader` روی `statusRecorder` بدون wrapper اضافی برای حفظ `Unwrap`/`Hijack`/`Flush` SSE) + شمارنده‌های `atomic` سبک در `/metricsz` (`http_requests_total`, `http_errors_4xx_total`, `http_errors_5xx_total`, `http_panics_total`, `http_in_flight`, `uptime_seconds`). |
| `BE-14` | `CONFIRMED` | `system/handler.go:69-74` مستقیم `X-Real-IP` را می‌خواند؛ جایگزینی با `clientip.Extract(r, "Ar-Real-Ip")` (از قبل در `system/ban.go` import شده، بدون cycle). |

### یافته‌های جدید کشف‌شده در بازبینی Wave 3A (`NEW-72..82`)

- [x] **NEW-72 [High]** — `vista-backend`: data race روی `m.pubsub` در [ws/manager.go](file:///E:/vista-backend/internal/ws/manager.go#L154) (خطوط `154, 200, 271-272` بدون قفل `m.Lock()` و بدون چک مجدد `ctx.Err()` پس از `PSubscribe`).
- [x] **NEW-73 [High]** — `vista-backend`: `CreateGroup` در [repository_extras.go](file:///E:/vista-backend/internal/chat/repository_extras.go#L421-L478) گروه عمومی جدید را در `public_groups_by_bucket` درج نمی‌کند (پیش‌نیاز حذف `ALLOW FILTERING` در `PERF-05`).
- [x] **NEW-74 [Medium]** — `vista-backend`: fail-open روی خطای Redis در [two_fa.go](file:///E:/vista-backend/internal/auth/two_fa.go#L745-L760) (و `796-803`) که اجازه دور زدن rate limit/cooldown هنگام اختلال Redis را می‌دهد.
- [x] **NEW-75 [High]** — `vista-backend`: ۵ ضرب دکارتی مشابه `PERF-01` در [admin/repository.go](file:///E:/vista-backend/internal/admin/repository.go#L1153-L1154) (`1153-1154` ضرب ۴طرفه `users×posts×likes×comments`, `1731-1732`, `2321-2322`, `2372-2373`, `2520-2521`).
- [x] **NEW-76 [Medium]** — `vista-backend`: fan-out goroutine بدون سقف در `SendMessageWithParticipantsAndType` ([chat/repository.go](file:///E:/vista-backend/internal/chat/repository.go#L1013-L1034)).
- [x] **NEW-77 [Medium]** — `vista-backend`: اسکن بدون `.PageSize(250)` روی `messages_by_conversation`/`v2` در [repository_extras.go](file:///E:/vista-backend/internal/chat/repository_extras.go#L846) و `user_purge.go:110-146,200-237` + نادیده گرفتن `bErr` در خط `905`.
- [x] **NEW-78 [High]** — `vista-backend`: `bazaarGet` در [payment/service.go](file:///E:/vista-backend/internal/payment/service.go#L485) خطای `*url.Error` حاوی **URL کامل و `purchaseToken` خام** را لاگ می‌کند (حتی پس از مهاجرت به `slog` باید unwrap/strip شود).
- [x] **NEW-79 [High]** — `vista-backend`: حلقه `cluster_ban` در [ban_evasion.go](file:///E:/vista-backend/internal/admin/ban_evasion.go#L396-L403) خطاهای `LockUser`/`SetUserShadowban`/`SetUserStatus`/`RevokeAllUserSessions` را نادیده می‌گیرد و HTTP 200 و audit موفقیت کاذب برمی‌گرداند.
- [x] **NEW-80 [High]** — `vista-backend`: `RingBufferLogHandler.WithAttrs`/`WithGroup` ([logger.go](file:///E:/vista-backend/internal/system/logger.go#L74-L92)) attributeهای scoped را از ring buffer می‌اندازد و `HandleMonitoringLogs` (`admin/handlers.go:1544-1556`) محتوای خام `GlobalLogBuffer` (شامل شماره‌های `OBS-04`) را روی HTTP نمایش می‌دهد.
- [x] **NEW-81 [Medium]** — `vista-backend`: `requestIDMiddleware` ([router.go](file:///E:/vista-backend/internal/httpapi/router.go#L609-L614)) هدر `X-Request-ID` دلخواه/بزرگ کلاینت را بدون validate قبول می‌کند و `corsMiddleware` (`806-821`) فاقد `Access-Control-Expose-Headers: X-Request-ID` است.
- [x] **NEW-82 [Medium]** — `vista-backend`: `HandleAdminAuthVerifyOTP` ([admin/handlers.go](file:///E:/vista-backend/internal/admin/handlers.go#L146)) و handlerهای Docker infra (`2186, 2214, 2230, 2258, 2268`) همچنان خطای خام `err.Error()` را به کلاینت برمی‌گردانند.


### خلاصه اجرای Wave 3A (`exec` + Post-Fix Goldfish Diff Reviews)
- **`vista-backend` (PERF/DB/Scylla/Redis):** `PERF-01` + `NEW-75`, `PERF-02` + `NEW-72`, `PERF-03` + `PERF-04` (`000032_perf_missing_indexes.{up,down}.sql` با ۱۲ index و `to_regclass` guards — بدون `CONCURRENTLY`), `PERF-05` + `NEW-11` + `NEW-73` + `NEW-76` + `NEW-77` (بدون Scylla LWT؛ `ListGroupSummaries` با `.PageSize(100)` تا پس از backfill), `PERF-06` (`MGet` + `Count: 200`), `PERF-08` + `NEW-74` (TTL 10m + cap `10_000` + failover به local روی خطای Redis).
- **`vista-backend` (OBS/PII/Error/IP):** `OBS-01` + `OBS-02` + `NEW-81` (`NormalizeRequestID`/`ResolveRequestID`, `ContextLogHandler`, `Access-Control-Expose-Headers: X-Request-ID`, `metadata.request_id`), `OBS-03` + `NEW-82` (`writeInternalError` برای تمام `98×500` + `4×502/503` + `HandleAdminAuthVerifyOTP` + ۴ `400` داخلی), `OBS-04` (`maskPhone` روی هر ۶ خط `auth/service.go`), `OBS-05` + `NEW-78` (مهاجرت `payment`/`socialai` به `slog` + unwrap کامل `*url.Error` توکن‌دار), `OBS-06` + `NEW-80` (redaction بازگشتی + `WithAttrs`/`WithGroup` + حذف مسیر کلید FCM), `OBS-07` + `NEW-79` (`WriteAudit`, ۱۱ `InsertContractEvent`, `HandleTLSReport` با Lua اتمی, `ban_evasion` با `207`/`500`), `OBS-08` (`recoverMiddleware` + شمارنده‌های `atomic` در `/metricsz`), `BE-14` (`clientip.Extract`).
- **تاییدهای `vista-backend`:** `W3A_BE_BUILD=0 W3A_BE_TEST=0` روی ۱۲ پکیج؛ پس از اصلاح `[P1]` (`redactSlogAttr` برای `slog.KindAny`) و `[P2]` (`statusRecorder.Flush` `wroteHeader=true`) دوباره سبز شد (`W3A_FIX_BUILD=0 W3A_FIX_TEST=0`). `go test -race` روی Windows `CGO_ENABLED=0` انجام نشد (`SKIPPED_CGO`).
- **کلاینت‌های `OBS-01` (`X-Request-ID` فقط):**
  - `vista-web`: `src/lib/request-id.ts` + `backend/[...path]`, `payment/create`, `payment/verify`, `messages/send` (`type-check=0`, `22/22` Jest).
  - `vista-manager`: `adminSessionProxy.ts`, `backend/[...path]` (شامل حفظ `copied.requestId` در `401` retry), `ai-hub/[...path]` (حفظ `upstreamRequestId`) (`MGR_W3A_FIX_TSC=0 MGR_W3A_FIX_JEST=0`, `4/4` Jest).
  - `vista_native`: `InternalAuthorizationInterceptor.kt` (فقط برای `allowedHost`) (`:core:network:testDebugUnitTest` موفق).
- **به‌روزرسانی وضعیت Git/Server:** در تاریخ 2026-12-29/30 دیپلوی مرحله‌ای **Wave 2B + 3A** انجام و تایید زنده شد (جزئیات پایین).

---

## گزارش دیپلوی مرحله‌ای و راستی‌آزمایی زنده **Wave 2B + 3A** (`srv9595978964` — 2026-12-29/30)

- **کامیت‌های پوش‌شده و دیپلوی‌شده روی `origin/main`:**
  - `vista-backend` (`vista-api`): `eb353c0..502670a` (`healthy`, `restarts=0`) — rollback tag: `vista-api:pre-w3a-rollback`
  - `vista-manager`: `5f8080f..fef2fc8` (`running`, `Ready in 696ms`, `restarts=0`, هر ۵ `manual-restore*.sh` دست‌نخورده) — rollback tag: `vista-manager:pre-w3a-rollback`
  - `vista-web`: `fc618c8..43b0a8c` (`healthy`, PWA build فعال، `restarts=0`) — rollback tag: `vista-web:pre-w3a-rollback`
  - *(تگ‌های `:pre-hotfix-rollback` و `:pre-w2a-rollback` همچنان دست‌نخورده؛ `vista_native`، `vista-scylladb`، `vista-redis`، `SCYLLA_REPLICATION_FACTOR` و `vistanet-postgres` دست‌نخورده.)*
- **بکاپ تاییدشده:** `/root/vista-backups/pre-w3a-20261229T173734Z/` (`vista.dump` `5,406,209` B، `737` TOC lines، `.env` `chmod 600` و `nginx/`).
- **راستی‌آزمایی زنده (خلاصه):**
  - `schema_migrations=32:dirty=false`، هر **۱۲ index جدید `000032`** در `pg_indexes` تایید شد.
  - `PERF-01` (paged CTE + scalar subqueries)، `NEW-75` (`GetGrowthData`) و `NEW-58` (`users LEFT JOIN profiles`) همگی بدون خطا و بدون ضرب دکارتی اجرا شدند.
  - `vista-scylladb`: `public_groups_by_bucket` و `messages_by_conversation_v2` موجود، `SCYLLA_ERR_LINES=0`.
  - `vista-redis`: `PONG`, `DBSIZE=277`, `used_memory=1.76M/512M`, `evicted_keys=0`, `rejected_connections=0`, `REDIS_SYS_BAN_KEYS=16` (برابر baseline `16`).
  - `vista-api /metricsz` (پس از `46,675s` اجرا): `http_requests_total=4759`, `http_errors_4xx_total=232`, **`http_errors_5xx_total=0`**, **`http_panics_total=0`**, `goroutines=87`, `alloc_bytes=9.4 MB`.
  - `[storage-gc]` استارتاپ (`deleted=0 skipped=291 errors=0 referenced=442`) و اجرای شبانه `00:00:00Z` (`deleted=2 skipped=289 errors=0 referenced=441`) سالم.
  - `OBS-01` + `NEW-81`: روی loopback `127.0.0.1:8080/healthz` مقدار `dbg-w3a-12345678` دقیق برگشت، مقدار نامعتبر `bad/../../id` به UUID جایگزین شد و `Access-Control-Expose-Headers: X-Request-ID` روی loopback و HTTPS عمومی زنده است *(در لبه ArvanCloud مقدار `x-request-id` بازنویسی و ۲ بار echo می‌شود)*.
  - `OBS-04`/`OBS-06`/`NEW-80`: `FCM initialized` با `"has_key":true` (صفر مسیر فایل کلید)، `PURCHASE_TOK_URLS=0`، `SQL_42703=0`، `SQL_25P02=0`، `PANICS=0`؛ هر ۵ match رگولار `RAW_PHONES=5` منحصراً زیررشته hex داخل `request_id` بودند (`0` شماره واقعی لو رفته!).
  - `BE-14`: `POST /api/v1/system/tls-report` با JSON خراب → `400` و با بدنه معتبر → `200 {"ok":true}`.
  - `vista-web`: ۶ مسیر SSR `200`، `NEW-54` (`/sw.js` `200` `no-cache, no-store, must-revalidate`, `/workbox-f52fd911.js` `200`, `/manifest.json` `200`, `/feed` و `/workbox-a/secret` → `307 /auth`)، `WEB-14`/`WEB-07` (`/api/backend/v1/profiles/report` → `401`, `/batch` → `200` — نه `400 INVALID_ID`)؛ چانک‌های JS (`151` فایل): `make_admin=1`, `v1_highlights=8`, `old_stories_highlights=0`, `v1_me_block=13`, `v1_me_verify=1`, `has_29e3=true`, `has_129e3=true`, `has_249e3=true`, `has_old_45e3_90e3=false`, `can_post_music=2`, `max_video_seconds=3`, `search_priority=2`, `old_can_upload_music=0`, `conversation_cleared=2`, `kicked_disconnect_only=1`, `mojibake=0`, `old621=0`.
  - `vista-manager`: `/login` → `200`, `backup/approvals` و `backup/restore` unauth → `401`, `err_markers=0` (همچنین `vista-web err_markers=0`).
  - Baseline نهایی: `users=550, profiles=550, posts=235, del_cancelled=1, del_completed=1, del_scheduled=3`، `676Mi` RAM آزاد (`Swap: 801Mi / 2.0Gi`)، `14G` دیسک آزاد (`81%`).
  - موارد صادقانه تاییدنشده در این اجرا: `go test -race` (`SKIPPED_CGO`), تست WS close code `4002`/`4001` و SSE `>95s` (`BLOCKED_NEEDS_AUTH_TOKEN`).

---

## یادداشت برنچ محلی wave5-hardening (ادغام‌نشده در main)

موارد زیر روی برنچ محلی wave5-hardening پیاده‌سازی و تست شدند (بدون push / بدون تغییر روی main یا سرور زنده):
- ista-backend (91096b9، 5e21d8):
  - NEW-06: presigned GET کوتاه‌مدت (10m + ttachment) با fail-closed و حذف document_url خام از snapshot ادمین (has_document).
  - NEW-33: اجبار https:// برای ARVAN_ENDPOINT و ARVAN_PUBLIC_BASE_URL فقط در APP_ENV=production.
  - INFRA-11: جایگزینی wildcard *.coffevista.ir/*.cafevista.ir با WS_ALLOWED_ORIGINS دقیق (پیش‌فرض شامل دامنه‌های زنده تاییدشده؛ نیازمند به‌روزرسانی .env VPS پیش از دیپلوی).
  - ۶ شکاف Telegram-parity: reuse detection واقعی روی refresh token، پاس دادن username/phone در ChangePassword، cooldown ۲۴ ساعته SESSION_TOO_NEW روی ۶ عملیات حساس (با معافیت کاربر تک‌نشستی)، ابطال سایر نشست‌ها در Set2FAPassword (immediate) و Remove2FAPassword، رد device_id mismatch در RotateRefreshToken، و لاگ خطاهای revocation/alert.
- ista_native (daa4774b):
  - INFRA-16: محدودسازی poolakey فقط به azaarImplementation از طریق BazaarBillingBridge؛ کامپایل هر ۳ flavor (productionDirect، productionMyket، productionBazaar) و تست‌های :feature:profile:testDebugUnitTest + :app:testProductionDirectDebugUnitTest pass.
