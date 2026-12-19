package backend.repositories;

import backend.entities.*;
import backend.dao.TaskDao;
import backend.gamification.*;
import java.util.List;

public final class Progress {
    public final Player player;
    public final JournalDay journal;
    public final List<Task> tasks;
    public final long today;
    public final int total, week, activeDays;
    public final boolean chest, focused, boss;
    public final int[] skills = new int[4];
    public int streak, shields;
    public final int[] done=new int[30], planned=new int[30], xp=new int[30];
    public final Task fresh, story;

    Progress(TaskDao dao,Player player,JournalDay entry,List<Task> tasks,long day) {
        this.player=player;
        journal=entry;
        today=day;
        this.tasks=tasks;
        total=dao.taskXp()+dao.bonusXp();
        week=dao.rewarded(Rules.monday(day),day);
        chest=dao.claimed(Rewards.chest(day));
        focused=dao.claimed(Rewards.focus(day));
        boss=dao.claimed(Rewards.boss(day));
        fresh=dao.quest(Rewards.mission(true,day).questKey);
        story=dao.quest(Rewards.mission(false,day).questKey);
        for(int i=0;i<skills.length;i++) skills[i]=dao.skillXp(i);
        for(TaskDay row:dao.days(day-29,day)) {
            int ago=(int)(day-row.day);
            planned[ago]++;
            if(row.done) {
                done[ago]++;
                xp[ago]+=row.reward;
            }
        }
        for(Bonus bonus:dao.bonuses(day-29,day)) xp[(int)(day-bonus.day)]+=bonus.xp;
        List<Long> dates=dao.activeDays(day);
        activeDays=dates.size();
        Rules.Streak result=Rules.streak(dates,day);
        streak=result.count;
        shields=result.shield ? 1 : 0;
    }

    public int[] report(int period) {
        int[] stats=new int[3];
        int length=period==0 ? 1 : period==1 ? 7 : 30;
        for(int i=0;i<length;i++) {
            stats[0]+=done[i];
            stats[1]+=planned[i];
            stats[2]+=xp[i];
        }
        return stats;
    }
}
