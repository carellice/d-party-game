package com.funcouple.app

import android.app.Activity

/** Set by whoever has already asked for the PIN. */
const val PIN_PASSED = "pin_passed"

/** Any other way in, such as the widget, goes through the lobby and its PIN. */
internal fun Activity.sentToLobby(): Boolean {
    if (intent.getBooleanExtra(PIN_PASSED, false)) return false
    startActivity(packageManager.getLaunchIntentForPackage(packageName))
    finish()
    return true
}
