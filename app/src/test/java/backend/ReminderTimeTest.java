package backend;

import backend.entities.Task;
import backend.notifications.ReminderTime;
import java.time.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReminderTimeTest {
    private final ZonedDateTime monday=ZonedDateTime.parse("2026-01-05T08:00:00+05:30");
    private final Task t=new Task();

    @Test public void repeatsOnlyOnPlannedDays() {
        t.days[0]=true;
        assertEquals(monday.withHour(17).toInstant().toEpochMilli(),ReminderTime.next(t,monday,false));
        assertEquals(monday.plusWeeks(1).withHour(17).toInstant().toEpochMilli(),ReminderTime.next(t,monday,true));
    }

    @Test public void dailyRollsOverAndOffCancels() {
        t.hour=8;
        assertEquals(monday.plusDays(1).toInstant().toEpochMilli(),ReminderTime.next(t,monday,false));
        t.reminder=2;
        assertEquals(0,ReminderTime.next(t,monday,false));
        t.reminder=0;
        t.archived=true;
        assertEquals(0,ReminderTime.next(t,monday,false));
    }

    @Test public void springClockJumpKeepsLocalHour() {
        ZonedDateTime previous=ZonedDateTime.parse("2026-03-07T18:00:00-05:00[America/New_York]");
        assertEquals(previous.plusDays(1).withHour(17).toInstant().toEpochMilli(),ReminderTime.next(t,previous,false));
    }
}
