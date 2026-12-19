package frontend.screens;

import android.view.View;
import com.example.levelup.R;
import backend.entities.Task;
import backend.gamification.Rules;
import java.util.Locale;
import static frontend.viewmodels.LevelViewModel.MINUTES;
import static frontend.viewmodels.LevelViewModel.percent;

public final class QuestsFragment extends LevelFragment {
    public QuestsFragment() { super(R.layout.lu_quests); }

    private static final int[] DURATIONS = {R.id.duration0,R.id.duration1,R.id.duration2};
    @Override void bind() {
        int done = vm.count(true,true), total = vm.count(true,false);
        text(R.id.dailyText,done+" of "+total+" complete");
        bar(R.id.dailyBar,percent(done,total));
        click(R.id.toHome,() -> show(0));
        boss();
        visible(R.id.bonus,!vm.exam && vm.game);
        visible(R.id.comebackCard,!vm.exam && vm.game);
        visible(R.id.readCard,!vm.exam && vm.game);
        text(R.id.freshLabel,"Fresh start  ·  +"+Rules.FRESH+" XP");
        text(R.id.storyLabel,"Story seeker  ·  +"+Rules.STORY+" XP");
        mission(R.id.comeback,vm.data.fresh,true);
        mission(R.id.read,vm.data.story,false);
        choice(DURATIONS,vm.duration,false,i -> {vm.reset(i); timer();});
        click(R.id.start,host()::toggleFocus);
        click(R.id.reset,() -> {vm.reset(vm.duration); timer();});
        timer();
    }

    private void mission(int id,Task definition,boolean fresh) {
        Task t = definition==null ? null : vm.find(definition.id);
        if(definition!=null && (definition.archived || t==null)) {
            text(id,"Archived");
            v(id).setEnabled(false);
            return;
        }
        text(id,"Accept quest");
        if (t!=null) text(id,t.done ? "Complete" : "View on Home");
        v(id).setEnabled(t==null || !t.done);
        click(id,() -> {
            if (t==null) vm.accept(fresh);
            else if (vm.minimum && !t.essential) {
                note("This task is hidden by minimum mode");
                return;
            }
            show(0);
        });
    }

    private void timer() {
        text(R.id.focusLabel,!vm.game ? "FOCUS SPRINT" :
            (vm.exam ? "EXAM FOCUS" : "FOCUS") + (vm.focused ? "  /  "+Rules.FOCUS+" XP EARNED" :
            "  /  +"+Rules.FOCUS+" XP TODAY"));
        long seconds = (vm.left+999)/1000;
        text(R.id.clock,String.format(Locale.getDefault(),"%02d:%02d",seconds/60,seconds%60));
        for (int id:DURATIONS) v(id).setEnabled(!vm.running());
        text(R.id.start,vm.running() ? "Pause" : vm.left==0 ? "Again" :
            vm.left<MINUTES[vm.duration]*60000L ? "Resume" : "Start");
    }

    @Override public void onFocusTick(boolean finished) { timer(); }

}
