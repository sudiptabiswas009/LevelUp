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

public final class HomeFragment extends LevelFragment {
    public HomeFragment() { super(R.layout.lu_home); }

    @Override void bind() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        text(R.id.greeting, h<12 ? "Good morning," : h<17 ? "Good afternoon," : "Good evening,");
        text(R.id.player,vm.player);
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
        text(R.id.filter,vm.minimum ? "Minimum mode · Only essential tasks appear here." :
            vm.tasks.isEmpty() ? "Tap Add to plan a task." :
            vm.count(true,false)==0 ? "Nothing due today." : "Tap a task to edit it.");
        refreshHome();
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

    @Override public void onFocusTick(boolean finished) {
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
            note("Saved · Hidden by minimum mode");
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
