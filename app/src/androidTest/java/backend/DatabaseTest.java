package backend;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import backend.database.AppDatabase;
import backend.entities.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class DatabaseTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    @Test public void upgradeFromFirstSchemaKeepsData() throws Exception { upgrade(1); }
    @Test public void restoreHiddenTasksFromVersionTwo() throws Exception { upgrade(2); }
    private void upgrade(int version) throws Exception {
        long today=java.time.LocalDate.now().toEpochDay();
        String file = "upgrade-test.db";
        context.deleteDatabase(file);
        try (android.database.sqlite.SQLiteDatabase old = context.openOrCreateDatabase(file,0,null);
             java.io.InputStream json = InstrumentationRegistry.getInstrumentation().getContext()
                 .getAssets().open("backend.database.AppDatabase/"+version+".json")) {
            org.json.JSONArray tables = new org.json.JSONObject(new String(json.readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8)).getJSONObject("database").getJSONArray("entities");
            for(int i=0; i<tables.length(); i++) {
                org.json.JSONObject table=tables.getJSONObject(i);
                String name=table.getString("tableName");
                old.execSQL(table.getString("createSql").replace("${TABLE_NAME}",name));
                org.json.JSONArray indexes=table.optJSONArray("indices");
                for(int j=0; indexes!=null && j<indexes.length(); j++)
                    old.execSQL(indexes.getJSONObject(j).getString("createSql").replace("${TABLE_NAME}",name));
            }
            old.execSQL("INSERT INTO player (id,name,avatar,minimum,exam,reminders,sound,haptic,game) VALUES(1,'Robin',1,0,0,1,1,1,1)");
            old.execSQL("INSERT INTO tasks (id,name,description,reason,hour,minute,skill,xp,reminder,stack,essential,archived,days,createdDay) VALUES(1,'Run','','',8,0,2,30,0,0,0,0,127,20000)");
            old.execSQL("INSERT INTO task_days (taskId,day,name,skill,reward,done) VALUES(1,20000,'Run',2,30,1)");
            if(version==2) {
                old.execSQL("UPDATE tasks SET days=0");
                old.execSQL("INSERT INTO journal VALUES(?,2,0)",new Object[]{today});
                old.execSQL("UPDATE task_days SET day=?",new Object[]{today-1});
            }
            old.setVersion(version);
        }
        try(AppDatabase db=AppDatabase.open(context,file)) {
            assertEquals("Robin",db.players().get().name);
            assertEquals("Run",db.tasks().get(1).name);
            assertEquals(30,db.tasks().taskXp());
            if(version==2) {
                backend.repositories.Progress p=new backend.repositories.TaskRepository(db).load(today);
                assertTrue(p.tasks.get(0).due);
                assertFalse(p.tasks.get(0).done);
                assertEquals(2,p.journal.mood);
                assertEquals(30,p.xp[1]);
            } else assertNull(db.players().journal(20000));
        } finally { context.deleteDatabase(file); }
    }

    @Test public void diskRoundTripAndUniqueCompletion() {
        String file = "roundtrip-test.db";
        context.deleteDatabase(file);
        try (AppDatabase db = AppDatabase.open(context,file)) {
            assertNull(db.players().get());
            assertTrue(db.tasks().active(22222).isEmpty());
            Player player = new Player();
            player.name="Robin";
            db.players().save(player);
            Task t=new Task();
            t.days[2]=true;
            TaskDay d=new TaskDay();
            d.taskId=(int)db.tasks().add(t);
            d.day=22222;
            d.done=true;
            d.reward=40;
            assertTrue(db.tasks().insert(d)>0);
            assertEquals(-1,db.tasks().insert(d));
        }
        try (AppDatabase db = AppDatabase.open(context,file)) {
            assertEquals("Robin",db.players().get().name);
            assertTrue(db.tasks().active(22222).get(0).days[2]);
            assertEquals(40,db.tasks().taskXp());
        } finally {
            context.deleteDatabase(file);
        }
    }
}
