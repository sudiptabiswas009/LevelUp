package frontend.screens;

import android.view.View;
import com.example.levelup.R;
import backend.entities.Task;
import backend.gamification.Rules;
import java.util.Calendar;
import java.util.Locale;
import static frontend.viewmodels.LevelViewModel.percent;

public final class ProgressFragment extends LevelFragment {
    public ProgressFragment() { super(R.layout.lu_progress); }

    private void report() {
        int[] stats = vm.report();
        text(R.id.rate,percent(stats[0],stats[1])+"%");
        text(R.id.totals,stats[0]+" of "+stats[1]+" tasks done");
        text(R.id.points,"+"+stats[2]+" XP  ·  "+new String[]{"Today","Last 7 days","Last 30 days"}[vm.period]);
        visible(R.id.points,vm.game);
    }

    @Override void bind() {
        choice(new int[]{R.id.period0,R.id.period1,R.id.period2},vm.period,false,i -> {vm.period=i; report();});
        report();
        visible(R.id.openMap,vm.game);
        click(R.id.openMap,() -> show(6));
        click(R.id.openAnalysis,() -> {vm.reportDate=vm.data.today; show(5);});
        int[] cols={R.id.column0,R.id.column1,R.id.column2,R.id.column3,R.id.column4,R.id.column5,R.id.column6};
        int[] pcts={R.id.pct0,R.id.pct1,R.id.pct2,R.id.pct3,R.id.pct4,R.id.pct5,R.id.pct6};
        int[] days={R.id.weekday0,R.id.weekday1,R.id.weekday2,R.id.weekday3,R.id.weekday4,R.id.weekday5,R.id.weekday6};
        Calendar c=Calendar.getInstance();
        c.add(Calendar.DATE,-6);
        int steady=0;
        for(int i=0;i<7;i++) {
            int pct=vm.pastPercent(i);
            if (pct>=50) steady++;
            text(pcts[i],String.valueOf(pct));
            text(days[i],c.getDisplayName(Calendar.DAY_OF_WEEK,Calendar.NARROW_FORMAT,Locale.getDefault()));
            c.add(Calendar.DATE,1);
            View column=v(cols[i]);
            int ago=6-i;
            click(days[i],() -> {vm.reportDate=vm.data.today-ago; show(5);});
            ((View)column.getParent()).setOnClickListener(view -> {vm.reportDate=vm.data.today-ago; show(5);});
            column.getLayoutParams().height=Math.round(pct*getResources().getDisplayMetrics().density);
            column.setVisibility(pct==0 ? View.GONE : View.VISIBLE);
            if(i==6) column.setBackgroundResource(R.drawable.lu_gold);
        }
        text(R.id.review,"You finished at least half your tasks on "+steady+" of the last 7 days.");
        skills();

        Task candidate=null;
        for (Task t:vm.tasks) if(t.due && !t.done && t.hour>=12) {candidate=t; break;}
        Task practice=candidate;
        visible(R.id.suggestion,!vm.data.journal.tipHidden && practice!=null);
        if (practice!=null) {
            text(R.id.tip,"Try moving “"+practice.name+"” to the morning for a quieter start.");
            click(R.id.applyTip,() -> vm.morning(practice));
        }
        click(R.id.dismiss,vm::dismissTip);
        visible(R.id.badges,vm.game);
        visible(R.id.log,vm.game);
        text(R.id.activeBadge,vm.data.activeDays>=Rules.ACTIVE_GOAL ? "Unlocked" :
                vm.data.activeDays+" of "+Rules.ACTIVE_GOAL+" active days");
        text(R.id.badge,vm.data.boss ? "Unlocked this week" :
                vm.data.week+" of "+Rules.WEEK_GOAL+" tasks this week");
        StringBuilder log=new StringBuilder();
        int balance=vm.total();
        for(int i=0;i<30;i++) {
            int xp=vm.data.xp[i];
            if(xp>0) log.append(i==0 ? "Today" : i==1 ? "Yesterday" : i+" days ago")
                    .append("   +").append(xp).append(" XP   ·   Level ").append(Rules.level(balance)).append("\n");
            balance-=xp;
        }
        text(R.id.history,log.append("Total   ").append(vm.total()).append(" XP").toString());
    }
}
