# Patched-method evidence

The following is a sanitized static check of the output of applying `dicero-patches` 1.0.0 to
the 2.2.1 five-module APKM. It was extracted with JADX; it is not a runtime result.

## PairIP signature and license methods

`com.pairip.internal.HV.Sb` now starts with an immediate return; the original body is
unreachable:

```text
public static void Sb(android.content.Context r2) {
    /*
        return
        ... original certificate-hash check ...
    */
}
```

`com.pairip.internal.gr.FL` is empty:

```text
public static void FL(Context context) {
}
```

## Java bridge hook

`com.cocos.game.service.PlatformHelper` has the loader at the start of `getBuildCode`,
`getBuildVersion`, and `getDeviceId`. For example, `getBuildVersion`:

```java
public static String getBuildVersion() {
    CocosJavascriptJavaBridge.evalString(
        "(function(){try{if(window.__diceroMorpheHook)return;" +
        "var s=jsb.fileUtils.getStringFromFile('morphe-hook.js')||" +
        "jsb.fileUtils.getStringFromFile('assets/morphe-hook.js');" +
        "if(!s)return;window.__diceroMorpheHook=1;eval(s);" +
        "}catch(e){console.error('dicero-morphe-hook',e);}})()"
    );
    // original version lookup follows
}
```

The same call is present at the start of `getBuildCode` and `getDeviceId`.

## Hook asset

The patched test APK contains both:

```text
assets/morphe-hook.js
assets/assets/morphe-hook.js
```

The generated header in the all-options test run was:

```js
var DICERO_OPTIONS = {
  unlockBattleSpeeds: true,
  showFps: true,
  disableVibration: true,
  disableAnalytics: true
};
```

The default bundle uses `unlockBattleSpeeds: true`, the other three `false`.

## Node mock result

The generated hook was evaluated with mocked SystemJS modules and the following checks passed:

- `PrivilegeManager.prototype.isPrivilege(12)` returned `true`;
- `PrivilegeManager.prototype.getPrivilegeParamStr(12)` selected the highest mocked BattleSpeed
  parameter (`3*3`);
- `GameFuncManager.prototype.checkIsSatifyUnlockGroup(speedGroup)` returned `true`;
- `GData.getVibrate()` returned `false`;
- Habby Tracker, AppsFlyer, Firebase, and ThinkingData mock send methods were replaced by no-ops;
- the mocked `cc.debug.setDisplayStats` was called with `true`.

No game APK, decrypted game source, account data, or device identifiers are included in this
repository.
