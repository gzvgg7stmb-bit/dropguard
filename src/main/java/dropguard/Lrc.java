package dropguard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest das LRC-Format: [mm:ss.xx] Text */
public final class Lrc {
    public record Line(double time, String text) {
    }

    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:[.:]\\d{1,3})?)]");

    private Lrc() {
    }

    public static List<Line> parse(String content) {
        List<Line> lines = new ArrayList<>();
        for (String raw : content.split("\\R")) {
            Matcher m = STAMP.matcher(raw);
            List<Double> times = new ArrayList<>();
            int end = 0;
            while (m.find() && raw.substring(end, m.start()).replace("\uFEFF", "").isBlank()) {
                times.add(Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2).replace(':', '.')));
                end = m.end();
            }
            String text = raw.substring(end).trim();
            for (double time : times) lines.add(new Line(time, text));
        }
        lines.sort(Comparator.comparingDouble(Line::time));
        return lines;
    }

    /** Nummer der Zeile, die gerade dran ist, oder -1. */
    public static int at(List<Line> lines, double time) {
        int low = 0, high = lines.size() - 1, found = -1;
        while (low <= high) {
            int mid = (low + high) / 2;
            if (lines.get(mid).time() <= time) {
                found = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return found;
    }
}
