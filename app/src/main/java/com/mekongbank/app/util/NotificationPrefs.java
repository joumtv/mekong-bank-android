package com.mekongbank.app.util;

import android.content.Context;

public final class NotificationPrefs {
    private NotificationPrefs() {}

    public static long getLastViewed(Context context) {
        if (context == null) return 0;
        return context.getSharedPreferences("notif_prefs", Context.MODE_PRIVATE).getLong("last_viewed", 0);
    }

    public static void setLastViewed(Context context, long time) {
        if (context == null) return;
        context.getSharedPreferences("notif_prefs", Context.MODE_PRIVATE).edit().putLong("last_viewed", time).apply();
    }
}
