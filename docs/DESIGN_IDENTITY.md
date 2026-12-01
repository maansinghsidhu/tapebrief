# TapeBrief — Design Identity

> **Archetype: Analog Tape & Precision Studio** (a *Darkroom Studio* × *Tactile Instrument* hybrid).
> TapeBrief should feel like a boutique reel-to-reel deck crossed with a broadcast engineer's logbook:
> obsidian hardware, a single burnt-vermilion REC lamp, editorial serif titling and machine-precise
> tabular timecode. It must look nothing like the factory's previous apps (KeepBill's warm archival
> paper, ChromaTrue's lab instrument greys, LabelRay's Swiss utility, SplitLedger's vivid ledger).

## 1. Brand Mood
- **Quiet, private, professional.** A studio at 2 a.m.: nothing glows except what matters.
- **Analog warmth, digital precision.** Brushed slate panels, tape-reel geometry, hairline VU ticks — but
  every number is exact, tabular and monospaced.
- **Trust signal:** the vermilion lamp is the *only* saturated colour on screen while recording. When it
  is lit, audio is being captured and flushed to disk every 5 seconds. When it is dark, nothing listens.

## 2. Color System (`ui/theme/Color.kt`)
OLED-dark first. Light theme is a "studio daylight" variant (bone paper + graphite), never purple.

| Token | Dark (default) | Light | Role |
|---|---|---|---|
| `background` | `#0B0C0F` obsidian | `#F3F0EA` bone | Canvas |
| `surface` | `#111317` charcoal | `#FBF9F5` | Primary panels |
| `surfaceContainer` | `#181B20` brushed slate | `#ECE8E0` | Cards, sheets |
| `surfaceContainerHigh` | `#20242A` | `#E3DED4` | Raised controls |
| `outline` | `#3A3F47` hairline | `#B8B2A6` | Dividers, VU ticks |
| `primary` | `#E84A27` burnt vermilion | `#C23A1A` | REC lamp, record FAB, live state |
| `secondary` | `#D9B26F` tape-oxide brass | `#8A6A2E` | Bookmarks, detents, citations |
| `tertiary` | `#7FB7A6` phosphor teal | `#2F6F5F` | Transcript sync / "now playing" line |
| `onSurface` | `#E9E6E0` | `#1B1D21` | Body text (≥ 12:1 on surface) |
| `onSurfaceVariant` | `#A7A39B` | `#4A4740` | Metadata (≥ 6:1) |
| `error` | `#FF6B5E` | `#B3261E` | Failures |

- **Material You:** optional toggle in Settings ("Match wallpaper colours"), **off by default** so the
  signature obsidian + vermilion is what every screenshot and first launch shows.
- Pro surfaces get a brass hairline border (`secondary @ 40%`) — never a gradient, never purple.

## 3. Typography (`ui/theme/Type.kt`, bundled in `res/font/`, all SIL OFL 1.1)
| Role | Font | Notes |
|---|---|---|
| Display / headline / tape titles | **Instrument Serif** Regular + Italic | Editorial, condensed serif; italic for brief section heads ("*Executive summary*") |
| Body / labels | **Inter** Regular / Medium / SemiBold | Legible transcript reading at 16sp, line-height 1.5 |
| Timecode / counters / file sizes | **JetBrains Mono** Regular / Medium | `fontFeatureSettings = "tnum"` everywhere a number changes live |

The live recorder counter is a 56sp JetBrains Mono `HH:MM:SS` with tabular figures so digits never jitter.

## 4. Shape & Layout
- Small radii (`4dp / 8dp / 12dp`) — machined, not bubbly. The record FAB is the only full circle.
- Hairline (`1dp outline`) dividers between transcript paragraphs, like a logbook.
- Edge-to-edge (`enableEdgeToEdge()`), all scaffolds consume `WindowInsets.safeDrawing`;
  bottom bar respects gesture insets; IME padding on search and vault Q&A.
- **Adaptive:** < 600dp → bottom `NavigationBar`; ≥ 600dp → `NavigationRail` + two-pane
  (tape list | tape detail) on expanded widths. Verified at 360dp width and 1.5× font scale.
- **48dp minimum** touch targets on every icon button, bookmark chip and transcript row.

## 5. Signature Micro-Interactions & Haptics
1. **Acoustic waveform scrubber** (`ui/components/WaveformScrubber.kt`): a Compose `Canvas` of mirrored
   amplitude bars over a hairline tape track. Drag to scrub; the playhead is a phosphor-teal needle.
   Crossing a **bookmark** fires a `HapticFeedbackType.TextHandleMove` *detent* and the brass bookmark
   tick briefly swells. Release fires `LongPress`-weight confirmation.
2. **REC lamp breathing:** the vermilion lamp pulses with `infiniteRepeatable` at 1.2s, and the live
   waveform scrolls right-to-left like tape passing the head. `+ Bookmark` fires a confirm haptic and drops
   a brass tick onto the moving tape.
3. **Transcript sync:** the active segment gets a teal left rule and auto-scrolls; tapping any segment seeks
   audio to its `[MM:SS]` (tap-to-seek).

## 6. Native Android Superpowers
- **Quick Settings Tile "Instant Private Memo"** — one tap from the shade/lockscreen starts the crash-safe
  recorder (opens the recorder activity which starts the `microphone` foreground service).
- **Ongoing notification actions:** `+ Bookmark`, `Pause / Resume`, `Stop & save`.
- **Glance widget "Brief Board":** recent tapes + pending action items, theme-aware obsidian card.
- **App shortcuts:** "New private memo", "Ask the Voice Vault".

## 7. Instant Utility & Privacy
- No login wall, no onboarding carousel. First launch shows an inviting empty deck with one vermilion
  **Record** button and a **"Load demo lecture & meeting"** bench so value is visible in one tap.
- Capture + transcription never touch the network. Network is used only for an explicit, user-started
  model download (resumable WorkManager job). Google sign-in exists only in the `play` flavor and only in
  Settings › Sync.

## 8. Accessibility
- All icon buttons carry `contentDescription`; waveform exposes progress semantics
  (`ProgressBarRangeInfo`) and custom accessibility actions for "jump to next bookmark".
- Text contrast ≥ 4.5:1 in both themes; the vermilion is never used as body text on charcoal.
- Respects system font scale to 1.5× (no fixed-height text containers).
