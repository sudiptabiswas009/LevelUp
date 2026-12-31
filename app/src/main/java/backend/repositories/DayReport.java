package backend.repositories;

import backend.database.AppDatabase;
import backend.entities.*;
import java.util.*;

public final class DayReport {
    public final long date;
    public final List<TaskDay> tasks;
    public final List<Bonus> bonuses;
    public final JournalDay journal;
    public final int[] skills=new int[4];
    public int completed,xp;

    public static DayReport read(AppDatabase db,long date) {
        return db.runInTransaction(() -> new DayReport(db,date));
    }

    private DayReport(AppDatabase db,long date) {
        this.date=date;
        journal=db.players().journal(date);
        tasks=db.tasks().days(date,date);
        tasks.sort(Comparator.comparing((TaskDay t) -> !t.done)
                .thenComparingLong(t -> t.completedAt).thenComparingInt(t -> t.taskId));
        bonuses=db.tasks().bonuses(date,date);
        for(TaskDay row:tasks) if(row.done) {
            completed++;
            skills[row.skill]++;
            xp+=row.reward;
        }
        for(Bonus bonus:bonuses) xp+=bonus.xp;
    }
}
