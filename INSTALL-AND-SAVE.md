# Install, backup, and rollback

This repository contains the **patch**, not a pre-patched game APK. Use it on a Dicero 2.2.1
(versionCode 1796129291, arm64-v8a) APKM/APK bundle that you already have, then install the
patched APK you produce.

> **Device-testing status:** version 1.0.0 was built and checked statically, but the tablet was
> left disconnected before installation. PairIP startup, Google Play Games authentication, the
> speed menu, and restore behavior have **not** been verified on a device. Keep the original app
> and a backup until you have tested the particular path below.

## Add the source

The quickest option is the **Add to Morphe** button at the top of the
[README](README.md), or add this repository as a remote source manually:

```text
https://github.com/nilscrls/dicero-patches
```

The root [`patches-bundle.json`](patches-bundle.json) points to the `v1.0.0` release asset
`patches-1.0.0.mpp`.

## Apply the patch

The prebuilt bundle is [`dist/patches-1.0.0.mpp`](dist/patches-1.0.0.mpp).

### Morphe Manager (Android, local source)

1. Open **Morphe Manager**.
2. Go to **Sources** → **+** → **Local**.
3. Select `patches-1.0.0.mpp` and tap **Add**.
4. Enable the source; it appears as **Nils Dicero Patches** version **1.0.0**.
5. Open **Dicero**, choose **Dicero Client Tweaks**, choose the options, and patch.

The remote and local routes both produce a re-signed APK. Android will not install a re-signed
APK over the Play Store build.

### Morphe Desktop

```bash
java -jar morphe-desktop-2.9.0-all.jar patch \
  -p patches-1.0.0.mpp \
  -O unlockBattleSpeeds=true \
  -e "Dicero Client Tweaks" \
  -o dicero-2.2.1-patched.apk \
  dicero-2.2.1.apkm
```

`-e` is required by this desktop CLI version. The option flags are optional; defaults are
`unlockBattleSpeeds=true`, `disableVibration=false`, `disableAnalytics=false`,
`showFps=false`.

## Before you uninstall: make a backup

A normal APK update cannot cross from the Play signing key to Morphe's signing key
(`INSTALL_FAILED_UPDATE_INCOMPATIBLE`). Uninstalling deletes the app's private data. Dicero's
progress is server-side, but the local data also contains the session/login material that lets
the original account resume.

### Xiaomi / HyperOS Backup & restore (recommended; not yet verified for Dicero)

The Coffee Golf project verified this route on Android 16 / HyperOS 3. The same local backup
engine is expected to work for a same-versionCode Dicero install, but **this has not been tested
for Dicero**.

1. **Before uninstalling**, open **Settings → More settings → Backup & restore** (or the Backup
   app).
2. Choose **Back up**, open **Third party apps and app data**, select only **Dicero**, and wait
   for completion. If prompted for your lock-screen credential, enter it.
3. Keep `/sdcard/MIUI/backup/AllBackup/*.zip` offline and private. It contains app data and the
   original APK.
4. Uninstall the Play Store build.
5. Install the patched APK you generated. You may need to allow installs via USB and accept the
   on-device prompt.
6. Open **Backup & restore → Restore**, select the backup, select **Dicero**, and restore.
7. Launch Dicero and verify:
   - that the battle speed button offers the unlocked speeds;
   - that your account/profile/progress is present;
   - that the game has not replaced the patched APK with the APK inside the backup.

The restore engine may skip reinstalling the backup's APK when the installed versionCode is the
same or newer. If it does reinstall the original APK, the patch is gone; stop and reapply the
patch before playing. The Coffee Golf restore was data-only because the patched versionCode was
equal to the backup's. Dicero's versionCode is also equal (1796129291), but this is an inference
until it is tested.

### Login and account caveats

Static analysis of Dicero's global login flow shows a Google Play Games authorization step
followed by a Habby account login. Google Play Games authentication is tied to the signing
certificate registered for the app. A re-signed APK cannot pass that check when a fresh Play
Games authorization is required.

- **If the restored local session is still valid**, the game may resume without a new Play Games
  authorization. This is the best-case route for keeping the original account with a restored
  backup.
- **If the session is expired or missing**, you may need the original Play-signed app to obtain a
  new session. If you have a Habby account login path that does not depend on Play Games, use it.
  Do not assume the re-signed build can open an existing Google Play Games account on its own.
- **Guest/device account:** a fresh install on another device or a new Android ID may not recover
  the same account. Preserve the app data backup.
- **Rooted device:** a root-aware backup of the target app's private data is an alternative, but
  it was not tested here.
- **Plain `adb backup`:** modern Android does not reliably include private data for a
  non-debuggable app with target SDK 31+. Do not rely on it.

This login limitation is a property of Android/Google Play Games and re-signing. It is not
something the safe client-side patch should try to fake.

## Verify the patch

After the first launch, enter a battle. The Battle Speed button should cycle through the extra
speed value(s) that the game's Battle Speed privilege provides; the exact label comes from the
game's configuration. If only `x1` is visible, the game may be on a mode where the speed button is
not supported, the hook may have failed to load, or the restore may have replaced the APK. Check
the account/login state before playing further.

There is no in-game settings entry for these patch options. They are selected in Morphe before
patching. The `showFps` option adds Cocos Creator's statistics overlay; the `disableVibration`
option stops haptics; the analytics option is best-effort and has no UI.

## Rollback

Keep the original backup until the patched build is verified.

1. Uninstall the patched app.
2. Install Dicero from Google Play (or the original Play-signed 2.2.1 bundle you saved).
3. Open **Backup & restore → Restore** and restore the same Dicero backup.

If the original Play-signed app can still authenticate, the server progress is safe. Do not
create a new account on top of the existing one.

## Privacy warnings

A Dicero backup, `shared_prefs` directory, full app-data copy, or `logcat` capture can contain
live account tokens, device identifiers, and the player's profile. **Do not share these files**
in issues, chats, pull requests, or the repository. This repository contains no backup, save,
account, token, or private screenshot data.

## Troubleshooting

- `INSTALL_FAILED_UPDATE_INCOMPATIBLE`: uninstall the Play Store build first.
- `INSTALL_FAILED_USER_RESTRICTED`: enable USB/unknown-source installation and accept the
  on-device prompt.
- Game starts fresh: restore the Dicero backup again. Do not keep playing on the new profile; go
  back to the original app and backup if necessary.
- Game crashes at startup: this may be an unhandled PairIP check or a signing/Play Games issue.
  Capture only a **sanitized** log (remove tokens, account IDs, device serials) and report it.
- Game update available: do **not** install a Play Store base update. The patch targets 2.2.1 /
  versionCode 1796129291. The game's normal hot-update JavaScript is fine and is handled by the
  DEX-level hook.
- The speed button is absent: it is only shown for the battle modes that the game itself
  supports. The patch unlocks the privilege; it does not add the button to unsupported modes.
