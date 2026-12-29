# Dicero 2.2.1 — research and client-side patch

Reverse-engineering notes and an optional, conservative patch for **Dicero!**
(`com.bailing.lark.roll.dev`) **2.2.1**, versionCode **1796129291**, **arm64-v8a**.

This is an unofficial fan research project. Dicero and its assets belong to Habby.
It is **not** affiliated with Habby or with the Morphe patcher project.

> **No game APK, no pre-patched APK, no save data.** This repository contains only research,
> patch source, metadata, and the patch bundle. It does not contain Dicero APKs, decrypted game
> bundles, account data, tokens, device backups, device serials, or screenshots of the player's
> private profile.

<a href="https://morphe.software/add-source?github=nilscrls/dicero-patches&amp;app=com.bailing.lark.roll.dev&amp;appName=Dicero%21&amp;appIcon=https%3A%2F%2Fraw.githubusercontent.com%2Fnilscrls%2Fdicero-patches%2Fmain%2Fassets%2Fdicero-icon.png">
  <img src="assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

Click the button to open Morphe and add this repository as a patch source scoped to Dicero.
Alternatively, add `https://github.com/nilscrls/dicero-patches` manually in Morphe's
**Sources** screen.

The source metadata is at [`patches-bundle.json`](patches-bundle.json), which points at the
`v1.0.0` release asset. The repository has no game APK; you still need your own Dicero 2.2.1
arm64 APK/APKM (base APK plus the arm64 split, and any installed config splits).

## Status

The patch has been **built and statically verified**: it applies to the supplied 2.2.1 APKM
bundle, produces a new DEX with the three intended classes, and passes Morphe's Android SDK DEX
verification step. The generated JavaScript hook was also exercised against mocked game
objects. **It has not been installed or launch-tested on a device.** The tablet was left
disconnected, so PairIP startup, Google Play Games login, the in-game speed menu, and save
restore behavior remain device-verification items. Treat 1.0.0 as a statically verified preview.

## Quick use

The prebuilt patch bundle is [`dist/patches-1.0.0.mpp`](dist/patches-1.0.0.mpp).

### Morphe Manager (remote source)

Use the **Add to Morphe** button above, or add the repository URL as a remote source. The source
scope is only Dicero.

### Morphe Manager (local bundle)

1. Copy `dist/patches-1.0.0.mpp` to the device.
2. Open **Morphe Manager** → **Sources** → **+** → **Local**.
3. Select the `.mpp` file and tap **Add**.
4. Enable the source (it appears as **Nils Dicero Patches**, version **1.0.0**).
5. Open Dicero, select **Dicero Client Tweaks**, choose the options you want, and patch.

A local source never updates automatically. You can also open the `.mpp` from a file manager and
choose **Open with Morphe**.

### Morphe Desktop

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p dist/patches-1.0.0.mpp \
  -O unlockBattleSpeeds=true \
  -e "Dicero Client Tweaks" \
  -o dicero-2.2.1-patched.apk \
  dicero-2.2.1.apkm
```

`-e` is required by the desktop CLI even though the patch is the bundle's default patch. The
`-O` options are optional; the defaults are shown below. The produced APK is re-signed by Morphe.
The Morphe Manager route handles this for you.

## What the patch changes

**Dicero Client Tweaks** adds a small JavaScript hook at the Cocos Java bridge and uses it to
adjust client-side presentation and the game's own built-in Battle Speed privilege.

| Option | Default | Effect |
| --- | --- | --- |
| `unlockBattleSpeeds` | on | Makes the built-in Battle Speed button unlock its speed group and activates the game's own Battle Speed privilege, using the game's configured speed value. |
| `disableVibration` | off | Makes the game's vibration helper return false. |
| `disableAnalytics` | off | Stops the JavaScript wrappers for Habby Tracker, AppsFlyer, Firebase and ThinkingData from sending further events. Best-effort; initial SDK setup already performed by the game may still happen. |
| `showFps` | off | Turns on Cocos Creator's built-in FPS/statistics overlay. |

The patch also includes two required **PairIP compatibility** changes so a re-signed APK can
start:

- `com.pairip.internal.HV.Sb(Context)` is short-circuited. It compares the APK signing-certificate
  SHA-256 against a hard-coded value and throws `Apk signature is invalid.` otherwise.
- `com.pairip.internal.gr.FL(Context)` is short-circuited. It starts the PairIP/Play licensing
  client.

PairIP's virtual-machine runtime (`VMRunner` and `libpairipcore.so`) is deliberately left in
place. Dicero's Java activity lifecycle is virtualized through it; removing PairIP outright would
break the app's own startup. Only the signature and licensing checks are bypassed.

### What it does not do

Dicero's economy and battle results are server-authoritative. This patch does **not** modify:

- coins, gems, dice, energy, tickets, inventory, heroes, skins, or store state;
- IAP products, receipts, purchases, or subscription state;
- battle logs, operation data, stage clear results, scores, rankings, or wins;
- GM commands or server APIs;
- save files or account credentials.

It is intentionally **not** a currency/win cheat. The patch changes the game's playback-speed
display/feature, not the rules of the battle or the data submitted to the server.

## Hot updates and restore behavior

Dicero is a Cocos Creator 3.8.8 title. Its gameplay JavaScript lives in encrypted, hot-updated
`.jsc` bundles. At the time of research the packaged APK was 2.2.1 while the live hot-update
branch was v2.4.3, and the game replaced `main.js`, `application.js`, the main JSC, and settings
from app-private storage.

This patch therefore does **not** modify `main.js`, `application.js`, the main JSC, or the
download manifest. It injects `CocosJavascriptJavaBridge.evalString(...)` into three ordinary
`PlatformHelper` Java methods and ships the hook as an APK asset. Those Java methods are in the
APK's DEX, not in the hot-updated files. The hook keeps working after the game downloads a newer
JavaScript branch and after an app-data restore.

The hook only loads after the game's JavaScript is running. It waits for the relevant SystemJS
modules to become importable, patches the Battle Speed privilege and unlock-group checks, and
then stays attached for the process lifetime.

## Save data and login

Dicero's progress is tied to an online account; currency, inventory, and battle results are
server-side. Local app data mainly carries session/login state and the downloaded hot-update
cache. See [`INSTALL-AND-SAVE.md`](INSTALL-AND-SAVE.md) and
[`analysis/save-preservation.md`](analysis/save-preservation.md).

Two important cautions:

1. **Back up before uninstalling.** A re-signed APK cannot update the Play Store build.
   Xiaomi/HyperOS **Backup & restore** can restore app data across a signing-certificate change
   on the same version code; that behavior was verified for Coffee Golf, not yet for Dicero.
2. **Google Play Games login is signature-bound.** Dicero's login flow obtains an authorization
   code through Google Play Games and exchanges it with Habby's account service. A re-signed APK
   cannot pass Google's Play Games signature check. If the restored local session is still valid,
   the game may resume without a new Play Games sign-in; if it is expired, the existing account may
   not be reachable from the re-signed build. This was not device-tested. Keep the original app and
   its backup until you have checked this on your device.

Do not share a MIUI backup, `shared_prefs`, a full app-data copy, or a log containing a game
token. They can contain live account credentials.

## Static verification

- Gradle build: `patches-1.0.0.mpp`, manifest version **1.0.0**, 4 options.
- Patch application: one patch applied to the 2.2.1 five-module APKM; 3 of 14,599 classes were
  modified; one new DEX was written; 2 assets (`assets/morphe-hook.js` and
  `assets/assets/morphe-hook.js`) were added.
- DEX check: Morphe's `--verify-with-sdk` cross-DEX verification passed for the four DEX files
  (the only warning was the expected unsigned-APK signature warning).
- Hook check: the generated hook was loaded in Node with mocked game modules; it patched the
  Battle Speed privilege, speed group, haptics, analytics wrappers, and FPS call as intended.
- Remote-source check: Morphe Desktop fetched the public `patches-bundle.json`, resolved v1.0.0,
  downloaded the release `.mpp`, and listed **Dicero Client Tweaks**.
- No device/emulator test: the tablet was left disconnected.

Verification notes are in [`evidence/`](evidence/README.md). The research map is in
[`analysis/dicero-map.md`](analysis/dicero-map.md). The upstream references and build pins are in
[`research/README.md`](research/README.md).

## Limitations

- Compatibility is locked to **2.2.1 / versionCode 1796129291 / arm64-v8a**. A new base APK or a
  changed PairIP/PlatformHelper class layout requires a new patch.
- PairIP patches may be insufficient if the native PairIP runtime performs an additional check.
  The app has not been launched after re-signing.
- Google Play Games authentication is signature-bound as described above.
- The analytics option is best-effort and intentionally off by default.
- Battle Speed is the game's own client-side privilege. The patch does not change server data.
  If the game server ever validates the privilege itself, the client-side unlock may not be
  honored; no server-side bypass is included.
- The tablet was not reconnected, so no before/after screenshots or in-game verification were
  produced.

## Build

The patch source is in [`patch/`](patch/). It uses the Morphe patches Gradle plugin and patcher
2.9.2.

```bash
cd patch
./gradlew buildAndroid
```

The built bundle is `patch/patches/build/libs/patches-1.0.0.mpp`. `./gradlew generatePatchesList`
regenerates [`patches-list.json`](patches-list.json). The checks include Morphe's Android API
AnimalSniffer check.

## Repository layout

- [`dist/patches-1.0.0.mpp`](dist/patches-1.0.0.mpp) — release bundle.
- [`patches-bundle.json`](patches-bundle.json) — Morphe remote-source metadata.
- [`patches-list.json`](patches-list.json) — generated patch/option metadata.
- [`patch/`](patch/) — patch source and Gradle wrapper.
- [`analysis/`](analysis/README.md) — architecture, battle-speed, PairIP, hot-update, and save
  research.
- [`evidence/`](evidence/README.md) — sanitized static-verification evidence (no private logs or
  screenshots).
- [`research/`](research/README.md) — upstream references and tool versions.
- [`INSTALL-AND-SAVE.md`](INSTALL-AND-SAVE.md) — install, backup, and rollback instructions.

## License and notices

The patch source and this repository's original material are GPLv3. They use Morphe patcher APIs
and follow the Morphe patches template conventions. See [`LICENSE`](LICENSE) and
[`NOTICE`](NOTICE) for the GPLv3 Section 7 terms, including the restriction on using the name
"Morphe" as a product name. This project is called **Nils Dicero Patches** / **dicero-patches**;
references to Morphe are descriptive.
