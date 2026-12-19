package backend.database;

import androidx.room.Room;
import androidx.test.platform.app.InstrumentationRegistry;

public final class TestStore {
    private AppDatabase previous;
    public void open() {
        previous=AppDatabase.instance;
        AppDatabase.instance=Room.inMemoryDatabaseBuilder(
                InstrumentationRegistry.getInstrumentation().getTargetContext(),AppDatabase.class).build();
    }
    public void close() {
        AppDatabase.instance.close();
        AppDatabase.instance=previous;
    }
}
