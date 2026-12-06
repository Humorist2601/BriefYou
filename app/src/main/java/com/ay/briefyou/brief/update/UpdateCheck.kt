package com.ay.briefyou.brief.update

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ay.briefyou.R

/**
 * Whether the app looks for a new version when it starts (on by default). Tapping the version in
 * Tips & support still checks whenever you ask.
 */
object UpdateCheck {
    private const val PREFS = "update_check"
    private const val KEY = "on_start"

    fun onStart(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, true)

    fun setOnStart(context: Context, value: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, value).apply()
    }
}

/** The switch, under the version in Tips & support. */
@Composable
fun UpdateCheckSetting() {
    val context = LocalContext.current
    var on by remember { mutableStateOf(UpdateCheck.onStart(context)) }
    val toggle = {
        on = !on
        UpdateCheck.setOnStart(context, on)
    }
    com.ay.briefyou.ui.page.settings.SettingItem(
        title = stringResource(R.string.update_check_on_start),
        desc = stringResource(R.string.update_check_on_start_desc),
        onClick = toggle,
    ) {
        com.ay.briefyou.ui.component.base.BYSwitch(activated = on) { toggle() }
    }
}
