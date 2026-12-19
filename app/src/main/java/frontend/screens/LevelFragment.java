package frontend.screens;

import android.os.Bundle;
import backend.gamification.Rules;
import android.view.View;
import android.widget.ToggleButton;
import android.widget.CompoundButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.example.levelup.R;
import frontend.MainActivity;
import frontend.animations.Transitions;
import frontend.viewmodels.LevelViewModel;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import static frontend.viewmodels.LevelViewModel.SKILLS;

public abstract class LevelFragment extends Fragment {
    static final int[] AVATAR = {R.drawable.lu_avatar,R.drawable.lu_dragon,R.drawable.lu_shield};
    private static final int[] SKILL_TEXT = {R.id.skillText0,R.id.skillText1,R.id.skillText2,R.id.skillText3};
    private static final int[] SKILL_BAR = {R.id.skillBar0,R.id.skillBar1,R.id.skillBar2,R.id.skillBar3};

    LevelViewModel vm;

    LevelFragment(int layout) { super(layout); }

    @Override public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        vm = new ViewModelProvider(requireActivity()).get(LevelViewModel.class);
        if(vm.ready()) bind();
        Transitions.enter(view);
    }

    abstract void bind();

    public void refresh() { if(getView()!=null) bind(); }

    public void onFocusTick(boolean finished) {}

    MainActivity host() { return (MainActivity) requireActivity(); }
    void show(int tab) { host().show(tab); }
    void note(String message) { host().note(message); }
    <T extends View> T v(int id) { return requireView().findViewById(id); }
    void text(int id,String value) { this.<TextView>v(id).setText(value); }
    void visible(int id,boolean on) { v(id).setVisibility(on ? View.VISIBLE : View.GONE); }
    void click(int id,Runnable action) { v(id).setOnClickListener(view -> action.run()); }
    void bar(int id,int value) { this.<ProgressBar>v(id).setProgress(value,true); }
    void choice(int[] ids,int selected,boolean optional,IntConsumer change) {
        for (int i=0;i<ids.length;i++) {
            int index = i;
            ToggleButton b = v(ids[i]);
            b.setSaveEnabled(false);
            b.setChecked(selected==i);
            b.setOnClickListener(view -> {
                int next = optional && !b.isChecked() ? -1 : index;
                for (int j=0;j<ids.length;j++) this.<ToggleButton>v(ids[j]).setChecked(j==next);
                change.accept(next);
            });
        }
    }

    void setting(int id,boolean value,Consumer<Boolean> change) {
        CompoundButton b = v(id);
        b.setOnCheckedChangeListener(null);
        b.setSaveEnabled(false);
        b.setChecked(value);
        b.setOnCheckedChangeListener((view,checked) -> change.accept(checked));
    }

    void boss() {
        visible(R.id.boss,vm.game && !vm.exam);
        text(R.id.bossLabel,"WEEKLY BOSS   /   +"+Rules.BOSS+" XP");
        bar(R.id.hp,vm.hp());
        text(R.id.hpText,vm.hp()==0 ? "Befriended!  +"+Rules.BOSS+" XP" : vm.hp()+" HP left · "+(100/Rules.WEEK_GOAL)+" per task");
    }

    void skills() {
        visible(R.id.skills,vm.game);
        for (int i=0;i<4;i++) {
            int points = vm.skillPoints(i);
            text(SKILL_TEXT[i],SKILLS[i]+"   ·   Lv "+Rules.skillLevel(points));
            bar(SKILL_BAR[i],points%Rules.SKILL_XP);
        }
    }

}
