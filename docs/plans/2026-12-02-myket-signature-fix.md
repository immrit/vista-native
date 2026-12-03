# Fix Myket IAP Digital Signature Verification Failure

**Type:** bug
**Status:** in-progress
**Progress:** `[█████████░] 90%`

## Problem / Goal
Myket rejected the submission (`vista-myket-3.0.5-4055`) with:
- Observed: After a successful payment in Myket on HONOR X7 (Android 13) and returning to the app, the purchased product is not activated and the app shows `"امضای دیجیتال رسید مایکت نامعتبر است"`.
- Expected: Myket purchase receipt signature is verified with Myket's RSA public key, then verified against `POST /v1/payment/myket-verify` on the backend, consumed via `MyketBillingClient.consumePurchase`, and the product/coins are activated.

## Root cause / Design
1. **Primary Root Cause (`key.properties:5`):**
   - `e:\vista_native\key.properties` sets `myketPublicKey=5733aefe-49ec-4648-bd9f-c981e073c02f`.
   - `5733aefe-49ec-4648-bd9f-c981e073c02f` is a 36-character UUID (Myket's server-to-server `X-Access-Token` / `MYKET_ACCESS_TOKEN`), **not** a Base64-encoded X.509 RSA public key.
   - `app/build.gradle.kts:101-105` injects this value into `BuildConfig.MYKET_RSA_PUBLIC_KEY` -> `FoundationModule.kt:68` -> `MyketBillingClient` (`PricingScreen.kt:276`, `NearbyScreen.kt:214`).
   - `MyketBillingClient.verifySignature` (`MyketBillingClient.kt:589-592`) attempts `Base64.decode(base64PublicKey.trim(), Base64.DEFAULT)` + `X509EncodedKeySpec`, which fails (`IllegalArgumentException` on `-`), returns `false`, and causes `parseActivityResult` (`MyketBillingClient.kt:254-256`) to return `"امضای دیجیتال رسید مایکت نامعتبر است."` on every single purchase.
2. **Backend check (`vista-backend`):**
   - `vista-backend/internal/payment/service.go:146-152` requires `MYKET_ACCESS_TOKEN` on the backend server for `POST /v1/payment/myket-verify`; `e:\vista-backend\.env` currently has `BAZAAR_*` keys and no `MYKET_ACCESS_TOKEN`, so the production server env should also be confirmed.
3. **Code hardening & build guard:**
   - Normalize PEM headers/quotes/whitespace in `MyketBillingClient.verifySignature` and add JVM-compatible Base64 decoding for thorough unit testing.
   - Add a build-time Gradle guard in `app/build.gradle.kts` (`verifyMyketRsaPublicKey`) so non-blank `myketPublicKey` values are validated as real X.509 RSA public keys during Myket builds (while leaving blank CI values allowed).
   - Use `rememberSaveable` for `pendingMyketSku` and `pendingMyketPayload` in `PricingScreen.kt` and `NearbyScreen.kt` so Activity recreation during external store checkout does not lose pending purchase context.

## Phases

### Phase 1 — Investigate
- [x] Locate exact error message `"امضای دیجیتال رسید مایکت نامعتبر است."` in `MyketBillingClient.kt:255`
- [x] Trace key injection chain (`key.properties` -> `app/build.gradle.kts` -> `FoundationModule.kt` -> `PricingScreen.kt` / `NearbyScreen.kt` -> `MyketBillingClient.kt`)
- [x] Check backend contract (`vista-backend/internal/payment/service.go`) and emulator environment (`emulator-5554`)

### Phase 2 — Implement
- [x] Harden `MyketBillingClient.verifySignature` (PEM/whitespace normalization + unit-testable Base64 decoding) and add `MyketBillingClientTest`
- [x] Add build-time RSA key validation task in `app/build.gradle.kts` for Myket builds
- [x] Use `rememberSaveable` for `pendingMyketSku` and `pendingMyketPayload` in `PricingScreen.kt` and `NearbyScreen.kt`
- [x] Replace `myketPublicKey` in `key.properties` with the real Myket RSA Public Key from the user

### Phase 3 — Verify
- [x] Run `:core:designsystem:testDebugUnitTest`, `:feature:profile:testDebugUnitTest`, `:feature:services:testDebugUnitTest`
- [x] Build `productionMyketRelease` with real RSA key and verify APK
- [ ] Test live purchase flow on `emulator-5554` with user logged into Myket & Vista

## Decisions & Notes
- `vista_native` is native Kotlin/Compose (multi-module Gradle), not Flutter; verification uses Gradle unit tests, Myket release compilation, and emulator testing.
- Do not break `.github/workflows/android-ci.yml` where `MYKET_RSA_PUBLIC_KEY` is intentionally empty in CI.
