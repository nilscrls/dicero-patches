/*
 * Client-side quality-of-life patch for Dicero 2.2.1.
 *
 * Dicero's game logic is JavaScript running in Cocos Creator 3.8.8 (V8),
 * and its currency, purchases, inventory, and battle results are validated
 * by Habby's online service. This patch intentionally does not try to alter
 * those server-authoritative systems.
 *
 * It does three things:
 *  - allows a re-signed build to start by short-circuiting PairIP's APK
 *    signature check and optional Play license check;
 *  - evaluates a small JavaScript hook from the Cocos Java bridge;
 *  - the hook unlocks the game's built-in Battle Speed privilege and,
 *    optionally, client-only haptics, FPS and analytics-event controls.
 */

package app.nils.dicero.patches

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod

private const val APP_NAME = "Dicero!"
private const val PACKAGE_NAME = "com.bailing.lark.roll.dev"
private const val VERSION_NAME = "2.2.1"
private const val VERSION_CODE_ARM64 = 1796129291
private const val MIN_SDK = 24

private const val HOOK_ASSET = "assets/morphe-hook.js"
private const val HOOK_ASSET_BUNDLE = "assets/assets/morphe-hook.js"

/**
 * Evaluated by the Cocos JSB bridge whenever one of the patched PlatformHelper
 * methods is called from JavaScript. The global guard makes repeated calls
 * harmless; the file is only evaluated once.
 */
private const val HOOK_LOADER =
    "(function(){try{if(window.__diceroMorpheHook)return;" +
        "var s=jsb.fileUtils.getStringFromFile('morphe-hook.js')||" +
        "jsb.fileUtils.getStringFromFile('assets/morphe-hook.js');" +
        "if(!s)return;window.__diceroMorpheHook=1;eval(s);" +
        "}catch(e){console.error('dicero-morphe-hook',e);}})()"

private fun mutableMethod(
    classType: String,
    name: String,
    parameterTypes: List<String>,
): MutableMethod =
    mutableClassDefBy(classType).methods.firstOrNull {
        it.name == name && it.parameterTypes.toList() == parameterTypes
    } ?: throw PatchException(
        "Unsupported Dicero build: $classType->$name(${parameterTypes.joinToString("")}) was not found. " +
            "Supported build: $VERSION_NAME (versionCode $VERSION_CODE_ARM64, arm64-v8a).",
    )

private fun MutableMethod.returnVoid() {
    addInstructions(0, "return-void")
}

private fun MutableMethod.injectHook() {
    addInstructions(
        0,
        """
            const-string t0, "$HOOK_LOADER"
            invoke-static {t0}, Lcom/cocos/lib/CocosJavascriptJavaBridge;->evalString(Ljava/lang/String;)I
        """.trimIndent(),
    )
}

@Suppress("unused")
val diceroQolPatch = patch(
    name = "Dicero Client Tweaks",
    description = "Client-side quality-of-life tweaks for Dicero 2.2.1: unlocks the game's built-in Battle Speed privilege, optionally disables haptics and analytics event senders, and can show the engine FPS counter. It does not alter currency, purchases, inventory, or server-validated battle results.",
    default = true,
) {
    compatibleWith(
        Compatibility(
            name = APP_NAME,
            packageName = PACKAGE_NAME,
            apkFileType = ApkFileType.APKM,
            appIconColor = 0x4E5C8A,
            targets = listOf(
                AppTarget(
                    version = VERSION_NAME,
                    versionCodes = mapOf(SupportedAbi.ARM64_V8A to VERSION_CODE_ARM64),
                    minSdk = MIN_SDK,
                ),
            ),
        ),
    )

    val unlockBattleSpeeds by booleanOption(
        key = "unlockBattleSpeeds",
        default = true,
        title = "Unlock battle speeds",
        description = "Unlocks the game's built-in Battle Speed privilege and its speed unlock group. This affects playback speed only; it does not change currencies, purchases, inventory, or battle results.",
    )

    val disableVibration by booleanOption(
        key = "disableVibration",
        default = false,
        title = "Disable haptics",
        description = "Makes the game's vibration helper return false.",
    )

    val disableAnalytics by booleanOption(
        key = "disableAnalytics",
        default = false,
        title = "Suppress analytics event senders",
        description = "Stops the JavaScript wrappers for Habby Tracker, AppsFlyer, Firebase and ThinkingData from sending further events. This is best-effort and may reduce attribution/analytics.",
    )

    val showFps by booleanOption(
        key = "showFps",
        default = false,
        title = "Show FPS counter",
        description = "Turns on Cocos Creator's built-in FPS/statistics overlay.",
    )

    execute {
        /*
         * PairIP checks the APK signing certificate in HV.Sb and starts a Play
         * licensing check from gr.FL. Both run from the PairIP Application
         * wrapper. A Morphe patch must be re-signed, so the signature check
         * must be skipped for the app to start. VMRunner itself is kept: the
         * game's virtualized Java methods still need it.
         */
        mutableMethod("Lcom/pairip/internal/HV;", "Sb", listOf("Landroid/content/Context;")).returnVoid()
        mutableMethod("Lcom/pairip/internal/gr;", "FL", listOf("Landroid/content/Context;")).returnVoid()

        /*
         * PlatformHelper is called from the game's JavaScript on the JS
         * thread. Evaluating the hook from here does not require modifying
         * main.js or the hot-updated game JSC files. Patching several methods
         * makes the hook load at the earliest point the game calls Java,
         * including before the login screen.
         */
        listOf("getBuildVersion", "getBuildCode", "getDeviceId").forEach { methodName ->
            mutableMethod("Lcom/cocos/game/service/PlatformHelper;", methodName, emptyList())
                .injectHook()
        }

        val optionsHeader = """
            var DICERO_OPTIONS = {
              unlockBattleSpeeds: ${unlockBattleSpeeds == true},
              showFps: ${showFps == true},
              disableVibration: ${disableVibration == true},
              disableAnalytics: ${disableAnalytics == true}
            };
        """.trimIndent()

        val hook = buildString {
            append(optionsHeader)
            append('\n')
            append(DICERO_HOOK_BODY)
            append('\n')
        }

        // The engine resolves fileUtils paths relative to the APK's assets
        // directory. Write the hook at both the root and the internal-bundle
        // location so the loader finds it regardless of that mapping.
        resourceFile(HOOK_ASSET, copy = false).apply {
            parentFile?.mkdirs()
            writeText(hook)
        }
        resourceFile(HOOK_ASSET_BUNDLE, copy = false).apply {
            parentFile?.mkdirs()
            writeText(hook)
        }
    }
}
