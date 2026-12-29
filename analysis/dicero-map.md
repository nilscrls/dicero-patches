# Dicero 2.2.1 map

## Identity

| Field | Value |
| --- | --- |
| Display name | Dicero! |
| Package | `com.bailing.lark.roll.dev` |
| Version | 2.2.1 |
| Version code | 1796129291 |
| minSdk / targetSdk | 24 / 36 |
| ABI in the pulled split | `arm64-v8a` |
| Engine | Cocos Creator 3.8.8 (JavaScript/V8 via `libcocos.so`) |
| Additional native protection | PairIP (`libpairipcore.so`, `com.pairip.*`) |
| Split set examined | base, arm64_v8a, en, fr, xhdpi |

The base APK is the app code and 400 MB asset payload; the arm64 split supplies `libcocos.so`
and `libpairipcore.so`. The four small config splits supply language and density resources.
The pulled base APK SHA-256 was `a9ddc0e7da063af4aefb21c0947c1b1bd1b8e6106f3b8a46aa78125b5d5c7e5e`;
the split hashes are recorded in [`../evidence/app-metadata.txt`](../evidence/app-metadata.txt).

## Execution layers

1. **Android/Java shell.** `com.cocos.game.AppActivity` is the activity. Its lifecycle methods
   are virtualized through PairIP: the decompiled methods are reflection trampolines into
   `com.pairip.VMRunner` rather than ordinary Java bodies. The manifest's application class is
   `com.pairip.application.Application`.
2. **PairIP application wrapper.** `attachBaseContext` initializes the PairIP runtime, runs a
   signing-certificate check, and starts a Play licensing client before calling
   `super.attachBaseContext`.
3. **Cocos Java bridge / JSB.** `com.cocos.lib.CocosJavascriptJavaBridge.evalString(String)`
   is the native bridge used to evaluate JavaScript. Cocos services under
   `com.cocos.game.service` (including `PlatformHelper`) are called from game JavaScript with
   `jsb.reflection.callStaticMethod`.
4. **Cocos engine.** `libcocos.so` runs the JavaScript engine and scene/renderer runtime. The
   packaged JavaScript bootstraps are `assets/main.js` and `assets/application.js`; gameplay is
   split into SystemJS modules in the encrypted main JSC.
5. **Encrypted gameplay modules.** The packaged `assets/main/index.jsc` and other `.jsc` bundles
   are encrypted/obfuscated JavaScript. Decrypted module names are in
   [`generated/dicero-modules.tsv`](generated/dicero-modules.tsv); the source code is not
   published.

## Hot-update model

The game fetches a resource manifest from the Lark/Habby hot-update service and stores newer
resources under the app-private download directory. The manifest's logical names are mapped to
hashed file names before download. At the time of research:

- packaged branch: 2.2.1;
- live hot-update branch: **v2.4.3**, short id `29f602bf`;
- the live manifest replaced `main.js`, `application.js`, the main JSC, and `src/settings.json`
  in addition to ordinary assets.

The update manager can replace the JavaScript bootstrap files and the main gameplay JSC on a
later launch. That is why a patch placed only in `assets/main.js` or the packaged `index.jsc`
would not be durable. The 1.0.0 patch instead lives in the APK DEX and an APK asset, as described
in [`hot-update.md`](hot-update.md).

## Server-authoritative systems

The client contains many store, IAP, reward, and battle modules. The server remains the source of
truth for account state. Observed services include:

- `game.larkroll.com` — game service;
- `res.larkroll.com/hotserver/android` — update/content service;
- `prod-account.habbyservice.com/roll/` — account login;
- `prod-mail.habbyservice.com/roll/api/v1/market/config` — service/config and tracker market
  configuration;
- `iap.habbyservice.com/` — IAP;
- `api-gateway.habbyservice.com/` — gateway.

The game environment payload identified the build as the production AWS environment. Relevant
client modules include `IAPUtil`, `IAPHabbySdk`, `IAPRouter`, `StoreManager`, and the protobuf
request/response classes.

Battle authority is also server-side. The end-of-battle request (`StageEndRequest`) carries a
battle log assembled by the game, and the code contains explicit battle-check failure reasons
(e.g. operation failure, fatal error, GM-use markers). This project did not attempt to edit the
battle log, forge results, or make the server accept an invalid battle. It only touches the
client's own speed presentation and non-gameplay wrappers.

The global build's rewarded-ad service is gated by environment/login-channel conditions. The
patch does not include an ad-reward or IAP bypass.

## Relevant JavaScript modules

The 2.2.1 main JSC decrypts into 2,207 SystemJS modules. The full module inventory is in
[`generated/dicero-modules.tsv`](generated/dicero-modules.tsv). The modules relevant to this
patch are:

| Area | Modules |
| --- | --- |
| Boot and hot update | `main.js`, `application.js`, `UpdateManager.ts`, `UpdateManagerLark.ts` |
| Cocos platform services | `PlatformManager.ts`, plus Java `PlatformHelper` calls |
| Login/account | `LoginLayer.ts`, `LoginLayerCN.ts`, `HabbyLoginFlow.ts`, `HabbySdk.ts`, `LoginPartition.ts` |
| Battle | `BattleScene.ts`, `BattleViewManager.ts`, `PlayerOpeSystem.ts`, `BattleRecordData.ts`, `StageEndRequest`-related modules |
| Battle speed | `UILayer_BattleSpdBtn.ts`, `GSpdMgr.ts`, `PrivilegeManager.ts`, `GameFuncManager.ts`, `TemplateMgr.ts` |
| IAP/store | `IAPUtil.ts`, `IAPHabbySdk.ts`, `IAPRouter.ts`, `StoreManager.ts` |
| UI/privileges | `MonthCardPrivilege*` modules, `MonthCardItem.ts` |
| Analytics | `HabbyTrackerSDK.ts`, `AppsFlyerManager.ts`, `FirebaseManager.ts`, `ThinkDataManager.ts` |
| GM/debug shells | `gm.ts`, `gmLoader.ts`, `GmManager.ts`, `GmRequest.ts`, `GmRogueUI.ts`, `GmDiceUI.ts` |

The GM modules are largely production shells; no GM request path is included in the patch.

## Client-side versus server-side facts used by the patch

- **Client-side:** the Battle Speed button's available speed list, the unlock-group check, the
  `BattleSpeed` privilege check, the Cocos time scale, haptics, FPS overlay, and JavaScript
  analytics event wrappers.
- **Server-side:** wallet/inventory, energy, store results, IAP receipts, account login and
  session issuance, battle operations/log validation, stage results, rankings, and rewards.

The patch only overrides the client-side group listed first. It does not create or alter a
server request.

## What is intentionally not published

The decrypted game JavaScript, the encryption key used to inspect the packaged JSC, complete
server payloads, account identifiers, tokens, screenshots of the private profile, and device
identifiers are omitted from this repository. The module inventory contains names and sizes only.
