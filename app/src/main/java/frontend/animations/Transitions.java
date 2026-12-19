package frontend.animations;

import android.view.View;

public final class Transitions {
    private Transitions() {}

    public static void enter(View page) {
        page.setAlpha(0);
        page.animate().alpha(1f).setDuration(170).start();
    }

    public static void completion(View title, boolean done) {
        title.animate().alpha(done ? .65f : 1f).setDuration(150).start();
    }
}
