# Replace Noto animated emojis with Telegram animated emojis (.tgs)

**Type:** ui
**Status:** done
**Progress:** `[██████████] 100%`

## Problem / Goal
Replace Noto animated emojis with genuine Telegram animated emojis (`.tgs`), including country flags, missing topic icons, and interactive outcome animations for dice/darts/bowling (`🎲`, `🎯`, `🎳`), and ensure non-animated emojis are never enlarged or fake-animated—rendering instead as normal text-sized chat bubbles.

## Design
- **Asset pipeline (`tools/emoji/fetch_animated_emoji.py`)**: Fetch Telegram's animated emojis (`animated` + `flags` + `status` + missing `topic_icons` + 6 outcome variants + default for `🎲`, `🎯`, `🎳` from `saeedtahmtan/telemoji`), validate every gzip/Lottie `.tgs` payload, remove stale files, and generate `index.json` (859 entries).
- **Catalog & caching (`AnimatedEmojiCatalog.kt`)**: Add `hasAnimation(context, emoji)` and `isOutcomeEmoji(emoji)`, deterministic `seedKey`-based outcome resolution (`1f3b2_1..6`, `1f3af_1..6`, `1f3b3_1..6`), skin-tone fallback, and `LruCache<String, LottieComposition>` + `GZIPInputStream` loading on `Dispatchers.IO`.
- **Bubble behavior (`ChatScreens.kt`, `VistaAnimatedEmojiBubble.kt`)**:
  - Gate `singleEmoji` in `ChatScreens.kt` with `AnimatedEmojiCatalog.hasAnimation(...)` so static-only emojis stay inside normal chat bubbles at regular size.
  - Remove fake `EffectEmojiBubble` upscaling/wobbling from `VistaAnimatedEmojiBubble.kt`.
  - Play `🎲` / `🎯` / `🎳` once and rest on the landed outcome frame (replay on tap); gently loop regular animated emojis with tactile tap bounce and radial glow burst.

## Phases

### Phase 1 — Investigate
- [x] Locate animated emoji pipeline, catalog, bubble UI, and tests
- [x] Audit `telemoji` categories (`dice`, `topic_icons`, `status`, `flags`, `animated`) and verify Lottie 6.4.0 compatibility

### Phase 2 — Implement
- [x] Update `tools/emoji/fetch_animated_emoji.py` and sync 859 validated `.tgs` assets
- [x] Update `AnimatedEmojiCatalog.kt` (`hasAnimation`, `isOutcomeEmoji`, `resolveKey`, `LruCache`)
- [x] Update `VistaAnimatedEmojiBubble.kt` and `ChatScreens.kt` (remove static upscaling, pass `seedKey`, settle outcome emojis)
- [x] Update `AnimatedEmojiCatalogTest.kt` and `VistaAnimatedEmojiBubbleTest.kt`

### Phase 3 — Verify
- [x] Validate all 859 `.tgs` files against `index.json` (0 errors)
- [x] Run `:feature:chat:testDebugUnitTest` for emoji suites (0 failures)

## Decisions & Notes
- `🎰` (`1f3b0`) in `telemoji` `tgs/dice/` consists of partial reel layers (`drumsBG+light_idle`, `left_7_win`, etc.) rather than a single standalone Lottie, and `🎱`/`🏓`/`🪀`/`🏏` are duplicate dice cubes in `InputStickerSetDice`, so none of those are mapped as fake animations; they render cleanly as normal emojis.
