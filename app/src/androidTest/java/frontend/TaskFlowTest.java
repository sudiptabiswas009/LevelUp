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

    private String firstWord() {
        String[] name={null};
        session.onActivity(a -> {
            android.widget.ListView list=a.findViewById(R.id.wordList);
            assertEquals(630,list.getCount());
            java.util.Set<String> unique=new java.util.HashSet<>();
            for(int i=0;i<list.getCount();i++) {
                frontend.viewmodels.VocabularyViewModel.Entry entry=
                        (frontend.viewmodels.VocabularyViewModel.Entry)list.getItemAtPosition(i);
                if(i==0) name[0]=entry.word;
                assertTrue(unique.add(entry.word));
            }
        });
        return name[0];
    }

    @Test public void shuffledLibraryCountsOnlyUserReads() {
        onView(withId(R.id.caption1)).check(matches(withText("Words")));
        onView(withId(R.id.tab1)).perform(click());
        waitForWords();
        String initial=firstWord();
        onView(withId(R.id.shuffleWords)).perform(click());
        String shuffled=firstWord();
        assertNotEquals(initial,shuffled);
        onView(withId(R.id.wordSearch)).perform(replaceText("Upkeep, servicing"),closeSoftKeyboard());
        onView(withText("Maintenance")).perform(click());
        onView(withId(R.id.cardReads)).check(matches(withText("Read 1 time")));
        session.recreate();
        settle();
        onView(withId(R.id.cardReads)).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog())
                .check(matches(withText("Read 1 time")));
        onView(withText("Done")).perform(click());
        onView(withText("Maintenance")).perform(click());
        onView(withId(R.id.cardReads)).check(matches(withText("Read 2 times")));
        onView(withText("Done")).perform(click());
        onView(withId(R.id.wordSearch)).perform(replaceText(""),closeSoftKeyboard());
        assertEquals(shuffled,firstWord());
        onView(withId(R.id.tab0)).perform(click());
        onView(withId(R.id.tab1)).perform(click());
        waitForWords();
        onView(withId(R.id.wordSearch)).perform(replaceText("Upkeep, servicing"),closeSoftKeyboard());
        onView(withText("Read 2 times")).check(matches(isDisplayed()));
        onView(withText("Maintenance")).perform(click());
        onView(withId(R.id.cardReads)).check(matches(withText("Read 3 times")));
        onView(withId(R.id.cardKnown)).check(matches(isNotChecked()));
        onView(withText("Done")).perform(click());
        onView(withId(R.id.tab0)).perform(click());
        onView(withId(R.id.duration0)).perform(scrollTo(),click());
        onView(withId(R.id.start)).perform(scrollTo(),click());
        onView(withId(R.id.start)).check(matches(withText("Pause"))).perform(click());
        onView(withId(R.id.reset)).perform(click());
        onView(withId(R.id.clock)).check(matches(withText("05:00")));
    }

    @Test public void vocabularySearchPracticeAndProgress() {
        onView(withId(R.id.openVocabulary)).perform(scrollTo(),click());
        waitForWords();
        checkVocabulary();
    }

    private void waitForWords() {
        long limit=SystemClock.uptimeMillis()+10000;
        boolean[] loaded={false};
        do {
            session.onActivity(a -> loaded[0]=a.findViewById(R.id.practiceWords).isEnabled());
            if(loaded[0]) break;
            SystemClock.sleep(40);
        } while(SystemClock.uptimeMillis()<limit);
        assertTrue(loaded[0]);
    }

    private void checkVocabulary() {
        onView(withId(R.id.wordCount)).check(matches(withText("630 words")));
        onView(withId(R.id.wordSet)).perform(click());
        onView(withText("Set 1")).perform(click());
        onView(withId(R.id.wordCount)).check(matches(withText("30 words")));
        onView(withId(R.id.wordTopic)).perform(click());
        onView(withText("Home & Daily Life")).perform(click());
        onView(withId(R.id.wordCount)).check(matches(withText("3 words")));
        onView(withId(R.id.wordSearch)).perform(replaceText("LODGING"),closeSoftKeyboard());
        onView(withId(R.id.wordCount)).check(matches(withText("1 word")));
        onView(withId(R.id.practiceWords)).perform(click());
        onView(withId(R.id.cardWord)).check(matches(withText("Accommodation")));
        onView(withId(R.id.cardAnswer)).check(matches(withEffectiveVisibility(Visibility.GONE)));
        onView(withId(R.id.cardReads)).check(matches(withText("Unread")));
        onView(withText("Show answer")).perform(click());
        onView(withId(R.id.cardReads)).check(matches(withText("Read 1 time")));
        onView(withId(R.id.cardSynonyms)).check(matches(withText("Lodging, housing")));
        onView(withId(R.id.cardKnown)).perform(scrollTo(),click());
        session.recreate();
        settle();
        onView(withId(R.id.cardKnown)).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog())
                .check(matches(isChecked()));
        onView(withText("Done")).perform(click());
        onView(withId(R.id.learnedTotal)).check(matches(withText("1 of 630 learned")));
        onView(withId(R.id.wordSearch)).perform(replaceText("wholesome"),closeSoftKeyboard());
        onView(withId(R.id.practiceWords)).check(matches(isNotEnabled()));
        onView(withId(R.id.clearWords)).perform(click());
        onView(withId(R.id.wordSearch)).perform(replaceText("wholesome"),closeSoftKeyboard());
        onView(withText("Wholesome")).perform(click());
        onView(withId(R.id.cardTopic)).check(matches(withText("Set 21 · Food & Eating Out")));
        onView(withId(R.id.cardReads)).check(matches(withText("Read 1 time")));
        onView(withId(R.id.cardExample)).check(matches(withText("Her mother always cooked wholesome meals for the family.")));
        onView(withText("Done")).perform(click());
        onView(withId(R.id.wordsBack)).perform(click());
        onView(withId(R.id.openVocabulary)).perform(scrollTo(),click());
        waitForWords();
        onView(withId(R.id.wordStatus)).perform(click());
        onView(withText("Learned")).perform(click());
        onView(withId(R.id.wordCount)).check(matches(withText("1 word")));
        onView(withText("Accommodation")).perform(click());
        onView(withId(R.id.cardReads)).check(matches(withText("Read 2 times")));
        onView(withId(R.id.cardKnown)).perform(scrollTo(),click());
        onView(withText("Done")).perform(click());
        onView(withId(R.id.learnedTotal)).check(matches(withText("0 of 630 learned")));
        androidx.test.espresso.Espresso.pressBack();
        onView(withId(R.id.player)).check(matches(withText("River")));
    }

    @Test public void levelMapHasIndependentGatedRewards() {
        onView(withId(R.id.hero)).perform(scrollTo(),click());
        onView(withContentDescription("Level 2, locked")).perform(scrollTo(),click());
        onView(withText("Set reward")).perform(click());
        onView(withId(R.id.targetLevel)).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog())
                .check(matches(withText("2"))).check(matches(isNotEnabled()));
        onView(withId(R.id.personalTitle)).perform(replaceText("Movie night"),closeSoftKeyboard());
        onView(withText("Save")).perform(click());
        settle();
        onView(withContentDescription("Level 2, locked, Movie night")).perform(scrollTo(),click());
        onView(withText("Claim")).check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist());
        onView(withText("Close")).perform(click());
        onView(withId(R.id.nextRegion)).perform(click());
        onView(withContentDescription("Level 21, locked")).perform(scrollTo(),click());
        onView(withText("Set reward")).perform(click());
        onView(withId(R.id.targetLevel)).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog())
                .check(matches(withText("21")));
        onView(withId(R.id.personalTitle)).perform(replaceText("Hiking trip"),closeSoftKeyboard());
        onView(withText("Save")).perform(click());
        settle();
        session.recreate();
        settle();
        onView(withContentDescription("Level 21, locked, Hiking trip")).check(matches(isDisplayed()));
        onView(withId(R.id.myLevel)).perform(click());
        onView(withContentDescription("Level 1, current")).perform(scrollTo(),click());
        onView(withText("Set reward")).perform(click());
        onView(withId(R.id.personalTitle)).perform(replaceText("New book"),closeSoftKeyboard());
        onView(withText("Save")).perform(click());
        settle();
        onView(withContentDescription("Level 1, current, New book, ready to claim")).perform(scrollTo(),click());
        onView(withText("Claim")).perform(click());
        settle();
        onView(withContentDescription("Level 1, current, New book, claimed")).check(matches(isDisplayed()));
        onView(withContentDescription("Level 2, locked, Movie night")).check(matches(isDisplayed()));
        androidx.test.espresso.Espresso.pressBack();
        onView(withId(R.id.nextReward)).check(matches(withText("Level 2  ·  Movie night")));
        onView(withId(R.id.tab3)).perform(click());
        onView(withId(R.id.openMap)).perform(scrollTo(),click());
        onView(withId(R.id.trailBack)).perform(click());
        onView(withId(R.id.openMap)).check(matches(isDisplayed()));
    }

    @Test public void analysisNavigationAndEditableRewards() {
        onView(withId(R.id.personal)).perform(scrollTo(),click());
        onView(withId(R.id.targetLevel)).perform(replaceText("2"));
        onView(withId(R.id.personalTitle)).perform(replaceText("Movie night"),closeSoftKeyboard());
        onView(withText("Save")).perform(click());
        settle();
        onView(withId(R.id.nextReward)).check(matches(withText("Level 2  ·  Movie night")));
        onView(withId(R.id.openAnalysis)).perform(scrollTo(),click());
        onView(withId(R.id.previousDay)).perform(click());
        onView(withId(R.id.nextDay)).check(matches(isEnabled())).perform(click());
        onView(withId(R.id.nextDay)).check(matches(isNotEnabled()));
        onView(withId(R.id.historyBack)).perform(click());
        onView(withId(R.id.tab3)).perform(click());
        onView(withId(R.id.openAnalysis)).perform(scrollTo(),click());
        androidx.test.espresso.Espresso.pressBack();
        onView(withId(R.id.totals)).check(matches(withText("0 of 0 tasks done")));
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
        onView(withId(R.id.tab2)).perform(click());
        onView(withId(R.id.name)).perform(replaceText("One small step"),closeSoftKeyboard());
        onView(withId(R.id.save)).perform(scrollTo(),click());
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
