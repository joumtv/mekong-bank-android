package com.mekongbank.app.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.mekongbank.app.Config;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * Generates and checks one-time passwords (2FA).
 * DEMO delivery: the code is shown as a notification (simulating an SMS).
 * To use real SMS/email, replace {@link #deliver(Context, String)} only.
 */
public final class OtpManager {
    private OtpManager() {}

    private static final SecureRandom RNG = new SecureRandom();
    private static String code;
    private static long expiresAt;

    public static void generate(Context ctx) {
        code = String.format(Locale.US, "%06d", RNG.nextInt(1_000_000));
        expiresAt = System.currentTimeMillis() + Config.OTP_TTL_MS;
        deliver(ctx, code);
    }

    public static String getCode() {
        return code;
    }

    public static boolean verify(String input) {
        return code != null && System.currentTimeMillis() <= expiresAt && code.equals(input);
    }

    public static void clear() { code = null; }

    private static void deliver(Context ctx, String otp) {
        boolean canNotify = Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        if (canNotify) {
            String ch = "otp";
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel c = new NotificationChannel(ch, "One-time codes", NotificationManager.IMPORTANCE_HIGH);
                ctx.getSystemService(NotificationManager.class).createNotificationChannel(c);
            }
            NotificationCompat.Builder n = new NotificationCompat.Builder(ctx, ch)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("Mekong Bank OTP")
                    .setContentText("Your verification code is " + otp + ". It expires in 60 seconds.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true);
            NotificationManagerCompat.from(ctx).notify(1001, n.build());
        } else {
            Toast.makeText(ctx, "Demo OTP: " + otp, Toast.LENGTH_LONG).show();
        }
    }
}
