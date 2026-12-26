# Vista Native Stories Redesign (3-Wave Architecture)

*   **Author:** ahmad
*   **Status:** Proposed
*   **Date:** 2026-12-26

--------------------------------------------------------------------------------

## Overview

This document specifies a 3-wave redesign of the Stories subsystem in `vista_native` (`feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/`) using Kotlin, Jetpack Compose, Media3 1.5.1, Camera2, and `VistaGlass`. The redesign targets measurable engineering objectives—`VistaGlass` surface parity, 60/120fps draw-phase transforms, 1:1 Persian RTL text export parity, zero-black-frame video transitions, and accurate ring-queue ordering—through a clean-room architecture (zero GPLv2 code copied from `DrKLO/Telegram`), while preserving compatibility with `vista-backend` and adding zero new external Gradle dependencies.

The specification is organized around **Frozen Cross-Wave Contracts** and **three independently shippable execution waves**:
*   **Wave 1:** Pure-JVM geometry kernel, Persian RTL text engine, shared `VistaGlass` UI controls in `:core:designsystem`, and a `StoryStickerPlugin` registry covering 16 concrete sticker types plus an unknown-type fallback.
*   **Wave 2:** Modular Camera2 capture studio, decomposed layered editor, freehand brush studio, privacy/duration controls (24h/48h), and a unified hybrid 1:1 `1080×1920` export pipeline.
*   **Wave 3:** Root translucent overlay story player in `:feature:shell` with 3D cube transitions, velocity-driven drag-to-dismiss back to the avatar ring, bounded 2-slot video pool (`TextureView` + `onRenderedFirstFrame`), and deduplicated viewed-to-end ring queue ordering.

## The Problem

An audit of the current Stories implementation in `vista_native` identified five architectural and visual defects that require structural decomposition rather than localized patches:

1.  **Monolithic Screens & Tangled State:** `StoryEditorScreen.kt` (2,168 LOC), `StoryCameraStudio.kt` (2,095 LOC), and `StoryPlayerScreen.kt` (2,010 LOC) combine capture, canvas rendering, multi-touch gestures, playback, and 20+ independent dialog/sheet flags in single files, making changes fragile and difficult to unit-test in isolation.
2.  **Broken 1:1 Export Parity:** `StoryRasterizer.drawTextElement` renders Persian text with system `Typeface` (ignoring `VistaFontFamily` / Vazirmatn), drops text gradients, uses `1.2f` line spacing instead of `1.3f`, and omits `FIRSTSTRONG_RTL`. Meanwhile, `drawWidgetElement` flattens complex widgets (poll, question, countdown, music, weather) into a generic single-line rounded pill.
3.  **Raw Material3 Appearance & Missing `VistaGlass` Integration:** Text and brush studios use default Material3 `FilterChip`, while widget creation and viewer interactions rely on default `ModalBottomSheet`, `Dialog`, `OutlinedTextField`, and `Button` components with hardcoded opaque dark colors instead of `VistaGlass` optical surfaces. In `StoryRichText.kt`, `defaultMinSize(minWidth = 120.dp)` adds excess horizontal padding to rounded badges on short Persian lines.
4.  **Flat Element Model & Duplicate Publish Pipelines:** `StoryElement` packs nullable fields and pipe-delimited strings (`"city|temp|emoji"`) into one class, requiring 5-file edits per new sticker. `StoryEditorViewModel.publishStory()` duplicates a 250+ line publish pipeline (WorkManager vs. inline fallback) and uploads photo cutouts separately even for static photos.
5.  **Player Black Frames & Ring Queue Bugs:** `PlayerView` defaults to `SurfaceView`, which breaks 3D cube `rotationY` transforms and rounded clipping; thumbnails disappear before `onRenderedFirstFrame()`. `StoryRepository.normalizeAndSortStoryUsers` does not deduplicate `StoryUser` by `id`, `StoryTray` passes raw-list indices against a sorted list, and drag-to-dismiss uses a fixed `140f` threshold with no velocity physics or avatar-ring return.

## Goals

*   **Zero Raw Material3 Controls:** Replace all default Material3 chips, dialogs, cards, and bottom sheets across Stories with shared `VistaGlass` surfaces in `:core:designsystem` (`VistaWindowBlurEffect` inside a `Dialog` window for static-backdrop sheets/popups, `Modifier.vistaGlass` for static/idle chrome, translucent scrim + specular crescent rims over live camera/video and active gestures).
*   **Single-Source 1:1 Export & Hybrid Boundary:**
    *   Interactive and animated stickers (poll, question, countdown, location/weather, date/clock, mention/hashtag, emoji reaction, music, post share on `photo` elements with `variant = 4`, animated GIF, and photo text containing inline `#`/`@`) always render live from `interactive_elements` and are never baked into photo or video media.
    *   Static photo layers (primary media, dual-color dominant gradient, and the maximal contiguous bottom prefix of `STATIC_BAKEABLE` elements—freehand drawing, static Persian RTL text, and 4-shape geometric photo cutouts sitting below the lowest live element) bake 1:1 into `1080×1920` JPEG via foreground off-screen Compose capture (`Density(1f, fontScale = 1f)`) on the Main thread inside `StoryEditorScreen` before enqueueing `StoryUploadWorker`, and are stripped from `interactive_elements`.
    *   Video stories upload raw without client-side re-encoding (Camera2 capped at `1080p @ 30fps, H.264 SDR, 4–6 Mbps`); all overlays render live in `StoryPlayerScreen` with progressive Ramer-Douglas-Peucker stroke simplification for drawings.
*   **Plugin-Driven Extensibility with Backward Compatibility:** Introduce a `StoryStickerPlugin` contract backed by the existing flat `StoryElement` schema 2 wire format, a permanent v1-to-v2 upcaster (`LegacyStoryMapper`) for archived Highlights, and an `UnknownStickerFallbackPlugin` no-op handler.
*   **60/120fps Gesture & Playback Frame Pacing:** Maintain strict separation between `transientTransform` (`graphicsLayer` draw phase) and `committedState` (Undo/Redo with synchronous flush-on-commit), eliminate black frames in 3D cube transitions via `TextureView` + 2-slot `StoryVideoPlayerPool` + `onRenderedFirstFrame()` thumbnail hold, and reuse the app's central Coil `ImageLoader` (`VistaApplication.newImageLoader()`, which already registers `ImageDecoderDecoder`/`GifDecoder` via `:app`'s `libs.coil.gif`) with zero Gradle or lockfile edits.
*   **Accurate Ring Queue & Dismiss Physics:** Deduplicate `StoryUser` and `Story` items in `StoryRepository`, gray-out and move fully-viewed rings to the end of `StoryTray` after player dismiss completes, and animate velocity-driven drag-to-dismiss back to the active user's ring anchor `Rect` over a root translucent overlay.
*   **Independent Wave Shipping & Operational Visibility:** Each wave defines a shippable acceptance gate, and both `StoryUploadWorker` and `StoryVideoPlayerPool` emit structured stage/TTFF/error telemetry.

## Non-Goals

*   Adding new external Gradle dependencies (`media3-transformer`, `CameraX`, ML Kit, or MediaPipe) to the project lockfile.
*   Client-side video burn-in / transcoding of overlays onto video frames.
*   On-device ML subject segmentation for photo cutouts (scoped to the 4 geometric shape masks: squircle, circle, star, heart).
*   Required `vista-backend` API or database migrations (all optional server enhancements are isolated in Appendix A with client-only fallbacks).
*   Copying or translating GPLv2 source code from `DrKLO/Telegram`.

## Open Questions

All architectural questions have been resolved prior to Wave 1 implementation.

## Critical User Journeys (CUJs)

### CUJ 1: Authoring & Publishing a Hybrid Photo Story (Persian RTL + Interactive Stickers)

*   **Given:** A signed-in user opens the Stories editor, captures a photo via Camera2 or picks one from the swipe-up gallery, and the editor extracts a dual-color dominant gradient behind the centered 9:16 `StoryStage`.
*   **When:** The user adds multi-line Persian RTL text (adjusting font size with the vertical wedge slider and sampling color with the snapshot eyedropper), draws a neon stroke, places a shape photo cutout, adds a live Poll and Location/Weather sticker (tapping to cycle themes), snaps elements to center/margin guides with haptics, selects 24h or 48h duration and audience privacy, and taps Publish.
*   **Then:**
    *   During gestures, elements track at 60/120fps in `graphicsLayer` with zero stage recomposition; releasing over the dynamic trash zone deletes the element with haptic confirmation.
    *   On Publish, `HybridStoryExporter` runs foreground off-screen Compose capture on the Main thread inside `StoryEditorScreen`, baking Layer 0 + Layer 1 + the maximal contiguous bottom prefix of static layers at `1080×1920` JPEG matching `VistaFontFamily` and line-fit badges, strips those baked elements from `interactive_elements`, and hands the baked JPEG + remaining live elements to `StoryUploadManager`.
    *   Interactive stickers (Poll, Location/Weather, any text containing inline `#`/`@`, post-share `photo` elements with `variant = 4`, and any static layer placed above an interactive sticker) remain in `interactive_elements` and render live on playback without double-rendering.

### CUJ 2: Recording & Publishing a Video Story with Live Overlays

*   **Given:** A signed-in user opens the Story Camera Studio with camera and microphone permissions granted.
*   **When:** The user holds the Telegram-style shutter button to record a video (dragging vertically to zoom and optionally sliding to lock hands-free recording), adds text, freehand drawing, and a Countdown sticker on the preview canvas, and taps Publish.
*   **Then:**
    *   Camera2 records `1080p @ 30fps, H.264 SDR (4–6 Mbps)` without re-encoding on publish.
    *   Freehand strokes are simplified via progressive Ramer-Douglas-Peucker within the JSON payload budget, and `media_transform` + all overlays are serialized in normalized `0.0f..1.0f` coordinates inside `interactive_elements`.
    *   The story uploads via `StoryUploadWorker` with structured stage telemetry, and overlays preserve exact relative stage coordinates and proportions within the canonical centered 9:16 `StoryStage` across device aspect ratios.

### CUJ 3: Viewing Stories with 3D Cube Transitions, Interactive Hit-Testing & Ring-Return Dismiss

*   **Given:** The user is on the Feed screen with `StoryTray` showing deduplicated story rings (own story first, unseen rings with brand/close-friends gradient, fully-viewed rings gray at the end).
*   **When:** The user taps an unseen ring, watches a mix of photo and video stories, taps a Poll option or Location sticker, swipes horizontally across users (3D cube transition), and drags downward with velocity to close.
*   **Then:**
    *   The player opens as a root translucent overlay in `VistaShell` above the underlying screen while `FeedVideoPlaybackCoordinator` releases its hardware video decoder (preserving its last-frame thumbnail). Videos render on `TextureView` using the 2-slot `StoryVideoPlayerPool` and hold the cached thumbnail until `onRenderedFirstFrame()` so zero black frames appear.
    *   Tapping an interactive sticker hits the exact rotated/scaled bounds in reverse Z-order without triggering prev/next navigation; horizontal swipe, vertical drag-dismiss, and long-press pause preempt sticker taps.
    *   As `activeUserId` changes in `StoryCubePager`, `StoryTray` proactively scrolls (`scrollToItem`) to keep the active ring composed; dragging downward reveals the live feed behind the player and animates the story back to `anchorRects[activeUserId]` (falling back to vertical slide+fade if launched outside `StoryTray` or off-screen). After dismiss finishes, fully-viewed rings turn gray and move to the end of `StoryTray`, and feed video playback re-acquires its decoder.

## Technical Plan (Architecture)

### Key Project Symbols Referenced

*   **`stage.unit`:** `stageWidthPx / StoryStageSpec.RefWidth` (`RefWidth = 360f`), used as the canonical density scale factor inside `StoryStage`.
*   **`StorySecurityGuard` (`features/stories/data/StorySecurityGuard.kt`):** Validates readable local `content://`/`file://` URIs, normalizes safe `http://`/`https://` URLs, and restricts cache file paths to app-private directories.
*   **`StoryWidgetActions` (`features/stories/ui/render/StoryElementRenderer.kt`):** Callback bundle (`isAuthor`, `onPollVote`, `onQuestionClick`, `onViewQuestionAnswers`, `onLinkClick`, `onMentionClick`, `onHashtagClick`, `onLocationClick`, `onReactionClick`) distinguishing editor preview (`null`) from interactive player rendering.
*   **`FeedVideoPlaybackCoordinator` (`features/feed/ui/components/FeedVideoPlaybackCoordinator.kt`):** Owns the shared 250 MB Media3 `SimpleCache` (`buildCacheDataSourceFactory`) and feed video player lifecycle.
*   **`StoryVideoUploadPolicy` (`features/stories/ui/editor/StoryEditorViewModel.kt`):** Enforces gallery/recorded video ceilings (`MaxBytes = 100 MB`, `MaxDurationMs = 60_000 ms`, valid video track check).
*   **`vistaGlassSource` (`core/designsystem/.../glass/VistaGlass.kt`):** Modifier recording the underlying Compose hierarchy into a `GraphicsLayer` for `Modifier.vistaGlass` optical refraction/blur.
*   **`PendingStoryUpload` (`features/stories/data/StoryUploadManager.kt`):** WorkManager enqueue payload holding media file/URI, elements JSON/spill file, music trim bounds, privacy/duration, and `bakedCount`.

### 1. Frozen Cross-Wave Shared Contracts

Before Wave 1 implementation starts, the following five contracts are frozen. Waves 2 and 3 may only consume or additively extend them.

1.  **Canonical 9:16 Stage Coordinate Space & Non-9:16 Viewport Fit (`StoryStage`):**
    *   Every element transform is stored in normalized stage coordinates `StoryTransform(cx: Float, cy: Float, scale: Float, rotation: Float)` over `0.0f..1.0f` on a canonical `9:16` viewport (`RefWidth = 360f`, `RefHeight = 640f`).
    *   **Non-9:16 Viewport Policy:** Across Editor, Exporter, and Player, `StoryStage` lays out the largest centered `9:16` box (`ContentScale.Fit`) inside the available screen bounds (pillarboxed/letterboxed on 20:9 or foldable screens against a black/dominant backdrop). Both baked `1080×1920` photo JPEGs and live interactive overlays bind to this exact `StoryStage` box so live stickers never drift relative to baked content.
    *   `StoryStage` enforces `LayoutDirection.Ltr` around the canvas box (matching `PointerInputScope` and `graphicsLayer` Cartesian origin) and pins `LocalDensity` to `Density(density = stage.unit, fontScale = 1f)` so accessibility font scaling never breaks 1:1 parity. Inner text/widget composables restore `LayoutDirection.Rtl` locally.
2.  **`StoryElement` Schema 2 Wire Adapter & Legacy v1 Upcaster:**
    *   `StoryStickerPlugin<P>` serializes into and deserializes from the existing flat `StoryElement` DTO (`schema = 2`, `xNorm`, `yNorm`, `scale`, `rotation`, `variant`, plus typed fields `poll`, `link`, `location`, `mention`, `music`, `content`). No new polymorphic JSON discriminator is introduced, preserving `vista-backend` compatibility.
    *   **Legacy `schema = 1` Upcaster (`LegacyStoryMapper`):** Archived `schema = 1` Highlight stories omit `xNorm`/`yNorm` and store center-relative offsets `x` and `y` in `[-1.5f..1.5f]` scaled by `LegacyOffsetXPx = 200f` / `LegacyOffsetYPx = 300f` against `1080×1920`. `LegacyStoryMapper.resolve` converts `x`/`y` into normalized `cx = 0.5f + x * 200f / 1080f`, `cy = 0.5f + y * 300f / 1920f` while preserving `scale`, `rotation`, and all element payload fields.
    *   Any unrecognized `StoryElement.type` resolves to `UnknownStickerFallbackPlugin` (no-op renderer that preserves raw payload without crashing).
3.  **`StoryStickerPlugin` Interface & Dynamic Bottom-Prefix Export Partitioning:**
    ```kotlin
    enum class LayerRenderMode { STATIC_BAKEABLE, ALWAYS_LIVE_INTERACTIVE }

    interface StoryStickerPlugin<P> {
        val typeId: String
        val variantCount: Int
        val isFullStageLayer: Boolean get() = false // true only for "drawing"
        fun renderMode(element: StoryElement): LayerRenderMode
        fun decode(element: StoryElement): P?
        fun encode(payload: P, base: StoryElement): StoryElement
        @Composable fun PreviewContent(payload: P, variant: Int, modifier: Modifier)
        @Composable fun InteractiveContent(payload: P, variant: Int, actions: StoryWidgetActions, modifier: Modifier)
    }
    ```
    *   **User-Driven Authoring Z-Order + Dynamic Bottom-Prefix Partitioning:** Authors keep full Z-order freedom in the editor (e.g., drawing an arrow above a Poll or editing `#`/`@` inside text without abrupt Z-jumps). At photo-export time, `partitionForPhotoExport(elements, renderModeOf)` bakes only the **maximal contiguous bottom prefix** of `STATIC_BAKEABLE` elements sitting below the lowest `ALWAYS_LIVE_INTERACTIVE` element into the `1080×1920` JPEG; any static element placed *above* an interactive sticker is dynamically promoted into `interactive_elements` so playback preserves exact author Z-order.
4.  **`transientTransform` vs. `committedState` + Synchronous Flush Barrier:**
    *   Active multi-touch drag/pinch/rotate updates write strictly to a `SnapshotStateMap<String, StoryTransform>` read inside `Modifier.graphicsLayer { ... }` (draw phase only, zero stage recomposition at 60/120fps).
    *   Undo/Redo operates only on immutable `committedState` snapshots (capped at 40 entries). A synchronous `flushTransientTransform()` barrier commits any active gesture before Undo, Redo, Delete, or Publish executes.
5.  **`VistaGlass` GPU Budget Contract:**
    *   **Sheets & Popups (`VistaGlassSheet` / `VistaGlassDialog` in `:core:designsystem`):** Wrap `androidx.compose.ui.window.Dialog(properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false))` so `VistaWindowBlurEffect` resolves `DialogWindowProvider` reliably on API 31+. Pass `isLiveMediaBackdrop: Boolean`: when `true` (live Camera2 preview or playing video), disable `VistaWindowBlurEffect` and render a calibrated translucent dark scrim + specular crescent rim so SurfaceFlinger never blurs live video frames.
    *   **Static Photo Canvas & Idle HUD:** Use `Modifier.vistaGlass` against a single `vistaGlassSource` layer.
    *   **Active Gestures (3D cube swipe, drag-dismiss, pinch):** Crossfade to translucent dark scrims + top/bottom specular crescent rims.

### 2. End-to-End Architecture & Data Flow

```mermaid
flowchart TD
    subgraph Wave1["Wave 1: Core Kernel, VistaGlass & Plugins"]
        GK["Geometry & Gesture Kernel (ui/canvas)"]
        TE["Persian RTL Text Engine (ui/render)"]
        GC["Shared VistaGlass Chrome (:core:designsystem)"]
        REG["StoryStickerPluginRegistry (16 Plugins + Fallback)"]
    end

    subgraph Wave2["Wave 2: Camera, Editor & Hybrid Export"]
        CAM["CameraCaptureEngine (Camera2 State Machine 1080p@30 H.264)"]
        ED["Modular StoryEditor (ui/editor)"]
        EXP["HybridStoryExporter (Foreground Main-Thread Compose Capture)"]
        UP["StoryUploadManager + StoryUploadWorker (Stage Telemetry)"]
    end

    subgraph Wave3["Wave 3: Root Overlay Player & Ring Queue"]
        TRAY["StoryTray (Deduplicated + Deferred Sort + Auto-Scroll)"]
        HOST["Root Translucent Player Overlay (VistaShell)"]
        POOL["StoryVideoPlayerPool (Max 2 Video Decoders + Feed Lease Handoff)"]
        HIT["Unified Inverse-Transform Hit-Testing"]
    end

    CAM --> ED
    GK --> ED
    TE --> REG
    GC --> ED
    REG --> ED
    ED --> EXP
    EXP -->|"Photo: Baked 1080x1920 JPEG + Remaining Live Elements"| UP
    EXP -->|"Video: Raw MP4 + Progressive RDP Strokes + All Elements Live"| UP
    UP -->|"StoryApi (Existing DTOs)"| TRAY
    TRAY -->|"Anchor Rect + Frozen Session Order"| HOST
    HOST --> POOL
    REG --> HIT
    HIT --> HOST
```

### 3. Wave 1 — Core Geometry, Persian RTL Text Engine, Shared `VistaGlass` Chrome & Sticker Plugins

*   **Geometry & Authoring Gesture Arena (`stories/ui/canvas/`):**
    *   Keep `StoryGeometry.kt`, `StoryGestures.kt`, and `StoryStage.kt` as the canonical geometry kernel.
    *   Add pure-JVM `MinTouchTargetUnits = 44f` (`minTouchHalfPx(stage) = 22f * stage.unit`) for callers of `StoryHitTest.contains` (which already clamps `minTouchHalfPx`), plus `partitionForPhotoExport(elements, renderModeOf)` returning `(toBake, toKeepLive)`.
    *   Isolate **Authoring Gesture Arena** (drag + pinch + rotate + snap guides + magnetic trash pull + haptics) from Wave 3 playback gestures.
*   **Persian RTL Text Engine (`stories/ui/render/`):**
    *   Remove `.defaultMinSize(minWidth = 120.dp)` in `StoryRichText.kt` so rounded multi-line badges (`StoryLineBadge`) fit short Persian lines without excess horizontal padding.
    *   Expose `containsInteractiveEntities(text: String): Boolean` using Unicode Persian/ZWNJ regex `Regex("""(?<![^\s\n])[@#]([\u0600-\u06FF\u200C\w_]+)""")`.
    *   Clamp adjacent-line corner radius in `StoryLineBadge.build` via `min(radius, abs(edgeA - edgeB) * 0.5f)` to prevent bezier self-intersection on mixed Persian/Latin/digit BiDi lines.
    *   Replace Material3 `FilterChip` font/style selectors in `StoryTextEditorOverlay.kt` with `VistaGlassPillButton`, retain `StoryWedgeSlider` for font size, and drive the canvas eyedropper from a single downscaled snapshot (`<= 270×480`) captured once on eyedropper activation.
*   **Shared `VistaGlass` Chrome (`:core:designsystem`) & Sticker Plugin Registry (`stories/ui/plugins/`):**
    *   Add reusable `VistaGlassSheet`, `VistaGlassDialog`, `VistaGlassPillButton`, and `VistaGlassTextField` in `core/designsystem/.../glass/VistaGlassChrome.kt` (`Dialog`-backed for `VistaWindowBlurEffect`, with `isLiveMediaBackdrop` flag). Keep Stories-specific `StoryWedgeSlider` in `feature/feed/.../stories/ui/components/StoryWedgeSlider.kt`.
    *   Group all 16 concrete plugins into two cohesive files (`StoryCorePlugins.kt` and `StoryInteractivePlugins.kt`) registered in `StoryStickerPluginRegistry.kt` alongside `UnknownStickerFallbackPlugin`.
    *   Reuse the central `ImageLoader` from `VistaApplication.newImageLoader()` (`app/build.gradle.kts` already includes `libs.coil.gif` and registers `ImageDecoderDecoder` / `GifDecoder` globally) so `StoryGifPlugin` animates GIFs with zero changes to `feature/feed/build.gradle.kts` or lockfiles (capped at max 2 GIFs per story).
*   **Wave 1 Shippable Acceptance Gate:** Mounted inside existing `StoryEditorScreen` and `StoryElementsOverlay` via `StoryStickerPluginRegistry`; all JVM geometry/text-badge/serialization unit tests pass and zero raw Material3 `FilterChip`/`Dialog`/`ModalBottomSheet` remain in text or sticker editors, independent of Waves 2–3.

### 4. Wave 2 — Modular Camera2 Studio, Layered Editor, Brush Studio & Hybrid Export

*   **Camera2 State Machine (`stories/ui/camera/`):**
    *   Decompose `StoryCameraStudio.kt` (2,095 LOC) into `CameraCaptureEngine` (single-threaded state machine on a dedicated `HandlerThread("StoryCamera2")`: `Closed -> Opening -> Preview -> Recording -> Stopping -> Error`; illegal transitions are logged and ignored; `ON_STOP` during `Recording` stops recording and discards the incomplete temp file cleanly), `TelegramShutterButton` (tap `< 200ms` captures photo; hold `>= 200ms` starts video; vertical drag scales hardware zoom `0f..1f`; horizontal slide `>= 64.dp` locks hands-free recording), `CameraHud` (close, flash cycle, flip lens, recording timer), and `SwipeUpGalleryDrawer` (velocity-driven MediaStore grid + album filter).
    *   Cap in-app `MediaRecorder` video profile to `1080p @ 30fps, H.264/AVC SDR, 4–6 Mbps`. Gallery videos pass `StoryVideoUploadPolicy` (`MaxBytes = 100 MB`, `MaxDurationMs = 60_000 ms`, valid video track required; non-H.264/10-bit HDR clips display a compatibility notice if playback decode fails).
*   **Modular Editor & Brush Studio (`stories/ui/editor/`):**
    *   Decompose `StoryEditorScreen.kt` (2,168 LOC) into `EditorCanvasHost`, `EditorTopToolbar`, `EditorBottomPublishBar`, `PublishConfigSheet` (privacy + close-friends + 24h/48h duration where 48h opens `VistaPremiumBottomSheet` upsell when `ownProfileDao.tierCapabilities.maxStoryHours < 48`), and `StoryDrawingEditorOverlay` (Pen, Neon, Marker, Eraser + `StoryWedgeSlider` for width, zero Material3 `FilterChip`).
    *   Replace 20+ dialog booleans with a single `sealed interface ActiveEditorModal` (`None`, `TextEditor(id?)`, `DrawingEditor`, `StickerDrawer`, `MusicPicker`, `LocationPicker`, `WeatherPicker`, `MentionPicker`, `PollEditor`, `QuestionEditor`, `LinkEditor`, `CountdownEditor`, `HashtagEditor`, `GifPicker`, `PhotoCutoutPicker`, `CloseFriends`, `PremiumUpsell`, `DiscardConfirm`).
    *   `EditorCanvasHost` owns `transientTransforms` and exposes `flushTransientTransform()`, invoked synchronously by `EditorTopToolbar` (Undo/Redo), `EditorBottomPublishBar` (Publish), and trash drop before mutating `StoryEditorViewModel`.
    *   **Stroke Simplification & Payload Cap:** Enforce a post-bake cap of max 20 serialized elements and max 32 KB `interactive_elements` JSON. `RdpStrokeSimplifier` uses progressive RDP tolerance (`0.002f -> 0.004f -> 0.008f`) quantized to 4 decimal places inside the existing `StoryDrawingCodec` wire format (readable by existing decoders) when serialized JSON approaches 32 KB, paired with a soft budget banner in `StoryDrawingEditorOverlay` and blocking further strokes only if the hard 32 KB ceiling is reached.
*   **Unified Hybrid 1:1 Export Pipeline (`stories/ui/render/`):**
    *   Collapse the duplicate 250+ line publish paths in `StoryEditorViewModel.publishStory()` into a single `HybridStoryExporter` → `StoryUploadManager` → `StoryUploadWorker` pipeline.
    *   **Photo Publish (Foreground Main-Thread Capture):** While `StoryEditorScreen` remains active (showing a cancelable "در حال آماده‌سازی…" progress pill), `HybridStoryExporter` downsamples the source photo via `inSampleSize` to `<= 1080×1920`, renders Layer 0 + Layer 1 + the `toBake` bottom-prefix Compose layers inside an off-viewport `1080×1920` `GraphicsLayer.record` slot (drawn at `alpha = 1f` outside visible bounds via `layout` offset so draw passes are never skipped and the visible editor canvas experiences no layout shift or flicker), awaits frame completion via `withFrameNanos` + `CompletableDeferred`, calls `GraphicsLayer.toImageBitmap()` on the Main thread (peak ~25 MB transient heap), compresses to 94% JPEG on `Dispatchers.IO` into `cacheDir/story_uploads/`, and recycles bitmaps immediately. `StoryEditorViewModel` then enqueues `PendingStoryUpload` (with `bakedCount` and `toKeepLive` elements only) into `StoryUploadManager`. Because baking finishes before `StoryUploadWorker` runs, WorkManager retries and process-death restarts upload the persisted JPEG directly with zero Compose dependency.
    *   **`StoryRasterizer.kt` Disposition:** Remove legacy `drawTextElement`, `drawWidgetElement`, and `exportStoryToFile` parallel paths; retain only `extractDominantColors` and `loadMediaBitmap` (updated with `inSampleSize` downsampling) as shared helpers called by `HybridStoryExporter`.
    *   **Video Publish:** Upload raw validated MP4 without re-encoding; serialize `media_transform` + progressively simplified strokes + all overlays in `interactive_elements`.
    *   **Manual Save-to-Gallery:** Render full composite (static + live snapshot) at `1080×1920` via the same foreground `HybridStoryExporter` capture path with progress and cancellation support.
    *   **Observability:** `StoryUploadManager` forwards `uploadId` and `bakedCount` in WorkManager `Data`; `StoryUploadWorker` emits structured stage logs (`upload_music | upload_cutout | upload_primary | create_story | cleanup_orphan`) with `uploadId`, `mediaType`, `bakedCount`, `liveCount`, `durationMs`, and `errorCode`/`httpStatus`. `HybridStoryExporter` wraps capture in `Trace.beginSection("StoryExport.hybrid")` and logs `export_duration_ms` and `output_bytes`.
*   **Wave 2 Shippable Acceptance Gate:** Verified end-to-end against `StoryUploadWorker` and existing `StoryPlayerScreen` (instrumented parity test with SSIM `>= 0.98` comparing live Compose stage vs. `1080×1920` JPEG on Persian RTL text + gradient + drawing + cutout, plus zero double-rendered stickers and JVM state-machine tests for `CameraCaptureEngine`), independent of Wave 3.

### 5. Wave 3 — Root Translucent Overlay Player, Bounded 2-Slot Video Pool & Ring Queue

*   **Ring Queue, Deduplication & Auto-Scroll (`stories/data/` + `stories/ui/tray/`):**
    *   In `StoryRepository.normalizeAndSortStoryUsers`, deduplicate `StoryUser` by `id` and merge duplicate `Story` items by `story.id` (precedence: latest `createdAt` metadata wins; `isViewed = existing.isViewed || incoming.isViewed`; `hasUnseenStories` recomputed from merged list).
    *   Add `setPlayerOverlayActive(active: Boolean)` and `commitPendingViewedReorder()` so background refreshes and `markStoryAsViewed` defer viewed-to-end re-sorting while the player overlay is open, applying the gray-out + move-to-end sort immediately after dismiss completes.
    *   In `StoryTray.kt`, dispatch `userId: String` (against the canonical normalized list) instead of raw-list index, register each visible ring's `boundsInWindow()` in `StoryRingAnchorRegistry` (`LocalStoryRingAnchorRegistry`, cleared on `onDispose`), and proactively `scrollToItem` on `StoryTray`'s `LazyListState` as `activeUserId` changes in `StoryCubePager` so the target ring is composed before dismiss begins.
*   **Root Translucent Overlay Host (`:feature:shell` + `:app`) & Velocity Drag-to-Dismiss:**
    *   In `VistaShell.kt`, `ShellFeatureContent.kt`, and `ShellRoutes.kt`, replace the opaque `NavHost` `StoryPlayerRoute` destination with a single **root translucent overlay `Box`** hoisted above `VistaShell`'s `NavHost` (suppressing the floating bottom navigation island and `StoryPublishLiquidWaveHost` while open, restoring edge-to-edge system bar icon contrast on close, and handling `BackHandler`). All story entry points (Feed `StoryTray`, Profile, Highlights, Location, deep links) open this single root overlay; non-tray entry points omit an anchor and use the vertical slide+fade dismiss fallback.
    *   On drag release, dismiss if `dragOffsetY > 140.dp || flingVelocityY > 900.dp/s`: look up `anchorRects[activeUserId]` and verify intersection with the visible `StoryTray` viewport; animate spring bounds + corner radius (`dampingRatio = 0.85f`, `stiffness = Spring.StiffnessMediumLow`) into the ring if visible, or fall back to vertical slide+fade if off-screen.
*   **Zero-Black-Frame 3D Cube Transitions, 2-Slot Video Pool & Feed Decoder Lease (`stories/ui/player/`):**
    *   Decompose `StoryPlayerScreen.kt` (2,010 LOC) into `StoryCubePager`, `StoryVideoPlayerPool`, `StoryPlayerHud` (progress bar, user header, close-friends badge, mute/options/close), `StoryReplyComposer` (collapsible quick reactions + reply capsule + feedback pill), and `StoryElementsOverlay`.
    *   **Feed Decoder Lease Handoff:** When the root story overlay opens, call `FeedVideoPlaybackCoordinator.suspendForOverlay()` to detach/release the underlying feed video's hardware `MediaCodec` while keeping its last-frame thumbnail visible in `FeedScreen`; call `resumeAfterOverlay()` after dismiss completes so total process hardware decoders never exceed 2.
    *   Switch `PlayerView` from `SurfaceView` to `TextureView` (`surface_type="texture_view"`) so `graphicsLayer { rotationY; cameraDistance }` 3D cube transforms, rounded clipping, and `media_transform` render without z-order black flashes.
    *   **Bounded 2-Slot `StoryVideoPlayerPool`:** Backed by a fakeable `StoryVideoSlot` interface for JVM unit testing, hard-capped at **2 concurrent video `ExoPlayer` instances** (`Active` + 1 directional `Standby` pre-warmed to `STATE_READY`, `playWhenReady = false`, `volume = 0f`) using `FeedVideoPlaybackCoordinator.buildCacheDataSourceFactory(context)` + existing `CacheWriter` byte-preloading.
        *   **Directional `Standby` Rule:** Pre-warm the next story of the active user if it is a video; if on the user's last story, pre-warm the first unseen story of the next user in the current swipe direction if it is a video; if the neighbor is a photo, keep `Standby` idle/unallocated.
        *   **Decoder Eviction:** Hold the blurred thumbnail beneath `TextureView` until `Player.Listener.onRenderedFirstFrame()` fires. On `PlaybackException.ERROR_CODE_DECODER_INIT_FAILED` or `android.media.MediaCodec.CodecException.ERROR_INSUFFICIENT_RESOURCE` (inspected on `error.cause`), immediately release `Standby` and retry on the `Active` slot.
        *   **Music Sticker Audio Player:** Handled by a dedicated audio-only `ExoPlayer` (no video `MediaCodec` slot), synchronized with long-press pause and `isMuted`, and stopped/released immediately on page change or dismiss.
        *   **Telemetry:** `StoryVideoPlayerPool` logs `story_video_ttff_ms`, `cache_hit`, and `PlaybackException.errorCodeName`.
*   **Locked Persian RTL Navigation & Deterministic Gesture-Arbitration Priority:**
    *   Tapping the left 68% advances to the next story; tapping the right 32% rewinds to the previous story (matching existing `StoryPlayerScreen.kt` and Persian RTL reading direction); horizontal swipe matches RTL `HorizontalPager` direction.
    *   Gesture priority order: (1) Horizontal 3D cube swipe / vertical drag-dismiss beyond touch slop preempts all taps; (2) Long-press (`>= 200ms`) pauses playback and hides HUD; (3) Tap-up below touch slop runs inverse-transform hit-testing in reverse Z-order against `ALWAYS_LIVE_INTERACTIVE` plugins first, falling through to prev/next navigation only if no sticker was hit.
*   **Wave 3 Shippable Acceptance Gate:** Verified via JVM tests (deduplication, deferred viewed-to-end sort, 2-slot pool eviction, inverse-transform hit-testing) and device profiling (`FrameMetrics` / HWUI profiling, zero black frames on rapid 3D cube swipes, velocity drag-to-dismiss to ring anchor + off-screen fallback).

## Alternatives Considered

### Alternative A: Client-Side Video Burn-In via `media3-transformer`

*   **Pros:** Video stories would embed text, freehand drawings, and photo cutouts directly into MP4 frames, making downloaded or shared video files self-contained.
*   **Cons:** `media3-transformer` is absent from `gradle/libs.versions.toml` and project lockfiles; client-side H.264 re-encoding introduces multi-second publish latency, thermal throttling, and battery drain on mid-range Android devices.
*   **Reason for Rejection:** Rejected by author: no new external Gradle dependencies may be added to the lockfile, and mid-range devices must publish video stories immediately without re-encoding lag.

### Alternative B: All-Live Overlays for Photo Stories (No `1080×1920` Baking)

*   **Pros:** Eliminates off-screen bitmap baking and uses a single live overlay renderer for both photos and videos.
*   **Cons:** Photo stories depend on client-side overlay rendering for every static text/drawing/cutout element, increasing view-time layout/drawing work and breaking self-contained photo export parity for legacy viewers.
*   **Reason for Rejection:** Rejected by author: photo stories follow the hybrid model where static layers bake 1:1 into `1080×1920` JPEG and interactive/animated stickers stay live; foreground Compose `GraphicsLayer.toImageBitmap()` capture eliminates dual-engine text parity drift.

### Alternative C: Baking Interactive Stickers into the Published Photo JPEG

*   **Pros:** Simplifies export by flattening every element into one JPEG.
*   **Cons:** Freezes live countdowns, destroys poll voting and question prompts, disables inline `#hashtag`/`@mention` and post-share (`photo` `variant = 4`) clicks, and causes double-rendering when `StoryElementsOverlay` renders live `interactive_elements`.
*   **Reason for Rejection:** Rejected by author: interactive and animated stickers must remain live and clickable without double-rendering; full compositing is reserved exclusively for manual save-to-gallery.

### Alternative D: Unbounded or 3-Slot `ExoPlayer` Pre-Warming Pool

*   **Pros:** Pre-decodes both `N-1` and `N+1` video stories simultaneously for instant bidirectional 3D cube swipes.
*   **Cons:** Mid-range MediaTek/Exynos/Snapdragon SoCs frequently cap concurrent 1080p hardware `MediaCodec` decoders at 2–3 system-wide, triggering `MediaCodec.CodecException.ERROR_INSUFFICIENT_RESOURCE`, black frames, or sluggish software-decode fallback.
*   **Reason for Rejection:** Rejected by author: capping `StoryVideoPlayerPool` at 2 concurrent video decoders (`Active` + 1 directional `Standby`) plus `FeedVideoPlaybackCoordinator` decoder-lease handoff and `onRenderedFirstFrame()` thumbnail hold prevents codec exhaustion while eliminating black frames.

### Alternative E: Replacing Raw Camera2 with `CameraX`

*   **Pros:** Reduces Camera2 session/lifecycle boilerplate and handles OEM quirks internally.
*   **Cons:** `CameraX` is not in `gradle/libs.versions.toml` and would require adding new artifacts to the dependency lockfile.
*   **Reason for Rejection:** Rejected by author: zero new external Gradle dependencies are allowed; raw Camera2 lifecycle hazards are mitigated by encapsulating `StoryCameraStudio` inside a strict single-threaded `CameraCaptureEngine` state machine.

--------------------------------------------------------------------------------

## Non-Functional Requirements

*   **Security & Privacy:**
    *   All media URIs (primary media, photo cutouts, local music tracks) and external HTTP/HTTPS links (`link`, `gif`, `mediaUrl`, `thumbnailUrl`) pass `StorySecurityGuard` validation before reading, uploading, or opening.
    *   `StoryUploadWorker` retains its account-ownership session gate (`isOwnerSessionStillActive`) before upload and before `POST v1/stories`, plus orphan CDN cleanup on failure or account switch.
    *   Privacy enforcement (`everyone`, `close_friends`, `followers`, `custom`) and 24h/48h tier gating (`ownProfileDao.tierCapabilities.maxStoryHours`) remain bound to existing `StoryApi` contracts.
*   **Performance, GPU & Memory Budgets:**
    *   **Gesture Frame Pacing:** Active sticker drag/pinch/rotate and player 3D cube/drag-dismiss execute strictly in `Modifier.graphicsLayer` (draw phase, 0 stage recompositions per frame, target 60/120fps).
    *   **Export Heap Cap:** Source photos are downsampled via `inSampleSize` to `<= 1080×1920` before foreground Compose capture (peak ~25 MB across downsampled source + GPU render target + CPU `Bitmap`); JPEG compression runs on `Dispatchers.IO` and recycles bitmaps immediately.
    *   **Eyedropper Budget:** Single downscaled snapshot (`<= 270×480`, `~500 KB`) captured once on eyedropper activation; zero per-frame GPU readback.
    *   **Payload Budget:** Max 20 post-bake elements and max 32 KB serialized `interactive_elements` JSON per story (enforced via progressive RDP stroke simplification and max 2 GIF stickers per story).
    *   **Decoder Cap:** Maximum 2 concurrent hardware video `ExoPlayer` decoders in `StoryVideoPlayerPool` (with feed video decoder released while overlay is open) and automatic `Standby` eviction on codec resource errors.
*   **Backward Compatibility, Rollout & Rollback:**
    *   **Permanent v1 Support:** `LegacyStoryMapper` permanently upcasts archived `schema = 1` Highlight stories; `StoryStickerPluginRegistry` maps unknown `type` values to `UnknownStickerFallbackPlugin` (no-op, zero crash).
    *   **Wire Safety:** Because `StoryStickerPlugin` writes strictly into existing flat `StoryElement` (`schema = 2`) fields and strips baked static layers from photo `interactive_elements`, legacy clients render published stories without schema breakage or double-rendering.
    *   **Wave Rollback:** Each wave is isolated behind its own shippable acceptance gate and can be reverted independently without backend schema rollback.
*   **Observability & Telemetry:**
    *   `StoryUploadWorker` emits structured stage logs (`upload_music | upload_cutout | upload_primary | create_story | cleanup_orphan`) with `uploadId`, `mediaType`, `bakedCount`, `liveCount`, `durationMs`, and `errorCode`/`httpStatus`.
    *   `StoryVideoPlayerPool` logs `story_video_ttff_ms`, `cache_hit`, and `PlaybackException.errorCodeName`; `HybridStoryExporter` wraps export in `Trace.beginSection("StoryExport.hybrid")` and logs `export_duration_ms` and `output_bytes`.

## Risks & Mitigations

| Risk / Failure Mode | Impact | Mitigation |
| :--- | :--- | :--- |
| **Camera2 OEM HAL quirks** (session disconnect, `CameraAccessException` on rapid flip/background) | Preview freeze or crash during capture | Single-threaded `CameraCaptureEngine` state machine on dedicated `HandlerThread`; deterministic `ON_STOP` teardown discarding incomplete temp files. |
| **Foreground Compose capture OOM or user back-press mid-export** | OOM on 3–4 GB RAM devices or orphaned capture job | `inSampleSize` downsampling to `<= 1080×1920`, ~25 MB peak budget, immediate bitmap recycle, cancelable progress pill cancelling `CompletableDeferred` cleanly. |
| **`TextureView` extra composition latency / battery vs. `SurfaceView`** | Slightly higher GPU bandwidth during playback | Required for 3D cube `rotationY` & drag-dismiss clipping; offset by disabling `VistaWindowBlurEffect` over live video and suspending feed video decoder. |
| **Hardware `MediaCodec` exhaustion on mid-range SoCs** | Black frames or `ERROR_INSUFFICIENT_RESOURCE` | Hard 2-slot cap + `FeedVideoPlaybackCoordinator` lease handoff + automatic `Standby` eviction + `onRenderedFirstFrame()` thumbnail hold. |
| **Intricate video drawing exceeding 32 KB JSON cap** | Publish failure or slow deserialization | Progressive RDP `epsilon` escalation (`0.002f -> 0.004f -> 0.008f`) + soft budget cue in `StoryDrawingEditorOverlay` before hard block. |
| **Orphan CDN objects on upload failure or account switch** | Leaked storage objects | `StoryUploadWorker` tracks `uploadedObjectKeys`, cleans up on failure/cancellation, and logs `cleanup_orphan` stage outcomes. |

## Additional Resources

*   Clean-Room UX Reference (architecture & math inspiration only, zero GPLv2 code copied): `DrKLO/Telegram` (`org/telegram/ui/Stories/`)
*   Existing `VistaGlass` Engine: `core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlass.kt`
*   Existing Story Backend Contract: `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/data/StoryApi.kt`

## Future Improvements

*   **Backend Subject Segmentation for Photo Cutouts:** Add an optional server-side segmentation endpoint if automatic subject cutout is desired without bundling an on-device ML runtime.
*   **Optional Server Video Transcode / `overlay_url`:** Adopt Appendix A extensions once `vista-backend` adds server-side transcoding or raster video overlay support.

## Appendix A: Optional Backend Extensions (Strictly Non-Blocking)

All 3 waves run client-only against the current `vista-backend` (`StoryApi.kt`). The optional server additions below improve bandwidth or search quality if built later, with zero impact if omitted:

| Field / Endpoint | Purpose | Client-Only Fallback | Feature Detection | Zero-Impact Removal |
| :--- | :--- | :--- | :--- | :--- |
| `POST v1/stories` `overlay_url` (optional PNG/WebP) | Single raster static overlay for video stories instead of vector stroke JSON | Progressive RDP-simplified strokes in `interactive_elements` (32 KB cap) | Server capability flag or ignored unknown field | Client keeps vector JSON path |
| `GET v1/stories/gifs/search` (server proxy) | Geo-unblocked, cached GIF search for Iran/Persian users | Curated/URL-based GIF picker (renders existing GIF URLs via `VistaApplication.newImageLoader()`) | Endpoint availability check / graceful error state | GIF tab degrades without crash |
| Server-side video transcode hook | Normalize >1080p / 10-bit HDR gallery videos after upload | Client-side `StoryVideoUploadPolicy` (`100 MB` / `60s`) + Camera2 `1080p@30` cap | Transparent to client | Raw upload path remains active |

## Appendix B: `VistaGlass` Sticker Plugin Catalog

| `typeId` | `LayerRenderMode` (Photo) | Variants (Tap-to-Cycle) | Wire Fields (`StoryElement`) | Player Action |
| :--- | :--- | :--- | :--- | :--- |
| `text` | `STATIC_BAKEABLE` (unless contains `#`/`@` -> `ALWAYS_LIVE_INTERACTIVE`) | 6 font styles × 4 bg modes | `content`, `fontSize`, `textStyle`, `textBackground`, `textAlign`, `color`, `backgroundColor`, `textGradient` | Inline `#hashtag` / `@mention` click when live |
| `drawing` | `STATIC_BAKEABLE` (video: live; `isFullStageLayer = true`) | 4 brushes (Pen/Neon/Marker/Eraser) | `content` (progressive RDP strokes via `StoryDrawingCodec`) | Non-interactive visual layer |
| `photo` | `STATIC_BAKEABLE` for `variant 0..3`; `ALWAYS_LIVE_INTERACTIVE` for `variant = 4` (Post Share) | 0=Squircle, 1=Circle, 2=Star, 3=Heart; 4=Post Card (locked) | `content` (URI/URL), `variant` | `variant = 4`: open shared post/profile deep link |
| `poll` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes (Porcelain, Obsidian, Aurora, Crystal) | `poll` (`StoryPoll`), `variant` | Optimistic vote + `POST /poll/{id}/vote` |
| `question` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes | `content` (prompt), `variant` | Viewer: answer glass sheet; Author: answers sheet |
| `countdown` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes | `content` (`"title\|targetMs"`), `variant` | Live 1s ticking countdown |
| `location` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes | `location` (`StoryLocation`), `variant` | Open location feed / map sheet |
| `weather` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes | `content` (`"city\|temp\|emoji"` snapshotted at creation), `variant` | Visual live-context badge |
| `date` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes (Jalali date / clock) | `content`, `variant` | Visual badge |
| `mention` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes | `mention` (`StoryMention`), `variant` | Open user profile |
| `hashtag` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes | `content` (tag), `variant` | Open hashtag feed |
| `link` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes | `link` (`StoryLink`), `variant` | Safe URL confirmation glass dialog |
| `reaction` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes + emoji strip | `content` (emoji), `variant` | Floating burst + `POST /reaction` |
| `music` | `ALWAYS_LIVE_INTERACTIVE` | 4 themes (card + compact pill) | `music` (`StoryMusic`), `variant` | Synced audio-only Media3 clipped chorus loop |
| `gif` | `ALWAYS_LIVE_INTERACTIVE` | 1 (animated via central Coil `ImageLoader`) | `content` (safe HTTP URL) | Animated playback (max 2 per story) |
| `emoji` | `ALWAYS_LIVE_INTERACTIVE` | 4 subtle glow/shadow variants | `content` (emoji), `variant` | Visual sticker |
| `media_transform` | N/A (video transform record) | N/A | `xNorm`, `yNorm`, `scale`, `rotation` | Read by `StoryCubePager` to transform video `TextureView`; skipped by overlay renderer |
| `unknown` | `ALWAYS_LIVE_INTERACTIVE` | N/A | Raw preserved | No-op fallback (`UnknownStickerFallbackPlugin`) |

--------------------------------------------------------------------------------

## Detailed Implementation Plan

All paths below are exact repo-relative paths from `e:/vista_native`. Zero new external Gradle dependencies or lockfile changes are introduced in any wave. Existing files `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/canvas/StoryStage.kt` and `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/canvas/StoryGestures.kt` remain unmodified (consumed as-is).

### Wave 1: Core Geometry, Persian RTL Text Engine, Shared `VistaGlass` Chrome & Sticker Plugins

#### 1. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/canvas/StoryGeometry.kt` (Modify)
*   **Type / Scope:** Pure-JVM geometry kernel (Android/Compose-free)
*   **Proposed Changes:**
    *   Add `LayerRenderMode` (`STATIC_BAKEABLE`, `ALWAYS_LIVE_INTERACTIVE`) and pure-JVM `partitionForPhotoExport(elements: List<StoryElement>, renderModeOf: (StoryElement) -> LayerRenderMode): Pair<List<StoryElement>, List<StoryElement>>` returning `(toBakeBottomPrefix, toKeepLive)` while preserving author Z-order.
    *   Add `StoryStageSpec.MinTouchTargetUnits = 44f` and `StageSize.minTouchHalfPx: Float get() = 22f * unit` for callers of `StoryHitTest.contains` (which already clamps `minTouchHalfPx`). Keep `LegacyStoryMapper` intact for `schema = 1` upcasting.

#### 2. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/render/StoryLineBadge.kt` (Modify) & `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/render/StoryRichText.kt` (Modify)
*   **Type / Scope:** Persian RTL text & multi-line pill badge engine
*   **Proposed Changes:**
    *   In `StoryRichText.kt`, remove `.defaultMinSize(minWidth = 120.dp)` from `BasicTextField` so rounded badges fit short Persian lines without excess horizontal padding. Expose `containsInteractiveEntities(text: String): Boolean` using `Regex("""(?<![^\s\n])[@#]([\u0600-\u06FF\u200C\w_]+)""")`.
    *   In `StoryLineBadge.kt`, clamp adjacent-line corner radii via `min(radius, abs(edgeA - edgeB) * 0.5f)` to prevent bezier self-intersection on mixed Persian/Latin/digit BiDi lines.

#### 3. `core/designsystem/src/main/java/ir/coffevista/vista_native/core/designsystem/glass/VistaGlassChrome.kt` (Create) & `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/components/StoryWedgeSlider.kt` (Create)
*   **Type / Scope:** Shared `VistaGlass` UI primitives replacing Material3 controls + Stories wedge slider
*   **Proposed Changes:**
    *   `VistaGlassChrome.kt`: Implement `VistaGlassSheet(onDismiss, isLiveMediaBackdrop, content)`, `VistaGlassDialog(onDismiss, isLiveMediaBackdrop, content)`, `VistaGlassPillButton(text, selected, onClick, icon?)`, and `VistaGlassTextField(value, onValueChange, placeholder)`. Both sheet and dialog wrap `androidx.compose.ui.window.Dialog(properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false))` so `VistaWindowBlurEffect` resolves `DialogWindowProvider` on API 31+, and bypass `VistaWindowBlurEffect` (falling back to translucent dark scrim + specular crescent rim) when `isLiveMediaBackdrop = true`.
    *   `StoryWedgeSlider.kt`: Reusable vertical tapered wedge slider (`value`, `valueRange`, `onValueChange`, `onDragStateChanged`) shared by text font-size and brush stroke-width studios.

#### 4. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/plugins/StoryStickerPlugin.kt` (Create), `StoryStickerPluginRegistry.kt` (Create), `StoryCorePlugins.kt` (Create), `StoryInteractivePlugins.kt` (Create)
*   **Type / Scope:** Plugin contract, registry & grouped plugin implementations
*   **Proposed Changes:**
    *   `StoryStickerPlugin.kt`: Define `StoryStickerPlugin<P>` and `UnknownStickerFallbackPlugin` wrapping flat `StoryElement` (`schema = 2`).
    *   `StoryCorePlugins.kt`: Implement `TextStickerPlugin` (uses `containsInteractiveEntities`), `DrawingStickerPlugin` (`isFullStageLayer = true`), `PhotoStickerPlugin` (`variant 0..3` static, `variant = 4` live), and `EmojiStickerPlugin`.
    *   `StoryInteractivePlugins.kt`: Implement `PollStickerPlugin`, `QuestionStickerPlugin`, `CountdownStickerPlugin`, `LocationStickerPlugin`, `WeatherStickerPlugin`, `DateStickerPlugin`, `MentionStickerPlugin`, `HashtagStickerPlugin`, `LinkStickerPlugin`, `ReactionStickerPlugin`, `MusicStickerPlugin`, and `GifStickerPlugin` (uses central `VistaApplication.newImageLoader()`, max 2 GIFs/story).
    *   `StoryStickerPluginRegistry.kt`: Register all 16 plugins with `UnknownStickerFallbackPlugin` default and explicit skip for `media_transform`.

#### 5. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/StoryTextEditorOverlay.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/StoryDynamicWidgetSheets.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/render/StoryElementRenderer.kt` (Modify)
*   **Type / Scope:** Editor overlays & unified renderer
*   **Proposed Changes:**
    *   Replace all Material3 `FilterChip`, `ModalBottomSheet`, `Dialog`, `OutlinedTextField`, and `Button` usages with `VistaGlassChrome` primitives and `StoryWedgeSlider`.
    *   Switch eyedropper in `StoryTextEditorOverlay.kt` to sample from a single downscaled snapshot (`<= 270×480`) captured once on eyedropper activation.
    *   Refactor `StoryElementRenderer.kt` to dispatch rendering through `StoryStickerPluginRegistry` (handling `isFullStageLayer` for `"drawing"` and skipping `"media_transform"`).

#### 6. `feature/feed/src/test/java/ir/coffevista/vista_native/features/stories/ui/canvas/StoryPluginAndBadgeTest.kt` (Create)
*   **Type / Scope:** Wave 1 JVM Unit Tests
*   **Proposed Changes:** Test `LegacyStoryMapper` `schema = 1`→`2` upcasting, `UnknownStickerFallbackPlugin`, `containsInteractiveEntities` with Persian + ZWNJ `#تهران`/`@کاربر`, `PhotoStickerPlugin.renderMode` (`variant 0..3` vs `4`), `partitionForPhotoExport` bottom-prefix partitioning (including static-over-live promotion), `StageSize.minTouchHalfPx`, and `StoryLineBadge` radius clamping.

---

### Wave 2: Modular Camera2 Studio, Layered Editor, Brush Studio & Hybrid Export

#### 7. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/camera/CameraCaptureEngine.kt` (Create), `TelegramShutterButton.kt` (Create), `CameraHud.kt` (Create), `SwipeUpGalleryDrawer.kt` (Create), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/StoryCameraStudio.kt` (Modify)
*   **Type / Scope:** Modular Camera2 capture studio
*   **Proposed Changes:**
    *   `CameraCaptureEngine.kt`: Single-threaded Camera2 state machine (`Closed -> Opening -> Preview -> Recording -> Stopping -> Error`) on dedicated `HandlerThread("StoryCamera2")` with `MediaRecorder` capped at `1080p @ 30fps, H.264/AVC SDR, 4–6 Mbps`; `ON_STOP` during `Recording` stops cleanly and deletes incomplete temp files.
    *   `TelegramShutterButton.kt`: Tap `< 200ms` photo, hold `>= 200ms` video, vertical drag zoom `0f..1f`, horizontal slide `>= 64.dp` hands-free lock.
    *   `CameraHud.kt` & `SwipeUpGalleryDrawer.kt`: Extracted top/bottom camera controls and velocity-driven MediaStore gallery drawer.
    *   `StoryCameraStudio.kt`: Thin coordinator wiring engine, shutter, HUD, and gallery drawer.

#### 8. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/EditorCanvasHost.kt` (Create), `EditorTopToolbar.kt` (Create), `EditorBottomPublishBar.kt` (Create), `PublishConfigSheet.kt` (Create), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/StoryEditorScreen.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/StoryDrawingEditorOverlay.kt` (Modify)
*   **Type / Scope:** Decomposed layered editor & brush studio
*   **Proposed Changes:**
    *   Break the 2,168-line `StoryEditorScreen.kt` into `EditorCanvasHost` (owns `transientTransforms` and `flushTransientTransform()`), `EditorTopToolbar` (Close/Undo/Redo/Aa/Stickers/Brush/Cutout/Music), `EditorBottomPublishBar` (Audience/24h-48h/Publish), and `PublishConfigSheet` (close-friends & tier-gated 48h upsell), driven by a single `ActiveEditorModal` sealed interface.
    *   In `StoryDrawingEditorOverlay.kt`, replace Material3 `FilterChip` brush/width chips with `VistaGlassPillButton` and `StoryWedgeSlider`, and display soft budget pressure when strokes approach the 32 KB video JSON cap.

#### 9. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/render/RdpStrokeSimplifier.kt` (Create), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/render/HybridStoryExporter.kt` (Create), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/render/StoryRasterizer.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/editor/StoryEditorViewModel.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/data/StoryUploadManager.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/data/StoryUploadWorker.kt` (Modify)
*   **Type / Scope:** Unified hybrid 1:1 export & upload telemetry
*   **Proposed Changes:**
    *   `RdpStrokeSimplifier.kt`: Progressive RDP simplification (`0.002f -> 0.004f -> 0.008f`) quantized to 4 decimal places inside `StoryDrawingCodec`'s existing format + post-bake payload cap enforcement (max 20 elements, max 32 KB JSON).
    *   `HybridStoryExporter.kt`: Foreground Main-thread off-viewport Compose `1080×1920` capture (`Density(1f, fontScale = 1f)`, drawn at `alpha = 1f` outside visible bounds, awaited via `withFrameNanos` + `CompletableDeferred`, `GraphicsLayer.toImageBitmap()`, ~25 MB peak heap, JPEG compression on `Dispatchers.IO`, `Trace.beginSection("StoryExport.hybrid")`) for both Photo Publish and cancelable Manual Save-to-Gallery.
    *   `StoryRasterizer.kt`: Remove legacy `drawTextElement`, `drawWidgetElement`, and `exportStoryToFile` parallel render paths; keep only `extractDominantColors` and `loadMediaBitmap` (with `inSampleSize` downsampling to `<= 1080×1920`).
    *   `StoryEditorViewModel.kt`: Collapse the duplicate publish paths into one `HybridStoryExporter` → `StoryUploadManager` pipeline; invoke foreground capture for photos, strip baked bottom-prefix elements, and pass `bakedCount` + `toKeepLive`.
    *   `StoryUploadManager.kt`: Add `bakedCount: Int = 0` to `PendingStoryUpload` and forward `KEY_UPLOAD_ID` and `KEY_BAKED_COUNT` into `StoryUploadWorker` `workDataOf`.
    *   `StoryUploadWorker.kt`: Emit structured stage telemetry (`upload_music | upload_cutout | upload_primary | create_story | cleanup_orphan`) with `uploadId`, `mediaType`, `bakedCount`, `liveCount`, `durationMs`, `errorCode`/`httpStatus` (no `rasterize` worker stage); skip cutout upload for baked photo cutouts.

#### 10. `feature/feed/src/test/java/ir/coffevista/vista_native/features/stories/ui/export/HybridExportAndRdpTest.kt` (Create), `feature/feed/src/test/java/ir/coffevista/vista_native/features/stories/ui/camera/CameraCaptureEngineStateTest.kt` (Create), `feature/feed/src/androidTest/java/ir/coffevista/vista_native/features/stories/ui/export/StoryExportParityTest.kt` (Create)
*   **Type / Scope:** Wave 2 JVM & Instrumented Tests
*   **Proposed Changes:**
    *   `HybridExportAndRdpTest.kt`: Test progressive RDP escalation, 32 KB / 20-element cap, bottom-prefix stripping (preserving `#`/`@` text, `variant = 4`, and static-above-live elements), and `flushTransientTransform` Undo/Publish ordering.
    *   `CameraCaptureEngineStateTest.kt`: Test all state transitions (`Closed -> Opening -> Preview -> Recording -> Stopping -> Error`), illegal transition rejection, and `ON_STOP`-during-`Recording` cleanup.
    *   `StoryExportParityTest.kt`: Render Persian RTL text (`VistaFontFamily` + gradient + `StoryLineBadge`) + drawing + shape cutout into `1080×1920` JPEG and assert SSIM `>= 0.98` (or sampled region color delta `< 4/255`) against live Compose stage.

---

### Wave 3: Root Translucent Overlay Player, Bounded 2-Slot Video Pool & Ring Queue

#### 11. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/data/StoryRepository.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/tray/StoryRingAnchorRegistry.kt` (Create), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/tray/StoryTray.kt` (Modify)
*   **Type / Scope:** Ring queue deduplication, deferred sorting & anchor tracking
*   **Proposed Changes:**
    *   `StoryRepository.kt`: Deduplicate `StoryUser` by `id` and merge duplicate `Story` by `story.id` (latest `createdAt` wins, `isViewed` OR-merged); add `setPlayerOverlayActive(Boolean)` and `commitPendingViewedReorder()`.
    *   `StoryRingAnchorRegistry.kt`: Reactive `Map<String, Rect>` + `LocalStoryRingAnchorRegistry` `CompositionLocal`.
    *   `StoryTray.kt`: Dispatch `userId: String` against the canonical normalized list, register visible ring `boundsInWindow()` into `StoryRingAnchorRegistry`, and proactively `scrollToItem` on `LazyListState` when `activeUserId` changes in the player.

#### 12. `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/player/StoryVideoPlayerPool.kt` (Create), `StoryCubePager.kt` (Create), `StoryPlayerHud.kt` (Create), `StoryReplyComposer.kt` (Create), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/player/StoryPlayerScreen.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/stories/ui/player/StoryElementsOverlay.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/ui/components/FeedVideoPlaybackCoordinator.kt` (Modify)
*   **Type / Scope:** Decomposed player, 2-slot decoder pool, feed lease handoff & gesture arbitration
*   **Proposed Changes:**
    *   `FeedVideoPlaybackCoordinator.kt`: Add `suspendForOverlay()` / `resumeAfterOverlay()` to release feed video hardware `MediaCodec` while preserving its last-frame thumbnail during story playback.
    *   `StoryVideoPlayerPool.kt`: Fakeable `StoryVideoSlot` interface + hard-capped 2-slot video `ExoPlayer` pool (`Active` + directional `Standby` pre-warmed only for video neighbors) backed by `SimpleCache`/`CacheWriter`; evict `Standby` on `PlaybackException.ERROR_CODE_DECODER_INIT_FAILED` or `MediaCodec.CodecException.ERROR_INSUFFICIENT_RESOURCE` (`error.cause`); dedicated audio-only `ExoPlayer` for `music` sticker; log `story_video_ttff_ms`, `cache_hit`, and `PlaybackException.errorCodeName`.
    *   `StoryCubePager.kt`: `TextureView` (`surface_type="texture_view"`), `media_transform` reader, and thumbnail hold until `onRenderedFirstFrame()`.
    *   `StoryPlayerHud.kt`, `StoryReplyComposer.kt`, `StoryPlayerScreen.kt`, `StoryElementsOverlay.kt`: Locked Persian RTL tap direction (left 68% = next, right 32% = previous), deterministic gesture priority, velocity drag-to-dismiss (`> 140.dp || velocityY > 900.dp/s`) to `anchorRects[activeUserId]` with slide+fade fallback, and `VistaGlassDialog` replacing Material3 dialogs.

#### 13. `feature/shell/src/main/java/ir/coffevista/vista_native/features/shell/VistaShell.kt` (Modify), `feature/shell/src/main/java/ir/coffevista/vista_native/features/shell/ShellFeatureContent.kt` (Modify), `feature/shell/src/main/java/ir/coffevista/vista_native/features/shell/ShellRoutes.kt` (Modify), `app/src/main/java/ir/coffevista/vista_native/navigation/AppNavGraph.kt` (Modify), `feature/feed/src/main/java/ir/coffevista/vista_native/features/feed/ui/FeedScreen.kt` (Modify)
*   **Type / Scope:** Root translucent overlay host for all story entry points
*   **Proposed Changes:** Replace the opaque `StoryPlayerRoute` in `VistaShell.kt` with a root translucent overlay `Box` hoisted above the `NavHost` (suppressing bottom nav island and `StoryPublishLiquidWaveHost` while open, restoring system bar contrast, wiring `BackHandler`, providing `LocalStoryRingAnchorRegistry`, invoking `FeedVideoPlaybackCoordinator.suspendForOverlay()`/`resumeAfterOverlay()`, and calling `StoryRepository.commitPendingViewedReorder()` on dismiss). Update `ShellFeatureContent.kt`, `ShellRoutes.kt`, `AppNavGraph.kt`, and `FeedScreen.kt` to open the overlay by `userId: String` across Feed, Profile, Highlights, Location, and deep links.

#### 14. `feature/feed/src/test/java/ir/coffevista/vista_native/features/stories/ui/player/StoryPlayerPoolAndQueueTest.kt` (Create)
*   **Type / Scope:** Wave 3 JVM Unit Tests
*   **Proposed Changes:** Test `StoryUser`/`Story` deduplication & merge precedence, deferred viewed-to-end sort ordering, 2-slot `StoryVideoPlayerPool` decoder cap & `MediaCodec.CodecException.ERROR_INSUFFICIENT_RESOURCE` standby eviction (via fake `StoryVideoSlot`), directional standby selection (video vs. photo neighbor), off-screen anchor fallback decision, and RTL tap + rotated inverse-transform hit-test priority.

---

### Verification Plan

*   **Compilation & Build (Every Wave):**
    ```powershell
    ./gradlew :feature:feed:compileDebugKotlin :feature:shell:compileDebugKotlin :app:compileBetaDirectDebugKotlin
    ```
    (`:app` defines flavor dimensions `beta`/`production` × `bazaar`/`myket`/`direct`; `:app:compileBetaDirectDebugKotlin` verifies full app wiring.) Must pass with zero errors and zero modifications to Gradle dependency lockfiles.
*   **JVM Unit Tests (Every Wave):**
    ```powershell
    ./gradlew :feature:feed:testDebugUnitTest --tests "ir.coffevista.vista_native.features.stories.*"
    ```
    Must pass all existing story tests (`StoryGeometryAndTextEngineTest`, `StoryRepositoryTest`, `StorySecurityGuardTest`, `StoryUploadStateTest`, `StoryEditorMusicIntegrationTest`, `StoryVideoUploadPolicyTest`) plus all new Wave 1–3 tests (`StoryPluginAndBadgeTest`, `HybridExportAndRdpTest`, `CameraCaptureEngineStateTest`, `StoryPlayerPoolAndQueueTest`).
*   **Instrumented & Device Profiling Verification (Waves 2 & 3):**
    *   `StoryExportParityTest` on API 33+ emulator/device verifying SSIM `>= 0.98` for Persian RTL text (`VistaFontFamily`), `StoryLineBadge`, gradient, drawing, and shape cutout in `1080×1920` JPEG with zero editor layout shift.
    *   Profile HWUI rendering / `FrameMetrics` on a mid-range Android device (3–4 GB RAM) verifying 60fps sticker gestures and 3D cube transitions, zero black frames across rapid video swipes, animated GIF playback via central `ImageLoader`, velocity drag-to-dismiss returning to the active avatar ring, and viewed rings turning gray and moving to the end of `StoryTray` after close.
*   **Telemetry Verification:** Confirm structured stage logs in `StoryUploadWorker` (`uploadId`, `bakedCount`, `liveCount`, `durationMs`) and `story_video_ttff_ms` / `cache_hit` / `PlaybackException.errorCodeName` logs in `StoryVideoPlayerPool` under Logcat debug builds.

--------------------------------------------------------------------------------

*Drafted with EGM*
