package backend.repositories;

import backend.dao.TaskDao;
import backend.database.AppDatabase;
import backend.entities.*;
import backend.gamification.*;
import java.util.List;
import java.util.HashSet;

public final class TaskRepository {
    private final AppDatabase db;
    private final TaskDao dao;

    public TaskRepository(AppDatabase db) {
        this.db=db;
        dao=db.tasks();
    }

    // Fill gaps before changing any definition. Past rows are never rebuilt from edited tasks.
    private void prepare(long day) {
        Long last=db.players().lastVisit(day);
        if(last!=null && last==day) return;
        List<Task> tasks=dao.active(day);
        long start=last==null ? day : Math.max(last+1,day-29);
        for(Task t:tasks) {
            for(long date=start;date<=day;date++) if(t.scheduled(date)) plan(t,date);
        }
        JournalDay entry=new JournalDay();
        entry.day=day;
        db.players().save(entry);
    }

    private void plan(Task t,long day) {
        TaskDay row=new TaskDay();
        row.taskId=t.id;
        row.day=day;
        row.name=t.name;
        row.skill=t.skill;
        dao.insert(row);
    }

    public Progress load(long day) {
        return db.runInTransaction(() -> {
            Player p=db.players().get();
            if(p==null) return null;
            prepare(day);
            List<Task> tasks=dao.active(day);
            java.util.Map<Integer,TaskDay> rows=new java.util.HashMap<>();
            for(TaskDay row:dao.days(day,day)) rows.put(row.taskId,row);
            for(Task t:tasks) {
                TaskDay row=rows.get(t.id);
                t.due=row!=null && (row.done || t.scheduled(day));
                t.done=t.due && row.done;
                if(t.done) t.earned=row.reward;
            }
            return new Progress(dao,p,db.players().journal(day),tasks,day);
        });
    }

    public int save(Task input,long day) {
        Task t=new Task(input);
        t.name=t.name.strip();
        if (t.name.isEmpty() || t.skill<0 || t.skill>=4 || !Rules.validReward(t.xp)
                || t.hour<0 || t.hour>23 || t.minute<0 || t.minute>59 || t.days.length!=7)
            throw new IllegalArgumentException("Invalid task details");
        return db.runInTransaction(() -> {
            if(db.players().get()==null) throw new IllegalStateException("Set up your profile first");
            prepare(day);
            HashSet<Integer> visited=new HashSet<>();
            for(int parent=t.stack;parent!=0;) {
                Task other=dao.get(parent);
                if(other==null || parent==t.id || !visited.add(parent))
                    throw new IllegalArgumentException("Choose a different previous habit");
                parent=other.stack;
            }
            t.archived=false;
            if(t.id==0) {
                t.createdDay=day;
                t.id=(int)dao.add(t);
            } else {
                Task old=dao.get(t.id);
                if(old==null) throw new IllegalArgumentException("Task already archived");
                // Changing a routine into a one-time task starts a new schedule.
                // Earlier completions still belong to the same task and keep their credit.
                t.createdDay=old.repeats() && !t.repeats() ? day : old.createdDay;
                t.questKey=old.questKey;
                dao.update(t);
                dao.removePlan(t.id,day);
            }
            if(t.scheduled(day)) plan(t,day);
            else dao.removeCancelled(t.id,day);
            return t.id;
        });
    }

    public void archive(int id,long day) {
        db.runInTransaction(() -> {
            prepare(day);
            Task t=dao.get(id);
            if(t==null) return;
            t.archived=true;
            dao.update(t);
            dao.detach(id);
            dao.removeCancelled(id,day);
        });
    }

    public void check(int id,long day,boolean done) {
        db.runInTransaction(() -> {
            prepare(day);
            Task task=dao.get(id);
            TaskDay row=dao.on(id,day);
            if(task==null || row==null || (!row.done && !task.scheduled(day))) return;
            Rewards.complete(dao,db.players().get(),task,row,done);
            if(!done && !task.scheduled(day)) dao.removeCancelled(id,day);
        });
    }

    public void claim(long day,boolean sprint) {
        db.runInTransaction(() -> Rewards.daily(dao,db.players().get(),day,sprint));
    }

    public void accept(boolean fresh,long day) {
        db.runInTransaction(() -> {
            Player p=db.players().get();
            Task t=Rewards.mission(fresh,day);
            if(p.game && !p.exam && dao.quest(t.questKey)==null) save(t,day);
        });
    }
}
