# RAJA PRO — Windows preview

This is a separate early Windows client. It signs in through the current RAJA panel, verifies the subscription, lists live channels, movies and series, and plays a chosen stream using Qt Multimedia. It hides adult categories by default. Credentials are held in memory only and must be re-entered after restarting. It does not change the Android app or panel.

Requirements for development: Python 3.11 and PySide6. From this folder: `pip install PySide6==6.8.3 certifi==2026.10.23`, `python generate_trusted_roots.py`, and `python main.py`. Run the backend tests with `python -m unittest -v test_api`.

The Windows preview workflow builds an unsigned executable and uploads it as a private Actions artifact, not as a public release. Packaging can take several minutes. Windows may show an unsigned-app warning.

Scope limits: playback depends on the subscription format and Windows/Qt support; no device or real account was used to test the end-to-end flow yet. This first preview does not yet implement favorites, watch history, offline downloads, guide, match channel, audio mixing, or every Android feature. Some existing subscription providers use HTTP, so credentials/media sent to those providers are not encrypted in transit; HTTPS depends on the provider. The panel connection uses HTTPS.

The packaged client embeds the Mozilla CA roots distributed by certifi and adds them to system roots; TLS certificate and hostname validation remain enabled. Certifi is distributed under the Mozilla Public License 2.0.
