package backend.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName="level_rewards")
public class LevelReward {
    @PrimaryKey public int level;
    @NonNull public String title="";
    public boolean claimed;
}
