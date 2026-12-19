package backend.dao;

import androidx.room.*;
import backend.entities.*;

@Dao
public interface PlayerDao {
    @Query("SELECT * FROM player WHERE id = 1") Player get();
    @Upsert void save(Player value);
    @Query("SELECT MAX(day) FROM journal WHERE day<=:day") Long lastVisit(long day);
    @Query("SELECT * FROM journal WHERE day=:day") JournalDay journal(long day);
    @Upsert void save(JournalDay day);
}
