# Build the patch

This is the source project for `Dicero Client Tweaks` 1.0.0. It is a Morphe patches Gradle
project.

```bash
./gradlew buildAndroid
```

The output is `patches/build/libs/patches-1.0.0.mpp`. To regenerate the patch list:

```bash
./gradlew generatePatchesList
```

The project uses Morphe patches Gradle plugin 2.3.1 and patcher 2.9.2. The source is
`patches/src/main/kotlin/app/nils/dicero/patches/DiceroQolPatch.kt`; the client hook is in
`HookScript.kt`.

The patch is version-locked to Dicero 2.2.1 / versionCode 1796129291 / arm64-v8a. It contains
the PairIP compatibility changes, the PlatformHelper Java-bridge hook, and the hook asset. See the
repository README and analysis for what the hook changes and what it deliberately does not.
