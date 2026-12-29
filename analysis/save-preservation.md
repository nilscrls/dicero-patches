# Save and account preservation

Dicero is an online game. Wallet, inventory, energy, store/IAP state, account identity, and
battle results are handled by Habby's servers. Local app data holds the session/login material
and the downloaded hot-update cache. This project did not inspect or publish any player's
account data.

## What moves and what does not

- **Server-side:** account/profile, progress, currencies, inventory, purchases, stage results,
  rankings, mail, and the session issuance after login.
- **Local app data:** login/session tokens, settings, cached resources, and the hot-updated
  JavaScript. The downloaded update cache includes the 2.4.3 `main.js`, `application.js`, JSC,
  and settings that were observed on the live branch.
- **APK:** the base code, PairIP runtime, Java bridge, and (in this patch) the DEX hook and hook
  asset.

Because the patch is injected in the APK's DEX, restoring the hot-update cache does not remove
it. A copy of `main.js` or the JSC in a backup cannot override the DEX method call.

## Login flow observed statically

The global login layer (`LoginLayer.ts` and related modules) uses:

- `HabbySdk` / `LoginGooglePlayRequest` for a Google Play Games authorization code;
- Habby account endpoints (`prod-account.habbyservice.com/roll/...`) to exchange that for an
  account login/token;
- a front login and player-token flow after account login;
- `PersistNodeMgr` checks for player-token expiry and prompts a re-login when needed.

The GMS authorization is tied to the signing certificate registered for the app. A re-signed
APK cannot complete a **fresh** Play Games authorization. If the restored local data still holds
a valid Habby/player session, the game may resume without going through a fresh GMS authorization.
If the session is expired, the re-signed build may not be able to recreate it through Play Games.
This is a fundamental consequence of Android/Google Play Games signing, not something this safe
client-side patch attempts to bypass. A user who has a non-GMS Habby account login can use that
path if their account supports it.

The patch does **not** contain or inject a hard-coded account token. It does not change the
Habby login implementation. That keeps the patch independent of any one player's credentials.

## Recommended backup route

The Coffee Golf project verified cross-signature data restore on an Android 16 / HyperOS 3 Xiaomi
tablet using **Backup & restore**. The same behavior is expected for a same-versionCode Dicero
build but has **not yet been verified for Dicero**.

1. Back up only Dicero (app + data) with **Settings → More settings → Backup & restore** before
   uninstalling.
2. Keep the backup offline/private. It contains the original APK and local app data.
3. Uninstall the Play Store build.
4. Install the patched 2.2.1 APK (same versionCode 1796129291).
5. Restore the Dicero backup. The Xiaomi engine may restore data only when the installed
   versionCode is equal or newer; the backup's original APK should not replace the patched one.
6. Verify both the account and the patch after launch, then keep the backup until the build is
   confirmed stable.

The Coffee Golf analysis found that the backup's restore engine compared versionCode and skipped
reinstalling the APK for a same-version install. That is a device-vendor behavior, not a general
Android guarantee, and the exact behavior for Dicero's package/signing pair remains untested.

## Other routes

- **Root/privileged backup** of the app's private data can preserve the local session; not tested.
- **Account login after a fresh install** works only if the service can authenticate the account
  without the old local session. For a GMS-linked account, the re-signed APK's signature may
  block that authorization. Do not assume a fresh install can log back into a Play Games account.
- **Plain `adb backup`** is not reliable for a non-debuggable app with target SDK 31+.
- **Google Auto Backup** restores check signing identity for app data; a re-signed install does
  not automatically receive it.

## Privacy

A Dicero backup, `shared_prefs` directory, full app-data copy, or logcat capture can contain live
account tokens, device identifiers, and the player's profile. Do not publish or share them. This
repository contains no save, account, token, device-backup, or private screenshot data.

## Rollback

Keep the original backup. To roll back, uninstall the patched app and install the original
Play-signed app, then restore the same backup. Do not create a new account while the original
account is still recoverable.
