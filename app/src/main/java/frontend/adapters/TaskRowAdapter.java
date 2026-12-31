package frontend.adapters;

import android.view.HapticFeedbackConstants;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.CheckBox;
import com.example.levelup.R;
import utils.TaskTime;
import frontend.animations.Transitions;
import frontend.viewmodels.LevelViewModel;
import backend.entities.Task;
import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;
import static frontend.viewmodels.LevelViewModel.SKILLS;

public final class TaskRowAdapter {
    private TaskRowAdapter() {}

    public static void populate(LinearLayout list, LevelViewModel vm, Consumer<Task> onEdit) {
        list.removeAllViews();
        boolean heading=false;
        for (int group=0;group<2;group++) for (Task t : vm.tasks) {
            if (t.due != (group==0)) continue;
            if (vm.minimum && !t.essential) continue;
            if (!t.due && !heading) {
                TextView label=new TextView(list.getContext());
                label.setText(R.string.other_days);
                label.setTextColor(list.getContext().getColor(R.color.lu_muted));
                label.setPadding(0,(int)(16*list.getResources().getDisplayMetrics().density),0,0);
                list.addView(label);
                heading=true;
            }
            View row = LayoutInflater.from(list.getContext()).inflate(R.layout.lu_task_row,list,false);
            TextView title = row.findViewById(R.id.taskName);
            title.setText(t.name);
            Task parent = vm.find(t.stack);
            String details = TaskTime.format(row.getContext(), t)+"  ·  "+SKILLS[t.skill];
            if (!t.repeats() && t.questKey==null) details+="  ·  Daily";
            if (t.repeats()) {
                StringBuilder days=new StringBuilder();
                for (int i=0;i<7;i++) if (t.days[i]) days.append(DayOfWeek.of(i+1)
                        .getDisplayName(TextStyle.SHORT,Locale.getDefault())).append(" ");
                details+="\n"+days.toString().trim();
            }
            if (parent != null) details += "\nAfter "+parent.name;
            if (!t.reason.isBlank()) details += "\n"+t.reason;
            ((TextView)row.findViewById(R.id.info)).setText(details);
            TextView reward = row.findViewById(R.id.reward);
            reward.setText(row.getContext().getString(R.string.xp_reward,t.done ? t.earned : t.xp));
            reward.setVisibility(vm.game ? View.VISIBLE : View.GONE);
            CheckBox check = row.findViewById(R.id.check);
            check.setVisibility(t.due ? View.VISIBLE : View.GONE);
            check.setSaveEnabled(false);
            check.setChecked(t.done);
            check.setContentDescription("Complete "+t.name);
            check.setSoundEffectsEnabled(false);
            check.setHapticFeedbackEnabled(vm.haptic);
            if(t.done) {
                title.setPaintFlags(title.getPaintFlags() | android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                title.setTextColor(row.getContext().getColor(R.color.lu_muted));
                reward.setTextColor(row.getContext().getColor(R.color.lu_green));
                reward.setBackgroundResource(R.drawable.lu_green);
            }
            check.setOnCheckedChangeListener((b,done) -> {
                check.setEnabled(false);
                vm.check(t,done);
                Transitions.completion(title, done);
                if (done) {
                    if (vm.sound) row.playSoundEffect(SoundEffectConstants.CLICK);
                    if (vm.haptic) row.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
                }

            });
            row.setOnClickListener(view -> onEdit.accept(t));
            row.setTag(t);
            list.addView(row);
        }
    }
}
