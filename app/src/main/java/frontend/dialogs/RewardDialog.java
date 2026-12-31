package frontend.dialogs;

import android.content.Context;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import backend.entities.LevelReward;
import backend.gamification.Rules;
import com.example.levelup.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import frontend.viewmodels.LevelViewModel;
import java.util.*;

public final class RewardDialog {
    private RewardDialog() {}

    public static void show(Context c, LevelViewModel vm) {
        List<LevelReward> rewards=vm.data.rewards;
        if(rewards.isEmpty()) {edit(c,vm,null);return;}
        String[] items=new String[rewards.size()];
        for(int i=0;i<items.length;i++) {
            LevelReward reward=rewards.get(i);
            String state=reward.claimed ? "Claimed" : vm.level()>=reward.level ? "Ready to claim" :
                    ((reward.level-1)*Rules.LEVEL_XP-vm.total())+" XP to go";
            items[i]="Lv "+reward.level+" · "+reward.title+"  ("+state+")";
        }
        new MaterialAlertDialogBuilder(c).setTitle("My level rewards")
                .setItems(items,(d,i) -> details(c,vm,rewards.get(i)))
                .setPositiveButton(R.string.add_reward,(d,i) -> edit(c,vm,null))
                .setNegativeButton("Close",null).show();
    }

    private static void details(Context c,LevelViewModel vm,LevelReward r) {
        MaterialAlertDialogBuilder b=new MaterialAlertDialogBuilder(c).setTitle("Level "+r.level)
                .setMessage(r.title+(r.claimed ? "\nAlready claimed" : ""))
                .setNeutralButton("Edit",(d,i) -> edit(c,vm,r)).setNegativeButton("Back",(d,i) -> show(c,vm));
        if(!r.claimed && vm.level()>=r.level)
            b.setPositiveButton("Claim",(d,i) -> vm.claimReward(r.level));
        b.show();
    }

    private static void edit(Context c,LevelViewModel vm,LevelReward r) {
        edit(c,vm,r,0);
    }

    public static void forLevel(Context c,LevelViewModel vm,int level,LevelReward reward) {
        edit(c,vm,reward,level);
    }

    private static void edit(Context c,LevelViewModel vm,LevelReward r,int fixedLevel) {
        View form=LayoutInflater.from(c).inflate(R.layout.reward_editor,new FrameLayout(c),false);
        EditText level=form.findViewById(R.id.targetLevel), title=form.findViewById(R.id.personalTitle);
        int suggested=vm.level()+1;
        for(LevelReward existing:vm.data.rewards) if(existing.level==suggested) suggested++;
        level.setText(String.valueOf(fixedLevel>0 ? fixedLevel : r==null ? suggested : r.level));
        level.setEnabled(fixedLevel==0 && r==null);
        level.setSelectAllOnFocus(true);
        if(r!=null) title.setText(r.title);
        MaterialAlertDialogBuilder builder=new MaterialAlertDialogBuilder(c)
                .setTitle(r==null ? "New level reward" : "Edit reward")
                .setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",null);
        if(r!=null && !r.claimed) builder.setNeutralButton("Remove",(d,i) ->
                new MaterialAlertDialogBuilder(c).setTitle("Remove this reward?").setMessage(r.title)
                    .setPositiveButton("Remove",(dialog,index) -> vm.removeReward(r.level))
                    .setNegativeButton("Cancel",null).show());
        AlertDialog dialog=builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int n;
            try {n=Integer.parseInt(level.getText().toString());}
            catch(NumberFormatException e) {n=0;}
            if(n<1 || n>100000) {level.setError("Enter a level from 1 to 100000");return;}
            if(r==null) for(LevelReward existing:vm.data.rewards) if(existing.level==n) {
                level.setError("Already set. Edit it in My level rewards.");return;
            }
            String label=title.getText().toString().strip();
            if(label.isEmpty()) {title.setError("Name your reward");return;}
            vm.setReward(n,label);
            dialog.dismiss();
        });
    }
}
