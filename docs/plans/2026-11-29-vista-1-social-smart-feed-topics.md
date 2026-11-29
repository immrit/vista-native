# Vista-1 Social Smart Feed, Hashtag-Free Topic Classification & AI Auto-Sorted Tabs — Live Progress Report

- **Status:** `done`
- **Started:** `2026-11-29`
- **Completed:** `2026-11-29`
- **Repositories:** `E:\vista-ai` · `E:\vista-backend` · `E:\vista-manager` · `E:\vista-web` · `E:\vista_native`

## Progress

```text
Overall Progress: [██████████] 100%  (6 / 6 Phases Completed)
```

---

## Phase 1: `E:\vista-ai` — Vista-1 Social Post Topic & Cleanliness Classifier
- [x] Add `SocialTopicCatalogItem`, `SocialPostClassifyRequest`, `SocialPostClassifyBatchRequest` to `app/schemas.py`
- [x] Add `classify_post_topics_locally` (hashtag-free Persian/English + semantic vector + cleanliness scoring) in `app/vista/social_brain.py`
- [x] Add `classify_public_post` in `app/vista/social.py` and register `/v1/vista/social/classify-post` & `/classify-posts` in `app/main.py`
- [x] Add & pass `tests/test_social_feed_classifier.py` and full `vista-ai` pytest suite (`74 passed`)

## Phase 2: `E:\vista-backend` — Challenge/Trend Config, Classifier Integration, AI Auto-Sorted Tabs & Smart Feed/Explore
- [x] Extend `FeedTopicConfig` (`badge_text`, `is_challenge`, `starts_at`, `ends_at`, `ai_description`, `ai_boost`, `auto_sort_locked`) in `internal/system/remote_config.go`
- [x] Add `ClassifyPostAgainstTopics`, `VistaSocialClassifier` client, `post_intelligence` topic_keys/cleanliness migration, `ReclassifyRecentPostsForTopics`, `topic_tab_open` & `GetUserTopicAffinityScores` in `internal/intelligence/`
- [x] Upgrade `internal/posts/` (`GetFeedTopicsForUser` AI auto-sorting, `/v1/feed/topics` user personalization, `ToggleLike`/`ToggleSave` affinity hooks, hashtag-free `topic_keys` + cleanliness + topic diversity in `queryRankedFeed`)
- [x] Add `/api/v1/admin/intelligence/reclassify-topics` in `internal/admin/` and wire providers in `cmd/api/main.go`
- [x] Add & pass Go tests (`internal/posts`, `internal/system`, `internal/intelligence`, `internal/admin`, `internal/httpapi` + `go build ./cmd/api`)

## Phase 3: `E:\vista-manager` — Admin Challenge/Trend & AI Topic Studio
- [x] Extend `FeedTopicConfig` & add `reclassifyFeedTopics()` in `src/lib/remoteConfigApi.ts`
- [x] Upgrade `FeedTopicsEditor.tsx` with Challenge/Trend quick-add, Vista-1 Social reclassify button, schedule inputs, badge & AI description fields
- [x] Verify TypeScript (`npx tsc --noEmit` exit 0)

## Phase 4: `E:\vista-web` — AI Auto-Sorted Feed Tabs, Challenge Badges & Smart Explore
- [x] Extend types & APIs in `SystemControlContext.tsx` & `backendApi.ts`
- [x] Upgrade `src/app/feed/page.tsx` with personalized `/v1/feed/topics`, Vista AI auto-sort toggle, Challenge badges & `topic_tab_open` tracking
- [x] Upgrade `src/app/explore/page.tsx` with Vista AI personalized topic/challenge filter chips
- [x] Verify TypeScript (`npx tsc --noEmit` exit 0)

## Phase 5: `E:\vista_native` — Android AI Auto-Sorted Tabs, Challenge Badges & Smart Explore
- [x] Update `app_preferences.proto`, `SettingsPreferenceStore.kt`, and `BootstrapStatusClient.kt`
- [x] Upgrade `feature/feed` (`FeedDto`, `FeedRepository`, `OfflineFirstFeedRepository`, `FeedViewModel`, `FeedScreen`) with personalized AI tab order, Challenge badges, Vista AI toggle, and `topic_tab_open` tracking
- [x] Upgrade `feature/search` (`SearchApi`, `SearchDto`, `SearchModels`, `SearchRepository`, `DefaultSearchRepository`, `SearchViewModel`, `SearchScreens`) with AI Explore topic/challenge filter strip
- [x] Add & update Android unit tests (`SettingsPreferenceStoreTest`, `FeedViewModelTest`, `SearchViewModelTest`, `DefaultSearchRepositoryTest`)

## Phase 6: End-to-End Verification & Visual Inspection
- [x] Run `vista-ai` pytest, `vista-backend` go test, `vista-manager` tsc, `vista-web` tsc, and Android Gradle unit tests
- [x] Build & install `:app:installBetaDirectDebug` on `emulator-5554`
- [x] Inspect Dark & Light mode live screenshots (Feed tabs, Customize sheet Vista AI toggle, Explore screen)
- [x] Mark report `100%` (`done`)

## Verification Summary
- **`E:\vista-ai`**: `tests\test_social_feed_classifier.py` + full suite -> `74 passed`.
- **`E:\vista-backend`**: `go test ./internal/posts/... ./internal/system/... ./internal/intelligence/... ./internal/admin/... ./internal/httpapi/...` + `go build ./cmd/api` -> PASSED (exit `0`).
- **`E:\vista-manager`**: `npx tsc --noEmit` -> PASSED (exit `0`).
- **`E:\vista-web`**: `npx tsc --noEmit` -> PASSED (exit `0`).
- **`E:\vista_native`**:
  - `:core:datastore:testDebugUnitTest`: `17` tests (`0` failures, `0` skipped)
  - `:core:network:testDebugUnitTest`: `22` tests (`0` failures, `0` skipped)
  - `:feature:search:testDebugUnitTest`: `31` tests (`0` failures, `0` skipped)
  - `:feature:feed:testDebugUnitTest`: `162` tests (`1` pre-existing failure: `PostMediaUploadResilienceTest > forLargeMediaUploadDisablesTotalCallTimeoutAndPreservesProxy`; all new/other `161` tests passed)
  - `:app:installBetaDirectDebug`: Installed cleanly on `emulator-5554` (`Medium_Phone(AVD) - 13`) and visually verified in Dark & Light modes (`01_feed_dark.png`, `02_customize_topics_dark.png`, `03_feed_light.png`, `04_explore_light.png`, `05_explore_dark.png`).
