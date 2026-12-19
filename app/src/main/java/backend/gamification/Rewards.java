package backend.gamification;

import backend.dao.TaskDao;
import backend.entities.*;
import static backend.gamification.Rules.*;

// Called inside the same SQLite transaction as the triggering action.
public final class Rewards {
    private Rewards() {}
    public static String chest(long day) { return "chest:"+day; }
    public static String focus(long day) { return "focus:"+day; }
    public static String boss(long day) { return "boss:"+monday(day); }

    private static void grant(TaskDao dao,String event,long day,int xp) {
        Bonus bonus=new Bonus();
        bonus.event=event;
        bonus.day=day;
        bonus.xp=xp;
        dao.insert(bonus);
    }

    public static void daily(TaskDao dao,Player player,long day,boolean sprint) {
        if (!player.game || (!sprint && player.exam)) return;
        grant(dao,sprint ? focus(day) : chest(day),day,sprint ? FOCUS : CHEST);
    }

    public static void complete(TaskDao dao,Player player,Task task,TaskDay row,boolean done) {
        if (row.done==done) return;
        if (row.reward==null) {
            row.name=task.name;
            row.skill=task.skill;
            row.reward=player.game ? task.xp : 0;
        }
        if(done && !player.game) row.reward=0;
        row.done=done;
        dao.update(row);
        // Undo excludes the original task credit. An unlocked weekly bonus stays unlocked.
        if (done && player.game && row.reward>0 && dao.rewarded(monday(row.day),row.day)>=WEEK_GOAL)
            grant(dao,boss(row.day),row.day,BOSS);
    }

    public static Task mission(boolean fresh,long day) {
        Task t=new Task();
        t.questKey=(fresh ? "fresh:" : "story:")+day;
        t.name=fresh ? "One small step" : "Read a chapter";
        t.reason=fresh ? "Start with two minutes" : "Discover a story";
        t.hour=fresh ? 16 : 19;
        t.xp=fresh ? FRESH : STORY;
        t.skill=fresh ? 3 : 1;
        t.essential=true;
        return t;
    }
}
