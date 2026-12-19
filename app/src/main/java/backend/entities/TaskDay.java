package backend.entities;

import androidx.annotation.NonNull;
import androidx.room.*;

// One opportunity per task and local calendar day. Freeze the reward on first completion.
@Entity(tableName = "task_days", primaryKeys = {"taskId","day"},
        foreignKeys = @ForeignKey(entity = Task.class, parentColumns = "id", childColumns = "taskId"),
        indices = @Index("day"))
public class TaskDay {
    public int taskId, skill;
    public long day;
    @NonNull public String name = "";
    public boolean done;
    public Integer reward;
}
