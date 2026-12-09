/* EPD controller for Viwoods AiPaper devices (MediaTek MT8781, Wisky "SoftSolution" e-ink).
 *
 * Tested on the Viwoods AiPaper Reader, firmware 1.5.10 (Android 16).
 *
 * The panel is driven by a software TCON inside the vendor framework. Partial updates
 * already happen automatically for anything drawn to the window (the system default is
 * GL16 "FAST READER"), so KOReader only has to ask for the full, ghost-clearing refreshes.
 *
 * The vendor exposes them through android.os.enote.ENoteSetting, a public class in the
 * device framework backed by the "ENoteSetting" system service. sendOneFullFrame() asks
 * for one GC (full) update on the next frame. It needs no permission, works from any app
 * and was verified on the device: a visible black/white flash for each call.
 *
 * Do not call anything else on ENoteSetting from here: it also carries doMasterClear()
 * (factory reset), reboot() and powerOff().
 */

package org.koreader.launcher.device.epd

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import org.koreader.launcher.device.EPDInterface

class ViwoodsEPDController : EPDInterface {

    companion object {
        private const val TAG = "EPD"
    }

    private val handler = Handler(Looper.getMainLooper())

    // getInstance() returns a vendor subclass (DefaultENoteSetting) whose members are on the
    // hidden-API blocklist, so resolve the method on the public ENoteSetting class itself.
    private val fullFrame: Pair<Any, java.lang.reflect.Method>? by lazy {
        try {
            val cls = Class.forName("android.os.enote.ENoteSetting")
            val instance = cls.getMethod("getInstance").invoke(null)
            if (instance == null) null else Pair(instance, cls.getMethod("sendOneFullFrame"))
        } catch (e: Exception) {
            Log.e(TAG, "ENoteSetting not available: $e")
            null
        }
    }

    private fun sendOneFullFrame() {
        try {
            fullFrame?.let { (instance, method) -> method.invoke(instance) }
        } catch (e: Exception) {
            Log.e(TAG, "sendOneFullFrame failed: $e")
        }
    }

    override fun getPlatform(): String = "viwoods"

    override fun getMode(): String = "full-only"

    override fun getWaveformFull(): Int = 1
    override fun getWaveformPartial(): Int = 0
    override fun getWaveformFullUi(): Int = 1
    override fun getWaveformPartialUi(): Int = 0
    override fun getWaveformFast(): Int = 0
    override fun getWaveformDelay(): Int = 0
    override fun getWaveformDelayUi(): Int = 0
    override fun getWaveformDelayFast(): Int = 0

    override fun needsView(): Boolean = false

    override fun setEpdMode(
        targetView: View,
        mode: Int, delay: Long,
        x: Int, y: Int, width: Int, height: Int, epdMode: String?
    ) {
        // full-only: KOReader calls this for flashing (full) refreshes only.
        if (delay > 0) handler.postDelayed({ sendOneFullFrame() }, delay) else sendOneFullFrame()
    }

    override fun resume() {}
    override fun pause() {}
}
