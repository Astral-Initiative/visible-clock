package ai.zianrust.visibleclock

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast

/**
 * About, license, build versions, permissions and logging - everything that
 * would otherwise clutter the clock settings.
 */
class InfoActivity : Activity() {

    private val prefs by lazy { Prefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(
            AppTheme.resolve(
                prefs.getString(Prefs.KEY_THEME, AppTheme.AUTO),
                AppTheme.isSystemDark(this),
            ),
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_info)

        findViewById<View>(R.id.info_back).setOnClickListener { finish() }

        findViewById<TextView>(R.id.info_version).text = getString(
            R.string.version_format,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
        )
        findViewById<TextView>(R.id.info_package).text = packageName
        findViewById<TextView>(R.id.info_tooling).text = listOf(
            "Gradle ${BuildConfig.BUILD_GRADLE}",
            "Android Gradle Plugin ${BuildConfig.BUILD_AGP}",
            "Kotlin ${BuildConfig.BUILD_KOTLIN}",
            "Build JDK ${BuildConfig.BUILD_JDK}",
            getString(
                R.string.sdk_line_format,
                BuildConfig.BUILD_COMPILE_SDK,
                BuildConfig.BUILD_MIN_SDK,
                BuildConfig.BUILD_TARGET_SDK,
            ),
        ).joinToString("\n")

        findViewById<TextView>(R.id.info_source).setOnClickListener {
            confirmOpenUrl(R.string.source_code, REPO_URL)
        }
        findViewById<TextView>(R.id.info_license).setOnClickListener {
            confirmOpenUrl(R.string.license, LICENSE_URL)
        }

        bindLicenseSection()
        bindLogging()
    }

    private fun bindLicenseSection() {
        val header = findViewById<View>(R.id.header_license)
        val content = findViewById<View>(R.id.content_license)
        val chevron = findViewById<ImageView>(R.id.chevron_license)
        val sceneRoot = findViewById<ViewGroup>(R.id.info_content)
        var expanded = false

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
            apply(animate = true)
        }
    }

    private fun bindLogging() {
        fun render(enabled: Boolean) {
            findViewById<TextView>(R.id.logging_off).styleActionPill(selected = !enabled)
            findViewById<TextView>(R.id.logging_on).styleActionPill(selected = enabled)
        }

        fun set(enabled: Boolean) {
            prefs.setBoolean(Prefs.KEY_LOGGING, enabled)
            VisibleClockLog.configure(enabled)
            Toast.makeText(
                this,
                if (enabled) R.string.logging_enabled else R.string.logging_disabled,
                Toast.LENGTH_SHORT,
            ).show()
            render(enabled)
        }

        findViewById<TextView>(R.id.logging_off).setOnClickListener { set(false) }
        findViewById<TextView>(R.id.logging_on).setOnClickListener { set(true) }
        render(prefs.getBoolean(Prefs.KEY_LOGGING, BuildConfig.DEV_LOGGING_DEFAULT))
    }

    /** Never opens a link straight away: a stray tap should not leave the app. */
    private fun confirmOpenUrl(titleRes: Int, url: String) {
        AlertDialog.Builder(this)
            .setTitle(titleRes)
            .setMessage(url)
            .setNegativeButton(R.string.cancel, null)
            .setNeutralButton(R.string.copy_url) { _, _ ->
                getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText(url, url))
                Toast.makeText(this, R.string.url_copied, Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton(R.string.open_in_browser) { _, _ ->
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    .onFailure {
                        Toast.makeText(this, R.string.no_browser_available, Toast.LENGTH_LONG)
                            .show()
                    }
            }
            .show()
    }

    private companion object {
        const val REPO_URL = "https://github.com/zianrust/visible-clock"
        const val LICENSE_URL = "$REPO_URL/blob/main/LICENSE.txt"
    }
}
