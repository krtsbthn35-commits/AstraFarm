package tr.astrafarm.app;

/** Deterministic scheduling logic, independent of Android and game state. */
public final class FarmLogic {
    private FarmLogic() {}
    public static final int NO_SKILL = -1;
    public static int nextSkill(long now, long[] due, boolean[] enabled) {
        int best = NO_SKILL;
        for (int i = 0; i < due.length && i < enabled.length; i++) {
            if (enabled[i] && due[i] <= now && (best == NO_SKILL || due[i] < due[best])) best = i;
        }
        return best;
    }
    public static int nextRoom(int room) { return (room + 1) % 3; }
    public static long cooldownMs(int seconds) { return Math.max(2, Math.min(180, seconds)) * 1000L; }
    public static long roomMs(int seconds) { return Math.max(10, Math.min(300, seconds)) * 1000L; }
    public static boolean routeComplete(int[] sizes) { return sizes.length == 3 && sizes[0] > 0 && sizes[1] > 0 && sizes[2] > 0; }
    public static boolean canContinue(boolean game, boolean interactive, boolean locked, boolean sizeMatches) {
        return game && interactive && !locked && sizeMatches;
    }
}
