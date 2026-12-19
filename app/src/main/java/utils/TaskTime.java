package utils;

import android.content.Context;
import backend.entities.Task;
import java.util.Calendar;

public final class TaskTime {
    private TaskTime() {}

    public static String format(Context context, Task task) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY,task.hour);
        c.set(Calendar.MINUTE,task.minute);
        return android.text.format.DateFormat.getTimeFormat(context).format(c.getTime());
    }

}
