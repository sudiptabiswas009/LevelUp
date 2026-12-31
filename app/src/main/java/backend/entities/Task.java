package backend.entities;

import androidx.annotation.NonNull;
import androidx.room.*;
import backend.gamification.Rules;

@Entity(tableName = "tasks")
public class Task {
    @PrimaryKey(autoGenerate = true) public int id;
    @NonNull public String name = "", description = "", reason = "";
    public int hour = 17, minute, skill, xp = Rules.DEFAULT_TASK, reminder = 1, stack;
    public boolean essential, archived;
    @NonNull public boolean[] days = new boolean[7];
    public long createdDay;
    @ColumnInfo(defaultValue = "0") public long dailyFrom;
    public String questKey;
    @Ignore public boolean done, due;
    @Ignore public int earned;

    public Task() {}
    @Ignore public Task(Task t) {
        id=t.id;
        name=t.name;
        description=t.description;
        reason=t.reason;
        hour=t.hour;
        minute=t.minute;
        skill=t.skill;
        xp=t.xp;
        reminder=t.reminder;
        stack=t.stack;
        essential=t.essential;
        days=t.days.clone();
        createdDay=t.createdDay;
        dailyFrom=t.dailyFrom;
        archived=t.archived;
        questKey=t.questKey;
        done=t.done;
        due=t.due;
        earned=t.earned;
    }

    public boolean repeats() {
        for (boolean day : days) if (day) return true;
        return false;
    }

    public boolean scheduled(long day) {
        return day >= createdDay && (!repeats() || days[(int)(day - Rules.monday(day))]);
    }
}
