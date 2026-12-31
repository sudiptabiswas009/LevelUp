package backend.database;

import android.content.Context;
import androidx.room.*;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.annotation.NonNull;
import backend.entities.*;
import backend.dao.*;

@Database(entities = {Player.class, Task.class, TaskDay.class, Bonus.class, JournalDay.class, LevelReward.class}, version = 3, exportSchema = true)
@TypeConverters(AppDatabase.Week.class)
public abstract class AppDatabase extends RoomDatabase implements AutoCloseable {
    public abstract PlayerDao players();
    public abstract TaskDao tasks();
    @androidx.annotation.VisibleForTesting static AppDatabase instance;
    private static final Migration ADD_JOURNAL = new Migration(1,2) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE journal (day INTEGER NOT NULL PRIMARY KEY, " +
                    "mood INTEGER NOT NULL, tipHidden INTEGER NOT NULL)");
        }
    };

    private static final Migration DAILY_TASKS = new Migration(2,3) {
        @Override public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE task_days ADD COLUMN completedAt INTEGER NOT NULL DEFAULT 0");
            db.execSQL("CREATE TABLE level_rewards (level INTEGER NOT NULL PRIMARY KEY, " +
                    "title TEXT NOT NULL, claimed INTEGER NOT NULL)");
            db.execSQL("ALTER TABLE tasks ADD COLUMN dailyFrom INTEGER NOT NULL DEFAULT 0");
            // Restore previously completed one-offs without filling earlier days as missed.
            long today=java.time.LocalDate.now().toEpochDay();
            db.execSQL("UPDATE tasks SET dailyFrom=? WHERE days=0 AND questKey IS NULL AND archived=0 " +
                    "AND EXISTS (SELECT 1 FROM task_days d WHERE d.taskId=tasks.id AND d.done=1 AND d.day<?)",
                    new Object[]{today,today});
            // The old app may have opened today's journal already.
            db.execSQL("INSERT OR IGNORE INTO task_days(taskId,day,skill,name,done) " +
                    "SELECT id,?,skill,name,0 FROM tasks WHERE archived=0 AND days=0 AND questKey IS NULL " +
                    "AND createdDay<=? AND EXISTS(SELECT 1 FROM journal WHERE day=?)",
                    new Object[]{today,today,today});
        }
    };

    public static synchronized AppDatabase get(Context context) {
        if (instance == null) instance = open(context.getApplicationContext(), "levelup.db");
        return instance;
    }

    public static AppDatabase open(Context context, String file) {
        return Room.databaseBuilder(context, AppDatabase.class, file).addMigrations(ADD_JOURNAL,DAILY_TASKS).build();
    }

    public static final class Week {
        @TypeConverter public static int encode(boolean[] days) {
            int mask = 0;
            for (int i=0; i<7; i++) if (days[i]) mask |= 1 << i;
            return mask;
        }
        @TypeConverter public static boolean[] decode(int mask) {
            boolean[] days = new boolean[7];
            for (int i=0; i<7; i++) days[i] = (mask & (1 << i)) != 0;
            return days;
        }
    }
}
