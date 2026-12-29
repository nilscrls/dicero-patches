# Research notes and upstream references

## Morphe patch development

The patch project follows the Morphe patches template and uses:

- Morphe patches Gradle plugin `2.3.1`;
- Morphe patcher `2.9.2` (specified in `patch/gradle/libs.versions.toml`);
- Morphe Desktop `2.9.0` for local patch application tests;
- the Morphe remote-source metadata conventions used by the Manager.

Source pins used during research:

- `MorpheApp/morphe-patches` — `99002f1`
- `MorpheApp/morphe-patcher` — `f6c415d`
- `MorpheApp/morphe-manager` — `f0426d5`

Relevant upstream repositories:

- <https://github.com/MorpheApp/morphe-patches>
- <https://github.com/MorpheApp/morphe-patcher>
- <https://github.com/MorpheApp/morphe-manager>
- <https://github.com/MorpheApp/morphe-patches-template>
- <https://github.com/MorpheApp/morphe-patches-gradle-plugin>

Useful API details learned from the source, used in `DiceroQolPatch.kt`:

- `patch(name = ..., description = ..., default = ...) { ... }` with
  `compatibleWith(Compatibility(...))` and an `execute { ... }` block;
- `booleanOption(...)` for per-patch options;
- `mutableClassDefBy("L...;")` to find a class and `methods.first { ... }` to locate a method by
  name and parameter types;
- `addInstructions(index, smaliText)` for direct DEX edits; Morphe's temporary registers support
  (`t0`, ...) let an injected `const-string`/`invoke-static` pair avoid clobbering existing
  locals;
- `resourceFile(path, copy = false)` to add/replace a raw APK asset without decoding the original;
- the remote source metadata is `patches-bundle.json` at the repository root with a
  `download_url` to the release `.mpp`; generated `patches-list.json` is kept as well.

The Add-to-Morphe deep link format used in the README is:

```text
https://morphe.software/add-source?github=OWNER/REPO&app=PACKAGE&appName=...&appIcon=...
```

## Dicero reverse-engineering

The game's packaged JavaScript was inspected from a local workspace. Dicero's `.jsc` bundles are
encrypted and expand into SystemJS modules. Static inspection used a local Cocos reverse helper
(`cc-reverse`, commit `070cafb`) and Node 24.19.0. The decrypted game JavaScript is not included
in this repository.

Useful structural facts (no source code included):

- 2,207 SystemJS modules were recovered from the 2.2.1 main JSC (about 10.35 MB of decrypted
  module text);
- the packaged bootstrap is `main.js` / `application.js`;
- the live hot-update branch at research time was v2.4.3 (short id `29f602bf`), with a manifest
  containing 10,212 entries;
- the game's Java layer includes `com.cocos.game.service.PlatformHelper` and the Cocos
  `com.cocos.lib.CocosJavascriptJavaBridge` bridge;
- PairIP is present as `com.pairip.*` plus `lib/arm64-v8a/libpairipcore.so`;
- the manifest's application class is `com.pairip.application.Application`, and the game activity
  is `com.cocos.game.AppActivity`.

## PairIP background

Two public projects were useful for understanding the protection model; neither was integrated as
code in this repository:

- <https://github.com/ispointer/RePairip> — PairIP VM snapshot dumping/rebuilding tooling.
- <https://github.com/NewMaa/Bypass_libpairipcore> — notes on the PairIP application wrapper.

The 1.0.0 patch deliberately keeps `VMRunner` and `libpairipcore.so`, because Dicero's
`AppActivity` lifecycle is virtualized. It only short-circuits the certificate check in
`HV.Sb` and the licensing entry point in `gr.FL`. This is a compatibility change needed for a
re-signed build, not a game-economy change.

## Toolchain used for verification

- JDK `25.0.5` (Temurin) for Gradle and Morphe Desktop.
- Android SDK build-tools `36.1.0` (`aapt`, `zipalign`, `apksigner`) and the SDK-provided
  verification run used by Morphe.
- Node.js `24.19.0` for the hook mock test.
- Morphe Desktop `2.9.0` and patcher `2.9.2`.

The actual game APK, its split files, decrypted game JavaScript, live device logs, and the
original screenshots are kept out of this public repository. The module inventory in
[`../analysis/generated/dicero-modules.tsv`](../analysis/generated/dicero-modules.tsv) is the
public, source-free map.
