package frontend.dialogs;

import android.content.Context;
import android.view.View;
import android.view.LayoutInflater;
import android.widget.ScrollView;
import android.widget.EditText;
import com.example.levelup.R;
import frontend.viewmodels.LevelViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public final class CharacterDialog {
    private CharacterDialog() {}

    public static androidx.appcompat.app.AlertDialog show(Context context, LevelViewModel vm, boolean setup) {
        ScrollView scroll=new ScrollView(context);
        View form=LayoutInflater.from(context).inflate(R.layout.character,scroll,false);
        EditText name=form.findViewById(R.id.rename);
        name.setText(vm.player);
        name.setSelectAllOnFocus(true);
        int[] buttons={R.id.pick0,R.id.pick1,R.id.pick2};
        int[] selected={vm.avatar};
        for(int i=0;i<3;i++) {
            int index=i;
            form.findViewById(buttons[i]).setOnClickListener(view -> {
                selected[0]=index;
                for(int j=0;j<3;j++) {
                    View pick=form.findViewById(buttons[j]);
                    pick.setSelected(j==index);
                    pick.setBackgroundResource(j==index ? R.drawable.lu_gold : R.drawable.lu_panel);
                }
            });
        }
        form.findViewById(buttons[vm.avatar]).performClick();
        scroll.addView(form);

        MaterialAlertDialogBuilder builder=new MaterialAlertDialogBuilder(context)
                .setTitle(setup ? "Welcome to LevelUp" : "Character")
                .setView(scroll).setCancelable(!setup)
                .setPositiveButton(setup ? "Start" : "Save",null);
        if(!setup) builder.setNegativeButton("Cancel",null);
        androidx.appcompat.app.AlertDialog dialog=builder.show();
        dialog.getButton(-1).setOnClickListener(v -> {
            String value=name.getText().toString().strip();
            if(value.isEmpty()) {
                name.setError("Enter your name");
                name.requestFocus();
                return;
            }
            vm.customize(value,selected[0]);
            dialog.dismiss();
        });
        return dialog;
    }
}
