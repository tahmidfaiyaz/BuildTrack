package com.example.buildtrack

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * The orange visual language of BuildTrack. Intentionally NOT called from
 * LoginActivity or RegisterActivity: their existing layout / behavior is preserved.
 */
object PremiumUi {
    val orange = Color.rgb(250, 107, 17)
    val ink = Color.rgb(34, 37, 44)
    val muted = Color.rgb(127, 125, 130)
    private val offWhite = Color.rgb(248, 247, 245)

    fun dp(context: Context, amount: Int): Int =
        (context.resources.displayMetrics.density * amount).toInt()

    fun setupChrome(activity: Activity, dashboard: Boolean = false) {
        activity.window.statusBarColor = if (dashboard) Color.rgb(255, 117, 23) else offWhite
        activity.window.navigationBarColor = offWhite
        @Suppress("DEPRECATION")
        activity.window.decorView.systemUiVisibility =
            if (dashboard) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    fun styleButton(button: Button, secondary: Boolean = false) {
        button.isAllCaps = false
        button.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
        button.setTypeface(null, Typeface.BOLD)
        val minHeight = if (button.tag == "premium-secondary") 58 else 48
        button.minHeight = dp(button.context, minHeight)
        button.minimumHeight = dp(button.context, minHeight)
        button.backgroundTintList = null
        button.background = ContextCompat.getDrawable(button.context,
            if (secondary) R.drawable.pr_button_light else R.drawable.pr_button)
        button.setTextColor(if (secondary) orange else Color.WHITE)
        button.elevation = dp(button.context, if (secondary) 0 else 1).toFloat()
    }

    fun styleInput(input: EditText) {
        input.backgroundTintList = null
        input.setBackgroundResource(R.drawable.pr_input)
        input.setPadding(dp(input.context, 16), dp(input.context, 11),
            dp(input.context, 16), dp(input.context, 11))
        input.minHeight = dp(input.context, 52)
        input.setTextColor(ink)
        input.setHintTextColor(muted)
        input.textSize = 15f
    }

    fun styleSpinner(spinner: Spinner) {
        spinner.backgroundTintList = null
        spinner.setBackgroundResource(R.drawable.pr_input)
        spinner.minimumHeight = dp(spinner.context, 50)
        spinner.setPadding(dp(spinner.context, 10), 0, dp(spinner.context, 8), 0)
    }

    fun decorate(activity: AppCompatActivity) {
        setupChrome(activity)
        val root = activity.findViewById<View>(android.R.id.content)
        if (root is ViewGroup) decorateView(root)
    }

    private fun decorateView(view: View) {
        when (view) {
            is Button -> {
                val txt = view.text?.toString().orEmpty().lowercase()
                val secondary = view.tag == "premium-secondary" ||
                    listOf("back", "cancel", "logout", "sign out", "archive", "delete",
                        "history", "purchases", "view ").any { txt.startsWith(it) }
                styleButton(view, secondary)
            }
            is EditText -> styleInput(view)
            is Spinner -> styleSpinner(view)
            is ProgressBar -> {
                if (!view.isIndeterminate && view !is android.widget.RatingBar) {
                    view.progressTintList = ColorStateList.valueOf(orange)
                }
            }
        }
        if (view is ViewGroup) for (i in 0 until view.childCount) decorateView(view.getChildAt(i))
    }
}
