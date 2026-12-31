package frontend.screens;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ScrollView;
import androidx.appcompat.app.AlertDialog;
import backend.entities.LevelReward;
import backend.gamification.Rules;
import com.example.levelup.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import frontend.dialogs.RewardDialog;
import frontend.views.TrailView;

public final class LevelMapFragment extends LevelFragment {
    private static final int LIMIT=100000;
    private int first, position=-1;
    private boolean initialized;

    public LevelMapFragment() {super(R.layout.lu_level_map);}

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if(state!=null) {
            first=state.getInt("first");
            position=state.getInt("scroll",-1);
        }
    }

    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("first",first);
        if(getView()!=null) state.putInt("scroll",v(R.id.trailScroll).getScrollY());
    }

    @Override void bind() {
        text(R.id.trailXp,getString(R.string.map_level,vm.level())+"   ·   "+
                getString(R.string.map_status,vm.total()%Rules.LEVEL_XP,Rules.LEVEL_XP));
        click(R.id.trailBack,() -> show(vm.returnTab));
        click(R.id.myLevel,() -> navigate(vm.level()));
        click(R.id.prevRegion,() -> navigate(first-1));
        click(R.id.nextRegion,() -> navigate(first+TrailView.COUNT));
        click(R.id.jumpToLevel,this::jump);
        if(!initialized) {
            initialized=true;
            if(first==0) first=start(vm.level());
            render();
            center(first<=vm.level() && vm.level()<first+TrailView.COUNT ? vm.level() : first,position);
        } else render();
    }

    private int start(int level) {
        return ((Math.min(LIMIT,level)-1)/TrailView.COUNT)*TrailView.COUNT+1;
    }

    private void navigate(int level) {
        if(level<1 || level>LIMIT) return;
        first=start(level);
        render();
        center(level,-1);
    }

    private void center(int level,int scrollY) {
        ScrollView scroll=v(R.id.trailScroll);
        TrailView trail=v(R.id.trail);
        int index=level-first;
        scroll.post(() -> scroll.scrollTo(0,scrollY>=0 ? scrollY :
                Math.max(0,trail.getChildAt(index).getTop()-scroll.getHeight()/2)));
    }

    private void render() {
        TrailView trail=v(R.id.trail);
        trail.show(first,vm.level(),AVATAR[vm.avatar],vm.data.rewards,this::details);
        text(R.id.trailRange,getString(R.string.map_range,first,first+TrailView.COUNT-1));
        v(R.id.jumpToLevel).setContentDescription(getString(R.string.map_jump)+", "+
                getString(R.string.map_range,first,first+TrailView.COUNT-1));
        enable(R.id.prevRegion,first>1);
        enable(R.id.nextRegion,first+TrailView.COUNT<=LIMIT);
    }

    private void enable(int id,boolean value) {
        View button=v(id);
        button.setEnabled(value);
        button.setAlpha(value ? 1f : .25f);
    }

    private void jump() {
        EditText field=new EditText(requireContext());
        field.setInputType(InputType.TYPE_CLASS_NUMBER);
        field.setHint("1 – "+LIMIT);
        int margin=(int)(24*getResources().getDisplayMetrics().density);
        AlertDialog dialog=new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.map_jump)
                .setPositiveButton("Go",null).setNegativeButton("Cancel",null).create();
        dialog.setView(field,margin,0,margin,0);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            int level;
            try {level=Integer.parseInt(field.getText().toString());}
            catch(NumberFormatException error) {level=0;}
            if(level<1 || level>LIMIT) {field.setError("Enter 1 to "+LIMIT); return;}
            navigate(level);
            dialog.dismiss();
        });
    }

    private void details(int level,LevelReward reward) {
        int target=(level-1)*Rules.LEVEL_XP;
        boolean unlocked=level<=vm.level();
        String message=level<vm.level() ? "Level completed" : level==vm.level()
                ? "You’re here  ·  "+(Rules.LEVEL_XP-vm.total()%Rules.LEVEL_XP)+" XP to the next level"
                : (target-vm.total())+" more XP to unlock";
        if(reward!=null) message+="\n\n"+reward.title+(reward.claimed ? "\nClaimed" : unlocked ? "\nReady to claim" : "");
        MaterialAlertDialogBuilder box=new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.map_target,level,target)).setMessage(message)
                .setNegativeButton("Close",null);
        if(reward!=null && unlocked && !reward.claimed) {
            box.setPositiveButton("Claim",(d,i) -> vm.claimReward(level));
            box.setNeutralButton("Edit",(d,i) -> RewardDialog.forLevel(requireContext(),vm,level,reward));
        } else box.setPositiveButton(reward==null ? "Set reward" : "Edit reward",
                (d,i) -> RewardDialog.forLevel(requireContext(),vm,level,reward));
        box.show();
    }
}
