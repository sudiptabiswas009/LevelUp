package backend.repositories;

import backend.database.AppDatabase;
import backend.entities.*;
import java.util.function.Consumer;

public final class PlayerRepository {
    private final AppDatabase db;
    public PlayerRepository(AppDatabase db) { this.db=db; }

    public void customize(String input,int avatar) {
        String name=input.strip();
        if (name.isEmpty() || name.length()>20 || avatar<0 || avatar>2)
            throw new IllegalArgumentException("Choose a name and character");
        db.runInTransaction(() -> {
            Player p = db.players().get();
            if (p==null) p=new Player();
            p.name=name;
            p.avatar=avatar;
            db.players().save(p);
        });
    }

    public void setReward(int level,String title) {
        String value=title.strip();
        if(level<1 || level>100000 || value.isEmpty() || value.length()>100)
            throw new IllegalArgumentException("Choose a level and enter your reward");
        db.runInTransaction(() -> {
            LevelReward reward=db.players().reward(level);
            if(reward==null) reward=new LevelReward();
            reward.level=level;
            reward.title=value;
            db.players().save(reward);
        });
    }

    public void removeReward(int level) { db.players().removeReward(level); }

    public boolean claimReward(int level) {
        return db.runInTransaction(() -> {
            int xp=db.tasks().taskXp()+db.tasks().bonusXp();
            return db.players().get().game && backend.gamification.Rules.level(xp)>=level
                    && db.players().claim(level)==1;
        });
    }

    public void settings(Consumer<Player> change) {
        db.runInTransaction(() -> {
            Player player=db.players().get();
            change.accept(player);
            db.players().save(player);
        });
    }

    public void journal(long day,Consumer<JournalDay> change) {
        db.runInTransaction(() -> {
            JournalDay entry=db.players().journal(day);
            if (entry==null) throw new IllegalStateException("Reload today's journal");
            change.accept(entry);
            db.players().save(entry);
        });
    }
}
