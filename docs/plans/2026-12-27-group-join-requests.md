# Group Join Requests (Approval-Based Entry)

**Type:** feature + security + ui
**Status:** done
**Progress:** `[██████████] 100%`

## Problem / Goal
Replace public `invite_code` exposure on the Top Groups leaderboard with a proper approval-based **join request** workflow:
- Regular users can submit a **join request** (with an optional short note) for any public group from Services → Top Groups (and see live status: `none` / `pending` / `rejected` / `member`, plus cancel a pending request).
- Group **admins and creators** (`is_admin` / `created_by`) can view pending join requests inside **GroupDetailsScreen** (with badge count), **approve** (adds member, emits SSE `conversation` event to requester), or **reject** them.
- `TopGroup` no longer leaks private `invite_code` publicly.

## Root cause / Design
### Backend (`vista-backend`)
- Revert `invite_code` from `TopGroup` in `internal/serviceshub/models.go` and `internal/system/group_ranking_job.go` (keep `max_members`).
- Add 2 ScyllaDB tables in `internal/chat/repository.go`:
  - `group_join_requests_by_conversation` (`PRIMARY KEY (conversation_id, user_id)`)
  - `group_join_requests_by_user` (`PRIMARY KEY (user_id, conversation_id)`)
- Add `EventGroupJoinRequest = "group_join_request"` to `internal/chat/hub.go`.
- Add `internal/chat/group_join_requests.go` with repo, service, and HTTP handlers:
  - `POST /v1/chat/groups/{id}/join-request` (submit / re-submit after rejection)
  - `DELETE /v1/chat/groups/{id}/join-request` (cancel own pending request)
  - `GET /v1/chat/groups/{id}/join-request/status` (own status for group)
  - `GET /v1/chat/groups/join-requests/mine` (all own pending requests for TopGroups badges)
  - `GET /v1/chat/groups/{id}/join-requests` (admin/creator list of pending requests enriched with `username`, `avatar`)
  - `POST /v1/chat/groups/{id}/join-requests/{userId}/approve` (admin/creator approve → `AddGroupMembers` + SSE `conversation` + SSE `group_join_request`)
  - `POST /v1/chat/groups/{id}/join-requests/{userId}/reject` (admin/creator reject → SSE `group_join_request`)

### Android Client (`vista_native`)
- **Data/Domain (`feature/chat`):**
  - Add DTOs + endpoints in `ChatApi.kt` for all 7 join-request routes.
  - Add `GroupJoinRequest` & `MyGroupJoinRequest` & `GroupJoinRequestStatus` domain models in `ChatModels.kt`.
  - Add methods in `ChatRepository.kt` and `OfflineFirstChatRepository.kt`.
- **Services Top Groups (`feature/services` + `AppNavGraph`):**
  - Remove `inviteCode` expectation from `TopGroups` preview flow (keep invite-link sheet as secondary option for users who already hold an invite link).
  - Show live status pills on group rows: `باز کردن` (member), `در انتظار تأیید` (pending), `درخواست عضویت` (available).
  - Update `GroupPreviewBottomSheet` to show:
    - Member → `ورود به گروه`
    - Pending → `درخواست شما ثبت شده` status card + `لغو درخواست` button
    - Rejected → gentle note + ability to re-send request
    - None → optional note input (`یادداشت برای مدیر گروه...`) + **`ارسال درخواست عضویت`** primary button!
  - Handle live-server-before-deploy gracefully (clear message if server returns 404/endpoint not yet deployed, never crashes or opens blank DM).
- **Admin/Moderator Review UI (`GroupDetailsScreen.kt` + `MessagesViewModel.kt` + `ChatScreens.kt`):**
  - Add `groupJoinRequests` / `isJoinRequestsLoading` to `MessagesUiState` and load them when `isAdmin`.
  - Add `approveGroupJoinRequest(userId)` & `rejectGroupJoinRequest(userId)` in `MessagesViewModel`.
  - In `GroupDetailsScreen.kt`, show a prominent **"درخواست‌های عضویت"** section (with live pending count pill!) for admins/creators with each requester's avatar, name, optional note, and crisp **`تأیید`** / **`رد`** buttons.

## Phases
### Phase 1 — Backend
- [x] Revert `invite_code` from `TopGroup` (keep `max_members`)
- [x] Add ScyllaDB tables + `EventGroupJoinRequest`
- [x] Create `internal/chat/group_join_requests.go` + wire routes in `handlers.go`
- [x] Verify `go build ./internal/chat/... ./internal/serviceshub/... ./internal/system/...`

### Phase 2 — Android Data & Navigation
- [x] Add join-request DTOs, API methods, domain models, and repository impl in `feature/chat`
- [x] Add `groupJoinRequests` state & approve/reject actions to `MessagesViewModel` & `ChatScreens`
- [x] Wire join-request actions in `AppNavGraph` & `TopGroupsScreen`

### Phase 3 — Android UI
- [x] Update `TopGroupsScreen.kt` (request status pills + note + Submit/Cancel Request in preview sheet)
- [x] Add **"درخواست‌های عضویت"** admin/moderator review panel in `GroupDetailsScreen.kt`

### Phase 4 — Verify
- [x] `:app:assembleBetaDirectDebug` = BUILD SUCCESSFUL (0 errors)
- [x] Tested live on `emulator-5554`:
  - Services → Groups renders `درخواست ›` pill on non-member groups with monogram avatar fallback
  - Tapping a group opens the clean Group Preview & Join Request bottom sheet with optional note and `ارسال درخواست عضویت`
  - Tapping `ارسال درخواست عضویت` hits the live server and handles the pre-deploy response cleanly with zero crash
  - Zero crashes in logcat (`AndroidRuntime:E` / `FATAL:E` empty)
