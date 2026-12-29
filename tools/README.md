# Tools

- [`test-hook.cjs`](test-hook.cjs) — loads a generated `morphe-hook.js` in Node with mocked game
  modules and checks the Battle Speed, haptics, analytics, and FPS overrides. It was used for
  the 1.0.0 static verification with all options enabled.

Usage:

```bash
node tools/test-hook.cjs /path/to/morphe-hook.js
```

The hook asset can be extracted from a test APK produced by Morphe with all four options enabled.
The repository does not include a game APK or a patched APK.
