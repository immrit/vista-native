# Profile message button loading state

**Type:** ui
**Status:** done
**Progress:** `[██████████] 100%`

## Problem / Goal
On `OtherUserProfileScreen`, tapping the "پیام" button triggers an asynchronous conversation lookup/creation in `AppNavGraph` (`chatRepository.findConversationByPeer` / `createConversation`) with no loading feedback or click guard. While waiting for the network/DB call, users can tap repeatedly, launching duplicate chat creation/navigation calls.

## Root cause / Design
- **Root cause:** `OtherUserProfileScreen.kt:690` renders `ProfileActionButton(label = "پیام", onClick = onMessage)` with no `pending`/`loading` state, and `AppNavGraph.kt:1254-1273` launches `coroutineScope.launch { ... }` directly on every click without a guard.
- **Design:**
  - Extend `ProfileActionButton` in `OwnProfileScreen.kt` with `loading: Boolean = false` to render a `CircularProgressIndicator` (`18.dp`, `strokeWidth = 2.dp`, `contentColor`), disable clicks (`enabled = !pending && !loading`), suppress press-scale animation, and set semantic `stateDescription = "در حال انجام"`.
  - Add `isMessageLoading: Boolean = false` to `OtherUserProfileScreen`, `OtherUserProfileContent`, and `OtherProfileActions`, wiring it to the "پیام" `ProfileActionButton` (and guarding `onNoteClick`).
  - Track `isOpeningChat` in `AppNavGraph.kt` (`remember(userId)`), ignore duplicate clicks while `isOpeningChat == true`, pass `isMessageLoading = isOpeningChat`, and reset `isOpeningChat = false` in `finally` (keeping a short 450ms hold on successful navigation so the button stays in loading state during the exit transition).

## Phases

### Phase 1 — Investigate
- [x] Locate profile message button and trace layer chain (`OtherUserProfileScreen.kt`, `OwnProfileScreen.kt`, `AppNavGraph.kt`)
- [x] Check existing `VistaButton` loading patterns and siblings

### Phase 2 — Implement
- [x] Add `loading` state support to `ProfileActionButton` in `OwnProfileScreen.kt`
- [x] Pass `isMessageLoading` through `OtherUserProfileScreen.kt` and guard `onNoteClick`
- [x] Add `isOpeningChat` state and duplicate-click guard in `AppNavGraph.kt`

### Phase 3 — Verify
- [x] Compile and run unit tests for `:feature:profile` and `:app`
- [x] Verify RTL, dark/light theme, and no duplicate navigation on rapid taps

## Decisions & Notes
- `ChatScreens.kt:8203` also has a `ProfileActionButton("پیام", ...)` inside the in-chat profile sheet, which only calls `onDismiss` (synchronous return to the open chat) and needs no loading state.
