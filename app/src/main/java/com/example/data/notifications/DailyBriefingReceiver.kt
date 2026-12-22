package com.example.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyBriefingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        NotificationHelper.postRealNotification(
            context = context,
            channelId = NotificationHelper.CHANNEL_BRIEFING,
            notificationId = 9001,
            title = "Your BALDTRENDS Daily Briefing is ready",
            body = "Open BALDTRENDS to read today's live worldwide trends, country highlights, and breaking news."
        )
    }
}
