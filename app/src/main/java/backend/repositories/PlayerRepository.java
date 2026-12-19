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
