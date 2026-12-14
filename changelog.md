---v1.4.2
# NABEAT 1.4.2

Lyrics translation survives a free model ending

## Fixes
- If the chosen free OpenRouter model is busy, rate-limited, refuses, or its free route ends, NABEAT now tries every other free preset in order (Nemotron before the Gemmas) before falling back to Google — previously it tried only one fallback, and that was the Gemma endpoint that had already errored on some phones
- The four free presets were re-checked against OpenRouter's model list on 14 December 2026

---v1.4.1
# NABEAT 1.4.1

Fixes for the theme screen and for translating lyrics with your own API key

## Fixes
- Settings › Theme & colours now scrolls all the way down: the theme grid and the neon colour chips are no longer hidden behind the mini player or the bottom bar
- The grey/blue Material mockup at the top of the theme screen only shows for the Material look; NABEAT themes use their own preview cards
- The account menu scrolls on short screens
- Own-API translation: OpenRouter's "Provider returned error" is fixed. Gemma models get the instructions inside the user message (Google rejects a separate system prompt), the strict JSON schema that free providers refuse is no longer sent through OpenRouter, and a failed request is retried once in a plain compatibility form
- If a free OpenRouter model is busy, rate-limited or refuses the request, NABEAT tries one more free model before falling back to Google
- New default free model: Meta Muse Ember (meta/muse-ember-1.1:free); the model list now offers four free models plus custom
- The Test button explains what went wrong (wrong key, no credits, model busy, provider refused, network) and shows the provider's own reason
- KIE.ai errors sent inside a normal reply are now recognised too

---v1.4.0
# NABEAT 1.4.0

The 3D clay and neumorphism look is now really 3D, and nothing is glaring white any more

## Highlights
- Rebuilt 3D surfaces: big soft drop shadows plus inner light and dark rims give clay surfaces a real puffy, raised look; pressed and selected items sit in a sunken well
- Neon Elegan: proper dark neumorphism (a light edge top-left and a dark shadow bottom-right on a graphite base) with a real neon glow on the play button, progress bar and active items
- Much more of the app is 3D: every bottom-bar tab is its own button, the shuffle/previous/next/repeat controls are raised round buttons, the artwork sits on a raised frame, the Home history/search buttons are raised, and settings groups, chips, cards, menus, sheets and the mini player have stronger depth
- No white, no glare: Clay Terang and Clay Pastel Imut now use calm mid-tone backgrounds (lavender, muted pink-lilac) instead of near-white
- Clay Pastel Imut is more colourful: every chip and card gets its own saturated pastel (pink, lilac, mint, baby blue, butter, peach)
- The red neon accent is a little lighter so red text stays readable; all text keeps at least 4.5:1 contrast
- Shadows need Android 9 or newer; older phones show the same colours flat

---v1.3.0
# NABEAT 1.3.0

Four new 3D themes: Clay Terang, Clay Gelap, Clay Pastel Imut and Neon Elegan

## Highlights
- New theme picker in Settings › Appearance › Theme: a small now-playing preview card for each theme; the Material "Follow system / Light / Dark" options are still there (picking one of them switches back to the Material look)
- Clay Terang (new default): soft 3D claymorphism in lavender, periwinkle and peach with dark plum text, no bright white surfaces
- Clay Gelap: the same puffy clay look on a deep plum/indigo base with a soft pastel accent
- Clay Pastel Imut: colourful pastel pink, lilac, mint, baby blue and butter yellow, rounder corners, a pink→lilac play button, and nav pills and chips that change colour per item
- Neon Elegan: dark graphite neumorphism with a neon accent you can pick (Blue, Orange or Red) and a subtle glow on the play button, active tab and progress bar
- Real 3D surfaces: raised cards with a soft light edge top-left and a soft shadow bottom-right, plus a pressed/inset look, on the bottom bar and selected tab, mini player, play button, progress bar groove, home chips and cards, settings groups, the account menu and the active lyrics line (shadows need Android 9 or newer; older phones show the same colours flat)
- The player background follows the theme by default; album colours are still available under Player background (Gradient / Blur)
- Every text colour was checked for at least 4.5:1 contrast on every surface
- Users who had the old Clay theme on are moved to Clay Terang automatically
- The theme now covers the whole app the same way: Home, Search, Library, Artist/Album/Playlist, Mood & genres, Settings (all pages), Equalizer, Player, mini player, lyrics, queue, menus, dialogs, sheets and the intro/welcome screens (Settings and the Equalizer used to stay dark, Mood & genres tiles were black, the player had its own white/black base)
- In the clay / neon themes the see-through liquid glass is replaced by solid theme-coloured 3D surfaces, and AMOLED pure black only applies to the Material dark look

---v1.2.0
# NABEAT 1.2.0

Simpler Resona-style navigation, player and account menu, plus more natural lyrics translation with your own API key

## Highlights
- Navigation: a flat bottom bar docked at the bottom with Home · Browse · Library (the selected tab shows its icon in a small filled pill with the label under it); the floating capsule bar is gone
- Profile moved to an avatar at the top right of Home, next to History and Search; tapping it opens a simple account menu (manage/connect account, History, Stats, Equalizer, Mood & genres, Settings, About with the update badge)
- Mini player: flat rounded card above the bottom bar with artwork, title/artist, play/pause and next, and a thin progress line; the person/heart buttons and waveform are gone (swipe to skip still works)
- Player: no "Now playing" header, no accent line, no live-lyrics strip or "Lyrics preview" card; plain chevron and ⋮ at the top; shuffle, previous, next, repeat and heart are plain icons (accent when on) and only play stays a filled circle; bigger, near full-width artwork
- Lyrics screen: plain header icons (sync offset is tinted instead of circled)
- Lyrics translation: Google (free) stays the default for everyone and now translates the whole song in one request, so lines keep their context
- New Settings › Lyrics section "Better translation (use your own API)": pick OpenRouter, KIE.ai, DeepL or a custom endpoint, paste your key, pick a model and tap Test to see a sample line; when a key is set the AI translates the whole song in one go with a natural, casual prompt, and quietly falls back to Google if it fails
- KIE.ai preset (gemini-4-hydrogen-openai, gemini-3.1-pro, gpt-5-2 or a custom id) with its own key slot; OpenRouter now defaults to a free model (google/gemma-4-31b-it:free)
- Fixed dark cards with almost invisible text on the old profile and mood screens (cards now use the theme colours)

---v1.1.0
# NABEAT 1.1.0

New Resona-style layout for the player and lyrics, lyrics translation that works out of the box, and a flat settings list

## Highlights
- About: lead developer is now Abah_wae, with Instagram and Threads buttons.
- Launcher icon is now the white NABEAT mark on black; the notification/small icon is the NABEAT N instead of the old SONARA S.
- Lyrics: big bold left-aligned lines with word-by-word fill; each line's translation sits right under it in smaller italic, the current line's translation tinted with the accent colour
- Lyrics translation now works without any API key (Google Translate web, adapted from Metrolist, GPL-3.0) and translates automatically into your device language; AI providers (OpenRouter, DeepL, …) are still available in settings
- New lyrics source lrc.red (word-synced lyrics for ~30 million songs), used first; SONARA's providers stay as fallbacks. Existing installs get lrc.red moved to the top once. The footer after the last line says which provider was used ("Lyrics from lrc.red" links to lrc.red), notes when the translation is automatic, and adds a rights note
- Player: accent line above the title, title and artist on the left with a heart on the right, large round play button with a soft glow, and a bottom row Lyrics · Queue · Sleep timer (the active one becomes a filled pill)
- Lyrics screen: header with artwork, title, heart, sync offset and ⋮; the slider, controls and bottom row stay at the bottom
- Queue: "Up next" with "Playing from …", Clear upcoming, and a floating Shuffle pill
- Sleep timer: simple list of 5/10/15/30/45/60 minutes, End of song, Custom, and Turn off
- Settings: one flat list (account, notifications, library, Appearance, Lyrics, Playback, Audio quality, Storage, Updates, About & licenses); every previous settings screen is still reachable
- Share moved from the player dock to the ⋮ player menu
- About page cleanup after the fork: volvasight as lead developer with credit to Arkrega/SONARA, upstream QRIS donation removed, website button opens the NABEAT repo

---v2.1.1
# SONARA 2.1.1

Liquid Glass backdrop fix for Now Playing menus and dialogs, smoother Equalizer transition, and modernized bilingual documentation

## Highlights
- Fixed a Liquid Glass backdrop bleed issue where opening the Now Playing three-dot menu (`PlayerMenu`), Speed/Pitch dialog (`RegaPlaybackSpeedDialog`), and player-launched sheets or dialogs showed the hidden Home screen behind Now Playing
- Hoisted `playerBackdropState` between `MainActivity` and `BottomSheetPlayer` and latched the active modal backdrop during dismiss animations so player modals refract the active Now Playing backdrop cleanly
- Added immediate soft player collapse when navigating to Equalizer from `PlayerMenu`
- Updated `README.md` with animated Liquid Glass SVG headers and Indonesian-first bilingual documentation (`README.md` and `README.en.md`)

---v2.1.0
# SONARA 2.1.0

Zero-copy Rust audio DSP, full OkHttp connection pooling, native Compose square cropper, Liquid Glass real-time spectrum visualizer, and Liquid Glass Share Lyrics cards

## Highlights
- Expanded `sonara-core` Rust with zero-copy Direct `ByteBuffer` native DSP for Biquad Parametric EQ, PCM16/24/32/Float Volume Normalization, Schroeder Stereo Reverb, and a 24-band real-time FFT spectrum engine (~160 KB compressed per ABI)
- Added a zero-permission Liquid Glass Audio Visualizer in the Player powered natively by Rust FFT spectrum frames, with an Appearance settings toggle and automatic pause/collapse shutdown
- Added a new Liquid Glass Share Lyrics card style (`LIQUID_GLASS`) across preview and 2160x2160 PNG export while reusing Coil's shared ImageLoader
- Unified all 8 remaining OkHttpClient instances onto `SharedHttpPool`, eliminated hot `runBlocking` paths in database play counts and lyrics refetch, added lifecycle-aware adaptive player polling, and smoothed Sleep Timer fade-out curves
- Replaced uCrop with a native Compose EXIF-aware square image cropper (`SquareImageCropDialog`) and scoped AppCompat to GMS builds only to keep FOSS builds lean

---v2.0.0
# SONARA 2.0.0

Hybrid Kotlin + Rust native core (`sonara-core`), major APK size reduction, Kuro-inspired runtime performance overhaul, and update changelog dialog fix

## Highlights
- Added `sonara-core`, an ultra-lightweight native Rust JNI engine (~140–150 KB compressed per ABI) handling Shazam FFT audio fingerprinting and lyrics title/credit processing with 100% byte-for-byte parity and seamless Kotlin fallback
- Slashed release APK size from 8.63 MB to 6.58 MB (17.53 MB to 12.67 MB uncompressed) through full R8 obfuscation and class repackaging, optimized resource shrinking, EN/ID locale trimming, 1-bit monochrome QRIS optimization, JPEG Wrapped artwork, and stripped `.proto`/`.kotlin_builtins` metadata
- Overhauled runtime performance with a unified OkHttp `ConnectionPool` (`SharedHttpPool`) across playback, pre-caching, downloads, video, and Coil, increased Coil memory cache to 22%, tuned ExoPlayer `DefaultLoadControl` for 500ms instant audio start, moved startup disk I/O off the main thread, and gated `Timber.DebugTree` to debug builds only
- Fixed the Home screen New Update badge so tapping it opens the release changelog dialog first instead of immediately starting installation
- Updated Android CI and Stable Release workflows to run `sonara-core` Rust tests and cross-compile Android NDK native libraries automatically

---v1.6.0
# SONARA 1.6.0

Liquid Glass clarity presets, global glass switches and seekbar, fullscreen landscape music video with Picture-in-Picture, and smart next-track pre-caching.

## Highlights
- Added Liquid Glass clarity presets (Crystal, Balanced, Frosted) under Appearance settings alongside floating Liquid Glass TopAppBars across sub-screens, upgraded crystal glass switches across all settings and menus, an animated sliding Audio/Video mode capsule, and a new Liquid Glass player seekbar style
- Added fullscreen landscape music video mode with live Liquid Glass HUD controls, +/-10s double-tap seek gestures, quick inline PiP and Fullscreen frame actions, and native Android Picture-in-Picture (PiP) with single-decoder handoff and seamless auto-enter
- Added smart background pre-caching for upcoming queue tracks with a Wi-Fi only safeguard, plus live cached song/video item counts and a quick Cached songs browser shortcut in Storage settings
- Cleaned up residual debug logging, resolved deprecated Material 3 slider calls, and refined in-app changelog actions with Liquid Glass styling

---v1.5.3
# SONARA 1.5.3

Live Liquid Glass backdrop refraction on floating FABs and enhanced crystal specular highlights across inline glass surfaces.

## Highlights
- Enabled live screen backdrop recording across Home, Search, History, Stats, Artist, Library, and Auto Playlist screens so Recognize Music, Shuffle, Play All, and Create Playlist floating buttons render real-time AGSL optical refraction
- Upgraded RegaGlassFab into circular crystal glass orbs with brighter specular rim highlights, and added Liquid Glass styling to the Home guest notice card
- Enhanced RegaLiquidGlass and regaGlassSpecular with diagonal specular border rims and crisp vertical crystal sheen gradients so both live and inline glass components read clearly over dark and light backgrounds

---v1.5.2
# SONARA 1.5.2

Liquid Glass bottom navigation dock fix and clean Home SONARA logo header.

## Highlights
- Removed Liquid Glass styling from the Home TopAppBar where the SONARA logo is displayed while keeping Liquid Glass TopAppBar active on other top-level screens
- Replaced the faulty bottom tab wrapper with a crystal-clear Liquid Glass dock that properly syncs active tab state, slides smoothly between Home, Search, and all destinations, restores scroll-to-top, and keeps long-press actions working reliably

---v1.5.1
# SONARA 1.5.1

Crystal-clear transparent Liquid Glass tuning and complete app-wide Liquid Glass coverage across every surface.

## Highlights
- Re-tuned Liquid Glass clarity with ultra-light micro-blur (1.5dp-3.5dp), crystal-transparent glass tinting, sharp edge lens refraction, and luminous specular rims so background content stays crisp and clearly visible
- Extended Liquid Glass across the entire app when enabled: TopAppBar and status badges, floating bottom dock with zero-blur chromatic droplet, navigation rail, mini-player, all player controls and dock buttons, live lyrics strip, lyrics/queue panels, search bar, filter/choice chips, settings groups, integration cards, release notes, modal bottom sheets, action grids, menus, FABs, switches, and all dialogs
- Improved contrast on Liquid Glass Play button, primary buttons, and selected chips while preserving full monochrome flat UI whenever Liquid Glass is toggled off

---v1.5.0
# SONARA 1.5.0

Real-time Liquid Glass UI powered by AndroidLiquidGlass and PrismalAGSL with an instant Appearance toggle.

## Highlights
- Added live Liquid Glass optical refraction, blur, chromatic dispersion, and specular highlights powered by Kyant0/AndroidLiquidGlass and styropyr0/PrismalAGSL across the bottom navigation dock, mini-player, player buttons, audio/video pill, lyrics/queue panels, switches, FABs, and dialogs
- Upgraded the floating bottom navigation bar with an interactive draggable Liquid Glass droplet using PrismalGlassBottomTabs
- Added a Liquid Glass on/off toggle under Appearance settings (enabled by default) with instant live switching and automatic frosted fallback on older Android versions

---v1.4.2
# SONARA 1.4.2

Smart 7-day automatic cache cleanup and dedicated music video disk caching for zero-buffering replays.

## Highlights
- Added automatic cache expiration (default: 7 days, configurable to Off / 3 / 7 / 14 / 30 days) under Storage settings that removes unused cached songs, videos, and images while keeping frequently played tracks and offline downloads untouched
- Added a dedicated Music Video disk cache (512 MB default, configurable up to 4 GB) so replayed music videos start immediately without re-buffering
- Added one-tap Clear all cache and Clear video cache actions in Storage settings alongside existing song and image cache controls

---v1.4.1
# SONARA 1.4.1

Native in-player music video playback for YouTube Music video tracks with instant Audio/Video switching and adaptive quality control.

## Highlights
- Video tracks now play smoothly inside a rounded 16:9 widescreen frame in the player instead of staying frozen on the thumbnail
- Added a quick Audio / Video segmented toggle right inside the player so you can switch between video and album art anytime without interrupting audio playback
- Added Play music videos toggle and Video quality selector (Auto 720p Wi-Fi / 480p cellular, 360p, 480p, 720p, 1080p) under Player settings
- Automatically pauses and releases video decoding when minimized, in Lyrics/Queue view, or when the screen turns off while keeping background audio uninterrupted

---v1.4.0
# SONARA 1.4.0

Full SONARA rebrand across the codebase, instant history tracking for every play, and two-way YouTube Music personalization.

## Highlights
- Completed full internal rebrand from legacy Metrolist packages, styles, widgets, resources, and shortcuts to SONARA
- Every played song now enters History immediately even when skipped or not finished, while still updating actual listening duration when playback completes
- Added automatic two-way listen history sync with YouTube Music when signed in to a Google account
- Upgraded Home personalization across Quick Picks, Daily Discover, Keep Listening, Similar Recommendations, and Community Playlists so recommendations adapt directly from recent plays both locally and with Google login

---v1.3.4
# SONARA 1.3.4

Updates now explain themselves, and going offline is no longer a mystery.

## Highlights
- Opening SONARA without a connection shows a notice, plus a quiet Offline chip until the network is back
- The update chip asks for the install permission first, with instructions and a shortcut to the setting
- The download now shows real progress, checksum verification, and clear failures with a retry
- Songs already downloaded keep playing while offline

---v1.3.3
# SONARA 1.3.3

The player's home on the web now lives at sonara.my.id.

## Highlights
- About opens the official site at https://sonara.my.id
- The site is now available in Indonesian and English
- Version bump only; no playback, library, or layout changes

---v1.3.2
# SONARA 1.3.2

The website moved, so the in-app links follow it.

## Highlights
- About now opens the new site on Vercel
- The update sheet keeps downloading and installing inside the app
- Version bump only; no playback, library, or layout changes

---v1.3.1
# SONARA 1.3.1

Bahasa Indonesia, from the first launch screen to the update prompt.

## Highlights
- Full Indonesian translation: onboarding, Profile, Mood & genres, About and support, Reverb, playback speed, and the new update flow all speak Bahasa Indonesia now
- Pick it in Settings -> Content -> App language, or let the app follow an Indonesian system language
- Version bump only; no playback, library, or layout changes

---v1.3.0
# SONARA 1.3.0

Updates now find you inside the app, once a day, and install without a detour.

## Highlights
- New **New Update** chip in the top right of Home appears as soon as a newer release exists; tap it to see what changed
- The update prompt shows at most **once a day**, so a dismissal is respected until tomorrow
- Updates download and install straight from the app: the APK is verified against its SHA-256 checksum, then the system installer opens — no browser, no GitHub page
- Tapping the update notification opens the same in-app sheet instead of a web link
- Download problems are reported in-app with a clear message instead of silently bouncing to a browser

---v1.2.0
# SONARA 1.2.0

Support the project straight from the app, with a simpler About page behind it.

## Highlights
- About now offers **Support the developer**: a QRIS code you can scan with any bank or e-wallet app (GoPay, OVO, DANA, ShopeePay, BCA, Mandiri, and more)
- About carries a single credit — the Discord server and Telegram channel links are gone, along with the old coffee link
- No playback, library or playback-UI changes in this release

---v1.1.1
# SONARA 1.1.1

Maintenance release that turns the Last.fm integration on.

## Highlights
- Last.fm scrobbling, now playing and love/unlove are wired to the app credentials, so the integration works out of the box
- Version bump only: no UI or playback changes since 1.1.0

---v1.1.0
# SONARA 1.1.0

Polish release for the SONARA identity: a cleaner launch, a redesigned Mood & genres wall, and account actions moved into a dedicated Profile tab.

## Highlights
- Intro shortened from 5.5s to 3.2s and the Home screen no longer flashes before it starts
- Mood & genres rebuilt as artwork cards with generated visuals instead of plain colour boxes
- New Profile tab in the navigation dock; the top bar on Home is now just the wordmark
- Opening Search no longer pops the keyboard up automatically
- Simpler account sheet: the duplicate Settings entry is gone (Settings lives in Profile)
- Home keeps its Mood & genres section even when the explore feed omits it
- Quieter first launch: SQLite PRAGMA settings no longer log an error on every cold start

---v1.0.0
# Welcome to SONARA 1.0.0

Initial stable release of SONARA — an independently branded, high-performance Android music player.

## Highlights
- Independent application identity (`com.arkrega.sonara`)
- Clean, stable YouTube Music playback engine powered by AndroidX Media3
- Full synchronized lyrics support
- Offline music caching and downloads
- Equalizer and advanced audio processing
- Dedicated update channel with SHA-256 integrity verification
- Modern Material 3 user interface
