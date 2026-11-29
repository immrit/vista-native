# Profile & Account Details Redesign (Telegram + Threads/X Craftsmanship)

**Type:** ui
**Status:** done
**Progress:** `[██████████] 100%`

## Problem / Goal
Both the Profile screens (`OwnProfileScreen`, `OtherUserProfileScreen`, `ProfileParityComponents`) and Account Details (`AccountDetailsScreen`) look dated/generic compared to Vista's modern Liquid Glass chat design:
1. Profile uses a flat rectangular blur app bar, an old 2018 Instagram header layout (avatar squeezed next to 3 numbers, floating cyan note box pushing alignment off, raw yellow `V` oval, flat `8.dp` gray buttons, an off-palette purple-gradient AI button, and a static tab indicator).
2. Account Details stacks 5 repetitive Material cards with hardcoded light pastel icon backgrounds (`#DBEAFE`, `#FEF3C7`) that glare on dark mode, a cheesy bottom gradient line, a fake hardcoded `"۰"` username-change row, and leaves the bottom navigation bar visible over its bottom cards.

## Root cause / Design
Adopt a restrained, human-crafted aesthetic combining **Telegram's Liquid Glass & Grouped Inset Lists** with **Threads/X editorial typography** — zero AI tropes (no neon gradients, no fake data, no cluttered boxes):
- **Profile (`OwnProfileScreen.kt`, `OtherUserProfileScreen.kt`, `ProfileParityComponents.kt`, `ProfileAiVibeBottomSheet.kt`):**
  - Replace the rectangular top bar with floating Liquid Glass circular pills (`vistaGlass(..., CircleShape)`) over `vistaGlassHalo(fromTop = true)` fade.
  - Editorial RTL identity hero: bold `22.sp` full name + verified badge + sleek monochrome/gold premium monogram on the start (right), `@username` + compact tappable member-order pill (`#128 ›`) underneath, and `80.dp` avatar with attached glass `ProfileNoteBubble` on the end (left).
  - Clean inline Threads/X stats strip (`۱۸ دنبال‌کننده · ۷ دنبال‌شونده · ۱ پست`) with bold numerals and subtle tap ripple.
  - Pill action bar (`RoundedCornerShape(22.dp)`, `42.dp` height) with true hierarchy: high-contrast solid primary CTA (`ویرایش پروفایل` / `دنبال کردن`), hairline-bordered tonal secondary pill (`اشتراک‌گذاری` / `پیام`), and a restrained theme-matched `VistaAiProfileButton` pill.
  - Refined `ProfileHighlightsRow` (`60.dp` hairline rings) and spring-animated sliding indicator `ProfileTabStrip` with icon + Persian label (`پست‌ها`, `کلیپ‌ها`, `موزیک`).
- **Account Details (`AccountDetailsScreen.kt`):**
  - Hide floating bottom bar via `LocalBottomBarVisibility` while open + handle `navigationBarsPadding()`.
  - Full-bleed Telegram-style hero (centered `88.dp` avatar with subtle tier-tinted ambient radial glow, bold name + badge, tappable `@username` copy chip) beneath a floating Liquid Glass top bar (`vistaGlassHalo` + circular Back & 3D Vista ID Card buttons).
  - Grouped Inset List architecture (Telegram/iOS style, `20.dp` radius, `0.5.dp` inset dividers, dark-safe low-opacity icon tints instead of white boxes).

## Phases

### Phase 1 — Investigate
- [x] Inspect `OwnProfileScreen.kt`, `OtherUserProfileScreen.kt`, `ProfileParityComponents.kt`, `ProfileAiVibeBottomSheet.kt`, `AccountDetailsScreen.kt`, `VistaIdCardDialog.kt`
- [x] Capture current live emulator screenshots of Profile & Account Details

### Phase 2 — Implement
- [x] Redesign `ProfileAiVibeBottomSheet.kt` (`VistaAiProfileButton`) & `ProfileParityComponents.kt` (`ProfileHeader`, `ProfileNoteBubble`, `ProfileAvatar`, `MemberOrderBadge`, `ProfileTabStrip`, `ProfileHighlightsRow`)
- [x] Upgrade `OwnProfileScreen.kt` & `OtherUserProfileScreen.kt` top bars (`vistaGlassHalo` + circular `vistaGlass` pills), pill action buttons, and updated loading skeleton
- [x] Redesign `AccountDetailsScreen.kt` (hide bottom bar, floating glass top bar + halo, Telegram hero + grouped inset passport sections + 3D Vista ID card trigger)

### Phase 3 — Verify
- [x] Compile & run unit tests (`:feature:profile:testDebugUnitTest`) and install `:app:installBetaDirectDebug`
- [x] Capture and inspect live emulator screenshots of Profile & Account Details in both Dark & Light modes (RTL)
