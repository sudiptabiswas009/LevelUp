package frontend.screens;

import android.widget.ImageView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.example.levelup.R;
import frontend.dialogs.CharacterDialog;
import backend.entities.Task;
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
        setting(R.id.notify,vm.notify,b -> vm.setting(p -> p.reminders=b));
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
                JSONObject data=new JSONObject().put("player",vm.player).put("avatar",vm.avatar)
                    .put("level",vm.level()).put("totalXP",vm.total()).put("date",java.time.LocalDate.ofEpochDay(vm.data.today).toString())
                    .put("chestClaimed",vm.chest).put("sprintCompleted",vm.focused).put("tasks",tasks);
                out.write(data.toString(2).getBytes(StandardCharsets.UTF_8));
                note("Export saved");
            } catch(Exception error) {
                note("Could not save the file. Try another location.");
            }
        });

}
