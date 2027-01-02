package dropguard;

/**
 * Eigene Uhr fuer die Song-Position. Windows meldet die Position nur ab und zu neu; nach Pause oder
 * Songwechsel waere blindes Hochrechnen viel zu weit vorne.
 */
final class SongClock {
    private String key = "";
    private double raw = -1, clock = 0;
    private boolean wasPlaying = false;
    private long last = 0;

    /** reported = Position laut Windows, age = wie alt diese Angabe ist (Sekunden). */
    double update(String song, double reported, double age, boolean playing, double duration, long now) {
        double passed = wasPlaying && last != 0 ? (now - last) / 1.0e9 : 0;
        clock += passed;
        boolean fresh = reported != raw;
        double guess = reported + (playing && age > 0 && age < 600 ? age : 0);
        if (duration > 0 && guess > duration + 1) guess = reported;
        if (!song.equals(key)) {
            // neuer Song, aber Windows zeigt noch die alte Position: bei 0 anfangen
            boolean stale = !key.isEmpty() && !fresh && age > 2;
            clock = stale ? 0 : guess;
            key = song;
        } else if (fresh) {
            clock = guess;
        }
        raw = reported;
        wasPlaying = playing;
        last = now;
        if (duration > 0) clock = Math.min(clock, duration);
        return clock;
    }
}
