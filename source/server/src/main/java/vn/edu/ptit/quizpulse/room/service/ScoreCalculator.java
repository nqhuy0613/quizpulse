package vn.edu.ptit.quizpulse.room.service;

/** Scores are computed from server-received time, never browser-provided timestamps. */
public final class ScoreCalculator {
    private ScoreCalculator() { }

    public static int points(boolean correct, long responseMillis, long allowedMillis) {
        if (!correct) return 0;
        long safeWindow = Math.max(1L, allowedMillis);
        long remaining = Math.max(0L, safeWindow - Math.max(0L, responseMillis));
        return 600 + (int) (400L * remaining / safeWindow);
    }
}
