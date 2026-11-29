# Vista X-Style Feed Topics & Full UI Unification — Live Progress Report

- **Status:** `done`
- **Started:** `2026-11-28`
- **Completed:** `2026-11-29`
- **Repositories:** `E:\vista-backend` · `E:\vista-manager` · `E:\vista-web` · `E:\vista_native`

## Progress

```text
Overall Progress: [██████████] 100%  (5 / 5 Phases Completed)
```

---

## Phase 1: Backend (`E:\vista-backend`) — Remote Feed Topics & Filtered Feeds
- [x] Add `FeedTopicConfig` and `FeedTopics` defaults/normalization to `internal/system/remote_config.go`
- [x] Add `FeedFilter`, `GetFeedFiltered`, `ExploreFeedFiltered`, and `queryRankedFeedFiltered` to `internal/posts/repository.go`
- [x] Add `FeedTopicDef`, `SetFeedTopicsProvider`, `GetFeedTopics`, `ResolveFeedFilter`, `/v1/feed/topics`, and filtered `/v1/feed` & `/v1/explore` in `internal/posts/service.go` & `handlers.go`
- [x] Wire `SetFeedTopicsProvider` & route registration in `internal/httpapi/router.go` & `cmd/api/main.go`
- [x] Add & pass Go unit tests (`go test ./internal/posts/... ./internal/system/... ./internal/httpapi/...`)

## Phase 2: Admin Panel (`E:\vista-manager`) — Live Topic Controls
- [x] Add `FeedTopicConfig` & `ui.feed_topics` to `src/lib/remoteConfigApi.ts`
- [x] Create `src/components/dashboard/app-control/FeedTopicsEditor.tsx`
- [x] Mount `FeedTopicsEditor` in `src/components/dashboard/app-control/NavCopyPricingTab.tsx`
- [x] Verify TypeScript (`npx tsc --noEmit`)

## Phase 3: Web App (`E:\vista-web`) — X-Style Feed Topic Tabs
- [x] Add `WebFeedTopicConfig` & `feed_topics` to `src/contexts/SystemControlContext.tsx`
- [x] Add filter options & `feedTopics()` to `src/lib/backendApi.ts` and `src/hooks/useInfinitePosts.ts`
- [x] Upgrade `src/app/feed/page.tsx` with X-style horizontally scrollable topic tabs + local pin customization (`vista_pinned_feed_topics`)
- [x] Verify TypeScript (`npx tsc --noEmit`)

## Phase 4: Android Native (`E:\vista_native`) — X-Style Topics & Final UI Unification
### 4A. DataStore, Network & Feed Data Layer
- [x] Extend `app_preferences.proto` & `SettingsPreferenceStore.kt` for pinned feed topics
- [x] Add `RemoteFeedTopic` & `feedTopics` parsing in `BootstrapStatusClient.kt`
- [x] Add `FeedTab` (`FeedRepository.kt`), filtered `FeedApi.kt` & `FeedDto.kt`, Room-namespaced multi-tab cache (`OfflineFirstFeedRepository.kt`), and DI (`FeedDataModule.kt`)

### 4B. X-Style Multi-Topic Feed UI
- [x] Upgrade `FeedViewModel.kt` with per-tab `tabStates`, lazy fetching, Music playlist trigger, and topic customization actions
- [x] Upgrade `FeedScreen.kt` with floating Liquid Glass top bar (`vistaGlassHalo`), scrollable X-style topic tabs, `HorizontalPager`, preserved scroll/playback guards, Music tab `"پخش همه"` pill, Customize Topics modal sheet, `"پست‌های جدید ↑"` pill, and `VistaRollingCount`

### 4C. Final Remaining UI Unification
- [x] Replace remaining raw `Switch` usages (`ChatScreens.kt`, `MusicTrimSheet.kt`, `NearbyPreferencesSheet.kt`) with `VistaSwitch`
- [x] Replace remaining legacy `TabRow` / `ScrollableTabRow` (`ChatScreens.kt`, `GroupDetailsScreen.kt`, `NearbyShopSheet.kt`) with spring pill tabs (`VistaPillTabRow`)
- [x] Upgrade flat/rectangular top bars & palette mismatches (`PostDetailScreen.kt`, `NotificationsScreen.kt`, `ServicesScreen.kt`, `ChatScreens.kt`, `AddPostScreen.kt`, `ActiveSessionsScreen.kt`) and standardize `26.dp` bottom sheets

## Phase 5: End-to-End Verification & Visual Inspection
- [x] Re-run Backend Go tests (`go test -v ./internal/posts/... ./internal/system/... ./internal/httpapi/...` — all 3 packages PASS), Manager `npx tsc --noEmit` (exit 0), and Web `npx tsc --noEmit` (exit 0)
- [x] Run Android unit tests across all touched modules (`:core:datastore`, `:core:network`, `:core:designsystem`, `:feature:profile`, `:feature:shell`, `:feature:services`, `:feature:chat` all PASS; `:feature:feed:testDebugUnitTest` 160/161 PASS including both new Feed topic tests, with 1 pre-existing unrelated failure `PostMediaUploadResilienceTest > forLargeMediaUploadDisablesTotalCallTimeoutAndPreservesProxy` at `PostMediaUploadResilienceTest.kt:35`) + `:app:installBetaDirectDebug` on `emulator-5554` (`ir.coffevista.vista_native.beta`)
- [x] Inspect live `emulator-5554` screenshots in Dark & Light modes across Feed topic tabs (`beta_v2_feed_dark.png`, `beta_v2_music_dark.png`, `beta_v2_feed_light.png`, `beta_v2_music_light.png`), Customize Topics sheet (`beta_customize_dark.png`, `beta_customize_light.png`), Services (`beta_services_dark.png`), and Notifications (`beta_notifications_dark.png`)
- [x] Mark report `100%` (`done`)
