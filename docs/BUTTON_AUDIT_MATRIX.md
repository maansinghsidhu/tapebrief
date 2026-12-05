# TapeBrief — Complete Button, Feature & Screen Audit Matrix

- **App Slug**: `tapebrief`
- **Package / Application ID**: `io.appfactory.tapebrief` (`foss`) / `com.tapebrief` (`play`)
- **Stack**: Native Kotlin + Jetpack Compose + Material 3 (`foss` & `play` dual flavors)
- **Audit Date**: 2026-12-05

---

## 1. Navigation Shell & Global Controls (`AppRoot.kt`)

| # | Screen / Component | Button / Control | Expected Real Function | Code Status |
|---|---|---|---|---|
| 1 | Bottom Navigation / Rail | `Deck` tab (`nav_deck`) | Switches active destination to Deck tape list (or 2-pane split on expanded screens) | Verified (`StudioDestination.DECK`) |
| 2 | Bottom Navigation / Rail | `Vault` tab (`nav_vault`) | Switches to Voice Vault and triggers `vaultVm.refreshCorpus()` | Verified (`StudioDestination.VAULT`) |
| 3 | Bottom Navigation / Rail | `Settings` tab (`nav_settings`) | Switches to Studio Settings | Verified (`StudioDestination.SETTINGS`) |
| 4 | Deck Scaffold | Mic FAB (`cd_start_new_tape`) | Opens `StartRecordingSheet` modal bottom sheet | Verified (`onOpenStartSheet`) |

---

## 2. Deck Screen & Start Recording Sheet (`DeckScreen.kt`)

| # | Screen / Component | Button / Control | Expected Real Function | Code Status |
|---|---|---|---|---|
| 5 | Deck Top Bar | Search toggle icon (`cd_search_transcripts` / `cd_close_search`) | Shows/hides `DeckSearchBar`; clears query on close | Verified |
| 6 | Deck Top Bar | Import Audio icon (`cd_import_audio`) | Opens Android SAF `OpenDocument("audio/*")` picker and imports audio into local Room + WAV | Verified |
| 7 | Deck Top Bar | Load Demo icon (`cd_load_demo`) | Seeds demo lecture, meeting & memo idempotently and opens first tape | Verified |
| 8 | Search Bar | Clear query `X` icon (`cd_clear_search`) | Clears `searchQuery` | Verified |
| 9 | Search Hits List | Search hit card / `[MM:SS]` TimecodeChip | Navigates to `TapeDetailScreen` and seeks to `hit.startMs` | Verified |
| 10 | Crash Recovery Banner | `Dismiss` (`action_dismiss`) | Clears recovery banner state | Verified |
| 11 | Crash Recovery Banner | `Open tape` (`deck_btn_open_tape`) | Opens the first recovered tape in `TapeDetailScreen` | Verified |
| 12 | Empty Deck Bench | `Record memo or lecture` (`deck_btn_record`) | Opens `StartRecordingSheet` | Verified (centered label fix applied) |
| 13 | Empty Deck Bench | `Load demo lecture & meeting` (`deck_btn_load_demo`) | Seeds 3 demo tapes and opens first demo tape | Verified (centered label fix applied) |
| 14 | Empty Deck Bench | `Import audio file` (`deck_btn_import_audio`) | Opens Android SAF `OpenDocument("audio/*")` picker | Verified |
| 15 | Category Filter Row | `All tapes`, `Lecture`, `Meeting`, `Memo` FilterChips | Filters tape list by `TapeKind` (or clears filter) | Verified |
| 16 | Queued Banner | `Run now` (`deck_btn_run_now`) | Enqueues immediate WorkManager transcription for all queued tapes | Verified |
| 17 | Empty Category State | `Show all tapes` (`deck_btn_show_all`) | Resets `kindFilter` to `null` | Verified |
| 18 | Tape Cards List | `TapeCardRow` click | Selects tape, loads `TapePlayer`, opens `TapeDetailScreen` | Verified |
| 19 | Start Recording Sheet | `Lecture` / `Meeting` / `Memo` FilterChips | Selects `TapeKind` for new recording | Verified |
| 20 | Start Recording Sheet | Tape title `OutlinedTextField` | Sets custom title for new recording | Verified |
| 21 | Start Recording Sheet | `Start Microphone Recording` (`sheet_record_btn_mic`) | Requests `RECORD_AUDIO` (+ `POST_NOTIFICATIONS` on API 33+) and starts `RecorderService` FGS | Verified (centered label + localized fallback error fixed) |
| 22 | Start Recording Sheet | `Record Demo Bench Signal (No Mic)` (`sheet_record_btn_bench`) | Starts in-process `BenchCaptureRunner` synthetic PCM capture into `LiveRecorderScreen` | Verified (centered label + localized title/bookmark fixed) |

---

## 3. Live Recorder Screen (`LiveRecorderScreen.kt`)

| # | Screen / Component | Button / Control | Expected Real Function | Code Status |
|---|---|---|---|---|
| 23 | Live Header | Tape title `OutlinedTextField` | Updates active recording title in `RecordingSession` and notification | Verified |
| 24 | Live Header | `Lecture` / `Meeting` / `Memo` FilterChips | Updates active recording `TapeKind` in `RecordingSession` | Verified |
| 25 | Live Transport Dock | `+ Bookmark` (`action_add_bookmark`) | Persists numbered bookmark at current elapsed time in Room & live tape canvas | Verified (localized default label fixed) |
| 26 | Live Transport Dock | `Label` (`recorder_btn_label`) | Opens `NamedBookmarkDialog` to save a custom-labeled bookmark at current timestamp | Verified |
| 27 | Named Bookmark Dialog | Label input, `Drop Bookmark`, `Cancel` | Inserts custom bookmark or cancels dialog | Verified |
| 28 | Live Transport Dock | `Pause` / `Resume` (`action_pause` / `action_resume`) | Pauses/resumes PCM capture without stopping session | Verified |
| 29 | Live Transport Dock | `Stop & Save` (`recorder_btn_stop_save`) | Finalizes WAV stitch, saves tape to Room, updates Glance widget, triggers auto-transcription | Verified |

---

## 4. Tape Detail, Playback, Transcript & AI Brief (`TapeDetailScreen.kt` & `TapeBriefTab.kt`)

| # | Screen / Component | Button / Control | Expected Real Function | Code Status |
|---|---|---|---|---|
| 30 | Detail Top Bar | Back arrow (`cd_back_to_deck`) | Clears selected tape and returns to Deck list (compact mode) | Verified |
| 31 | Detail Top Bar | Rename pencil (`cd_rename_tape`) | Opens `RenameTapeDialog` -> updates title in Room & widget | Verified |
| 32 | Detail Top Bar | Export / Share (`cd_export_tape`) | Opens `DropdownMenu` (`Markdown (.md)`, `Subtitles (.srt)`, `Plain text (.txt)`, `Audio (WAV)`) -> writes file & launches Android Share sheet via `FileProvider` | Verified |
| 33 | Detail Top Bar | Delete trash (`cd_delete_tape`) | Opens delete confirmation `AlertDialog` -> deletes WAV, chunks, Room rows, updates widget, returns to Deck | Verified |
| 34 | Audio Transport Deck | `WaveformScrubber` | Tap or horizontal drag seeks playhead; snaps to bookmark detents | Verified |
| 35 | Transport Meta Row | `Skip silence` FilterChip | Toggles silence skipping during playback (`SilenceSkipper`) | Verified |
| 36 | Transport Meta Row | Speed AssistChip (`1.0×`..`2.0×`) | Cycles playback speed (`1.0 -> 1.25 -> 1.5 -> 2.0 -> 1.0`) | Verified |
| 37 | Transport Cluster | Rewind 10s (`cd_rewind_10s`) | Seeks backward 10,000 ms (clamped at 0) | Verified |
| 38 | Transport Cluster | Play / Pause (`cd_play_audio` / `cd_pause_playback`) | Starts/pauses `MediaPlayer` audio playback | Verified |
| 39 | Transport Cluster | Forward 10s (`cd_forward_10s`) | Seeks forward 10,000 ms (clamped at duration) | Verified |
| 40 | Transport Cluster | Next bookmark (`cd_next_bookmark`) | Jumps playhead to next bookmark after current position | Verified |
| 41 | Transport Cluster | Quick bookmark (`cd_add_bookmark`) | Drops bookmark at current playhead and shows snackbar | Verified |
| 42 | Bookmark Chips Rail | `+ Label bookmark` (`detail_btn_label_bookmark`) | Opens `NamedBookmarkDialog` at current playhead | Verified |
| 43 | Bookmark Chips Rail | Bookmark chip & delete `X` | Tapping chip seeks to `bm.positionMs`; tapping `X` deletes bookmark | Verified |
| 44 | Workspace Tabs | `Transcript (N)` / `Brief` (`Brief · Pro`) tabs | Switches between transcript logbook and structured AI brief | Verified (localized German/Italian tab titles fixed) |
| 45 | Transcript Tab | `Filter transcript lines…` input | Live-filters transcript segments by keyword | Verified |
| 46 | Transcript Tab | Transcript row / `[MM:SS]` chip | Seeks playback to `segment.startMs` | Verified |
| 47 | Transcript Empty | `Transcribe Locally Now` / `Queue Overnight` / `Open Offline Model Hub` | Enqueues WorkManager transcription or navigates to Model Hub in Settings | Verified |
| 48 | Brief Tab (Free Gate) | `Enable Pro Preview (Free)` | Enables `AppTier.PRO` via `EntitlementRepository` (in debug/preview builds) | Verified |
| 49 | Brief Tab (Pro) | `Generate Brief` / `Regenerate` | Runs `OnDeviceBriefEngine` (or BYOK Gemini on Play) and persists brief in Room | Verified |
| 50 | Brief Tab (Pro) | Executive summary `[MM:SS]` chips | Seeks playback to citation timestamp | Verified |
| 51 | Brief Tab (Pro) | `Export .ics` (`brief_btn_export_ics`) | Generates RFC 5545 `.ics` calendar file and launches Share sheet | Verified |
| 52 | Brief Tab (Pro) | Action item `Checkbox` & `[MM:SS]` chip | Toggles `done` state in Room & updates pending count in Glance widget | Verified |
| 53 | Brief Tab (Pro) | Chapter cards & `[MM:SS]` chips | Seeks playback to `chapter.startMs` | Verified |
| 54 | Brief Tab (Pro) | `Copy Anki TSV` (`brief_btn_copy_anki`) | Copies `term\tdefinition` TSV to clipboard AND shows localized snackbar confirmation | Fixed (added snackbar confirmation `msg_anki_copied`) |
| 55 | Brief Tab (Pro) | Flashcard card & `[MM:SS]` chip | Tapping card toggles definition visibility; `[MM:SS]` seeks playback | Verified |

---

## 5. Voice Vault Screen (`VoiceVaultScreen.kt`)

| # | Screen / Component | Button / Control | Expected Real Function | Code Status |
|---|---|---|---|---|
| 56 | Vault Free Gate | `Enable Pro Preview (Free)` | Unlocks `AppTier.PRO` preview | Verified |
| 57 | Vault (Pro) | 3 Suggested Question AssistChips | Populates question and immediately executes `SemanticVault` search | Verified |
| 58 | Vault (Pro) | Question `OutlinedTextField` | Edits semantic query | Verified |
| 59 | Vault (Pro) | `Search Local Voice Vault` button | Runs TF-IDF / concept search across all local transcripts | Verified |
| 60 | Vault (Pro) | Citation card / `[MM:SS]` chip | Navigates to Deck, opens cited tape, and seeks to `citation.startMs` | Verified |

---

## 6. Studio Settings, Auth & Subscription (`SettingsScreen.kt`, `SettingsAccountCards.kt`, `SettingsDataAndAboutCards.kt`, `SubscriptionScreen.kt`, `AuthScreen.kt`, `PolicyDialogs.kt`)

| # | Screen / Component | Button / Control | Expected Real Function | Code Status |
|---|---|---|---|---|
| 61 | Account Card (FOSS) | `Export Local Studio Backup (.json)` | Serializes tapes/transcripts/bookmarks/briefs to JSON & launches Share sheet | Verified |
| 62 | Account Card (Play) | `Sign In / Create Account` / `Sync Now` / `Restore` / `Log Out` / `Delete Account` | Opens `AuthScreen` or executes Firebase/Preview cloud sync, restore, sign-out dialog, or 2-step + reauth account deletion | Verified |
| 63 | Plan & Tier Card | `Compare Tiers & Manage Plan` | Opens `SubscriptionScreen` | Verified |
| 64 | Speech Model Hub | `Download` / `Resume` / `Pause` / `Set Active` / `Remove` per model | Enqueues/cancels `ModelDownloadWorker` or activates/deletes model on disk | Verified |
| 65 | Studio Preferences | Theme chips (`Obsidian Dark`, `Studio Daylight`, `Follow System`) | Persists `StudioThemeMode` in DataStore & updates theme immediately | Verified |
| 66 | Studio Preferences | `Material You dynamic colors` Switch | Persists `dynamicColor` in DataStore | Verified |
| 67 | Studio Preferences | Default category chips (`Lecture`, `Meeting`, `Memo`) | Persists `defaultKind` in DataStore | Verified |
| 68 | Studio Preferences | `Auto-transcribe` / `Overnight batch` / `Skip silence` / `Haptics` Switches | Persists boolean preferences in DataStore | Verified |
| 69 | Studio Preferences | `Process N Queued Tape(s) Now` (when `queuedCount > 0`) | Enqueues immediate transcription for queued tapes | Verified |
| 70 | Studio Preferences | `Load Demo Lecture, Meeting & Memo` | Seeds demo bench idempotently | Verified |
| 71 | Language Card | `Language` row -> `LanguagePickerDialog` (System Default + 13 locales + `Cancel`) | Applies per-app locale via `LocaleManager` (API 33+) or recreated `Configuration` (< API 33) | Verified |
| 72 | Data & Privacy | `Export Studio Backup (.json)` | Exports JSON backup via Share sheet | Verified |
| 73 | Data & Privacy | `Clear Export & Temp Cache` -> `ClearCacheConfirmationDialog` | Clears `cache/exports` and `import_*` scratch files without touching saved tapes | Verified |
| 74 | Data & Privacy | `Privacy Policy` / `Terms of Service` rows | Opens `PolicyDocumentDialog` | Verified |
| 75 | About & Growth | `Rate TapeBrief` / `Share TapeBrief` / `Send Feedback` / `Open-Source Licenses` | Opens repo/Play Store, shares app link, opens email/issues intent, or opens Licenses dialog | Verified |
| 76 | About & Growth (Play) | BYOK Gemini Switch, API Key field, `Save Key`, `Clear Key` | Saves/clears optional Gemini API key on Play flavor | Verified |
| 77 | Developer / Preview | `Developer / Preview` accordion + `Pro Studio Preview` Switch | Expands/collapses section and toggles `AppTier.FREE` <-> `AppTier.PRO` | Verified |
| 78 | Subscription Screen | `Back to Settings`, Plan cards (`Monthly`/`Annual`/`Lifetime`), Primary Preview/Upgrade button, `Restore Purchases`, `Manage on Google Play` (Play), `Terms`, `Privacy` | Selects plan, toggles Pro preview, refreshes entitlements, opens Play subscriptions or policy dialogs | Verified |
| 79 | Auth Screen (FOSS / Play) | `Back to Settings`, `Export Backup` / `Continue Offline` (FOSS) or Google Sign-In, `Sign In`/`Create Account` chips, Email/Password/Name fields, Password visibility toggle, `Forgot password?` dialog, Submit, `Continue Without Account` | Navigates back, exports JSON, or authenticates via Credential Manager / Firebase Auth / Local Preview | Verified |

---

## 7. Native Android Superpowers

| # | Superpower | Entry Point | Expected Real Function | Code Status |
|---|---|---|---|---|
| 80 | Glance Home Widget | `BriefBoardWidget` (`● REC` pill & tape rows) | Displays recent 3 tapes + pending action count; tapping `● REC` launches `MainActivity(ACTION_START_MEMO)`; tapping a tape opens `MainActivity(ACTION_OPEN_TAPE)` | Verified |
| 81 | Quick Settings Tile | `InstantMemoTileService` | Shows active/inactive recording state; tap launches `MainActivity(ACTION_START_MEMO)` | Verified |
| 82 | App Shortcuts | `shortcuts.xml` (`New memo`, `Voice Vault`) | Launches instant memo recording or Voice Vault tab directly | Verified |
| 83 | Audio Share Target | `MainActivity` (`ACTION_SEND` / `ACTION_VIEW` `audio/*`) | Imports shared WAV/M4A/MP3 into local Deck and enqueues transcription | Verified |
