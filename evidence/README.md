# Evidence

This directory contains the sanitized static evidence for Dicero Client Tweaks 1.0.0:
metadata, build/patch logs, decompiled-method checks, and the JavaScript hook mock test.

- [`app-metadata.txt`](app-metadata.txt) — package identity, APK/split hashes, patch bundle hash,
  hot-update branch, and the no-device-test note.
- [`patch-verification.md`](patch-verification.md) — build, patch, DEX/APK verification summary.
- [`patched-methods.md`](patched-methods.md) — decompiled method snippets showing the PairIP
  short-circuits and Java-bridge hook.
- [`hook-test.txt`](hook-test.txt) — JavaScript hook mock-test result.
- [`remote-source-verification.txt`](remote-source-verification.txt) — Morphe Desktop resolution of the
  public remote source and release asset.
- [`logs/gradle-build-1.0.0.log`](logs/gradle-build-1.0.0.log) — build task output.
- [`logs/gradle-patchlist-1.0.0.log`](logs/gradle-patchlist-1.0.0.log) — patch-list generation.
- [`logs/morphe-patch-1.0.0.log`](logs/morphe-patch-1.0.0.log) — patch application.
- [`logs/morphe-verify-sdk-1.0.0.log`](logs/morphe-verify-sdk-1.0.0.log) — DEX/APK verification
  including the expected unsigned-APK warning.

The private research workspace, raw APK pulls, decrypted game JavaScript, live logs, screenshots,
device backup files, and player data are intentionally absent. In particular, the tablet's
screenshots included private account/profile UI and were not sanitized for publication; no
screenshots are included. Logcat captures can contain a game token and were not published.
