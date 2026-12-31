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
    @Query("SELECT * FROM level_rewards ORDER BY level") java.util.List<LevelReward> rewards();
    @Query("SELECT * FROM level_rewards WHERE level=:level") LevelReward reward(int level);
    @Upsert void save(LevelReward reward);
    @Query("DELETE FROM level_rewards WHERE level=:level AND claimed=0") void removeReward(int level);
    @Query("UPDATE level_rewards SET claimed=1 WHERE level=:level AND claimed=0") int claim(int level);
}
