package org.koreader.launcher.dialog

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.TextView
import org.koreader.launcher.device.LightsInterface
import org.koreader.launcher.device.lights.GenericController

class LightDialog {

    companion object {
        private const val LIGHT_DIALOG_CLOSED = -1
        private const val LIGHT_DIALOG_OPENED = 0
        private const val LIGHT_DIALOG_CANCEL = 1
        private const val LIGHT_DIALOG_OK = 2
    }

    @Volatile var state = LIGHT_DIALOG_CLOSED

    fun show(
        activity: Activity,
        controller: LightsInterface,
        title: String,
        dim: String,
        warmth: String,
        okButton: String,
        cancelButton: String
    ) {
        val hasWarmth = controller.hasWarmth()
        state = LIGHT_DIALOG_OPENED
        activity.runOnUiThread {
            val initialBrightness = controller.getBrightness(activity)
            val initialWarmth = if (hasWarmth) controller.getWarmth(activity) else null
            // The generic controller's getter resolves system-controlled brightness to a number.
            val initialWindowBrightness = if (controller is GenericController) {
                activity.window.attributes.screenBrightness
            } else null
            var brightnessChanged = false
            var warmthChanged = false

            val divider = View(activity)
            val titleText = TextView(activity)
            val dimText = TextView(activity)
            val dimSeekBar = SeekBar(activity)
            val hasTitle: Boolean = if (title.isNotEmpty()) {
                titleText.text = title
                titleText.gravity = Gravity.CENTER_HORIZONTAL
                titleText.textSize = 20f
                true
            } else false

            dimText.text = dim
            dimText.gravity = Gravity.CENTER_HORIZONTAL
            dimText.textSize = 18f
            dimSeekBar.max = controller.getMaxBrightness()
            dimSeekBar.progress = initialBrightness
            dimSeekBar.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(p0: SeekBar?) {}
                override fun onStopTrackingTouch(p0: SeekBar?) {}
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        brightnessChanged = true
                        controller.setBrightness(activity, progress)
                    }
                }
            })
            val linearLayout = LinearLayout(activity)
            linearLayout.orientation = LinearLayout.VERTICAL
            if (hasTitle) {
                divider.setBackgroundColor(Color.parseColor("#B3B3B3"))
                val param = RelativeLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 3)
                param.setMargins(0, 0, 0, 10)
                divider.layoutParams = param
                linearLayout.addView(divider)
            }
            linearLayout.addView(dimText)
            linearLayout.addView(dimSeekBar)
            if (initialWarmth != null) {
                val warmthText = TextView(activity)
                val warmthSeekBar = SeekBar(activity)
                warmthText.text = warmth
                warmthText.gravity = Gravity.CENTER_HORIZONTAL
                warmthText.textSize = 18f
                warmthSeekBar.max = controller.getMaxWarmth()
                warmthSeekBar.progress = initialWarmth
                warmthSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onStartTrackingTouch(p0: SeekBar?) {}
                    override fun onStopTrackingTouch(p0: SeekBar?) {}
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        if (fromUser) {
                            warmthChanged = true
                            controller.setWarmth(activity, progress)
                        }
                    }
                })
                linearLayout.addView(warmthText)
                linearLayout.addView(warmthSeekBar)
            }

            val builder = AlertDialog.Builder(activity)
            builder.setCustomTitle(titleText)
                .setCancelable(false)
                .setPositiveButton(okButton) {
                        _, _ -> state = LIGHT_DIALOG_OK
                }
                .setNegativeButton(cancelButton) {
                    _, _ ->
                    try {
                        if (brightnessChanged) {
                            if (initialWindowBrightness != null) {
                                val params = activity.window.attributes
                                params.screenBrightness = initialWindowBrightness
                                activity.window.attributes = params
                            } else {
                                controller.setBrightness(activity, initialBrightness)
                            }
                        }
                        if (warmthChanged && initialWarmth != null) {
                            controller.setWarmth(activity, initialWarmth)
                        }
                    } catch (e: Exception) {
                        Log.e("LightDialog", "Failed to restore frontlight on cancel", e)
                    } finally {
                        state = LIGHT_DIALOG_CANCEL
                    }
                }

            val dialog: AlertDialog = builder.create()
            dialog.setView(linearLayout)
            dialog.show()
        }
    }
}
