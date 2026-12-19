package backend;

import backend.entities.Task;
import backend.gamification.Rules;
import org.junit.Test;
import java.time.LocalDate;
import static org.junit.Assert.*;

public class RulesTest {
    @Test public void newPlayerAndLevelBoundary() {
        assertEquals(1, Rules.level(0));
        assertEquals(1, Rules.level(499));
        assertEquals(2, Rules.level(500));
        assertEquals(2, Rules.skillLevel(100));
        assertEquals(0, Rules.health(6));
        assertTrue(Rules.validReward(100));
        assertFalse(Rules.validReward(15));
    }
    @Test public void restDayAndFreshStart() {
        java.util.List<Long> dates=java.util.Arrays.asList(9L,7L,6L,5L,4L,3L,2L,1L);
        assertEquals(8,Rules.streak(dates,9).count);
        assertFalse(Rules.streak(dates,9).shield);
        assertEquals(0,Rules.streak(dates,11).count);
        assertTrue(Rules.streak(dates.subList(1,8),8).shield);
        assertEquals(0,Rules.streak(java.util.Collections.emptyList(),11).count);
    }
    @Test public void weekdaysAcrossYearBoundary() {
        long monday = LocalDate.of(2025,12,29).toEpochDay();
        Task t = new Task();
        t.createdDay=monday;
        t.days[6]=true;
        assertFalse(t.scheduled(monday-1));
        assertFalse(t.scheduled(monday));
        assertTrue(t.scheduled(monday+6));
        assertEquals(monday,Rules.monday(monday+6));
        assertEquals(monday+7,Rules.monday(monday+7));
        Task copy = new Task(t);
        copy.days[6]=false;
        assertTrue(t.days[6]);
    }
}
