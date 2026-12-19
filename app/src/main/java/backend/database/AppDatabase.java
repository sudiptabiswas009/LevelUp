package backend.database;

import android.content.Context;
import androidx.room.*;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.annotation.NonNull;
import backend.entities.*;
import backend.dao.*;

@Database(entities = {Player.class, Task.class, TaskDay.class, Bonus.class, JournalDay.class}, version = 2, exportSchema = true)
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

    public static synchronized AppDatabase get(Context context) {
        if (instance == null) instance = open(context.getApplicationContext(), "levelup.db");
        return instance;
    }

    public static AppDatabase open(Context context, String file) {
        return Room.databaseBuilder(context, AppDatabase.class, file).addMigrations(ADD_JOURNAL).build();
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
