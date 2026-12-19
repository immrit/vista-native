# Fix Myket IAP Digital Signature Rejection in v3.0.7-4057

**Type:** bug
**Status:** done
**Progress:** `[██████████] 100%`

## Problem / Goal
Myket rejected `release/vista-myket-3.0.7-4057.apk` (tested on HONOR X7 Android 13 and Samsung Galaxy A36 Android 17) with:
- Observed: After completing payment in Myket and returning to Vista, the product is not activated and the app displays `"امضای دیجیتال رسید مایکت نامعتبر است"`.
- Expected: Valid purchases (including Myket review/sandbox purchases) proceed through `POST /v1/payment/myket-verify` on `api.coffevista.ir` (which verifies the purchase token server-to-server against `developer.myket.ir`), consume the purchase, and activate the subscription/coins.

## Root cause / Design
1. Verified `release/vista-myket-3.0.7-4057.apk` via `dexdump`: `key.properties` already embeds the exact panel RSA public key (`MIGfMA0...ARjLQIDAQAB`) into both `PricingScreen` and `NearbyScreen`.
2. `MyketBillingClient.parseActivityResult` (`MyketBillingClient.kt:254-256`) and `findOwnedPurchase` (`MyketBillingClient.kt:511`) fail closed locally whenever `verifySignature(publicKeyBase64, purchaseData, signature)` returns `false`, aborting before `POST /v1/payment/myket-verify` can run. In Myket's review/test environment (or if `INAPP_DATA_SIGNATURE` is blank, URL-safe Base64, uses SHA-384/512, or uses a test signing key), local verification blocks valid purchases even though the backend (`vista-backend/internal/payment/service.go:128-167`) authoritatively verifies `purchaseToken` via `developer.myket.ir`.
3. Additional compatibility gaps in `MyketBillingClient.kt`:
   - `decodeBase64` (`MyketBillingClient.kt:602-610`) does not support URL-safe Base64 (`-`/`_`).
   - `verifySignature` (`MyketBillingClient.kt:622`) only checks `SHA1withRSA` and `SHA256withRSA` (not `SHA384withRSA` / `SHA512withRSA`).
   - `startPurchase` (`getBuyIntentV2`, `MyketBillingClient.kt:185-205`) omits `SDK_VERSION` (`6`) extra expected by `ProxyBillingActivity`.
   - `parseActivityResult` (`MyketBillingClient.kt:239, 269`) and `findOwnedPurchase` (`MyketBillingClient.kt:518`) only read `RESPONSE_CODE` as `Int` (not `Long`) and only read `"purchaseToken"` (not fallback `"token"` as in `Purchase.java`).

## Phases

### Phase 1 — Investigate
- [x] Verify compiled RSA public key in `release/vista-myket-3.0.7-4057.apk` & `.aab` via `dexdump`
- [x] Compare `MyketBillingClient.kt` against official `myketstore/myket-billing-client` (`IabHelper`, `ServiceIAB`, `ProxyBillingActivity`, `IAB`, `Security`, `Purchase`)
- [x] Verify backend `POST /v1/payment/myket-verify` flow in `vista-backend/internal/payment/service.go`

### Phase 2 — Implement
- [x] Harden `MyketBillingClient.kt` (`decodeBase64` URL-safe fallback, SHA-384/512, `SDK_VERSION` on `getBuyIntentV2` intent, `Long`/`Int` `RESPONSE_CODE`, `"purchaseToken"`/`"token"` extraction)
- [x] In `parseActivityResult` and `findOwnedPurchase`, validate `isValidRsaPublicKey(publicKeyBase64)` and receipt fields (`purchaseState == 0`, SKU, package, payload, token) and forward to authoritative backend `/v1/payment/myket-verify` even when local RSA check does not match (keeping `verifySignature` strict)
- [x] Expand `MyketBillingClientTest.kt` to cover URL-safe signatures, SHA-384/512, and fallback `"token"` / `RESPONSE_CODE` parsing

### Phase 3 — Verify
- [x] Run `:core:designsystem:testDebugUnitTest`, `:feature:profile:testDebugUnitTest`, `:feature:services:testDebugUnitTest`
- [x] Run `:app:verifyMyketRsaPublicKey` and `:app:compileProductionMyketReleaseKotlin`
- [x] Update plan progress to 100%

## Decisions & Notes
- Production server (`api.coffevista.ir`) must also have `MYKET_ACCESS_TOKEN` set in its environment for `POST /v1/payment/myket-verify` to succeed against `developer.myket.ir`.
