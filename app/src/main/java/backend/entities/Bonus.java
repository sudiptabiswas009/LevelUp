package backend.entities;

import androidx.annotation.NonNull;
import androidx.room.*;

@Entity(tableName = "bonuses")
public class Bonus {
    @NonNull @PrimaryKey public String event = "";
    public long day;
    public int xp;
}
