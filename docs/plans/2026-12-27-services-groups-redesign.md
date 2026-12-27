# Fix & Redesign Services Top Groups Section

**Type:** bug + ui + feature
**Status:** done
**Progress:** `[██████████] 100%`

## Problem / Goal
1. **Bug:** In Services → Groups (`برترین گروه‌ها`), tapping a group dumped the user into a broken empty DM screen (`پیام‌ها` / `آخرین بازدید به تازگی` / `هنوز پیامی نیست`) instead of opening a group preview/join flow or opening the group chat for existing members.
2. **Bug:** Group #1's avatar URL returns HTTP 404, leaving a blank black space because `AsyncImage` had no placeholder/fallback or `ContentScale.Crop`.
3. **Bug:** `GET /v1/services-hub/top-groups` did not return `invite_code` or `max_members` (even though `vista-backend` already reads `invite_code` from ScyllaDB in `group_ranking_job.go`), so clients could not preview/join public groups by invite code directly from the leaderboard.
4. **Redesign:** `TopGroupsScreen` looked dated compared to Vista's modern dark glassmorphism social UI (harsh bright cyan box with raw yellow trophy icon, generic Material 3 FilterChips, plain rows without clear member/join affordance, missing pull-to-refresh, missing create-group entry point, missing join-by-invite-link flow, missing preview sheet).

## Root cause / Design
- **Root cause chain (traced & verified on emulator):**
  - `TopGroupsScreen.kt:317` called `onGroupClick(group.id)`.
  - `VistaShell.kt:884-891` blindly ran `selectTab(ShellTab.Chat); navController.navigate(ShellRoutes.chatDetail(groupId))` without checking membership or setting `activeChatTitle`.
  - `MessagesViewModel.kt:398-401` saw `conversation == null` in local DB, treated `groupId` as a DM peer ID, and opened a blank DM screen while backend `GET /v1/chat/groups/{id}` enforces membership (`ensureGroupMember`).
  - `TopGroupsScreen.kt:405-412` used `AsyncImage` with no `placeholder`/`error`/`ContentScale.Crop`.
  - `vista-backend/internal/system/group_ranking_job.go` already selected `invite_code` and `invite_enabled` but omitted `invite_code` and `max_members` from `TopGroup`.
- **Implemented solution:**
  1. **Backend (`vista-backend`):** Added `invite_code` and `max_members` to `TopGroup` in `internal/serviceshub/models.go` and `internal/system/group_ranking_job.go`. Verified with `go build`.
  2. **Chat & Services data layers (`vista_native`):**
     - Added optional `inviteCode` / `maxMembers` to `TopGroupDto` / `TopGroup` and `TopGroupPreview` domain model.
     - Added `GET v1/chat/groups/invite/{code}` (`previewGroupInvite`) and hardened invite code/link extraction (strips query/fragment/trailing slashes) in `ChatApi`, `ChatModels`, `ChatRepository`, and `OfflineFirstChatRepository`.
     - Added `group` nav argument to `ChatNewMessageRoute` and `NewMessageViewModel` so `ساخت گروه` opens directly in Group creation mode (`گروه جدید`).
     - Wired `ShellTopGroupsActions` through `ShellFeatureContent`, `VistaShell`, and `AppNavGraph` (reactive `memberGroupIds` from Room, real `activeChatTitle` when opening group chats, `previewGroupInvite`, `joinGroup`, and `onCreateGroup`).
  3. **Redesigned `TopGroupsScreen.kt`:**
     - Modern Vista glass scaffold with pull-to-refresh, top-bar actions (`کد دعوت` & `ساخت گروه`).
     - Refined matte glass hero card with ambient cyan/gold glow, live stats (`گروه` / `عضو فعال`), and `ساخت گروه` + `کد دعوت` buttons.
     - Sleek search field & animated pill filters (`همه`, `پرامتیازترین`, `ویژه و تأییدشده`).
     - Top-3 podium showcase (when 3+ groups & unfiltered) + modern ranked list cards with deterministic monogram gradient avatar fallbacks (`SubcomposeAsyncImage` + `ContentScale.Crop`), gold/silver/bronze rank rings, Persian digits, membership badge (`باز کردن` vs `عضویت`).
     - `GroupPreviewBottomSheet`: shows live invite preview (with capacity bar, `isFull`, `isMember`, `inviteEnabled`) when `inviteCode` is available; cleanly falls back to an inline invite code/link input against the live server when production omits `invite_code` yet. Never dumps users into a broken DM screen.
     - `InviteCodeBottomSheet`: dedicated invite link/code checker & joiner with 1-tap clipboard paste.
     - Shimmer loading skeleton + `VistaViuStateIllustration` empty/error states.

## Phases

### Phase 1 — Investigate
- [x] Locate Services & TopGroups files and trace full navigation chain
- [x] Verify live `api.coffevista.ir/v1/services-hub/top-groups` response & avatar HTTP status (404!)
- [x] Reproduce bug live on `emulator-5554` (confirmed blank DM screen "پیام‌ها")
- [x] Check `vista-backend` handlers (`serviceshub` + `chat` + `group_ranking_job.go`)

### Phase 2 — Implement
- [x] Update `vista-backend` (`internal/serviceshub/models.go` & `internal/system/group_ranking_job.go`)
- [x] Add `previewGroupInvite` & `GroupInvitePreview` to `feature/chat` and `inviteCode` / `maxMembers` to `feature/services`
- [x] Wire `ShellTopGroupsActions` & `ChatNewMessageRoute(group=...)` through `feature/shell`, `NewMessageViewModel`, and `AppNavGraph`
- [x] Redesign `TopGroupsScreen.kt` with modern Vista glass UI, podium, avatar fallbacks, pull-to-refresh, preview sheet, invite sheet, and create-group action

### Phase 3 — Verify
- [x] `go build ./internal/serviceshub/... ./internal/system/...` in `vista-backend` = 0 errors
- [x] `:feature:services:clean :app:assembleBetaDirectDebug` = BUILD SUCCESSFUL
- [x] Installed & tested live on `emulator-5556`:
  - Services → Groups renders redesigned UI cleanly with monogram avatar fallback for 404 image
  - Tapping a group opens Group Preview & Join bottom sheet (NO broken DM screen!)
  - Filter `ویژه و تأییدشده` filters accurately while preserving original rank #2
  - Invite Code sheet hits live `api.coffevista.ir/v1/chat/groups/invite/test123` and renders Persian server error (`لینک دعوت یافت نشد`) cleanly
  - `ساخت گروه` opens `گروه جدید` directly in group creation mode
  - Zero crashes in logcat (`AndroidRuntime:E` / `FATAL:E` empty)

## Decisions & Notes
- Once `vista-backend` changes (`invite_code` + `max_members` in `TopGroup`) are deployed to `api.coffevista.ir`, 1-tap preview & join from the leaderboard activates automatically with zero client update required.
- Note existing uncommitted changes in unrelated files (`VistaGlassChrome.kt`, `VistaLocationPickerSheet.kt`, `PublishConfigSheet.kt`, `StoryDynamicWidgetSheets.kt`) were left untouched.
