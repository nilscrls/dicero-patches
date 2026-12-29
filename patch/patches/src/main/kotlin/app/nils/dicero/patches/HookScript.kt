package app.nils.dicero.patches

/**
 * JavaScript that is evaluated from the Cocos Java bridge.
 *
 * It only adjusts client-side presentation and the game's own Battle Speed
 * privilege. It does not send any game-server request or alter currency,
 * purchases, inventory, or battle results.
 */
internal val DICERO_HOOK_BODY = """
(function () {
  var names = [
    'chunks:///_virtual/PrivilegeManager.ts',
    'chunks:///_virtual/GameFuncManager.ts',
    'chunks:///_virtual/TemplateMgr.ts',
    'chunks:///_virtual/GameData.ts',
    'chunks:///_virtual/HabbyTrackerSDK.ts',
    'chunks:///_virtual/AppsFlyerManager.ts',
    'chunks:///_virtual/FirebaseManager.ts',
    'chunks:///_virtual/ThinkDataManager.ts'
  ];
  var applied = false;

  function silence(object, methods) {
    if (!object) return;
    for (var i = 0; i < methods.length; i++) {
      if (typeof object[methods[i]] === 'function') {
        object[methods[i]] = function () {};
      }
    }
  }

  function apply(mods) {
    if (applied) return;
    applied = true;

    if (DICERO_OPTIONS.unlockBattleSpeeds) {
      var privilege = mods[0].PrivilegeManager.prototype;
      var oldIsPrivilege = privilege.isPrivilege;
      privilege.isPrivilege = function (type) {
        if (type === 12) return true;
        return oldIsPrivilege.apply(this, arguments);
      };

      var oldParam = privilege.getPrivilegeParamStr;
      privilege.getPrivilegeParamStr = function (type) {
        if (type === 12) {
          try {
            var list = this.getTempPrivilegeByType(12).data || [];
            var best = '';
            var bestSpeed = 0;
            for (var i = 0; i < list.length; i++) {
              var param = list[i] && list[i].param;
              if (typeof param !== 'string' || !param) continue;
              var parts = param.split('*');
              var speed = parseFloat(parts[1] || parts[0]);
              if (speed > bestSpeed) {
                bestSpeed = speed;
                best = param;
              }
            }
            if (best) return best;
          } catch (error) {}
          return '2*2';
        }
        return oldParam.apply(this, arguments);
      };

      var gameFunc = mods[1].GameFuncManager.prototype;
      var oldCheck = gameFunc.checkIsSatifyUnlockGroup;
      gameFunc.checkIsSatifyUnlockGroup = function (group) {
        try {
          var t = mods[2].TempMgr.getConstCommonTemp();
          var speedGroup =
            mods[2].Templates.UnlockGroup &&
            mods[2].Templates.UnlockGroup.get(t.speedUnlock);
          if (
            group &&
            speedGroup &&
            (group === speedGroup ||
              (group.id && group.id === speedGroup.id))
          ) {
            return true;
          }
        } catch (error) {}
        return oldCheck.apply(this, arguments);
      };
    }

    if (DICERO_OPTIONS.disableVibration) {
      var gd = mods[3].GData || mods[3].GameData;
      if (gd && typeof gd.getVibrate === 'function') {
        gd.getVibrate = function () { return false; };
      }
    }

    if (DICERO_OPTIONS.disableAnalytics) {
      var tracker = mods[4].HabbyTrackerSDK;
      silence(tracker, [
        'initialize',
        'processEvent',
        'trackDailyLogin',
        'trackWatchVideo',
        'trackPurchase',
        'trackStageProgress',
        'onResume',
        'switchAccount',
        'runTask'
      ]);
      silence(mods[5].AppsFlyerMgr, ['logEvent', 'logPurchase']);
      silence(mods[6].FirebaseMgr, ['logEvent', 'setUserId', 'setCrashlyticsKey']);
      silence(mods[7].ThinkDataMgr, [
        'init',
        'firstOpen',
        'enableAutoTrack',
        'login',
        'logout',
        'sendTrack',
        'sendClientCheck',
        'onAppHide',
        'setSuperProperties',
        'resetSuperProperties',
        'userSet',
        'userSetOnce'
      ]);
    }

    if (DICERO_OPTIONS.showFps) {
      try {
        window.System.import('cc').then(function (cc) {
          if (cc && cc.debug && cc.debug.setDisplayStats) {
            cc.debug.setDisplayStats(true);
          }
        });
      } catch (error) {}
    }

    window.__diceroMorpheHookApplied = true;
  }

  function tryApply() {
    if (applied) return;
    if (!window.System || !window.System.import) {
      setTimeout(tryApply, 1000);
      return;
    }
    var pending = [];
    for (var i = 0; i < names.length; i++) {
      pending.push(window.System.import(names[i]));
    }
    Promise.all(pending).then(apply).catch(function (error) {
      setTimeout(tryApply, 1000);
    });
  }

  tryApply();
})();
""".trimIndent()
