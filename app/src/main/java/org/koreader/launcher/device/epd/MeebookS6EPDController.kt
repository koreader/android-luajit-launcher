/* EPD controller for the Meebook S6 (haoqing/s6, Rockchip RK3326).
 *
 * The S6 exposes the legacy Rockchip EPD API via
 * android.view.View.requestEpdMode(EINK_MODE, boolean). The framework also
 * uses that API for region updates, where MainActivity.einkUpdate supplies a
 * null epdMode and a numeric waveform. Resolve the mode from the numeric
 * waveform in that case instead of dereferencing the nullable string.
 *
 * The reflection targets are resolved once and checked before use. Refresh
 * failures are logged and never propagate into Lua/JNI.
 *
 * Tested on a Meebook S6 running Android 8.1 with EPD_FULL, EPD_PART, EPD_A2
 * and EPD_AUTO requested through the six-argument path.
 */
package org.koreader.launcher.device.epd

import android.util.Log
import android.view.View
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.util.Locale
import org.koreader.launcher.device.EPDInterface

class MeebookS6EPDController : EPDInterface {

    private data class LegacyApi(
        val enumClass: Class<Enum<*>>,
        val method: Method,
    )

    private val legacyApi: LegacyApi? = resolveLegacyApi()

    init {
        if (legacyApi != null) {
            Log.i(TAG, "Meebook S6: legacy View.requestEpdMode(EINK_MODE, boolean) available")
        } else {
            Log.w(TAG, "Meebook S6: legacy Rockchip EPD API unavailable; refresh requests will be ignored")
        }
    }

    override fun getPlatform(): String = if (legacyApi != null) "rockchip" else "none"
    override fun getMode(): String = if (legacyApi != null) "all" else "none"

    override fun getWaveformFull(): Int = EINK_MODE_FULL
    override fun getWaveformPartial(): Int = EINK_MODE_PARTIAL
    override fun getWaveformFullUi(): Int = EINK_MODE_FULL_UI
    override fun getWaveformPartialUi(): Int = EINK_MODE_PARTIAL_UI
    override fun getWaveformFast(): Int = EINK_MODE_FAST
    override fun getWaveformDelay(): Int = EINK_WAVEFORM_DELAY
    override fun getWaveformDelayUi(): Int = EINK_WAVEFORM_DELAY
    override fun getWaveformDelayFast(): Int = EINK_WAVEFORM_DELAY
    override fun needsView(): Boolean = false

    override fun setEpdMode(
        targetView: View,
        mode: Int,
        delay: Long,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        epdMode: String?,
    ) {
        val modeName = resolveModeName(epdMode, mode)
        val api = legacyApi

        if (api == null) {
            Log.w(
                TAG,
                String.format(
                    Locale.US,
                    "Meebook S6: dropping refresh epdMode=%s mode=%d (%s): legacy API unavailable",
                    epdMode, mode, modeName,
                ),
            )
            return
        }

        Log.v(
            TAG,
            String.format(
                Locale.US,
                "Meebook S6: requesting %s (mode=%d, epdMode=%s)",
                modeName, mode, epdMode,
            ),
        )
        invokeRequest(api, targetView, modeName)
    }

    override fun resume() {}
    override fun pause() {}

    private fun resolveModeName(epdMode: String?, mode: Int): String {
        val requested = epdMode?.trim()?.uppercase(Locale.US)
        return if (requested != null && requested in EPD_MODES) {
            requested
        } else {
            modeNameForWaveform(mode)
        }
    }

    private fun modeNameForWaveform(mode: Int): String = when (mode) {
        EINK_MODE_PARTIAL -> "EPD_PART"
        EINK_MODE_FAST -> "EPD_A2"
        EINK_MODE_FULL_UI -> "EPD_AUTO"
        else -> "EPD_FULL"
    }

    // Объединяем catch-блоки для снижения Cyclomatic Complexity,
    // сохраняя корректное извлечение причины для InvocationTargetException.
    private fun invokeRequest(api: LegacyApi, targetView: View, modeName: String) {
        try {
            val constant = api.enumClass.enumConstants?.find { it.name == modeName }

            if (constant == null) {
                Log.e(TAG, "Meebook S6: EINK_MODE.$modeName is missing; refresh dropped")
                return
            }

            api.method.invoke(targetView, constant, true)
            Log.v(TAG, "Meebook S6: requestEpdMode($modeName) returned")
        } catch (e: Throwable) {
            val cause = if (e is InvocationTargetException) e.cause ?: e else e
            Log.e(TAG, "Meebook S6: requestEpdMode($modeName) failed", cause)
        }
    }

    companion object {
        private const val TAG = "EPD"

        private const val EINK_MODE_FULL = 1
        private const val EINK_MODE_PARTIAL = 2
        private const val EINK_MODE_FAST = 3
        private const val EINK_MODE_FULL_UI = 4
        private const val EINK_MODE_PARTIAL_UI = 4
        private const val EINK_WAVEFORM_DELAY = 0

        private val EPD_MODES = setOf("EPD_FULL", "EPD_PART", "EPD_A2", "EPD_AUTO")

        @Suppress("UNCHECKED_CAST")
        private fun resolveLegacyApi(): LegacyApi? {
            return try {
                val enumClass = Class.forName("android.view.View\$EINK_MODE") as Class<Enum<*>>
                val method = View::class.java.getMethod(
                    "requestEpdMode",
                    enumClass,
                    Boolean::class.javaPrimitiveType,
                )
                val constants = enumClass.enumConstants
                    ?.joinToString { it.name } ?: "none"
                Log.i(TAG, "Meebook S6: resolved View\$EINK_MODE [$constants]")
                LegacyApi(enumClass, method)
            } catch (e: Throwable) {
                // Объединяем Exception и LinkageError в один блок для Codacy
                Log.w(TAG, "Meebook S6: cannot resolve legacy Rockchip EPD API", e)
                null
            }
        }
    }
}
