package ai.zianrust.visibleclock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val prefs by lazy { Prefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val start = findViewById<Button>(R.id.btn_start)
        val stop = findViewById<Button>(R.id.btn_stop)
        val moveSwitch = findViewById<Switch>(R.id.switch_move)
        val sizeDown = findViewById<Button>(R.id.btn_size_down)
        val sizeUp = findViewById<Button>(R.id.btn_size_up)

        val moveMode = prefs.getBoolean(OverlayService.KEY_MOVE_MODE, false)
        moveSwitch.isChecked = moveMode
        OverlayController.setMoveModeEnabled(moveMode)

        val sizeText = findViewById<TextView>(R.id.tv_size)
        updateSizeText(sizeText)

        start.setOnClickListener { onStartClicked() }
        stop.setOnClickListener {
            stopService(Intent(this, OverlayService::class.java))
            Toast.makeText(this, "Overlay stopped", Toast.LENGTH_SHORT).show()
        }
        moveSwitch.setOnCheckedChangeListener { _, checked ->
            OverlayController.setMoveModeEnabled(checked)
        }
        sizeDown.setOnClickListener { changeSize(-DEFAULT_SIZE_STEP_DP) }
        sizeUp.setOnClickListener { changeSize(DEFAULT_SIZE_STEP_DP) }
    }

    private fun onStartClicked() {
        if (!Settings.canDrawOverlays(this)) {
            // The overlay permission (SYSTEM_ALERT_WINDOW) is a normal permission,
            // so request the dedicated system settings flow.
            startActivity(Intent("android.settings.APPLICATION_OVERLAY_PERMISSION"))
            Toast.makeText(this, "Grant overlay permission in Settings", Toast.LENGTH_SHORT).show()
        } else {
            startService(Intent(this, OverlayService::class.java))
        }
    }

    private fun changeSize(delta: Int) {
        val width = (prefs.getInt(OverlayService.KEY_SIZE_WIDTH, OverlayService.DEFAULT_WIDTH_DP) + delta)
            .coerceAtLeast(MIN_SIZE_DP)
        val height = (prefs.getInt(OverlayService.KEY_SIZE_HEIGHT, OverlayService.DEFAULT_HEIGHT_DP) + delta)
            .coerceAtLeast(MIN_SIZE_DP)
        prefs.setInt(OverlayService.KEY_SIZE_WIDTH, width)
        prefs.setInt(OverlayService.KEY_SIZE_HEIGHT, height)
        OverlayController.service?.setSize(width, height)
        updateSizeText(findViewById(R.id.tv_size))
    }

    private fun updateSizeText(view: TextView) {
        view.text = "${prefs.getInt(OverlayService.KEY_SIZE_WIDTH, OverlayService.DEFAULT_WIDTH_DP)} x " +
            "${prefs.getInt(OverlayService.KEY_SIZE_HEIGHT, OverlayService.DEFAULT_HEIGHT_DP)}"
    }

    companion object {
        const val DEFAULT_SIZE_STEP_DP = 40
        const val MIN_SIZE_DP = 120
    }
}
