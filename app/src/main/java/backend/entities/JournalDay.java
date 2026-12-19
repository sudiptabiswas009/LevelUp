package backend.entities;

import androidx.room.*;

@Entity(tableName = "journal")
public class JournalDay {
    @PrimaryKey public long day;
    public int mood = -1;
    public boolean tipHidden;
}
