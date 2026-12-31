package frontend.screens;

import android.app.TimePickerDialog;
import android.widget.EditText;
import android.widget.SeekBar;
import com.example.levelup.R;
import utils.TaskTime;
import backend.entities.Task;
import backend.gamification.Rules;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;
import java.util.ArrayList;

public final class AddTaskFragment extends LevelFragment {
    public AddTaskFragment() { super(R.layout.lu_add); }

    private static final int[] DAYS = {R.id.day0,R.id.day1,R.id.day2,R.id.day3,R.id.day4,R.id.day5,R.id.day6};

    private Task editingTask;

    @Override public void onPause() {
        if (editingTask!=null && vm.draft == editingTask) capture();
        super.onPause();
    }

    private void capture() {
        vm.draft.name = this.<EditText>v(R.id.name).getText().toString();
        vm.draft.description = this.<EditText>v(R.id.desc).getText().toString();
        vm.draft.reason = this.<EditText>v(R.id.why).getText().toString();
    }

    private void closeEditor() {
        vm.draft = new Task();
        show(0);
    }

    private void reminderHint() {
        boolean active=vm.draft.reminder!=2;
        boolean blocked=!backend.notifications.ReminderScheduler.allowed(requireContext());
        text(R.id.reminderHint,!active ? "No notification for this task." :
            !vm.notify ? "Reminders are paused in Profile." : blocked ? "Tap to allow task notifications" :
            getString(R.string.reminder_modes));
        v(R.id.reminderHint).setOnClickListener(active && vm.notify && blocked ? view -> host().enableReminders() : null);
    }

    @Override public void refresh() {
        if(editingTask==null) super.refresh(); else reminderHint();
    }

    @Override void bind() {
        Task t = vm.draft;
        editingTask = t;
        boolean editing = t.id != 0;
        text(R.id.formTitle,editing ? "Edit task" : "Add task");
        text(R.id.name,t.name);
        text(R.id.desc,t.description);
        text(R.id.why,t.reason);
        text(R.id.time,TaskTime.format(requireContext(), t));
        click(R.id.time,() -> new TimePickerDialog(requireContext(),(picker,h,m) -> {
            t.hour=h;
            t.minute=m;
            text(R.id.time,TaskTime.format(requireContext(), t));
        },t.hour,t.minute,android.text.format.DateFormat.is24HourFormat(requireContext())).show());
        choice(new int[]{R.id.skill0,R.id.skill1,R.id.skill2,R.id.skill3},t.skill,false,i -> t.skill=i);
        choice(new int[]{R.id.reminder0,R.id.reminder1,R.id.reminder2},t.reminder,false,i -> {t.reminder=i; reminderHint();});
        reminderHint();
        if(t.questKey!=null) text(R.id.repeatHint,"One-time task. Select weekdays to repeat.");
        String[] names = {"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};
        for (int i=0;i<7;i++) {
            int day=i;
            v(DAYS[i]).setContentDescription(names[i]);
            setting(DAYS[i],t.days[i],checked -> t.days[day]=checked);
        }
        List<String> labels = new ArrayList<>();
        List<Integer> keys = new ArrayList<>();
        labels.add("No previous habit");
        keys.add(0);
        for (Task other : vm.tasks) if (vm.canFollow(other)) {
            labels.add(other.name);
            keys.add(other.id);
        }
        text(R.id.stack,labels.get(Math.max(0,keys.indexOf(t.stack))));
        click(R.id.stack,() -> new MaterialAlertDialogBuilder(requireContext()).setTitle("Start after")
            .setItems(labels.toArray(new String[0]),(d,i) -> {
                t.stack=keys.get(i);
                text(R.id.stack,labels.get(i));
            }).show());
        setting(R.id.keep,t.essential,b -> t.essential=b);
        visible(R.id.xpOptions,vm.game);
        SeekBar slider = v(R.id.slider);
        slider.setMax(Rules.MAX_TASK/Rules.STEP-1);
        slider.setProgress(t.xp/Rules.STEP-1);
        text(R.id.xpValue,"Reward  ·  "+t.xp+" XP");
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,int n,boolean user) {
                t.xp=(n+1)*Rules.STEP;
                text(R.id.xpValue,"Reward  ·  "+t.xp+" XP");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        click(R.id.save,() -> {
            capture();
            if (!vm.save()) {
                EditText name=v(R.id.name);
                name.requestFocus();
                name.setError("Enter a task name");
                return;
            }

        });
        click(R.id.cancel,this::closeEditor);
        visible(R.id.delete,editing);
        click(R.id.delete,() -> new MaterialAlertDialogBuilder(requireContext()).setTitle("Archive task?")
            .setMessage(t.name+"\nYour history and earned XP will be kept.").setNegativeButton("Cancel",null)
            .setPositiveButton("Archive",(d,i) -> vm.archive()).show());
    }

}
