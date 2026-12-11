package org.koreader.launcher.device.epd

import org.koreader.launcher.device.EPDInterface
import org.koreader.launcher.device.epd.freescale.NTXEPDController

/**
 * Onyx RK31XX firmware uses the NTX-style View invalidation API.
 * Tested on the original Livingstone (RK3128, Android 4.4.4).
 * Mode 6 is REAGL on this firmware, not NTX GL16; use GC16 for UI updates too.
 */
class OnyxRK31XXEPDController : NTXEPDController(), EPDInterface {

    override fun getPlatform(): String = "freescale"

    override fun getMode(): String = "all"

    override fun getWaveformFull(): Int = EINK_WAVEFORM_UPDATE_FULL + EINK_WAVEFORM_MODE_GC16

    override fun getWaveformPartial(): Int = EINK_WAVEFORM_UPDATE_PARTIAL + EINK_WAVEFORM_MODE_GC16

    override fun getWaveformFullUi(): Int = getWaveformFull()

    override fun getWaveformPartialUi(): Int = getWaveformPartial()

    override fun getWaveformFast(): Int = EINK_WAVEFORM_UPDATE_PARTIAL + EINK_WAVEFORM_MODE_DU

    override fun getWaveformDelay(): Int = EINK_WAVEFORM_DELAY

    override fun getWaveformDelayUi(): Int = EINK_WAVEFORM_DELAY

    override fun getWaveformDelayFast(): Int = EINK_WAVEFORM_DELAY

    override fun needsView(): Boolean = true

    override fun setEpdMode(targetView: android.view.View,
                           mode: Int, delay: Long,
                           x: Int, y: Int, width: Int, height: Int, epdMode: String?) {
        requestEpdMode(targetView, mode, delay, x, y, width, height)
    }

    override fun resume() {}

    override fun pause() {}
}
