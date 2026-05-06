package com.cdcas.textbook.receiver;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.cdcas.textbook.db.DatabaseHelper;
import com.cdcas.textbook.model.Note;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 设备重启后重新设置提醒
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            rescheduleAlarms(context);
        }
    }

    private void rescheduleAlarms(Context context) {
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        List<Note> notes = dbHelper.getAllNotes();

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

        for (Note note : notes) {
            if (note.getReminderTime() != null && !note.getReminderTime().isEmpty()) {
                try {
                    Date reminderDate = sdf.parse(note.getReminderTime());
                    if (reminderDate != null && reminderDate.after(new Date())) {
                        // 只重新设置未来的提醒
                        setAlarm(context, note.getId(), note.getTitle(), reminderDate.getTime());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void setAlarm(Context context, int noteId, String title, long triggerTime) {
        try {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            Intent intent = new Intent(context, AlarmReceiver.class);
            intent.putExtra("note_title", title);
            intent.putExtra("note_id", noteId);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context, noteId, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            // Android 12+ 需要检查精确闹钟权限
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                            triggerTime, pendingIntent);
                } else {
                    // 降级为非精确闹钟
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                            triggerTime, pendingIntent);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                        triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP,
                        triggerTime, pendingIntent);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
