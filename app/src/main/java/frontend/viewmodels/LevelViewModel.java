package frontend.viewmodels;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.*;
import backend.database.AppDatabase;
import backend.entities.*;
import backend.gamification.*;
import backend.repositories.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

public final class LevelViewModel extends AndroidViewModel {
    public static final String[] SKILLS = {"Coding", "English", "Fitness", "Other"};
    public static final int[] MINUTES = {5,20,45};
    private static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final TaskRepository repo;
    private final AppDatabase database;
    public int returnTab;
    public long reportDate=today();
    private final MutableLiveData<DayReport> history=new MutableLiveData<>();
    public LiveData<DayReport> history() { return history; }
    public void analyze(long date) {
        reportDate=Math.min(date,today());
        long requested=reportDate;
        IO.execute(() -> {
            try {
                DayReport result=DayReport.read(database,requested);
                main.post(() -> { if(requested==reportDate) history.setValue(result); });
            } catch(RuntimeException failure) {
                main.post(() -> history.setValue(null));
            }
        });
    }

    public void setReward(int level,String value) {
        run(day -> {profiles.setReward(level,value);return 0;},false);
    }
    public void removeReward(int level) {
        run(day -> {profiles.removeReward(level);return 0;},false);
    }
    public void claimReward(int level) {
        run(day -> {
            if(!profiles.claimReward(level)) throw new IllegalArgumentException("Reward is not available");
            return 0;
        },false);
    }
    public LevelReward nextReward() {
        for(LevelReward reward:data.rewards) if(!reward.claimed) return reward;
        return null;
    }
    public void syncReminders() {
        IO.execute(() -> backend.notifications.ReminderScheduler.sync(getApplication()));
    }
    private final PlayerRepository profiles;
    private final MutableLiveData<Integer> updates=new MutableLiveData<>();
    public LiveData<Integer> updates() { return updates; }

    public List<Task> tasks=Collections.emptyList();
    public Progress data;
    public Task draft=new Task();
    public int tab, period=1, duration=1, pending, saved;
    public boolean saving, goHome;
    public String error,celebration;
    public int avatar, mood=-1;
    public String player="";
    public boolean game,minimum,exam,notify,sound,haptic,focused,chest;
    public long left=MINUTES[duration]*60000L;
    private long deadline;

    public LevelViewModel(Application app) {
        super(app);
        AppDatabase db=AppDatabase.get(app);
        database=db;
        repo=new TaskRepository(db);
        profiles=new PlayerRepository(db);
        refresh();
    }

    public boolean running() {return deadline!=0;}
    public boolean ready() {return data!=null;}
    private static long today() {return LocalDate.now().toEpochDay();}

    private void publish(Progress p) {
        if(p!=null && data!=null && p.player.game && p.total>data.total) {
            int gained=p.total-data.total;
            int newLevel=Rules.level(p.total);
            celebration="+"+gained+" XP";
            if(newLevel>level()) {
                celebration+="  ·  Level "+newLevel+" reached!";
                for(LevelReward r:p.rewards) if(!r.claimed && r.level==newLevel)
                    celebration+="  ·  "+r.title+" unlocked";
            }
        }
        data=p;
        if(p==null) return;
        tasks=p.tasks;
        Player profile=p.player;
        player=profile.name;
        avatar=profile.avatar;
        game=profile.game;
        minimum=profile.minimum;
        exam=profile.exam;
        notify=profile.reminders;
        sound=profile.sound;
        haptic=profile.haptic;
        mood=p.journal.mood;
        chest=p.chest;
        focused=p.focused;
    }

    // Serialize all mutations, then publish committed snapshots on the main thread.
    private void run(LongToIntFunction change,boolean editor) {
        pending++;
        long day=today();
        IO.execute(() -> {
            try {
                int result=change.applyAsInt(day);
                Progress state=repo.load(day);
                backend.notifications.ReminderScheduler.sync(getApplication());
                main.post(() -> {
                    pending--;
                    publish(state);
                    if(editor) {
                        saving=false;
                        draft=new Task();
                        saved=result;
                        goHome=true;
                    }
                    updates.setValue(pending);
                });
            } catch(RuntimeException e) {
                android.util.Log.e("LevelUp","Local database operation failed",e);
                main.post(() -> {
                    pending--;
                    if(editor) saving=false;
                    error=e instanceof IllegalArgumentException ? e.getMessage() :
                            "Could not access local data. Please try again.";
                    updates.setValue(pending);
                });
            }
        });
    }

    public void refresh() { run(day -> 0,false); }
    public void checkDate() {
        if(ready() && pending==0 && data.today!=today()) refresh();
    }
    public void customize(String name,int avatar) {
        run(day -> {profiles.customize(name,avatar); return 0;},false);
    }
    public void setting(Consumer<Player> change) {
        run(day -> {profiles.settings(change); return 0;},false);
    }
    public void mood(int value) {
        run(day -> {profiles.journal(day,j -> j.mood=value); return 0;},false);
    }
    public void dismissTip() {
        run(day -> {profiles.journal(day,j -> j.tipHidden=true); return 0;},false);
    }
    public void morning(Task selected) {
        Task task=new Task(selected);
        task.hour=7;
        task.minute=30;
        run(day -> {
            repo.save(task,day);
            profiles.journal(day,j -> j.tipHidden=true);
            return 0;
        },false);
    }
    public void claim() {run(day -> {repo.claim(day,false); return 0;},false);}
    public void check(Task task,boolean done) {
        long displayed=data.today;
        run(day -> {
            if(day==displayed) repo.check(task.id,day,done);
            return 0;
        },false);
    }

    public Task find(int id) {
        for(Task task:tasks) if(task.id==id) return task;
        return null;
    }
    public boolean canFollow(Task candidate) {
        for(Task t=candidate;t!=null;t=find(t.stack)) if(t.id==draft.id) return false;
        return true;
    }

    public boolean save() {
        if(draft.name.isBlank()) return false;
        if(!saving) {
            saving=true;
            Task copy=new Task(draft);
            run(day -> repo.save(copy,day),true);
        }
        return true;
    }
    public void archive() {
        if(saving) return;
        saving=true;
        int id=draft.id;
        run(day -> {repo.archive(id,day); return 0;},true);
    }
    public int count(boolean visible,boolean completed) {
        int n=0;
        for(Task t:tasks) {
            if(!t.due || (visible && minimum && !t.essential)) continue;
            if(!completed || t.done) n++;
        }
        return n;
    }

    public int hp() {return data.boss ? 0 : Rules.health(data.week);}
    public int total() {return data.total;}
    public int level() {return Rules.level(total());}
    public String rank() {return Rules.rank(total());}
    public int skillPoints(int skill) {return data.skills[skill];}
    public int pastPercent(int day) {return percent(data.done[6-day],data.planned[6-day]);}
    public int[] report() {return data.report(period);}
    public static int percent(int a,int b) {return b==0 ? 0 : Math.round(100f*a/b);}

    public void reset(int index) {
        duration = index;
        deadline = 0;
        left = MINUTES[index] * 60000L;
    }

    public void toggle(long now) {
        if (deadline == 0) {
            if (left == 0) reset(duration);
            deadline = now + left;
        } else {
            tick(now);
            deadline = 0;
        }
    }

    public boolean tick(long now) {
        if (deadline == 0) return false;
        left = Math.max(0, deadline - now);
        if (left > 0) return false;
        deadline = 0;
        if (game) run(day -> {repo.claim(day,true); return 0;},false);
        return true;
    }
}
