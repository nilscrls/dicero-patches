# Battle Speed analysis

Dicero has a built-in **Battle Speed** button. It is part of the game's month-card privilege
system, not a generic time hack. The 1.0.0 patch unlocks that existing client-side feature.

## Game implementation (static)

The relevant modules and method names are:

- `UILayer_BattleSpdBtn.ts` — the battle-overlay button. Its `show()` method:
  1. reads `ConstCommonTemp.speedUnlock` and resolves the corresponding `Templates.UnlockGroup`;
  2. calls `GameFuncMgr.checkIsSatifyUnlockGroup(...)` to decide whether the normal speed group
     is unlocked;
  3. copies `ConstCommonTemp.speedMultiplier` and `speedShow` into the button's speed list;
  4. checks `PrivilegeManager.isPrivilege(MonthCardPrivilegeType.BattleSpeed)`;
  5. if active, reads `PrivilegeManager.getPrivilegeParamStr(BattleSpeed)` and adds the
     privilege's speed/multiplier entry.
  Its `refreshView()` calls `GSpdMgr.changeGameSpeed(...)`.
- `GameEnum.ts` — `MonthCardPrivilegeType.BattleSpeed = 12`.
- `PrivilegeManager.ts` — stores the server-provided month-card ownership/privilege data and
  evaluates `isPrivilege(...)`, `getPrivilegeParamStr(...)`, and `getTempPrivilegeByType(...)`.
- `GameFuncManager.ts` — owns `checkIsSatifyUnlockGroup(...)`, which also evaluates ordinary
  progress/unlock conditions.
- `GSpdMgr.ts` — wraps `director.tick` and scales the Cocos delta time by
  `gameSpeedScale`. The battle speed button is the normal UI path that sets that value.

The button is described by the game as a privilege: it is not automatically available to every
account, and the client asks the privilege manager whether the month card grants it. The exact
configured speeds and unlock-group IDs are loaded from the game's templates, not from the patch.

## Patch behavior

When `unlockBattleSpeeds` is enabled, the hook replaces three in-memory JavaScript prototype
methods:

1. `GameFuncManager.prototype.checkIsSatifyUnlockGroup` returns `true` only when the argument is
   the same unlock group used for `ConstCommonTemp.speedUnlock`.
2. `PrivilegeManager.prototype.isPrivilege` returns `true` for privilege type `12`
   (`BattleSpeed`) and otherwise calls the original method.
3. `PrivilegeManager.prototype.getPrivilegeParamStr` for type `12` selects the largest configured
   BattleSpeed privilege parameter from the loaded template data. If no template entry is
   available it returns a fallback of `2*2`. Other privilege types use the original method.

The patch does **not** call `GSpdMgr` directly and does **not** modify `GameData`, wallet
requests, battle requests, or the server connection. The game's own button remains responsible
for applying the selected speed.

## Why this was selected

- It uses an existing UI feature and the game's own time-scaling implementation.
- It is a client-side playback/display setting; the battle operation stream, currency, and
  results are not edited.
- It avoids the kind of server-submitted changes (damage, win flags, currency, inventory) that
  the safe-scope review rejected.
- It survives hot updates and save restores because the hook is loaded from Java/DEX rather than
  from one of the downloaded JavaScript files.

## Limitations

- If the game server begins to validate month-card privilege ownership for Battle Speed, the
  client-side unlock may not be honored. This patch includes no server-side bypass.
- The Battle Speed button is only shown for battle modes that the game configures with a battle
  speed type; the patch does not force it into unsupported modes.
- The fallback privilege parameter is used only if the game's template has no BattleSpeed entry.
  In that case the value is the patch's choice, not a value confirmed against a specific store
  product.
- The speed feature was not exercised on a device in this round because the tablet was left
  disconnected. The prototype overrides and generated options were exercised in a mocked Node
  test and the DEX hook was verified statically.
