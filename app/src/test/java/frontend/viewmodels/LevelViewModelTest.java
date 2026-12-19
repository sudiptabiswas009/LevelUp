package frontend.viewmodels;

import org.junit.Test;
import static org.junit.Assert.*;

public class LevelViewModelTest {
    @Test public void noTasksAndRoundedPercentages() {
        assertEquals(0, LevelViewModel.percent(0,0));
        assertEquals(33, LevelViewModel.percent(1,3));
        assertEquals(100, LevelViewModel.percent(3,3));
    }
}
