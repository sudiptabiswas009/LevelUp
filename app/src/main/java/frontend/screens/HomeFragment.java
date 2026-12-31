package frontend.screens;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.ImageView;
import com.example.levelup.R;
import frontend.adapters.TaskRowAdapter;
import backend.entities.Task;
import backend.gamification.Rules;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Calendar;
import java.util.Locale;
import static frontend.viewmodels.LevelViewModel.MINUTES;

public final class HomeFragment extends LevelFragment {
    public HomeFragment() { super(R.layout.lu_home); }

    @Override void bind() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        text(R.id.greeting, h<12 ? "Good morning," : h<17 ? "Good afternoon," : "Good evening,");
        text(R.id.player,vm.player);
        dates();
        click(R.id.openVocabulary,() -> show(1));
        click(R.id.openAnalysis,() -> {vm.reportDate=vm.data.today;show(5);});
        visible(R.id.hero,vm.game);
        click(R.id.hero,() -> show(6));
        visible(R.id.personal,vm.game);
        backend.entities.LevelReward next=vm.nextReward();
        text(R.id.nextReward,next==null ? getString(R.string.choose_reward) :
                (vm.level()>=next.level ? "Claim" : "Level "+next.level)+"  ·  "+next.title);
        click(R.id.personal,() -> frontend.dialogs.RewardDialog.show(requireContext(),vm));
        visible(R.id.emptyAdd,vm.tasks.isEmpty());
        click(R.id.emptyAdd,() -> show(2));
        visible(R.id.notifyCta, vm.notify && !backend.notifications.ReminderScheduler.allowed(requireContext())
                && vm.tasks.stream().anyMatch(t -> t.reminder!=2));
        click(R.id.notifyCta,host()::enableReminders);
        this.<ImageView>v(R.id.avatar).setImageResource(AVATAR[vm.avatar]);
        click(R.id.avatar,() -> show(4));
        visible(R.id.stats,vm.game);
        visible(R.id.streak,vm.game);
        visible(R.id.chest,vm.game && !vm.exam);
        text(R.id.streakLabel,vm.data.streak+"-day streak");
        text(R.id.shieldLabel,vm.data.shields==1 ? "1 shield" : "Earn at "+Rules.SHIELD_DAYS+" days");
        text(R.id.giftLabel,"A gift of "+Rules.CHEST+" XP");
        click(R.id.claim,vm::claim);
        choice(new int[]{R.id.mood0,R.id.mood1,R.id.mood2,R.id.mood3},vm.mood,true,vm::mood);
        LinearLayout list = v(R.id.tasks);
        TaskRowAdapter.populate(list, vm, this::edit);
        if(vm.minimum) click(R.id.filter,() -> vm.setting(p -> p.minimum=false));
        else v(R.id.filter).setOnClickListener(null);
        text(R.id.filter,vm.minimum ? "Minimum mode  ·  Tap to show all tasks" :
            vm.tasks.isEmpty() ? "Add a routine. It stays here every day." :
            vm.count(true,false)==0 ? "Nothing due today." : "Tap a task to edit it.");
        visible(R.id.filter,vm.minimum || vm.count(true,false)==0);
        choice(DURATIONS,vm.duration,false,i -> {vm.reset(i); timer();});
        click(R.id.start,host()::toggleFocus);
        click(R.id.reset,() -> {vm.reset(vm.duration); timer();});
        timer();
        refreshHome();
    }

    private void dates() {
        LinearLayout strip=v(R.id.dateStrip);
        strip.removeAllViews();
        float density=getResources().getDisplayMetrics().density;
        for(int i=6;i>=0;i--) {
            long date=vm.data.today-i;
            java.time.LocalDate day=java.time.LocalDate.ofEpochDay(date);
            android.widget.TextView item=new android.widget.TextView(requireContext());
            item.setGravity(android.view.Gravity.CENTER);
            item.setTextSize(14);
            item.setText(day.format(java.time.format.DateTimeFormatter.ofPattern("EEEEE\nd")));
            item.setLineSpacing(4*density,1);
            item.setTextColor(requireContext().getColor(i==0 ? R.color.lu_ink :
                    vm.data.done[i]>0 ? R.color.lu_green : R.color.lu_muted));
            if(i==0) item.setBackgroundResource(R.drawable.lu_purple);
            else if(vm.data.done[i]>0) item.setBackgroundResource(R.drawable.lu_green);
            item.setContentDescription("Analysis for "+day+", "+vm.data.done[i]+" completed");
            item.setMinHeight((int)(56*density));
            item.setOnClickListener(view -> {vm.reportDate=date;show(5);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
            lp.setMarginEnd((int)(3*density));
            strip.addView(item,lp);
        }
    }

    private void refreshHome() {
        text(R.id.count,vm.count(true,true)+" of "+vm.count(true,false)+" done");
        text(R.id.level,"LV "+vm.level()+"   "+vm.rank());
        text(R.id.xp,(vm.total()%Rules.LEVEL_XP)+" / "+Rules.LEVEL_XP+" XP");
        this.<android.widget.ProgressBar>v(R.id.xpBar).setMax(Rules.LEVEL_XP);
        bar(R.id.xpBar,vm.total()%Rules.LEVEL_XP);
        text(R.id.chestTitle,vm.chest ? "Gift claimed" : "Daily chest");
        text(R.id.claim,vm.chest ? "Done" : "Open");
        v(R.id.claim).setEnabled(!vm.chest);
        boss();
    }

    private static final int[] DURATIONS = {R.id.duration0,R.id.duration1,R.id.duration2};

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

    @Override public void onFocusTick(boolean finished) {
        timer();
        if (finished && vm.ready()) refreshHome();
    }

    private void edit(Task t) {
        Runnable open = () -> { vm.draft = new Task(t); show(2); };
        if (vm.draft.id == t.id) show(2);
        else if (!vm.draft.name.isEmpty() || !vm.draft.description.isEmpty() || !vm.draft.reason.isEmpty())
            new MaterialAlertDialogBuilder(requireContext()).setTitle("Replace your draft?")
                .setMessage("Opening this task discards your unsaved edits.")
                .setPositiveButton("Open",(d,i) -> open.run()).setNegativeButton("Cancel",null).show();
        else open.run();
    }

    public void highlight(Task t) {
        View saved = v(R.id.tasks).findViewWithTag(t);
        if (saved == null) {
            note("Hidden by minimum mode · Tap the filter to show all tasks");
        } else {
            ScrollView home = (ScrollView) requireView();
            home.post(() -> {
                if (saved.getParent()==null || !isAdded()) return;
                android.graphics.Rect bounds = new android.graphics.Rect();
                saved.getDrawingRect(bounds);
                home.offsetDescendantRectToMyCoords(saved, bounds);
                home.scrollTo(0, Math.max(0, bounds.centerY() - home.getHeight()/2));
                saved.setBackgroundResource(R.drawable.lu_green);
                saved.postDelayed(() -> saved.setBackgroundResource(R.drawable.lu_card), 900);
                saved.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED);
            });
        }
    }

}
