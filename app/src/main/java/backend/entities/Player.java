package backend.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "player")
public class Player {
    @PrimaryKey public int id = 1;
    @NonNull public String name = "";
    public int avatar;
    public boolean minimum, exam, reminders = true, sound = true, haptic = true, game = true;
}
