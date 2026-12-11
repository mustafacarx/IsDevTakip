package com.isdevam.takip;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String a = intent.getAction();
        if (a == null) return;
        switch (a) {
            case Reminder.ACT_FIRE:
                if (Reminder.shouldNotify(context)) Reminder.show(context);
                Reminder.schedule(context);
                break;
            case Reminder.ACT_GITTIM:
                Reminder.markToday(context, "g");
                Toast.makeText(context, "Bugün: Gittim olarak işaretlendi", Toast.LENGTH_SHORT).show();
                break;
            case Reminder.ACT_GITMEDIM:
                Reminder.markToday(context, "y");
                Toast.makeText(context, "Bugün: Gitmedim olarak işaretlendi", Toast.LENGTH_SHORT).show();
                break;
            default:
                // Telefon açıldı, uygulama güncellendi ya da saat değişti: alarmı yeniden kur
                Reminder.schedule(context);
        }
    }
}
