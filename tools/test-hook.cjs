const fs = require('fs');
const assert = require('assert');
global.window = global;
class PrivilegeManager {
  isPrivilege() { return false; }
  getPrivilegeParamStr() { return ''; }
  getTempPrivilegeByType() { return { data: [{ param: '1.5*1.5' }, { param: '3*3' }] }; }
}
class GameFuncManager { checkIsSatifyUnlockGroup() { return false; } }
const speedGroup = { id: 99 };
const tracker = { processEvent() { throw new Error('tracker call'); } };
const firebase = { logEvent() { throw new Error('firebase call'); } };
const apps = { logEvent() { throw new Error('appsflyer call'); } };
const think = { sendTrack() { throw new Error('thinkdata call'); } };
const gd = { getVibrate() { return true; } };
let fps = false;
const modules = {
  'chunks:///_virtual/PrivilegeManager.ts': { PrivilegeManager },
  'chunks:///_virtual/GameFuncManager.ts': { GameFuncManager },
  'chunks:///_virtual/TemplateMgr.ts': {
    TempMgr: { getConstCommonTemp: () => ({ speedUnlock: 99 }) },
    Templates: { UnlockGroup: { get: (id) => (id === 99 ? speedGroup : null) } }
  },
  'chunks:///_virtual/GameData.ts': { GData: gd },
  'chunks:///_virtual/HabbyTrackerSDK.ts': { HabbyTrackerSDK: tracker },
  'chunks:///_virtual/AppsFlyerManager.ts': { AppsFlyerMgr: apps },
  'chunks:///_virtual/FirebaseManager.ts': { FirebaseMgr: firebase },
  'chunks:///_virtual/ThinkDataManager.ts': { ThinkDataMgr: think },
  'cc': { debug: { setDisplayStats: (v) => { fps = v; } } }
};
global.System = { import: (id) => Promise.resolve(modules[id]) };
eval(fs.readFileSync(process.argv[2], 'utf8'));
setTimeout(() => {
  const p = new PrivilegeManager();
  assert.strictEqual(p.isPrivilege(12), true);
  assert.strictEqual(p.getPrivilegeParamStr(12), '3*3');
  assert.strictEqual(new GameFuncManager().checkIsSatifyUnlockGroup(speedGroup), true);
  assert.strictEqual(gd.getVibrate(), false);
  assert.strictEqual(tracker.processEvent(), undefined);
  assert.strictEqual(firebase.logEvent(), undefined);
  assert.strictEqual(apps.logEvent(), undefined);
  assert.strictEqual(think.sendTrack(), undefined);
  assert.strictEqual(fps, true);
  console.log('hook test: OK');
}, 50);
