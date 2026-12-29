# Hot-update model and hook placement

Dicero ships a Cocos Creator 3.8.8 JavaScript game whose main gameplay code is in encrypted,
hot-updated `.jsc` bundles. The repository's private research environment pulled the packaged
2.2.1 APK and then observed a live hot-update branch **v2.4.3** (short id `29f602bf`) with 10,212
resource entries.

## What the live manifest replaced

The live manifest's changed entries included:

- `main.js` — the Cocos/system bootstrap;
- `application.js` — the engine initialization and renderer settings;
- `assets/main/index.jsc` — the main gameplay module bundle;
- `src/settings.json`;
- ordinary asset/atlas/bin entries.

The update manager downloads those into the app-private download area and selects them at a
later launch. A patch that only edits the packaged `assets/main.js`, `assets/application.js`, or
the packaged main JSC would therefore be lost as soon as the game installs/loads the hot update.
The hot-update cache can also be included in an app-data backup and restored later.

## 1.0.0 placement

The patch uses three layers that are not part of the hot-updated game resources:

1. **DEX method hooks.** Three ordinary `com.cocos.game.service.PlatformHelper` methods
   (`getBuildCode`, `getBuildVersion`, `getDeviceId`) call
   `CocosJavascriptJavaBridge.evalString(...)` before their normal bodies. These methods are
   invoked by game JavaScript through Cocos's JS-to-Java bridge during startup/login.
2. **The loader expression.** The `evalString` argument checks a global guard, loads
   `morphe-hook.js` from the APK asset search path (root and internal-bundle fallbacks), and
   evaluates it.
3. **The hook asset.** `assets/morphe-hook.js` (and a copy under `assets/assets/`) contains the
   client-side monkey patches. The hook waits until the relevant SystemJS modules can be
   imported, then overrides the Battle Speed and optional haptic/FPS/analytics wrappers in the
   running JavaScript context.

The game's hot update does not replace the APK's `classes*.dex` files and does not manage the
custom asset. Restoring the app's download directory or hot-update cache therefore does not remove
the hook. The patch also leaves the downloaded JavaScript uncompressed/undecrypted and intact.

## Why the Java bridge is a good injection point

- `CocosJavascriptJavaBridge.evalString` is the native Cocos bridge; it runs on the JavaScript
  thread when the game calls a Java method.
- `PlatformHelper.getBuildVersion`/`getBuildCode` are used by the login layer to display the APK
  version, and `getDeviceId` is used by the account/device flow. They run after the Cocos
  JavaScript context exists and before/around the login UI.
- The hook's `System.import` calls are asynchronous. If the game calls Java again the loader's
  global guard prevents a second evaluation. If a module is not importable yet, the hook retries
  once per second; it does not block the game thread.
- Because the DEX method is patched rather than a game module, `main.js` can be replaced by a
  hot update and the bridge still calls the patched Java method.

## Fragility

The hook depends on the JavaScript module names and method names listed in
[`battle-speed.md`](battle-speed.md) and on the game calling at least one of the three
`PlatformHelper` methods. A future base APK (not merely a hot-update branch) could change:
the Java method layouts, the Cocos bridge, PairIP's class structure, or the SystemJS module names.

The patch is deliberately version-locked to 2.2.1 / versionCode 1796129291 / arm64-v8a. The
Morphe compatibility check prevents applying it to a different base version. The current live
hot-update branch is handled by the DEX hook, but a new base APK would need a new patch.
