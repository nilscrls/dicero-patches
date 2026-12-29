# Static verification summary

Date: 2026-12-29. Input: the pulled Dicero 2.2.1 five-module APKM. Patch: `patches-1.0.0.mpp`
(bundle version 1.0.0). Tool: Morphe Desktop 2.9.0 with patcher 2.9.2. The test run enabled all
four options so every generated option branch could be inspected.

## Build

- Gradle task: `:patches:buildAndroid`
- Result: `BUILD SUCCESSFUL`
- Bundle: manifest Version `1.0.0`, `Patcher-Version: 2.9.2`
- Patch metadata: 1 patch, 4 boolean options
- Bundle SHA-256: `5ad13fc413e7df1ef7231c7a3511b62320cb4a98a3e9ac57f7db432136688a24`

See [`logs/gradle-build-1.0.0.log`](logs/gradle-build-1.0.0.log) and
[`logs/gradle-patchlist-1.0.0.log`](logs/gradle-patchlist-1.0.0.log).

## Patch application

- Merged modules: 5
- Package/version filtered: `com.bailing.lark.roll.dev` v2.2.1
- Applied patch: `Dicero Client Tweaks`
- Classes changed: 3 of 14,599 (`HV`, `gr`, `PlatformHelper`)
- New DEX: 1; modified classes moved into it
- Hook assets added: `assets/morphe-hook.js` and `assets/assets/morphe-hook.js`
- Test output: unsigned test APK, intentionally not kept in this repository

See [`logs/morphe-patch-1.0.0.log`](logs/morphe-patch-1.0.0.log).

## DEX/APK verification

A second run used `--verify-with-sdk=/home/nils/Android/Sdk`. The verifier reported:

- 4 DEX files verified with dexdump/d8;
- cross-DEX class hierarchy verification on 4 files;
- 20 pre-existing hierarchy issues in the original app ignored;
- no new DEX issues reported;
- an apksigner warning/error because the test APK was deliberately produced with `--unsigned`
  (it has no signing block / `META-INF/MANIFEST.MF`).

That last item is an expected consequence of testing an unsigned intermediate APK; it is not a
patched-app signature validation. The actual distribution is produced and signed by Morphe's
patcher/manager.

See [`logs/morphe-verify-sdk-1.0.0.log`](logs/morphe-verify-sdk-1.0.0.log).

## Decompiled method checks

- `HV.Sb` begins with `return`; `gr.FL` is empty.
- `PlatformHelper.getBuildCode`, `getBuildVersion`, and `getDeviceId` each begin with
  `CocosJavascriptJavaBridge.evalString(...)` carrying the hook loader.
- Both hook assets are present.

See [`patched-methods.md`](patched-methods.md).

## Not verified

- No APK was installed.
- No app launch, PairIP startup, Google Play Games login, speed menu, or restore was tested.
- The tablet was left disconnected by request. The patch's runtime behavior after re-signing
  remains a device-verification item.

No screenshots, logcat captures, device identifiers, account IDs, tokens, backups, or decrypted
game JavaScript are included in this evidence directory.
