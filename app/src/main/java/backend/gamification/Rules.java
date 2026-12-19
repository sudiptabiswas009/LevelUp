package backend.gamification;

public final class Rules {
    private Rules() {}
    public static final class Streak {
        public int count;
        public boolean shield;
    }

    // One rest day is covered after seven active days. Breaks never cost XP.
    public static Streak streak(java.util.List<Long> newestFirst,long today) {
        Streak s=new Streak();
        long previous=0;
        for (int i=newestFirst.size()-1; i>=-1; i--) {
            long day=i<0 ? today : newestFirst.get(i);
            if (s.count>0 && day-previous>1) {
                if (s.shield && day-previous==2) s.shield=false;
                else { s.count=0; s.shield=false; }
            }
            if (i>=0 && ++s.count%SHIELD_DAYS==0) s.shield=true;
            previous=day;
        }
        return s;
    }
    public static final int LEVEL_XP = 500, SKILL_XP = 100;
    public static final int SHIELD_DAYS = 7;
    public static final int STEP = 10, MAX_TASK = 100, DEFAULT_TASK = 40;
    public static final int CHEST = 10, FOCUS = 20, BOSS = 100, WEEK_GOAL = 5, ACTIVE_GOAL = 5;
    public static final int FRESH = 10, STORY = 20;
    public static int level(int xp) { return 1 + xp / LEVEL_XP; }
    public static int skillLevel(int xp) { return 1 + xp / SKILL_XP; }
    public static String rank(int xp) { return level(xp) >= 8 ? "Pathfinder" : "Adventurer"; }
    public static int health(int count) { return Math.max(0, 100 - count * (100 / WEEK_GOAL)); }
    public static boolean validReward(int xp) { return xp >= STEP && xp <= MAX_TASK && xp % STEP == 0; }
    public static long monday(long day) { return day - Math.floorMod(day + 3, 7); }
}
