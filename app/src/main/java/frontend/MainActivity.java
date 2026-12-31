package frontend;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.WindowCompat;
import androidx.lifecycle.ViewModelProvider;
import com.example.levelup.R;
import frontend.screens.LevelFragment;
import backend.notifications.ReminderScheduler;
import androidx.activity.result.contract.ActivityResultContracts;
import android.content.Intent;
import android.provider.Settings;
import frontend.screens.HomeFragment;
import frontend.screens.VocabularyFragment;
import frontend.screens.AddTaskFragment;
import frontend.screens.ProgressFragment;
import frontend.screens.ProfileFragment;
import frontend.viewmodels.LevelViewModel;
import backend.entities.Task;
import frontend.dialogs.CharacterDialog;
import com.google.android.material.snackbar.Snackbar;

public final class MainActivity extends AppCompatActivity {
    private static final int[] TABS = {R.id.tab0,R.id.tab1,R.id.tab2,R.id.tab3,R.id.tab4};
    private static final int[] ICON = {R.id.icon0,R.id.icon1,R.id.icon2,R.id.icon3,R.id.icon4};
    private static final int[] CAPTION = {R.id.caption0,R.id.caption1,R.id.caption2,R.id.caption3,R.id.caption4};
    private LevelViewModel vm;
    private Snackbar feedback;
    private androidx.appcompat.app.AlertDialog setup;
    private final Runnable dateCheck = new Runnable() {
        @Override public void run() {
            vm.checkDate();
            handler.postDelayed(this,30000);
        }
    };
    private ViewGroup content;
    private SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final OnBackPressedCallback back = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { show(vm.tab>=5 ? vm.returnTab : 0); }
    };

    @Override protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("levelup_ui_preview", MODE_PRIVATE);
        if (prefs.contains("dark")) getDelegate().setLocalNightMode(prefs.getBoolean("dark",false)
            ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(state);
        vm = new ViewModelProvider(this).get(LevelViewModel.class);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        ReminderScheduler.channels(this);
        View root = findViewById(R.id.main);
        boolean light = !getResources().getConfiguration().isNightModeActive();
        WindowCompat.getInsetsController(getWindow(),root).setAppearanceLightStatusBars(light);
        WindowCompat.getInsetsController(getWindow(),root).setAppearanceLightNavigationBars(light);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
        content = findViewById(R.id.content);
        for (int i=0; i<5; i++) {
            int tab = i;
            findViewById(TABS[i]).setOnClickListener(v -> show(tab));
        }
        getOnBackPressedDispatcher().addCallback(this,back);

        LevelFragment restored = screen();
        if (restored != null) select(Integer.parseInt(restored.getTag()));
        vm.updates().observe(this, remaining -> render());
    }

    private void render() {
        if (getSupportFragmentManager().isStateSaved() || vm.pending>0) return;
        if (vm.error!=null) {
            String error=vm.error;
            vm.error=null;
            if(!vm.ready()) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                    .setTitle("LevelUp").setMessage(error).setCancelable(false)
                    .setPositiveButton("Retry",(dialog,i) -> vm.refresh()).show();
                return;
            }
            note(error);
        }
        if (!vm.ready()) {
            if(setup==null || !setup.isShowing()) setup=CharacterDialog.show(this,vm,true);
            return;
        }
        if(setup!=null) {setup.dismiss(); setup=null;}
        if(vm.goHome) {
            vm.goHome=false;
            Task saved=vm.find(vm.saved);
            if(saved!=null) showSaved(saved);
            else show(0);
        } else if(screen()==null) show(vm.tab);
        else screen().refresh();
        if(getIntent().hasExtra("taskId")) openNotification(getIntent());
        if(vm.celebration!=null) {
            android.widget.Toast.makeText(this,vm.celebration,android.widget.Toast.LENGTH_SHORT).show();
            vm.celebration=null;
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if(vm.ready() && !getSupportFragmentManager().isStateSaved()) openNotification(intent);
    }

    private void openNotification(Intent intent) {
        int id=intent.getIntExtra("taskId",0);
        intent.removeExtra("taskId");
        if(vm.saving) return;
        Task t=vm.find(id);
        if(t==null || (vm.minimum && !t.essential)) show(0);
        else showSaved(t);
    }

    private final androidx.activity.result.ActivityResultLauncher<String> permission=
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                vm.syncReminders();
                vm.refresh();
                note(granted ? "Notifications allowed" : "Notifications are off. You can allow them in Profile.");
            });

    public void enableReminders() {
        if(!vm.notify) vm.setting(p -> p.reminders=true);
        if(!ReminderScheduler.allowed(this) && (!prefs.getBoolean("asked",false) ||
                shouldShowRequestPermissionRationale(android.Manifest.permission.POST_NOTIFICATIONS))) {
            prefs.edit().putBoolean("asked",true).apply();
            permission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
        } else {
            startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        }
    }
    public void alarmSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    android.net.Uri.parse("package:"+getPackageName())));
        } catch(android.content.ActivityNotFoundException error) {
            note("Precise reminder settings are unavailable on this device.");
        }
    }
    @Override protected void onResume() {
        super.onResume();
        if(vm.ready() && vm.pending==0) vm.refresh();
    }

    private LevelFragment screen() {
        return (LevelFragment) getSupportFragmentManager().findFragmentById(R.id.content);
    }

    public void setDark(boolean dark) {
        prefs.edit().putBoolean("dark",dark).apply();
        getDelegate().setLocalNightMode(dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public void note(String value) {
        if(feedback!=null) feedback.dismiss();
        feedback=Snackbar.make(content,value,Snackbar.LENGTH_SHORT).setAnchorView(findViewById(TABS[0]));
        feedback.show();
    }

    public void show(int tab) {
        if(!vm.ready() || vm.saving) return;
        if(feedback!=null) {feedback.dismiss();feedback=null;}
        LevelFragment next;
        switch (tab) {
            case 0: next = new HomeFragment(); break;
            case 1: next = new VocabularyFragment(); break;
            case 2: next = new AddTaskFragment(); break;
            case 3: next = new ProgressFragment(); break;
            case 4: next = new ProfileFragment(); break;
            case 5:
                if(vm.tab!=5) vm.returnTab=vm.tab;
                next = new frontend.screens.AnalysisFragment();
                break;
            case 6:
                if(!vm.game) return;
                if(vm.tab<5) vm.returnTab=vm.tab;
                next = new frontend.screens.LevelMapFragment();
                break;
            default: throw new IllegalArgumentException("Unknown tab " + tab);
        }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(content.getWindowToken(),0);
        getSupportFragmentManager().beginTransaction()
            .replace(R.id.content, next, String.valueOf(tab)).commitNow();
        select(tab);
    }

    public void showSaved(Task task) {
        show(0);
        ((HomeFragment) screen()).highlight(task);
    }

    private void select(int tab) {
        vm.tab = tab;
        back.setEnabled(tab != 0);
        for (int i=0; i<5; i++) {
            boolean active = i == (tab>=5 ? 3 : tab);
            View item = findViewById(TABS[i]);
            item.setSelected(active);
            item.setBackgroundResource(active ? R.drawable.lu_nav_selected : R.drawable.lu_transparent);
            int shade = getColor(active ? R.color.lu_purple : R.color.lu_muted);
            ((ImageView)findViewById(ICON[i])).setColorFilter(i == 2 ? getColor(R.color.lu_ink) : shade);
            ((TextView)findViewById(CAPTION[i])).setTextColor(shade);
        }
    }

    public void toggleFocus() {
        vm.toggle(SystemClock.elapsedRealtime());
        handler.removeCallbacks(clock);
        clock.run();
    }

    private final Runnable clock = new Runnable() {
        @Override public void run() {
            boolean finished = vm.tick(SystemClock.elapsedRealtime());
            LevelFragment active = screen();
            if (active != null && active.getView() != null) active.onFocusTick(finished);
            if (finished) note("Focus session complete");
            if (vm.running()) handler.postDelayed(this,500);
        }
    };

    @Override protected void onStart() { super.onStart(); clock.run(); dateCheck.run(); }
    @Override protected void onStop() { handler.removeCallbacks(clock); handler.removeCallbacks(dateCheck); super.onStop(); }
}
