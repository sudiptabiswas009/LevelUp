package backend.notifications;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.util.Log;
import backend.database.AppDatabase;
import backend.entities.*;
import com.example.levelup.R;
import java.time.ZonedDateTime;
import java.util.*;

public final class ReminderScheduler {
    private ReminderScheduler() {}
    private static final String NORMAL="task_normal", GENTLE="task_gentle";

    public static void channels(Context context) {
        NotificationManager manager=context.getSystemService(NotificationManager.class);
        NotificationChannel normal=new NotificationChannel(NORMAL,"Task reminders",NotificationManager.IMPORTANCE_DEFAULT);
        NotificationChannel gentle=new NotificationChannel(GENTLE,"Gentle reminders",NotificationManager.IMPORTANCE_LOW);
        gentle.setSound(null,null);
        manager.createNotificationChannels(Arrays.asList(normal,gentle));
    }

    public static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
                && c.getSystemService(NotificationManager.class).areNotificationsEnabled();
    }

    public static boolean blockedChannel(Context c) {
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        for(String channel:new String[]{NORMAL,GENTLE}) {
            NotificationChannel entry=manager.getNotificationChannel(channel);
            if(entry!=null && entry.getImportance()==NotificationManager.IMPORTANCE_NONE) return true;
        }
        return false;
    }

    public static boolean precise(Context c) {
        return c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    public static void post(Context c,int id,String title,boolean gentle) {
        if(c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) return;
        Intent home=c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if(home==null) return;
        home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        home.putExtra("taskId",id);
        PendingIntent open=PendingIntent.getActivity(c,id,home,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification notice=new Notification.Builder(c,gentle ? GENTLE : NORMAL)
                .setSmallIcon(R.drawable.ic_reminder).setContentTitle(title)
                .setContentText(id==0 ? "Your reminders are ready." : "Open LevelUp to check in.")
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(open).setAutoCancel(true).build();
        c.getSystemService(NotificationManager.class).notify("routine",id,notice);
    }

    // A single alarm wakes up all tasks due together. Re-read the current rows so
    // edits, completion, deletion and opt-out are respected even during a delay.
    public static synchronized void sync(Context context) {
        try { reconcile(context); }
        catch(RuntimeException failure) {
            Log.e("LevelUp","Reminder scheduling failed",failure);
        }
    }

    private static void reconcile(Context c) {
        channels(c);
        AlarmManager alarms=c.getSystemService(AlarmManager.class);
        PendingIntent wake=PendingIntent.getBroadcast(c,0,new Intent(c,ReminderReceiver.class)
                .setAction("com.example.levelup.REMIND"),PendingIntent.FLAG_IMMUTABLE);
        NotificationManager notices=c.getSystemService(NotificationManager.class);
        SharedPreferences queue=c.getSharedPreferences("levelup_reminders",Context.MODE_PRIVATE);
        AppDatabase db=AppDatabase.get(c);
        ZonedDateTime now=ZonedDateTime.now();
        long today=now.toLocalDate().toEpochDay(),time=now.toInstant().toEpochMilli();
        Player player=db.players().get();
        boolean enabled=player!=null && player.reminders && allowed(c);
        Set<Integer> done=new HashSet<>();
        for(TaskDay row:db.tasks().days(today,today)) if(row.done) done.add(row.taskId);
        Set<Integer> keep=new HashSet<>();
        SharedPreferences.Editor changes=queue.edit().clear();
        long first=Long.MAX_VALUE;
        if(enabled) for(Task task:db.tasks().active(today)) {
            if(task.reminder==2) continue;
            String key=Integer.toString(task.id);
            long due=ReminderTime.at(task,now.toLocalDate(),now.getZone());
            boolean complete=done.contains(task.id);
            if(!complete && task.scheduled(today)) {
                keep.add(task.id);
                // Never send a new reminder for a past time that was not scheduled.
                if(due<=time && queue.getLong(key,0)==due)
                    post(c,task.id,task.name,task.reminder==0);
            }
            long next=ReminderTime.next(task,now,complete);
            if(next!=0) {
                changes.putLong(key,next);
                first=Math.min(first,next);
            }
        }
        for(android.service.notification.StatusBarNotification n:notices.getActiveNotifications()) {
            if("routine".equals(n.getTag()) && n.getId()!=0 && !keep.contains(n.getId()))
                notices.cancel("routine",n.getId());
        }
        changes.apply();
        if(first==Long.MAX_VALUE) { alarms.cancel(wake); return; }
        if(alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,first,wake);
                return;
            } catch(SecurityException revoked) {
                Log.i("LevelUp","Using approximate reminders");
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,first,wake);
    }
}
