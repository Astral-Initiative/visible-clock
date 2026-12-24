package ai.zianrust.visibleclock

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ContentResolver
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.Settings
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private val prefs by lazy { Prefs(this) }

    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private var themeMode = THEME_AUTO
    private var overlayTextColor = Color.BLACK
    private var customTextColor = Prefs.DEFAULT_CUSTOM_TEXT_COLOR
    private var autoTextColor = false
    private var pendingBackupRaw: String? = null

    private val moveModeUiListener: (Boolean, Boolean) -> Unit = { enabled, _ ->
        runOnUiThread { renderActionPair(R.id.move_off, R.id.move_on, enabled) }
    }

    private val runningUiListener: (Boolean) -> Unit = { running ->
        runOnUiThread { updateRunningState(running) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        themeMode = prefs.getString(Prefs.KEY_THEME, THEME_AUTO)
        setTheme(themeResId(themeMode))
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        VisibleClockLog.d("MainActivity onCreate")
        savedInstanceState?.getInt(KEY_SCROLL_Y, 0)?.let { scrollY ->
            if (scrollY > 0) {
                findViewById<ScrollView>(R.id.settings_scroll).post {
                    findViewById<ScrollView>(R.id.settings_scroll).scrollTo(0, scrollY)
                }
            }
        }

        val start = findViewById<Button>(R.id.btn_start)
        val stop = findViewById<Button>(R.id.btn_stop)
        startButton = start
        stopButton = stop
        val sizeSeek = findViewById<SeekBar>(R.id.size_seek)

        val moveMode = prefs.getBoolean(OverlayService.KEY_MOVE_MODE, false)
        OverlayController.setMoveModeEnabled(moveMode)
        OverlayController.addMoveModeListener(moveModeUiListener)
        bindActionPair(R.id.move_off, R.id.move_on, moveMode) { enabled ->
            prefs.setBoolean(OverlayService.KEY_MOVE_MODE, enabled)
            OverlayController.setMoveModeEnabled(enabled)
        }

        overlayTextColor = prefs.getOverlayTextColor()
        customTextColor = prefs.getCustomTextColor()
        autoTextColor = prefs.isOverlayTextColorAuto()
        bindColorOptions()
        bindClockFormatOptions()
        bindLineOrderOptions()
        bindLineVisibilityOptions()
        bindSecondLineOptions()
        bindActionPair(
            R.id.meridiem_off,
            R.id.meridiem_on,
            prefs.getBoolean(Prefs.KEY_SHOW_MERIDIEM, true),
        ) { enabled ->
            prefs.setBoolean(Prefs.KEY_SHOW_MERIDIEM, enabled)
            OverlayController.service?.setShowMeridiem(enabled)
        }

        bindActionPair(
            R.id.restore_off,
            R.id.restore_on,
            prefs.getBoolean(Prefs.KEY_AUTO_RESTORE, true),
        ) { enabled ->
            prefs.setBoolean(Prefs.KEY_AUTO_RESTORE, enabled)
            OverlayController.service?.setAutoRestore(enabled)
        }

        bindActionPair(
            R.id.autoboot_off,
            R.id.autoboot_on,
            prefs.getBoolean(Prefs.KEY_AUTOBOOT, true),
        ) { enabled ->
            prefs.setBoolean(Prefs.KEY_AUTOBOOT, enabled)
            VisibleClockLog.d("Auto-boot after reboot set to $enabled")
        }

        bindActionPair(
            R.id.snap_off,
            R.id.snap_on,
            prefs.getBoolean(Prefs.KEY_EDGE_SNAP, true),
        ) { enabled ->
            prefs.setBoolean(Prefs.KEY_EDGE_SNAP, enabled)
            OverlayController.service?.setEdgeSnap(enabled)
        }

        bindAlignment()

        bindClockSizeControl(sizeSeek)
        bindLineSizeControls()

        start.setOnClickListener { onStartClicked() }
        stop.setOnClickListener {
            VisibleClockLog.d("Stop clicked")
            // An explicit stop must survive reboots: do not restore the overlay.
            prefs.setBooleanNow(Prefs.KEY_WAS_RUNNING, false)
            try {
                stopService(Intent(this, OverlayService::class.java))
                Toast.makeText(this, R.string.overlay_stopped, Toast.LENGTH_SHORT).show()
            } catch (t: Throwable) {
                VisibleClockLog.e("Failed to stop overlay", t)
                Toast.makeText(this, getString(R.string.failed_to_stop_overlay, t.message), Toast.LENGTH_LONG).show()
            }
        }

        bindCollapsibleSection(
            R.id.header_overlay,
            R.id.content_overlay,
            R.id.chevron_overlay,
            Prefs.KEY_OVERLAY_EXPANDED,
            expandedByDefault = true,
        )
        bindCollapsibleSection(
            R.id.header_appearance,
            R.id.content_appearance,
            R.id.chevron_appearance,
            Prefs.KEY_APPEARANCE_EXPANDED,
            expandedByDefault = true,
        )
        bindCollapsibleSection(
            R.id.header_lines,
            R.id.content_lines,
            R.id.chevron_lines,
            Prefs.KEY_LINES_EXPANDED,
            expandedByDefault = false,
        )
        bindCollapsibleSection(
            R.id.header_clock,
            R.id.content_clock,
            R.id.chevron_clock,
            Prefs.KEY_CLOCK_GROUP_EXPANDED,
            expandedByDefault = true,
        )
        bindCollapsibleSection(
            R.id.header_app_settings,
            R.id.content_app_settings,
            R.id.chevron_app_settings,
            Prefs.KEY_APP_SETTINGS_EXPANDED,
            expandedByDefault = true,
        )
        findViewById<View>(R.id.open_info).setOnClickListener {
            startActivity(Intent(this, InfoActivity::class.java))
        }
        bindThemeOptions()
        findViewById<TextView>(R.id.backup_settings).setOnClickListener { requestBackup() }
        findViewById<TextView>(R.id.restore_settings).setOnClickListener { requestRestore() }
        findViewById<TextView>(R.id.reset_settings).setOnClickListener { confirmReset() }
        OverlayController.addRunningListener(runningUiListener)
        savedInstanceState?.getString(KEY_PENDING_BACKUP)?.let(::showRestoreDialog)
    }

    private fun bindActionPair(offId: Int, onId: Int, initial: Boolean, onChange: (Boolean) -> Unit) {
        findViewById<TextView>(offId).setOnClickListener {
            onChange(false)
            renderActionPair(offId, onId, enabled = false)
        }
        findViewById<TextView>(onId).setOnClickListener {
            onChange(true)
            renderActionPair(offId, onId, enabled = true)
        }
        renderActionPair(offId, onId, initial)
    }

    private fun renderActionPair(offId: Int, onId: Int, enabled: Boolean) {
        styleAction(findViewById(offId), selected = !enabled)
        styleAction(findViewById(onId), selected = enabled)
    }

    private fun styleAction(view: TextView, selected: Boolean) = view.styleActionPill(selected)

    private fun bindColorOptions() {
        val accent = themeColor(android.R.attr.colorAccent)
        val secondaryText = themeColor(android.R.attr.textColorSecondary)
        val density = resources.displayMetrics.density

        fun preview(surface: View, label: TextView?, fill: Int, hint: ImageView? = null) {
            surface.background = GradientDrawable().apply {
                cornerRadius = 20 * density
                setColor(fill)
                setStroke((2 * density).toInt(), accent)
            }
            val text = if (Color.luminance(fill) > 0.5f) Color.BLACK else Color.WHITE
            label?.setTextColor(text)
            hint?.imageTintList = ColorStateList.valueOf(text)
        }

        val auto = findViewById<TextView>(R.id.color_auto)
        val blackWhite = findViewById<View>(R.id.color_bw)
        val blackWhiteLabel = findViewById<TextView>(R.id.color_bw_label)
        val blackWhiteHint = findViewById<ImageView>(R.id.color_bw_hint)
        val custom = findViewById<TextView>(R.id.color_custom)

        auto.setBackgroundResource(R.drawable.bg_theme_option)
        auto.setTextColor(secondaryText)
        blackWhite.setBackgroundResource(R.drawable.bg_theme_option)
        blackWhiteLabel.setTextColor(secondaryText)
        blackWhiteHint.imageTintList = ColorStateList.valueOf(secondaryText)
        custom.setBackgroundResource(R.drawable.bg_theme_option)
        custom.setTextColor(secondaryText)

        val separate = prefs.areLineColorsSeparate()
        findViewById<View>(R.id.color_modes_row).visibility = if (separate) View.GONE else View.VISIBLE
        findViewById<View>(R.id.line_color_options).visibility = if (separate) View.VISIBLE else View.GONE
        renderActionPair(R.id.line_colors_off, R.id.line_colors_on, separate)
        findViewById<TextView>(R.id.line_colors_off).setOnClickListener { setLineColorsSeparate(false) }
        findViewById<TextView>(R.id.line_colors_on).setOnClickListener { setLineColorsSeparate(true) }

        val isBlackWhite = !autoTextColor &&
            (overlayTextColor == Color.BLACK || overlayTextColor == Color.WHITE)
        blackWhiteLabel.text = if (isBlackWhite) {
            getString(if (overlayTextColor == Color.WHITE) R.string.color_white else R.string.color_black)
        } else {
            getString(R.string.color_black_white)
        }
        when {
            autoTextColor -> {
                auto.background = GradientDrawable().apply {
                    cornerRadius = 20 * density
                    setColor(accent)
                }
                auto.setTextColor(themeColor(android.R.attr.textColorPrimaryInverse))
            }
            isBlackWhite -> preview(blackWhite, blackWhiteLabel, overlayTextColor, blackWhiteHint)
            else -> preview(custom, custom, overlayTextColor)
        }

        auto.setOnClickListener { applyOverlayTextColor(auto = true, color = overlayTextColor) }
        blackWhite.setOnClickListener {
            // One pill for both: tapping swaps between black and white.
            val next = if (!autoTextColor && overlayTextColor == Color.WHITE) Color.BLACK else Color.WHITE
            applyOverlayTextColor(auto = false, color = next)
        }
        custom.setOnClickListener { showCustomColorDialog(ColorTarget.ALL) }

        findViewById<TextView>(R.id.tv_text_color_summary).text = if (separate) {
            bindLineColorPill(R.id.line_color_time, ColorTarget.TIME)
            bindLineColorPill(R.id.line_color_weekday, ColorTarget.WEEKDAY)
            bindLineColorPill(R.id.line_color_date, ColorTarget.DATE)
            getString(R.string.separate_colors_summary)
        } else if (autoTextColor) {
            getString(R.string.color_auto)
        } else {
            getString(R.string.hex_color_format).format(overlayTextColor and 0xFFFFFF)
        }
    }

    private fun bindLineColorPill(id: Int, target: ColorTarget) {
        val pill = findViewById<TextView>(id)
        val color = prefs.getInt(lineColorKey(target), customTextColor)
        pill.background = GradientDrawable().apply {
            cornerRadius = 20 * resources.displayMetrics.density
            setColor(color)
            setStroke((2 * resources.displayMetrics.density).toInt(), themeColor(android.R.attr.colorAccent))
        }
        pill.setTextColor(if (Color.luminance(color) > 0.5f) Color.BLACK else Color.WHITE)
        pill.setOnClickListener { showCustomColorDialog(target) }
    }

    private fun setLineColorsSeparate(separate: Boolean) {
        prefs.setLineColorsSeparate(separate)
        if (separate) {
            // Seed each line from what is on screen now, but keep earlier choices.
            val seed = if (autoTextColor) {
                if (isNightMode()) Color.WHITE else Color.BLACK
            } else {
                overlayTextColor
            }
            listOf(
                Prefs.KEY_TEXT_COLOR_TIME,
                Prefs.KEY_TEXT_COLOR_WEEKDAY,
                Prefs.KEY_TEXT_COLOR_DATE,
            ).forEach { key ->
                if (!prefs.contains(key)) prefs.setInt(key, seed)
            }
        }
        OverlayController.service?.refreshLineColors()
        bindColorOptions()
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun bindClockFormatOptions() {
        val options = mapOf(
            R.id.clock_format_auto to OverlayService.CLOCK_FORMAT_AUTO,
            R.id.clock_format_12 to OverlayService.CLOCK_FORMAT_12H,
            R.id.clock_format_24 to OverlayService.CLOCK_FORMAT_24H,
        )

        fun render(selected: String) {
            options.forEach { (id, mode) -> styleAction(findViewById(id), selected == mode) }
        }

        options.forEach { (id, mode) ->
            findViewById<TextView>(id).setOnClickListener {
                prefs.setString(OverlayService.KEY_CLOCK_FORMAT, mode)
                render(mode)
                OverlayController.service?.refitClock()
            }
        }
        render(prefs.getString(OverlayService.KEY_CLOCK_FORMAT, OverlayService.CLOCK_FORMAT_AUTO))
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle(R.string.reset_confirm_title)
            .setMessage(R.string.reset_confirm_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.reset_confirm) { _, _ -> resetSettings() }
            .show()
    }

    private fun resetSettings() {
        val wasRunning = OverlayController.service != null
        prefs.reset()
        // Resetting settings must not silently drop a running overlay.
        if (wasRunning) prefs.setBoolean(Prefs.KEY_WAS_RUNNING, true)
        VisibleClockLog.configure(
            prefs.getBoolean(Prefs.KEY_LOGGING, BuildConfig.DEV_LOGGING_DEFAULT),
        )
        OverlayController.service?.reloadSettings()
        Toast.makeText(this, R.string.reset_done, Toast.LENGTH_SHORT).show()
        recreate()
    }

    private fun requestBackup() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, getString(R.string.backup_file_name))
        }
        startActivityForResult(intent, REQUEST_BACKUP)
    }

    private fun requestRestore() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, REQUEST_RESTORE)
    }

    @Deprecated("Plain Activity has no Activity Result API without AndroidX.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = pickedDocumentUri(data) ?: return
        when (requestCode) {
            REQUEST_BACKUP -> try {
                contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(prefs.exportJson().toByteArray())
                }
                Toast.makeText(this, R.string.backup_saved, Toast.LENGTH_SHORT).show()
            } catch (t: Throwable) {
                VisibleClockLog.e("Backup failed", t)
                Toast.makeText(this, getString(R.string.backup_failed, t.message), Toast.LENGTH_LONG).show()
            }

            REQUEST_RESTORE -> try {
                val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Empty file")
                showRestoreDialog(raw)
            } catch (t: Throwable) {
                VisibleClockLog.e("Restore failed", t)
                Toast.makeText(this, getString(R.string.restore_failed, t.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Lets the user choose which backed-up settings to apply before changing anything. */
    private fun showRestoreDialog(raw: String) {
        val entries = try {
            BackupCodec.parse(raw)
        } catch (t: Throwable) {
            VisibleClockLog.e("Restore failed", t)
            Toast.makeText(this, getString(R.string.restore_failed, t.message), Toast.LENGTH_LONG).show()
            pendingBackupRaw = null
            return
        }
        if (entries.isEmpty()) {
            Toast.makeText(this, R.string.restore_empty, Toast.LENGTH_LONG).show()
            pendingBackupRaw = null
            return
        }
        pendingBackupRaw = raw

        val content = layoutInflater.inflate(R.layout.dialog_restore, null)
        val options = content.findViewById<LinearLayout>(R.id.restore_options)
        val resetMissing = CheckBox(this).apply {
            text = getString(R.string.restore_reset_missing)
            isChecked = true
        }
        options.addView(resetMissing)

        val checkBoxes = mutableListOf<CheckBox>()
        var currentGroup: BackupCodec.Group? = null
        entries.forEach { entry ->
            if (entry.group != currentGroup) {
                currentGroup = entry.group
                val padding = dp(14)
                options.addView(TextView(this).apply {
                    text = getString(entry.group.titleRes)
                    textSize = 13f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(themeColor(android.R.attr.colorAccent))
                    setPadding(0, padding, 0, dp(4))
                })
            }
            options.addView(CheckBox(this).apply {
                text = entry.labelRes?.let(::getString) ?: entry.fallbackLabel
                isChecked = true
                tag = entry.key
                checkBoxes += this
            })
        }

        fun allSelected(): Boolean = checkBoxes.all { it.isChecked }

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.restore_select_title)
            .setMessage(R.string.restore_select_message)
            .setView(content)
            .setNegativeButton(R.string.cancel) { _, _ -> pendingBackupRaw = null }
            .setNeutralButton(R.string.restore_select_none, null)
            .setPositiveButton(R.string.restore_selected, null)
            .setOnCancelListener { pendingBackupRaw = null }
            .create()
        dialog.setOnShowListener {
            fun updateToggle() {
                val selectAll = !allSelected()
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setText(
                    if (selectAll) R.string.restore_select_all else R.string.restore_select_none,
                )
            }
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                val selectAll = !allSelected()
                checkBoxes.forEach { it.isChecked = selectAll }
                updateToggle()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val selected = checkBoxes.filter { it.isChecked }.map { it.tag as String }.toSet()
                pendingBackupRaw = null
                dialog.dismiss()
                applyRestore(entries, selected, resetMissing.isChecked)
            }
            updateToggle()
        }
        dialog.show()
    }

    private fun applyRestore(
        entries: List<BackupCodec.Entry>,
        selectedKeys: Set<String>,
        resetMissing: Boolean,
    ) {
        pendingBackupRaw = null
        val restored = prefs.applyBackup(entries, selectedKeys, resetMissing)
        VisibleClockLog.configure(
            prefs.getBoolean(Prefs.KEY_LOGGING, BuildConfig.DEV_LOGGING_DEFAULT),
        )
        // A running overlay must still survive a reboot after restoring a backup.
        if (OverlayController.service != null) prefs.setBoolean(Prefs.KEY_WAS_RUNNING, true)
        OverlayController.service?.reloadSettings()
        Toast.makeText(
            this,
            resources.getQuantityString(R.plurals.restore_done, restored, restored),
            Toast.LENGTH_SHORT,
        ).show()
        recreate()
    }

    /**
     * Only accepts a content URI served by a document provider: any app can
     * answer the picker intent, so the result is not trusted blindly.
     */
    private fun pickedDocumentUri(data: Intent?): Uri? {
        val uri = data?.data ?: return null
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return null
        if (!DocumentsContract.isDocumentUri(this, uri)) return null
        return uri
    }

    private fun bindAlignment() {
        val pill = findViewById<TextView>(R.id.align_pill)
        val summary = findViewById<TextView>(R.id.tv_align_summary)
        var mode = prefs.getString(Prefs.KEY_CLOCK_ALIGN, OverlayService.ALIGN_AUTO)

        fun label(value: String): Int = when (value) {
            OverlayService.ALIGN_LEFT -> R.string.alignment_left
            OverlayService.ALIGN_CENTER -> R.string.alignment_center
            OverlayService.ALIGN_RIGHT -> R.string.alignment_right
            else -> R.string.alignment_auto
        }

        fun description(value: String): Int = when (value) {
            OverlayService.ALIGN_LEFT -> R.string.alignment_summary_left
            OverlayService.ALIGN_CENTER -> R.string.alignment_summary_center
            OverlayService.ALIGN_RIGHT -> R.string.alignment_summary_right
            else -> R.string.alignment_summary_auto
        }

        fun next(value: String): String = when (value) {
            OverlayService.ALIGN_AUTO -> OverlayService.ALIGN_LEFT
            OverlayService.ALIGN_LEFT -> OverlayService.ALIGN_CENTER
            OverlayService.ALIGN_CENTER -> OverlayService.ALIGN_RIGHT
            else -> OverlayService.ALIGN_AUTO
        }

        fun render(value: String) {
            pill.text = getString(label(value))
            summary.text = getString(description(value))
        }

        render(mode)
        pill.setOnClickListener {
            mode = next(mode)
            prefs.setString(Prefs.KEY_CLOCK_ALIGN, mode)
            OverlayController.service?.setAlignment(mode)
            render(mode)
        }
    }

    private fun applyOverlayTextColor(auto: Boolean, color: Int) {
        autoTextColor = auto
        overlayTextColor = color
        prefs.setOverlayTextColorAuto(auto)
        prefs.setOverlayTextColor(color)
        OverlayController.service?.setTextColor(auto, color)
        bindColorOptions()
    }

    private enum class ColorTarget { ALL, TIME, WEEKDAY, DATE }

    private fun lineColorKey(target: ColorTarget): String = when (target) {
        ColorTarget.ALL -> Prefs.KEY_TEXT_COLOR_CUSTOM
        ColorTarget.TIME -> Prefs.KEY_TEXT_COLOR_TIME
        ColorTarget.WEEKDAY -> Prefs.KEY_TEXT_COLOR_WEEKDAY
        ColorTarget.DATE -> Prefs.KEY_TEXT_COLOR_DATE
    }

    private fun showCustomColorDialog(target: ColorTarget) {
        val content = layoutInflater.inflate(R.layout.dialog_color_picker, null)
        val picker = content.findViewById<ColorPickerView>(R.id.color_picker)
        val preview = content.findViewById<View>(R.id.color_preview)
        val hexLabel = content.findViewById<TextView>(R.id.color_hex)
        val recentRow = content.findViewById<LinearLayout>(R.id.recent_colors)

        fun render(color: Int) {
            preview.background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(color)
            }
            hexLabel.text = getString(R.string.hex_color_format).format(color and 0xFFFFFF)
        }

        val initial = if (target == ColorTarget.ALL) {
            customTextColor
        } else {
            prefs.getInt(lineColorKey(target), customTextColor)
        }
        picker.color = initial
        picker.onColorChanged = ::render
        render(initial)

        val recent = prefs.getRecentTextColors()
        recentRow.visibility = if (recent.isEmpty()) View.GONE else View.VISIBLE
        recent.forEach { recentColor ->
            recentRow.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(30), dp(20)).apply { marginEnd = dp(8) }
                background = GradientDrawable().apply {
                    cornerRadius = dp(6).toFloat()
                    setColor(recentColor)
                    setStroke(dp(1), 0x33FFFFFF)
                }
                contentDescription = getString(R.string.recent_color_format, recentColor and 0xFFFFFF)
                setOnClickListener {
                    picker.color = recentColor
                    render(recentColor)
                }
            })
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.custom_text_color)
            .setMessage(R.string.custom_text_color_message)
            .setView(content)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.apply) { _, _ ->
                val color = picker.color
                prefs.addRecentTextColor(color)
                if (target == ColorTarget.ALL) {
                    customTextColor = color
                    prefs.setCustomTextColor(color)
                    applyOverlayTextColor(auto = false, color = color)
                } else {
                    prefs.setInt(lineColorKey(target), color)
                    OverlayController.service?.refreshLineColors()
                    bindColorOptions()
                }
            }
            .show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun bindCollapsibleSection(
        headerId: Int,
        contentId: Int,
        chevronId: Int,
        prefKey: String,
        expandedByDefault: Boolean,
    ) {
        val header = findViewById<View>(headerId)
        val content = findViewById<View>(contentId)
        val chevron = findViewById<ImageView>(chevronId)
        val sceneRoot = findViewById<android.view.ViewGroup>(R.id.settings_content)
        var expanded = prefs.getBoolean(prefKey, expandedByDefault)

        fun apply(animate: Boolean) {
            if (animate) {
                TransitionManager.beginDelayedTransition(sceneRoot, AutoTransition())
            }
            content.visibility = if (expanded) View.VISIBLE else View.GONE
            val rotation = if (expanded) 180f else 0f
            if (animate) {
                chevron.animate().rotation(rotation).setDuration(200).start()
            } else {
                chevron.rotation = rotation
            }
        }

        apply(animate = false)
        header.setOnClickListener {
            expanded = !expanded
            prefs.setBoolean(prefKey, expanded)
            apply(animate = true)
        }
    }

    private fun bindThemeOptions() {
        val accent = themeColor(android.R.attr.colorAccent)
        val density = resources.displayMetrics.density

        fun applyPreview(surface: View, label: TextView, mode: String) {
            // Preview the colors the option actually applies.
            val (fill, text) = themePreview(mode)
            surface.background = GradientDrawable().apply {
                cornerRadius = 20 * density
                setColor(fill)
                setStroke((2 * density).toInt(), accent)
            }
            label.setTextColor(text)
        }

        val amoledGroup = findViewById<View>(R.id.theme_amoled)
        val amoledLabel = findViewById<TextView>(R.id.theme_amoled_label)
        // The AMOLED option cycles between fixed black and following the system.
        amoledGroup.setOnClickListener {
            val next = if (themeMode == THEME_AMOLED) THEME_AMOLED_AUTO else THEME_AMOLED
            if (themeMode == next) return@setOnClickListener
            prefs.setString(Prefs.KEY_THEME, next)
            recreate()
        }
        val amoledAuto = themeMode == THEME_AMOLED_AUTO
        amoledGroup.contentDescription = if (amoledAuto) {
            getString(R.string.theme_amoled_auto_description)
        } else {
            getString(R.string.theme_amoled_description)
        }
        if (themeMode == THEME_AMOLED || amoledAuto) {
            applyPreview(amoledGroup, amoledLabel, if (amoledAuto) THEME_AMOLED_AUTO else THEME_AMOLED)
            findViewById<ImageView>(R.id.theme_amoled_hint)
                .imageTintList = ColorStateList.valueOf(amoledLabel.currentTextColor)
        }

        mapOf(
            R.id.theme_auto to THEME_AUTO,
            R.id.theme_dark to THEME_DARK,
            R.id.theme_light to THEME_LIGHT,
        ).forEach { (viewId, mode) ->
            val option = findViewById<TextView>(viewId)
            option.setOnClickListener {
                if (themeMode == mode) return@setOnClickListener
                prefs.setString(Prefs.KEY_THEME, mode)
                recreate()
            }
            if (themeMode == mode) applyPreview(option, option, mode)
        }

        findViewById<TextView>(R.id.tv_theme_summary).text = when (themeMode) {
            THEME_AMOLED -> getString(R.string.theme_summary_amoled)
            THEME_AMOLED_AUTO -> getString(R.string.theme_summary_amoled_auto)
            THEME_DARK -> getString(R.string.theme_summary_dark)
            THEME_LIGHT -> getString(R.string.theme_summary_light)
            else -> getString(R.string.theme_summary_auto)
        }
    }

    /** Background and text color an option would apply, used to preview it. */
    private fun themePreview(mode: String): Pair<Int, Int> = when (mode) {
        THEME_LIGHT -> Color.WHITE to Color.BLACK
        THEME_AMOLED -> Color.BLACK to Color.WHITE
        THEME_AMOLED_AUTO -> if (isSystemDark()) {
            Color.BLACK to Color.WHITE
        } else {
            Color.WHITE to Color.BLACK
        }
        THEME_DARK -> 0xFF211F26.toInt() to Color.WHITE
        else -> if (isSystemDark()) {
            0xFF211F26.toInt() to Color.WHITE
        } else {
            Color.WHITE to Color.BLACK
        }
    }

    private fun themeResId(mode: String): Int = AppTheme.resolve(mode, isSystemDark())

    private fun isSystemDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun themeColor(attrRes: Int): Int = resolveThemeColor(attrRes)

    private fun updateRunningState(running: Boolean) {
        startButton.isActivated = running
        stopButton.isActivated = running
        startButton.text = getString(if (running) R.string.overlay_running else R.string.start_overlay)
    }

    private fun onStartClicked() {
        val canDraw = Settings.canDrawOverlays(this)
        VisibleClockLog.d("Start clicked; canDrawOverlays=$canDraw")
        if (!canDraw) {
            showPermissionDialog()
            return
        }
        // The foreground service runs without this, but the notification that keeps
        // the overlay alive across screen lock is only visible once it is granted.
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            return
        }
        startOverlayService()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS) {
            // Start regardless of the answer: the foreground service works either way.
            startOverlayService()
        }
    }

    private fun startOverlayService() {
        try {
            startService(Intent(this, OverlayService::class.java))
            VisibleClockLog.d("Overlay start requested")
        } catch (t: Throwable) {
            VisibleClockLog.e("Failed to start overlay service", t)
            Toast.makeText(this, getString(R.string.failed_to_start_overlay, t.message), Toast.LENGTH_LONG).show()
        }
    }

    private fun showPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.overlay_permission_needed)
            .setMessage(R.string.overlay_permission_message)
            .setPositiveButton(R.string.open_settings) { _, _ ->
                VisibleClockLog.d("Opening overlay permission settings")
                try {
                OverlayPermission.openSettings(this)
                } catch (t: Throwable) {
                    VisibleClockLog.e("Could not open overlay permission settings", t)
                    Toast.makeText(this, getString(R.string.could_not_open_settings, t.message), Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun bindClockSizeControl(seek: SeekBar) {
        seek.min = 0
        seek.max = ((OverlayService.MAX_SCALE - OverlayService.MIN_SCALE) * 100).roundToInt()
        seek.progress = ((prefs.getClockScale() - OverlayService.MIN_SCALE) * 100)
            .roundToInt()
            .coerceIn(0, seek.max)

        fun render(progress: Int, commit: Boolean) {
            val scale = (OverlayService.MIN_SCALE + progress / 100f)
                .coerceIn(OverlayService.MIN_SCALE, OverlayService.MAX_SCALE)
            findViewById<TextView>(R.id.tv_size).text = getString(
                R.string.clock_size_summary,
                scale,
                (OverlayService.BASE_TIME_TEXT_SP * scale).roundToInt(),
            )
            if (commit) prefs.setFloat(Prefs.KEY_CLOCK_SCALE, scale)
            try {
                // Live preview while dragging; persist and re-clamp once released.
                OverlayController.service?.setClockScale(scale, commit)
            } catch (t: Throwable) {
                VisibleClockLog.e("Failed to resize clock", t)
            }
        }

        render(seek.progress, commit = false)

        seek.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) render(progress, commit = false)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) = Unit

                override fun onStopTrackingTouch(seekBar: SeekBar) =
                    render(seekBar.progress, commit = true)
            },
        )
    }

    private fun bindLineOrderOptions() {
        val ids = listOf(R.id.line_order_top, R.id.line_order_middle, R.id.line_order_bottom)
        var order = prefs.getLineOrder()

        fun render() {
            ids.forEachIndexed { index, id ->
                val pill = findViewById<TextView>(id)
                pill.text = when (order[index]) {
                    LineOrder.TIME -> getString(R.string.line_color_time)
                    LineOrder.WEEKDAY -> getString(R.string.line_color_weekday)
                    else -> getString(R.string.line_color_date)
                }
                pill.setOnClickListener {
                    order = LineOrder.cycle(order, index)
                    prefs.setLineOrder(order)
                    OverlayController.service?.setLineOrder(order)
                    render()
                }
            }
        }

        render()
    }

    private fun bindLineVisibilityOptions() {
        val entries = listOf(
            Triple(R.id.line_visible_time, Prefs.KEY_LINE_VISIBLE_TIME, 0),
            Triple(R.id.line_visible_weekday, Prefs.KEY_LINE_VISIBLE_WEEKDAY, 1),
            Triple(R.id.line_visible_date, Prefs.KEY_LINE_VISIBLE_DATE, 2),
        )

        fun render() {
            val shown = entries.map { prefs.getBoolean(it.second, true) }
            entries.forEachIndexed { index, (id, key, serviceIndex) ->
                val pill = findViewById<TextView>(id)
                styleAction(pill, selected = shown[index])
                pill.setOnClickListener {
                    val visible = prefs.getBoolean(key, true)
                    if (visible && shown.count { it } <= 1) {
                        Toast.makeText(this, R.string.keep_one_line_visible, Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    prefs.setBoolean(key, !visible)
                    OverlayController.service?.setLineVisible(serviceIndex, !visible)
                    render()
                }
            }
        }

        render()
    }

    private fun bindSecondLineOptions() {
        val options = mapOf(
            R.id.second_line_separate to OverlayService.SECOND_LINE_SEPARATE,
            R.id.second_line_day_date to OverlayService.SECOND_LINE_DAY_DATE,
            R.id.second_line_day_date_month to OverlayService.SECOND_LINE_DAY_DATE_MONTH,
        )

        fun render(selected: String) {
            options.forEach { (id, mode) -> styleAction(findViewById(id), selected == mode) }
        }

        options.forEach { (id, mode) ->
            findViewById<TextView>(id).setOnClickListener {
                prefs.setString(Prefs.KEY_SECOND_LINE, mode)
                OverlayController.service?.setSecondLineMode(mode)
                render(mode)
            }
        }
        render(prefs.getString(Prefs.KEY_SECOND_LINE, OverlayService.SECOND_LINE_SEPARATE))
    }

    private fun bindLineSizeControls() {
        val separate = prefs.areLineSizesSeparate()
        renderActionPair(R.id.line_sizes_off, R.id.line_sizes_on, separate)
        findViewById<View>(R.id.line_size_options).visibility = if (separate) View.VISIBLE else View.GONE
        findViewById<TextView>(R.id.line_sizes_off).setOnClickListener { setLineSizesSeparate(false) }
        findViewById<TextView>(R.id.line_sizes_on).setOnClickListener { setLineSizesSeparate(true) }
        if (!separate) return
        bindLineSizeSlider(R.id.line_size_time_seek, R.id.tv_line_size_time, Prefs.KEY_LINE_SIZE_TIME, 0, R.string.line_color_time)
        bindLineSizeSlider(R.id.line_size_weekday_seek, R.id.tv_line_size_weekday, Prefs.KEY_LINE_SIZE_WEEKDAY, 1, R.string.line_color_weekday)
        bindLineSizeSlider(R.id.line_size_date_seek, R.id.tv_line_size_date, Prefs.KEY_LINE_SIZE_DATE, 2, R.string.line_color_date)
    }

    private fun setLineSizesSeparate(separate: Boolean) {
        prefs.setLineSizesSeparate(separate)
        OverlayController.service?.setLineSizesSeparate(separate)
        bindLineSizeControls()
    }

    private fun bindLineSizeSlider(seekId: Int, labelId: Int, key: String, index: Int, nameRes: Int) {
        val seek = findViewById<SeekBar>(seekId)
        seek.min = 0
        seek.max = ((OverlayService.MAX_SCALE - OverlayService.MIN_SCALE) * 100).roundToInt()
        seek.progress = ((prefs.getLineSize(key) - OverlayService.MIN_SCALE) * 100)
            .roundToInt()
            .coerceIn(0, seek.max)

        fun render(progress: Int, commit: Boolean) {
            val scale = (OverlayService.MIN_SCALE + progress / 100f)
                .coerceIn(OverlayService.MIN_SCALE, OverlayService.MAX_SCALE)
            findViewById<TextView>(labelId).text =
                getString(R.string.line_size_format, getString(nameRes), scale)
            if (commit) prefs.setLineSize(key, scale)
            OverlayController.service?.setLineSize(index, scale)
        }

        render(seek.progress, commit = false)
        seek.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser) render(progress, commit = false)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar) = Unit

                override fun onStopTrackingTouch(seekBar: SeekBar) =
                    render(seekBar.progress, commit = true)
            },
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // A theme change recreates the activity; keep the settings scroll position.
        outState.putInt(KEY_SCROLL_Y, findViewById<ScrollView>(R.id.settings_scroll).scrollY)
        pendingBackupRaw?.let { outState.putString(KEY_PENDING_BACKUP, it) }
    }

    override fun onDestroy() {
        OverlayController.removeMoveModeListener(moveModeUiListener)
        OverlayController.removeRunningListener(runningUiListener)
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_NOTIFICATIONS = 1
        private const val REQUEST_BACKUP = 2
        private const val REQUEST_RESTORE = 3
        private const val KEY_SCROLL_Y = "settingsScrollY"
        private const val KEY_PENDING_BACKUP = "pendingBackup"

        private const val THEME_AUTO = AppTheme.AUTO
        private const val THEME_AMOLED = AppTheme.AMOLED
        private const val THEME_AMOLED_AUTO = AppTheme.AMOLED_AUTO
        private const val THEME_DARK = AppTheme.DARK
        private const val THEME_LIGHT = AppTheme.LIGHT
    }
}
