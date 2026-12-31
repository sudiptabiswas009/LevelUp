package frontend.screens;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import backend.entities.*;
import backend.repositories.DayReport;
import com.example.levelup.R;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static frontend.viewmodels.LevelViewModel.*;

public final class AnalysisFragment extends LevelFragment {
    public AnalysisFragment() {super(R.layout.lu_analysis);}

    @Override public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view,state);
        vm.history().observe(getViewLifecycleOwner(),r -> {
            if(r==null) text(R.id.daySummary,"Could not read history");
            else if(vm.ready() && r.date==vm.reportDate) display(r);
        });
    }

    @Override void bind() {
        click(R.id.historyBack,() -> show(vm.returnTab));
        click(R.id.previousDay,() -> load(vm.reportDate-1));
        click(R.id.nextDay,() -> load(vm.reportDate+1));
        click(R.id.reportDate,() -> {
            LocalDate date=LocalDate.ofEpochDay(vm.reportDate);
            DatePickerDialog picker=new DatePickerDialog(requireContext(),
                    (view,y,m,d) -> load(LocalDate.of(y,m+1,d).toEpochDay()),
                    date.getYear(),date.getMonthValue()-1,date.getDayOfMonth());
            picker.getDatePicker().setMaxDate(System.currentTimeMillis());
            picker.show();
        });
        load(vm.reportDate);
    }

    private void load(long day) {
        day=Math.min(day,vm.data.today);
        text(R.id.reportDate,LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")));
        v(R.id.nextDay).setEnabled(day<vm.data.today);
        this.<LinearLayout>v(R.id.dayItems).removeAllViews();
        text(R.id.daySummary,"Loading…");
        text(R.id.dayDetails,"");
        bar(R.id.dayRate,0);
        vm.analyze(day);
    }

    private void entry(String title,String detail,int color) {
        LinearLayout list=v(R.id.dayItems);
        View card=getLayoutInflater().inflate(R.layout.analysis_entry,list,false);
        ((TextView)card.findViewById(R.id.entryTitle)).setText(title);
        TextView sub=card.findViewById(R.id.entryDetail);
        sub.setText(detail);
        sub.setTextColor(requireContext().getColor(color));
        list.addView(card);
    }

    private void display(DayReport report) {
        int all=report.tasks.size();
        int rate=percent(report.completed,all);
        text(R.id.daySummary,all==0 ? "No tasks planned" : report.completed+" of "+all+" done");
        bar(R.id.dayRate,rate);
        StringJoiner summary=new StringJoiner("  ·  ");
        if(all>0) summary.add(rate+"% complete");
        if(vm.game) summary.add("+"+report.xp+" XP");
        if(report.journal!=null && report.journal.mood>=0)
            summary.add("Mood  "+new String[]{"Great","Okay","Low","Tired"}[report.journal.mood]);
        StringJoiner skills=new StringJoiner("   ·   ");
        for(int i=0;i<4;i++) if(report.skills[i]>0) skills.add(SKILLS[i]+"  "+report.skills[i]);
        text(R.id.dayDetails,summary+(skills.length()>0 ? "\n"+skills : ""));
        this.<LinearLayout>v(R.id.dayItems).removeAllViews();
        for(TaskDay t:report.tasks) {
            String status=t.done ? "Completed" : report.date==vm.data.today ? "Still open" : "Not completed";
            if(t.done && t.completedAt!=0)
                status+=" "+android.text.format.DateFormat.getTimeFormat(requireContext()).format(new Date(t.completedAt));
            entry(t.name,status+"  ·  "+SKILLS[t.skill]+(vm.game && t.done ? "  ·  +"+t.reward+" XP" : ""),
                    t.done ? R.color.lu_green : R.color.lu_muted);
        }
        if(vm.game) for(Bonus b:report.bonuses) {
            String name=b.event.startsWith("boss:") ? "Weekly boss" :
                    b.event.startsWith("focus:") ? "Focus sprint" : "Daily chest";
            entry(name,"Bonus  ·  +"+b.xp+" XP",R.color.lu_gold_text);
        }
        if(all==0 && (!vm.game || report.bonuses.isEmpty()))
            entry("No task activity","Tap the date to explore another day.",R.color.lu_muted);
    }
}
