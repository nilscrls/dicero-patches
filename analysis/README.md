# Dicero analysis

This directory contains the research that led to **Dicero Client Tweaks 1.0.0**. It is a static
analysis of the 2.2.1 arm64 APK and the live JavaScript hot-update branch; no device test is
claimed.

## Documents

- [`dicero-map.md`](dicero-map.md) — package identity, Cocos/hot-update structure, Java/PairIP
  layer, server-authoritative systems, and the relevant JavaScript modules.
- [`battle-speed.md`](battle-speed.md) — how the game's built-in Battle Speed works and why the
  patch touches only those client-side methods.
- [`pairip.md`](pairip.md) — the signature and licensing checks that run from the PairIP
  application wrapper, and why VMRunner is kept.
- [`hot-update.md`](hot-update.md) — how hot-updated JavaScript would overwrite a naive
  `main.js` patch, and why the Java-bridge hook survives it.
- [`save-preservation.md`](save-preservation.md) — what is local versus server-side and the
  constraints on moving a session to a re-signed APK.
- [`generated/dicero-modules.tsv`](generated/dicero-modules.tsv) — module inventory: module name,
  source-file label, byte size, and dependency count. It contains no game source code.

## Scope

The patch is deliberately limited to client-side behavior:

- the game's own **Battle Speed** privilege and speed unlock group;
- optional haptics, FPS overlay, and JavaScript analytics-event wrappers;
- the minimum PairIP signature/licensing compatibility needed to start a re-signed APK.

Dicero's currency, inventory, energy, purchases, and battle results are handled by Habby's
service. They were not patched.

## Evidence

The private research workspace, APK pulls, decrypted JavaScript, logs, and screenshots are not
part of this repository. The sanitized static-verification notes are under
[`../evidence/`](../evidence/README.md). The public module inventory is the source-derived list in
`generated/`; it contains names and sizes only.
