package backend;

import androidx.room.Room;
import androidx.test.platform.app.InstrumentationRegistry;
import backend.database.AppDatabase;
import backend.entities.*;
import backend.repositories.*;
import java.util.Arrays;
import java.util.concurrent.*;
import org.junit.*;
import static org.junit.Assert.*;

public class RepositoryTest {
    private AppDatabase db;
    private TaskRepository tasks;
    private PlayerRepository players;
    private static final long MON = java.time.LocalDate.of(2026,1,5).toEpochDay();

    @Before public void open() {
        db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().getTargetContext(),
                AppDatabase.class).build();
        tasks=new TaskRepository(db);
        players=new PlayerRepository(db);
        assertNull(tasks.load(MON));
        players.customize("  Sky  ",2);
    }
    @After public void close() { db.close(); }
    private Task make(String name) {
        Task t=new Task();
        t.name=name;
        return t;
    }
    @Test public void emptyProfileSettingsAndMood() {
        Progress start=tasks.load(MON);
        assertEquals("Sky",start.player.name);
        assertTrue(start.tasks.isEmpty());
        assertArrayEquals(new int[3],start.report(2));
        assertEquals(0,start.total);
        players.settings(p -> p.exam=true);
        players.journal(MON,j -> j.mood=2);
        assertEquals(2,tasks.load(MON).journal.mood);
        assertTrue(tasks.load(MON+1).player.exam);
        assertEquals(-1,tasks.load(MON+1).journal.mood);
    }
    @Test public void concurrentCompletionEditUndoArchive() throws Exception {
        int id=tasks.save(make("Walk"),MON);
        ExecutorService pool=Executors.newFixedThreadPool(4);
        try {
            Callable<Boolean> action=() -> {tasks.check(id,MON,true);return true;};
            for(Future<Boolean> f:pool.invokeAll(Arrays.asList(action,action,action,action))) assertTrue(f.get());
        } finally {pool.shutdown();}
        assertEquals(40,tasks.load(MON).total);
        Task edit=db.tasks().get(id);
        edit.name="Run";
        edit.skill=2;
        edit.xp=100;
        tasks.save(edit,MON);
        tasks.check(id,MON,false);
        assertEquals(0,tasks.load(MON).total);
        tasks.check(id,MON,true);
        tasks.archive(id,MON);
        tasks.check(id,MON,false);
        Progress result=tasks.load(MON);
        assertEquals("Walk",db.tasks().on(id,MON).name);
        assertEquals(40,result.skills[0]);
        assertTrue(result.tasks.isEmpty());
        assertArrayEquals(new int[]{1,1,40},result.report(0));
    }
    @Test public void clearingWeekdaysMakesTheTaskDaily() {
        Task t=make("Walk");
        t.days[0]=true;
        int id=tasks.save(t,MON);
        tasks.check(id,MON,true);
        t=db.tasks().get(id);
        t.days[0]=false;
        tasks.save(t,MON+1);
        assertTrue(tasks.load(MON+2).tasks.get(0).due);
        tasks.check(id,MON+2,true);
        assertTrue(tasks.load(MON+3).tasks.get(0).due);
        assertEquals(80,tasks.load(MON+3).total);
    }
    @Test public void noNewCreditAfterOptOutAndUndo() {
        int id=tasks.save(make("Walk"),MON);
        tasks.check(id,MON,true);
        tasks.check(id,MON,false);
        players.settings(p -> p.game=false);
        tasks.check(id,MON,true);
        assertEquals(0,tasks.load(MON).total);
        tasks.check(id,MON,false);
        tasks.archive(id,MON);
        assertArrayEquals(new int[3],tasks.load(MON).report(0));
    }
    @Test public void savedFieldsAndLevelUp() {
        Task first=make("A");
        first.description="Details";
        first.reason="Why";
        first.hour=21;
        first.minute=14;
        first.essential=true;
        first.reminder=2;
        first.xp=100;
        int id=tasks.save(first,MON);
        Task loaded=tasks.load(MON).tasks.get(0);
        assertEquals("Details",loaded.description);
        assertEquals("Why",loaded.reason);
        assertEquals(21,loaded.hour);
        assertEquals(14,loaded.minute);
        assertTrue(loaded.essential);
        assertEquals(2,loaded.reminder);
        tasks.check(id,MON,true);
        for(int i=0;i<4;i++) tasks.check(tasks.save(first,MON),MON,true);
        Progress state=tasks.load(MON);
        assertEquals(600,state.total);
        assertEquals(2,backend.gamification.Rules.level(state.total));
        assertEquals(500,state.skills[0]);
    }
    @Test public void recurringAndDaily() {
        Task t=make("Study");
        t.days[0]=t.days[2]=true;
        int id=tasks.save(t,MON);
        int once=tasks.save(make("Send letter"),MON);
        tasks.check(id,MON,true);
        tasks.check(once,MON,true);
        tasks.check(id,MON+1,true);
        assertNull(db.tasks().on(id,MON+1));
        assertEquals(2,tasks.load(MON+1).tasks.size());
        assertFalse(tasks.load(MON+2).tasks.get(0).done);
        tasks.check(id,MON+2,true);
        tasks.archive(id,MON+8);
        assertArrayEquals(new int[]{3,12,120},tasks.load(MON+8).report(2));
    }
    @Test public void optionalRewardsAndIdempotentBonuses() {
        players.settings(p -> p.game=false);
        int first=tasks.save(make("Walk"),MON);
        tasks.check(first,MON,true);
        tasks.claim(MON,false);
        tasks.claim(MON,true);
        assertEquals(0,tasks.load(MON).total);
        players.settings(p -> p.game=true);
        for(int i=0;i<5;i++) {
            int id=tasks.save(make("Task "+i),MON);
            tasks.check(id,MON,true);
            tasks.check(id,MON,false);
            tasks.check(id,MON,true);
            tasks.claim(MON,true);
            tasks.claim(MON,false);
        }
        assertEquals(330,tasks.load(MON).total);
        assertFalse(tasks.load(MON+1).chest);
        assertTrue(tasks.load(MON+1).boss);
        assertFalse(tasks.load(MON+7).boss);
        assertEquals(6,tasks.load(MON+7).tasks.size());
        assertEquals(330,tasks.load(MON+7).total);
    }
    @Test public void threeTasksSurviveDayChangeAndArchiveIsExplicit() {
        for(int i=0;i<3;i++) tasks.check(tasks.save(make("Routine "+i),MON),MON,true);
        Progress next=tasks.load(MON+1);
        assertEquals(3,next.tasks.size());
        for(Task t:next.tasks) assertTrue(t.due && !t.done);
        assertArrayEquals(new int[]{0,3,0},next.report(0));
        assertEquals(120,next.total);
        tasks.archive(next.tasks.get(0).id,MON+1);
        assertEquals(2,tasks.load(MON+2).tasks.size());
        assertEquals(120,tasks.load(MON+2).total);
    }
    @Test public void personalRewardsRequireLevelAndCannotBeClaimedTwice() {
        players.setReward(2,"Movie night");
        assertFalse(players.claimReward(2));
        for(int i=0;i<5;i++) {
            Task task=make("Practice");
            task.xp=100;
            tasks.check(tasks.save(task,MON),MON,true);
        }
        players.setReward(2,"New book");
        assertTrue(players.claimReward(2));
        assertFalse(players.claimReward(2));
        players.setReward(2,"A novel");
        players.removeReward(2);
        assertTrue(tasks.load(MON+1).rewards.get(0).claimed);
        players.setReward(3,"Picnic");
        players.removeReward(3);
        assertEquals(1,tasks.load(MON+1).rewards.size());
    }
    @Test public void analysisPreservesCompletionAcrossEditsAndArchive() {
        int id=tasks.save(make("Before"),MON);
        tasks.check(id,MON,true);
        tasks.claim(MON,false);
        Task edit=db.tasks().get(id);
        edit.name="After";
        tasks.save(edit,MON+1);
        tasks.archive(id,MON+2);
        DayReport earlier=DayReport.read(db,MON);
        assertEquals(1,earlier.completed);
        assertEquals(50,earlier.xp);
        assertEquals("Before",earlier.tasks.get(0).name);
        assertTrue(earlier.tasks.get(0).completedAt>0);
        DayReport later=DayReport.read(db,MON+1);
        assertEquals(0,later.completed);
        assertEquals("After",later.tasks.get(0).name);
    }

    @Test public void transactionRollsBackIfBonusFails() {
        for(int i=0;i<4;i++) tasks.check(tasks.save(make("Habit"),MON),MON,true);
        int last=tasks.save(make("Final"),MON);
        db.getOpenHelper().getWritableDatabase().execSQL("CREATE TRIGGER fail_bonus BEFORE INSERT ON bonuses " +
                "BEGIN SELECT RAISE(ABORT,'test failure'); END");
        try { tasks.check(last,MON,true); fail(); }
        catch(android.database.sqlite.SQLiteException expected) { assertFalse(db.tasks().on(last,MON).done); }
        assertEquals(160,tasks.load(MON).total);
    }
    @Test public void rejectCyclesAndDetachArchivedParent() {
        int id=tasks.save(make("Start"),MON);
        Task next=make("Follow");
        next.stack=id;
        int second=tasks.save(next,MON);
        Task parent=db.tasks().get(id);
        parent.stack=second;
        try { tasks.save(parent,MON); fail(); }
        catch(IllegalArgumentException expected) { assertEquals(0,db.tasks().get(id).stack); }
        tasks.archive(id,MON);
        assertEquals(0,db.tasks().get(second).stack);
    }
}
