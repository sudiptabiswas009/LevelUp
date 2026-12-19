package backend.dao;

import androidx.room.*;
import backend.entities.*;
import java.util.List;

@Dao
public interface TaskDao {
    @Query("SELECT * FROM tasks WHERE archived=0 AND (days!=0 OR NOT EXISTS " +
           "(SELECT 1 FROM task_days d WHERE d.taskId=tasks.id AND d.done=1 " +
           "AND d.day>=tasks.createdDay AND d.day<:today)) ORDER BY hour,minute,id")
    List<Task> active(long today);
    @Query("SELECT * FROM tasks WHERE id=:id AND archived=0") Task get(int id);
    @Query("SELECT * FROM tasks WHERE questKey=:key LIMIT 1") Task quest(String key);
    @Insert long add(Task task);
    @Update void update(Task task);
    @Query("UPDATE tasks SET stack=0 WHERE stack=:id") void detach(int id);
    @Query("SELECT * FROM task_days WHERE taskId=:id AND day=:day") TaskDay on(int id,long day);
    @Insert(onConflict = OnConflictStrategy.IGNORE) long insert(TaskDay row);
    @Update void update(TaskDay row);
    @Query("DELETE FROM task_days WHERE taskId=:id AND day=:day AND done=0 AND reward IS NULL")
    void removePlan(int id, long day);
    @Query("DELETE FROM task_days WHERE taskId=:id AND day=:day AND done=0")
    void removeCancelled(int id,long day);
    @Query("SELECT * FROM task_days WHERE day BETWEEN :start AND :end ORDER BY day DESC")
    List<TaskDay> days(long start,long end);
    @Query("SELECT DISTINCT day FROM task_days WHERE done=1 AND day<=:today ORDER BY day DESC")
    List<Long> activeDays(long today);
    @Query("SELECT COALESCE(SUM(reward),0) FROM task_days WHERE done=1 AND skill=:skill")
    int skillXp(int skill);
    @Query("SELECT COALESCE(SUM(reward),0) FROM task_days WHERE done=1")
    int taskXp();
    @Query("SELECT COUNT(*) FROM task_days WHERE done=1 AND reward>0 AND day BETWEEN :start AND :end")
    int rewarded(long start,long end);
    @Insert(onConflict = OnConflictStrategy.IGNORE) long insert(Bonus bonus);
    @Query("SELECT COALESCE(SUM(xp),0) FROM bonuses") int bonusXp();
    @Query("SELECT * FROM bonuses WHERE day BETWEEN :start AND :end") List<Bonus> bonuses(long start,long end);
    @Query("SELECT EXISTS(SELECT 1 FROM bonuses WHERE event=:event)") boolean claimed(String event);
}
