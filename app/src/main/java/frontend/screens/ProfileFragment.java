package frontend.screens;

import android.widget.ImageView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.example.levelup.R;
import frontend.dialogs.CharacterDialog;
import backend.entities.Task;
import backend.notifications.ReminderScheduler;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
import static frontend.viewmodels.LevelViewModel.SKILLS;

public final class ProfileFragment extends LevelFragment {
    public ProfileFragment() { super(R.layout.lu_profile); }

    private void player() {
        text(R.id.user,vm.player);
        text(R.id.rank,"Level "+vm.level()+"  ·  "+vm.rank()+"\n"+vm.total()+" XP");
        visible(R.id.rank,vm.game);
        this.<ImageView>v(R.id.portrait).setImageResource(AVATAR[vm.avatar]);
    }

    @Override void bind() {
        player();
        skills();
        click(R.id.custom,() -> CharacterDialog.show(requireContext(), vm, false));
        setting(R.id.dark,getResources().getConfiguration().isNightModeActive(),host()::setDark);
        setting(R.id.game,vm.game,b -> {
            vm.setting(p -> p.game=b);
            visible(R.id.rank,b);
            visible(R.id.skills,b);
        });
        visible(R.id.myRewards,vm.game);
        click(R.id.myRewards,() -> frontend.dialogs.RewardDialog.show(requireContext(),vm));
        boolean allowed=ReminderScheduler.allowed(requireContext());
        boolean precise=ReminderScheduler.precise(requireContext());
        setting(R.id.notify,vm.notify,b -> {
            if(b && !allowed) host().enableReminders();
            else vm.setting(p -> p.reminders=b);
        });
        text(R.id.reminderStatus,!vm.notify ? "Task reminders are paused." :
                !allowed ? "Allow notifications on this phone to receive task reminders." :
                ReminderScheduler.blockedChannel(requireContext()) ? "A reminder channel is muted. Check Android settings." :
                precise ? "Reminders are set for your task times." : "Android may delay reminders. Allow precise timing for scheduled alerts.");
        visible(R.id.allowAlerts,vm.notify);
        text(R.id.allowAlerts,allowed ? "Notification settings" : "Allow notifications");
        click(R.id.allowAlerts,host()::enableReminders);
        visible(R.id.alarmAccess,vm.notify && allowed && !precise);
        text(R.id.alarmAccess,"Allow precise timing");
        click(R.id.alarmAccess,host()::alarmSettings);
        visible(R.id.testAlert,vm.notify && allowed);
        click(R.id.testAlert,() -> ReminderScheduler.post(requireContext(),0,"LevelUp test",false));
        setting(R.id.sound,vm.sound,b -> vm.setting(p -> p.sound=b));
        setting(R.id.haptic,vm.haptic,b -> vm.setting(p -> p.haptic=b));
        setting(R.id.minimum,vm.minimum,b -> vm.setting(p -> p.minimum=b));
        setting(R.id.exam,vm.exam,b -> vm.setting(p -> p.exam=b));
        click(R.id.export,() -> export.launch("LevelUp.json"));
    }

    @Override public void onFocusTick(boolean finished) {
        if (finished && vm.ready()) player();
    }

    private final ActivityResultLauncher<String> export = registerForActivityResult(
        new ActivityResultContracts.CreateDocument("application/json"),uri -> {
            if(uri==null) return;
            try (OutputStream out=requireContext().getContentResolver().openOutputStream(uri)) {
                JSONArray tasks=new JSONArray();
                for(Task t:vm.tasks) {
                    tasks.put(new JSONObject().put("id",t.id).put("name",t.name)
                        .put("description",t.description).put("reason",t.reason)
                        .put("skill",SKILLS[t.skill]).put("hour",t.hour).put("minute",t.minute)
                        .put("repeatMondayFirst",new JSONArray(t.days)).put("afterTaskId",t.stack)
                        .put("reminder",new String[]{"gentle","normal","off"}[t.reminder])
                        .put("xp",t.xp).put("essential",t.essential).put("completed",t.done));
                }
                JSONArray rewards=new JSONArray();
                for(backend.entities.LevelReward r:vm.data.rewards)
                    rewards.put(new JSONObject().put("level",r.level).put("title",r.title).put("claimed",r.claimed));
                JSONObject data=new JSONObject().put("levelRewards",rewards).put("player",vm.player).put("avatar",vm.avatar)
                    .put("level",vm.level()).put("totalXP",vm.total()).put("date",java.time.LocalDate.ofEpochDay(vm.data.today).toString())
                    .put("chestClaimed",vm.chest).put("sprintCompleted",vm.focused).put("tasks",tasks);
                out.write(data.toString(2).getBytes(StandardCharsets.UTF_8));
                note("Export saved");
            } catch(Exception error) {
                note("Could not save the file. Try another location.");
            }
        });

}
