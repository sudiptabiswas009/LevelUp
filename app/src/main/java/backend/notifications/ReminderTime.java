package backend.notifications;

import backend.entities.Task;
import java.time.*;

public final class ReminderTime {
    private ReminderTime() {}

    public static long at(Task task,LocalDate date,ZoneId zone) {
        return date.atTime(task.hour,task.minute).atZone(zone).toInstant().toEpochMilli();
    }

    public static long next(Task task,ZonedDateTime now,boolean finishedToday) {
        if(task.archived || task.reminder==2) return 0;
        if(finishedToday && task.questKey!=null && !task.repeats()) return 0;
        for(int i=finishedToday ? 1 : 0;i<=7;i++) {
            LocalDate date=now.toLocalDate().plusDays(i);
            if(!task.scheduled(date.toEpochDay())) continue;
            long time=at(task,date,now.getZone());
            if(time>now.toInstant().toEpochMilli()) return time;
        }
        return 0;
    }
}
