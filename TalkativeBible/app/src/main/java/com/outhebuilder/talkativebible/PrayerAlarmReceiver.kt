package com.outhebuilder.talkativebible

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Notification/alarm receiver reserved for the prayer reminder scheduler.
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // TODO: create a notification channel and display the selected prayer reminder.
    }
}
