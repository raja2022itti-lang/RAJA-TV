# RAJA PRO — Windows preview

## v0.8.0 (Nov 20 2026)
- «وضع الكرتون (Anime4K)»: Restore-CNN + Upscale-CNN-x2 (L networks, MIT, bloc97; files in `anime4k/`) run on the GPU by a small mpv-shader runner (`anime4k.py`), to 1080p or 2K chosen by the viewer. Turns itself off if the GPU refuses the shaders.

## v0.7.0 (Nov 19 2026)
- Picture path moved to the GPU (OpenGL, `glvideo.py`): the TV app's pixel cleaner shader, and «رفع دقة الصورة» (Catmull-Rom bicubic to the window's real pixels + brightness-only adaptive sharpening). Independent options; CPU fallback when OpenGL is unavailable.

## v0.6.0 (Nov 19 2026)
- Player «الصورة ✨» (P): pixel cleaner (off/light/medium/strong) and smart colour enhancement (adaptive contrast, dark-scene lift, colour where lacking; an image-analysis algorithm, not a neural network). Both off by default; frames go through numpy only while one is on.
- Updater helper runs hidden and no longer waits on a process id (0.5.1 fix).

## v0.5.0 (Nov 19 2026)
- Official RAJA PRO icon and falcon logo from the TV app (`assets/`).
- Title requests to the provider through RAJA Panel (IMDb suggestions, film or series, year, seasons, subtitled or dubbed) and «طلباتي» with each status.
- Offline downloads of films and episodes to `Videos\RAJA PRO`, resumed after restart, played without internet; «التنزيلات» tab (Ctrl+7).

## In-app update (v0.4.0)
The app checks `-Download` release tag `raja-pro-windows` for `RAJA-PRO-Windows.json` (version, notes, SHA-256, zip link). A newer version shows «⬆ تحديث» in the top bar; it downloads, checks the hash, swaps the files after closing and restarts. Settings stay in %APPDATA%. Publishing happens only from a manual workflow run with `publish` ticked.

## TV features brought over (v0.3.0, Nov 19 2026)
- Saved accounts: «تذكرني» on sign-in, automatic sign-in next time, switch/delete accounts from «حسابي». Passwords are encrypted with Windows DPAPI (only the same Windows user can read them); nothing is saved where DPAPI is missing.
- Favourites for channels, films and series (☆ on the details page or in the player, S key), a «★ المفضلة» category in each section and a home row.
- Continue watching: films and episodes remember where you stopped, a home row «تابع المشاهدة», «تابع من …» / «من البداية» on the film page; finished titles leave the row; next episode still starts automatically.
- TV guide from RAJA Panel: the current programme with time left and the next one, in the player bar (same channel-name matching as the TV app).
- Matches page (Ctrl+5): today's matches from RAJA Panel in Riyadh time with the broadcasting channels; a click opens the channel from the subscription. Matches involving Israel are never shown (same rule as the panel and TV app).
- Search across channels, films and series (Ctrl+K).
- Film page: plot, rating, director, cast, trailer (opens YouTube in the browser) and similar films.
- «حسابي» (Ctrl+6): subscription status, expiry date and days left, connections, refresh content and guide, open last channel, hide adult content, open last channel at start.
- Player: audio language and subtitle choice (A key), automatic reconnect when a live stream drops.
- Fast start: the catalogue is kept on the computer per account and refreshed in the background.

Not brought over yet: Arabic/English switch, offline downloads, the in-app match/new-titles channels and score clock, pixel cleaner, title request form and in-app updates.

## Interface (Nov 2026)
The interface follows the RAJA PRO TV identity: charcoal background, warm gold for actions and the selected item, soft white text, and the falcon mark. It is arranged for a computer screen:
- Top bar: logo, tabs (الرئيسية، القنوات، الأفلام، المسلسلات), username and sign-out.
- Home: large featured banner (newest films and series, rotates every 9 seconds) and horizontal rows for channels, newest films and newest series. Rows scroll with the arrow buttons, Shift+wheel or a horizontal wheel.
- Channels, films, series: category list with counts, search, and a poster grid that shows 120 items at a time (عرض المزيد for more). Posters and logos load in the background.
- Series page: poster, details, season buttons and episode list; the next episode starts automatically.
- Player: its own screen with a top bar, a channel list beside the video for live TV, and controls for play/pause, ±10 seconds, previous/next, seek, volume and full screen. In full screen the bars and cursor hide after 3 seconds without mouse movement.

Keyboard: Ctrl+1..4 tabs, Ctrl+F search, Enter opens, Esc goes back or leaves full screen. In the player: Space or K play/pause, ←/→ 10 seconds, ↑/↓ volume, M mute, F or F11 or double-click full screen, PageUp/PageDown previous/next channel or episode.

Logo: the app draws a stand-in falcon mark. Put the official logo at `desktop/assets/logo.png` (square PNG) and rebuild; the workflow packages it and the app uses it everywhere.

Checks: `python main.py --demo --screenshots out` walks every screen with offline sample data (no account or network) and exits non-zero if a step fails; the workflow runs it before and after packaging and uploads the screenshots as a separate artifact.

This is a separate early Windows client. It signs in through the current RAJA panel, verifies the subscription, lists live channels, movies and series, and plays a chosen stream using Qt Multimedia. It hides adult categories by default. Credentials are held in memory only and must be re-entered after restarting. It does not change the Android app or panel.

Requirements for development: Python 3.11 and PySide6. From this folder: `pip install PySide6==6.8.3 certifi==2026.10.23`, `python generate_trusted_roots.py`, and `python main.py`. Run the backend tests with `python -m unittest -v test_api`.

The Windows preview workflow builds an unsigned executable and uploads it as a private Actions artifact, not as a public release. Packaging can take several minutes. Windows may show an unsigned-app warning.

Scope limits: playback depends on the subscription format and Windows/Qt support; no device or real account was used to test the end-to-end flow yet. It does not yet implement favorites, watch history, offline downloads, guide, match channel, audio mixing, or every Android feature. Some existing subscription providers use HTTP, so credentials/media sent to those providers are not encrypted in transit; HTTPS depends on the provider. The panel connection uses HTTPS.

The packaged client embeds the Mozilla CA roots distributed by certifi and adds them to system roots; TLS certificate and hostname validation remain enabled. Certifi is distributed under the Mozilla Public License 2.0.
