package backend.notifications;

import android.content.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public final class ReminderReceiver extends BroadcastReceiver {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();

    @Override public void onReceive(Context context,Intent intent) {
        String action=intent.getAction();
        if(action==null) return;
        switch(action) {
            case "com.example.levelup.REMIND":
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
            case android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED:
                break;
            default: return;
        }
        PendingResult result=goAsync();
        worker.execute(() -> {
            try { ReminderScheduler.sync(context.getApplicationContext()); }
            finally { result.finish(); }
        });
    }
}
