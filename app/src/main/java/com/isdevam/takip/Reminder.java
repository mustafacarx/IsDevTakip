package com.isdevam.takip;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/** Günlük hatırlatma bildirimi ve bildirimden hızlı işaretleme. */
public final class Reminder {

    static final String PREFS = "isdevam";
    static final String KEY_DATA = "veri";
    static final String KEY_ON = "hatir_on";
    static final String KEY_H = "hatir_saat";
    static final String KEY_M = "hatir_dakika";
    static final String KEY_SKIP = "hatir_atla";

    static final String CHANNEL = "gunluk_hatirlatma";
    static final String ACT_FIRE = "com.isdevam.takip.HATIRLAT";
    static final String ACT_GITTIM = "com.isdevam.takip.GITTIM";
    static final String ACT_GITMEDIM = "com.isdevam.takip.GITMEDIM";
    static final int NOTIF_ID = 1;

    private Reminder() {
    }

    static void createChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Günlük hatırlatma", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("İşe gidip gitmediğini işaretlemeyi hatırlatır");
        nm.createNotificationChannel(ch);
    }

    static boolean canNotify(Context c) {
        if (Build.VERSION.SDK_INT >= 33
                && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        return nm == null || nm.areNotificationsEnabled();
    }

    private static PendingIntent firePi(Context c) {
        Intent i = new Intent(c, ReminderReceiver.class).setAction(ACT_FIRE);
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void schedule(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = firePi(c);
        if (!p.getBoolean(KEY_ON, false)) {
            am.cancel(pi);
            return;
        }
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, p.getInt(KEY_H, 18));
        cal.set(Calendar.MINUTE, p.getInt(KEY_M, 30));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        am.setWindow(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), 10 * 60 * 1000L, pi);
    }

    static String todayKey() {
        Calendar c = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    static boolean shouldNotify(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!p.getBoolean(KEY_ON, false)) return false;
        String k = todayKey();
        try {
            JSONObject o = new JSONObject(p.getString(KEY_DATA, "{}"));
            JSONObject d = o.optJSONObject("days");
            if (d != null && d.has(k)) return false;
        } catch (Exception ignored) {
        }
        try {
            JSONArray a = new JSONArray(p.getString(KEY_SKIP, "[]"));
            for (int i = 0; i < a.length(); i++) {
                if (k.equals(a.optString(i))) return false;
            }
        } catch (Exception ignored) {
        }
        return true;
    }

    static void show(Context c) {
        if (!canNotify(c)) return;
        Intent open = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pOpen = PendingIntent.getActivity(c, 2, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent pG = PendingIntent.getBroadcast(c, 3,
                new Intent(c, ReminderReceiver.class).setAction(ACT_GITTIM),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent pY = PendingIntent.getBroadcast(c, 4,
                new Intent(c, ReminderReceiver.class).setAction(ACT_GITMEDIM),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Icon icon = Icon.createWithResource(c, R.drawable.ic_bildirim);
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_bildirim)
                .setContentTitle("İşDevTakip")
                .setContentText("Bugünü işaretlemeyi unutma: işe gittin mi?")
                .setContentIntent(pOpen)
                .setAutoCancel(true)
                .addAction(new Notification.Action.Builder(icon, "Gittim", pG).build())
                .addAction(new Notification.Action.Builder(icon, "Gitmedim", pY).build())
                .build();
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(NOTIF_ID, n);
    }

    static void markToday(Context c, String status) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        try {
            JSONObject o = new JSONObject(p.getString(KEY_DATA, "{}"));
            JSONObject d = o.optJSONObject("days");
            if (d == null) {
                d = new JSONObject();
                o.put("days", d);
            }
            if (!o.has("v")) o.put("v", 2);
            d.put(todayKey(), status);
            p.edit().putString(KEY_DATA, o.toString()).commit();
        } catch (Exception ignored) {
        }
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(NOTIF_ID);
    }
}
