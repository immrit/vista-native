# Vista UI Unification, Telegram Micro-Animations & Performance Upgrade

**Type:** ui
**Status:** done
**Progress:** `[██████████] 100%`

## Problem / Goal
1. The `#128` member order pill in Profile / Account Details uses a blobby rocket icon and saturated blue background (`media_1795884018161_690ff615.png`).
2. Dozens of screens (`SettingsScreen`, `PricingScreen`, `EditProfileScreen`, settings subscreens, `FollowersFollowingScreen`, and legacy screens in `feature/feed`, `feature/services`, `feature/chat`) still use flat `TopAppBar` / old Material cards instead of Vista's unified Telegram + Liquid Glass language.
3. App navigation transitions, switch/press physics, number roll animations, and GPU/ExoPlayer performance need genuine Telegram-grade refinement (`15ms` glass throttle, conditional shell backdrop blur layer, snappy `240ms` slide + instant root-tab crossfade, lazy `ExoPlayer`).

## Phases

### Phase 1 — Investigate & Plan
- [x] Audit `feature/profile`, `feature/shell`, `feature/feed`, `feature/services`, `feature/chat`, and `core/designsystem`
- [x] Document architecture & verification plan

### Phase 2 — Core Design System & Shell Motion/Perf
- [x] Add `VistaMotion.kt` (`VistaMotion`, `vistaPressScale`, `VistaRollingCount`)
- [x] Add `VistaGlassScreenScaffold.kt` (`VistaScreenColors`, `VistaGlassCircleAction`, `VistaGlassScreenScaffold`)
- [x] Upgrade `VistaSwitch.kt` tactile stretch physics and `VistaGlass.kt` 60fps throttle (`15ms`)
- [x] Upgrade `VistaShell.kt` (`useGlassBackdrop`, snappy `240ms` push + `150ms` tab crossfade, tab selection micro-bounce)

### Phase 3 — Profile & Member Chip Polish
- [x] Fix `ic_badge_rocket.xml`, redesign `MemberOrderBadge`, refine `AccountDetailsScreen` hero badge, add `VistaRollingCount` to `ProfileStat`, and make `ProfileParityList` `ExoPlayer` lazy

### Phase 4 — Unify Profile Settings, Pricing, EditProfile & Subscreens
- [x] Upgrade `VistaSettingsComponents.kt` (`20.dp` grouped cards, inset dividers, press scale, `VistaSettingsGlassScaffold`)
- [x] Redesign `SettingsScreen.kt` (fix `SettingsPremiumCard` expired vs active logic + obsidian/champagne style + Liquid Glass header)
- [x] Redesign `PricingScreen.kt` (remove 60fps pulse, add segmented pill tabs, obsidian-gold hero, sticky Liquid Glass checkout bar; keep 100% billing logic)
- [x] Redesign `EditProfileScreen.kt` (Telegram grouped sections + floating glass save/back header)
- [x] Migrate remaining settings subscreens & `FollowersFollowingScreen.kt`

### Phase 5 — Unify Feed, Services & Chat Subscreens + Verify
- [x] Migrate legacy `TopAppBar` screens across `feature/feed`, `feature/services`, and `feature/chat`
- [x] Run unit tests across all touched modules + `:app:installBetaDirectDebug`
- [x] Capture and inspect live emulator screenshots (Dark & Light) of Profile, Settings, EditProfile, Pricing, and subscreens
