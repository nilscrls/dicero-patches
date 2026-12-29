# PairIP signature and licensing layer

Dicero's manifest uses `com.pairip.application.Application` as the application class. PairIP is
part of how the shipped APK protects and virtualizes its Java code. A Morphe patch has to re-sign
the APK, so the signature check in this layer must be handled for the patched build to start.

## Observed classes

- `com.pairip.application.Application`
  - static initializer: calls `VMRunner.invoke(...)` through a small initializer class;
  - `attachBaseContext(Context)`: calls `VMRunner.fl(context)`, then `HV.Sb(context)`, then
    `gr.FL(context)`, then `super.attachBaseContext(context)`.
- `com.pairip.VMRunner`
  - loads `libpairipcore` in its static initializer;
  - `invoke(...)` reads the VM bytecode from an APK asset and calls the native `executeVM`;
  - `fl(context)` stores the context used by the VM.
- `com.pairip.internal.HV`
  - `Sb(Context)` reads the first APK signing certificate, hashes it with SHA-256, base64-encodes
    the digest, compares it with hard-coded values, and throws `Ic("Apk signature is invalid.")`
    on a mismatch.
- `com.pairip.internal.gr`
  - `FL(Context)` begins the PairIP/Play license client flow. The class contains the
    licensing-service binding and installer/trial logic; several strings in the APK describe
    wrong installer and local license checks.
- `com.cocos.game.AppActivity`
  - its lifecycle methods (`onCreate`, `onResume`, `onStart`, etc.) are reflection trampolines
    into PairIP-managed methods, not readable ordinary Java bodies. The game's Java activity
    therefore needs the PairIP runtime to remain functional.

## Patch choice

The 1.0.0 patch does two things in this layer:

1. `com.pairip.internal.HV.Sb(Context)` is short-circuited with an immediate `return-void`.
2. `com.pairip.internal.gr.FL(Context)` is short-circuited with an immediate `return-void`.

Everything else is retained:

- `VMRunner.fl(context)` still runs, so the VM has a context;
- `libpairipcore.so` and the VM assets remain;
- the PairIP application class and activity class remain in the manifest.

This is the minimum change needed to let a re-signed APK pass the DEX signature check and avoid
starting the licensing flow. It does not remove the virtualized Java code.

## Verification

Static patch application changed three classes: `HV`, `gr`, and `PlatformHelper` (the latter is
the Java-bridge injection point, not a PairIP class). Decompilation of the generated DEX showed:

- `HV.Sb` begins with an immediate return, with the original code left unreachable;
- `gr.FL` has an empty body;
- `PlatformHelper.getBuildCode`, `getBuildVersion`, and `getDeviceId` call
  `CocosJavascriptJavaBridge.evalString(...)` with the hook loader before their normal bodies.

Morphe's Android SDK verification step reported the four DEX files valid; the only warning was
the expected missing signing block on the intentionally unsigned test output. The original app's
20 pre-existing cross-DEX hierarchy issues were ignored by that verification and were not caused
by this patch.

## Limits and open risks

- `libpairipcore.so` is a native component. Static analysis cannot prove that it has no additional
  integrity check when the APK is re-signed. The patched app has not been launched on a device.
- The Google Play Games authorization used by Dicero's login is a separate signature-bound
  service. Passing PairIP's local certificate check does not make Play Games authorization
  succeed; see [`save-preservation.md`](save-preservation.md).
- Other PairIP classes may call the license or signature helpers again. The two methods in
  `Application.attachBaseContext` are the entry points observed; a dynamic test is needed to
  confirm there is no second path in this build.
- Removing PairIP's VM would break the virtualized `AppActivity`; the patch intentionally does
  not do that.
