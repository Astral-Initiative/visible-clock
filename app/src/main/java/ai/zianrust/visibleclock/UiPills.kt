package ai.zianrust.visibleclock

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.widget.TextView

/** Resolves a theme attribute such as ?android:attr/colorAccent to a color. */
fun Context.resolveThemeColor(attrRes: Int): Int {
    val value = TypedValue()
    theme.resolveAttribute(attrRes, value, true)
    return if (value.resourceId != 0) getColor(value.resourceId) else value.data
}

/** Styles an Off/On pill: the selected one is filled with the accent color. */
fun TextView.styleActionPill(selected: Boolean) {
    if (!selected) {
        setBackgroundResource(R.drawable.bg_theme_option)
        setTextColor(context.resolveThemeColor(android.R.attr.textColorSecondary))
        return
    }
    background = GradientDrawable().apply {
        cornerRadius = 20 * resources.displayMetrics.density
        setColor(context.resolveThemeColor(android.R.attr.colorAccent))
    }
    setTextColor(context.resolveThemeColor(android.R.attr.textColorPrimaryInverse))
}
