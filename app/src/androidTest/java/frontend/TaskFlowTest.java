package frontend;

import com.example.levelup.R;
import android.os.SystemClock;
import androidx.lifecycle.ViewModelProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import backend.database.TestStore;
import frontend.viewmodels.LevelViewModel;
import org.junit.*;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class TaskFlowTest {
    private final TestStore store=new TestStore();
    private ActivityScenario<MainActivity> session;

    private void settle() {
        long limit=SystemClock.uptimeMillis()+15000;
        boolean[] idle={false};
        do {
            session.onActivity(a -> idle[0]=new ViewModelProvider(a).get(LevelViewModel.class).pending==0);
            if (idle[0]) return;
            SystemClock.sleep(30);
        } while(SystemClock.uptimeMillis()<limit);
        fail("Timed out waiting for the Room snapshot");
    }

    @Before public void start() {
        store.open();
        session=ActivityScenario.launch(MainActivity.class);
        settle();
        onView(withId(R.id.rename)).perform(replaceText("River"),closeSoftKeyboard());
        onView(withText("Start")).perform(click());
        settle();
        onView(withId(R.id.player)).check(matches(withText("River")));
        onView(withId(R.id.count)).check(matches(withText("0 of 0 done")));
        onView(withId(R.id.xp)).check(matches(withText("0 / 500 XP")));
    }

    @After public void close() {
        if(session!=null) session.close();
        store.close();
    }

    @Test public void focusPauseAndDailyReward() {
        session.onActivity(a -> {
            LevelViewModel vm=new ViewModelProvider(a).get(LevelViewModel.class);
            vm.reset(0);
            vm.toggle(10);
            vm.toggle(10010);
            assertEquals(290000,vm.left);
            vm.toggle(50000);
            assertTrue(vm.tick(340000));
            vm.toggle(400000);
            assertTrue(vm.tick(700000));
        });
        settle();
        onView(withId(R.id.xp)).check(matches(withText("20 / 500 XP")));
    }

    @Test public void restoreScreenAndTaskState() {
        onView(withId(R.id.claim)).perform(scrollTo(),click());
        settle();
        onView(withId(R.id.tab1)).perform(click());
        onView(withId(R.id.comeback)).perform(scrollTo(),click());
        settle();
        onView(withContentDescription("Complete One small step")).perform(scrollTo(),click());
        settle();
        onView(withId(R.id.tab3)).perform(click());
        onView(withId(R.id.period0)).perform(click());
        session.recreate();
        settle();
        onView(withId(R.id.totals)).check(matches(withText("1 of 1 tasks done")));
        onView(withId(R.id.tab4)).perform(click());
        onView(withId(R.id.game)).perform(scrollTo(),click());
        settle();
        session.close();
        session=ActivityScenario.launch(MainActivity.class);
        settle();
        onView(withContentDescription("Complete One small step")).check(matches(isChecked()));
        onView(withId(R.id.stats)).check(matches(withEffectiveVisibility(Visibility.GONE)));
        onView(withId(R.id.tab4)).perform(click());
        onView(withId(R.id.game)).check(matches(isNotChecked()));
    }

    @Test public void createEditCancelCompleteArchive() {
        onView(withId(R.id.tab2)).perform(click());
        onView(withId(R.id.name)).perform(replaceText("Journal"),closeSoftKeyboard());
        onView(withId(R.id.tab1)).perform(click());
        onView(withId(R.id.tab2)).perform(click());
        onView(withId(R.id.name)).check(matches(withText("Journal")));
        onView(withId(R.id.save)).perform(scrollTo(),click());
        settle();
        onView(withId(R.id.count)).check(matches(withText("0 of 1 done")));
        onView(withText("Journal")).perform(scrollTo(),click());
        onView(withId(R.id.name)).perform(replaceText("Evening journal"),closeSoftKeyboard());
        onView(withId(R.id.save)).perform(scrollTo(),click());
        settle();
        onView(withContentDescription("Complete Evening journal")).perform(scrollTo(),click());
        settle();
        onView(withId(R.id.count)).check(matches(withText("1 of 1 done")));
        onView(withText("Evening journal")).perform(scrollTo(),click());
        onView(withId(R.id.cancel)).perform(scrollTo(),click());
        onView(withText("Evening journal")).perform(scrollTo(),click());
        onView(withId(R.id.delete)).perform(scrollTo(),click());
        onView(withText("Archive")).perform(click());
        settle();
        onView(withId(R.id.count)).check(matches(withText("0 of 0 done")));
        onView(withId(R.id.xp)).check(matches(withText("40 / 500 XP")));
        onView(withId(R.id.tab3)).perform(click());
        onView(withId(R.id.totals)).check(matches(withText("1 of 1 tasks done")));
    }
}
