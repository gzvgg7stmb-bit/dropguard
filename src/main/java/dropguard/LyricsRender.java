package dropguard;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet eine Lyrics-Zeile: Stile, Fett/Kursiv, Wort-Markierung, Animationen. */
public final class LyricsRender {
    public static final String[] STYLES = {"Normal", "Clean", "Neon", "Neon Pink", "Neon Gr\u00fcn", "Regenbogen",
            "Regenbogen-Neon", "Feuer", "Eis", "Galaxie", "Gold", "Matrix", "Sonnenuntergang", "Ozean"};
    // -1 = Regenbogen
    public static final int[] COLORS = {0xFFFFFF, 0x1ED760, 0x25D1DA, 0x3D8BFF, 0x1F4FFF, 0xB77BFF, 0x8B2BE2,
            0xFF6FB5, 0xFF2FD0, 0xFF3B4E, 0xB00020, 0xFF8A1F, 0xFFD24A, 0xFFF36B, 0x9CFF3B, 0x2EE6A6, 0x7FD8FF,
            0xC9CDD3, 0xFFC0DA, 0xD9B38C, -1};
    public static final String[] COLOR_NAMES = {"Wei\u00df", "Spotify-Gr\u00fcn", "T\u00fcrkis", "Blau",
            "Dunkelblau", "Lila", "Violett", "Rosa", "Pink", "Rot", "Weinrot", "Orange", "Gold", "Gelb", "Limette",
            "Mint", "Hellblau", "Silber", "Babyrosa", "Beige", "Regenbogen"};

    static float opacity = 1f;  // zum Ausblenden alter Zeilen

    private LyricsRender() {
    }

    // Farben eines Stils: {normal, aktuelles Wort, Leuchten (0 = keins)}
    private static int[] colors(int style, int chosen, int word, float time) {
        float hue = word * 0.11f + time * 0.25f;
        int pulse = (int) (time * 2 + word) % 2;
        return switch (style) {
            case 1 -> new int[]{chosen, 0xFFFFFF, 0};
            case 2 -> {
                int glow = chosen == 0xFFFFFF ? 0x22E8FF : chosen;
                yield new int[]{mix(glow, 0xFFFFFF, 0.75f), 0xFFFFFF, glow};
            }
            case 3 -> new int[]{0xFFD6F2, 0xFFFFFF, 0xFF1FBF};
            case 4 -> new int[]{0xDFFFD6, 0xFFFFFF, 0x39FF14};
            case 5 -> new int[]{CosmeticLayer.rainbow(hue), 0xFFFFFF, 0};
            case 6 -> new int[]{0xFFFFFF, mix(CosmeticLayer.rainbow(hue), 0xFFFFFF, 0.4f), CosmeticLayer.rainbow(hue)};
            case 7 -> new int[]{pulse == 0 ? 0xFFB02E : 0xFF7A1F, 0xFFF36B, 0xC81E00};
            case 8 -> new int[]{0xDFF6FF, 0x5CC8FF, 0x1F6FD0};
            case 9 -> new int[]{word % 2 == 0 ? 0xC79BFF : 0x8FB4FF, 0xFFFFFF, 0x5B1FBF};
            case 10 -> new int[]{0xFFD24A, 0xFFF7C2, 0x7A4E00};
            case 11 -> new int[]{0x2BD14A, 0xCFFFD6, 0x004D12};
            case 12 -> new int[]{mix(0xFF5E7E, 0xFFB347, (word % 5) / 4f), 0xFFF1C9, 0x6A1B6E};
            case 13 -> new int[]{mix(0x2EC5FF, 0x2EE6A6, (word % 4) / 3f), 0xFFFFFF, 0x003D73};
            default -> new int[]{chosen, chosen == 0x25D1DA ? 0xFFD24A : 0x2EE6D6, 0};
        };
    }

    private static int mix(int a, int b, float p) {
        int r = (int) (((a >> 16) & 255) * (1 - p) + ((b >> 16) & 255) * p);
        int g = (int) (((a >> 8) & 255) * (1 - p) + ((b >> 8) & 255) * p);
        int bl = (int) ((a & 255) * (1 - p) + (b & 255) * p);
        return (r << 16) | (g << 8) | bl;
    }

    private static int argb(int alpha, int rgb) {
        return (Math.max(8, Math.min(255, alpha)) << 24) | rgb;
    }

    /** Welches Wort ist dran? Die Zeiten pro Wort werden aus der Wortlaenge geschaetzt. */
    public static int wordAt(String text, float age, float lineSeconds) {
        String[] words = text.trim().split("\\s+");
        float sing = Math.min(lineSeconds, 0.11f * text.length() + 0.8f);
        int total = 0;
        for (String w : words) total += w.length() + 1;
        float passed = Math.max(0, age) / Math.max(0.1f, sing) * total;
        int sum = 0;
        for (int i = 0; i < words.length; i++) {
            sum += words[i].length() + 1;
            if (passed < sum) return i;
        }
        return words.length - 1;
    }

    /**
     * x = Mitte, y = Oberkante. current = Wort das gerade dran ist (-1 = keine Markierung).
     */
    public static void draw(GuiGraphicsExtractor g, Font font, String text, int x, int y, int maxWidth,
                            float scale, float age, int current) {
        Config c = Config.INSTANCE;
        float time = (System.currentTimeMillis() % 100000) / 1000f;
        String format = (c.lyricsBold ? "\u00a7l" : "") + (c.lyricsItalic ? "\u00a7o" : "");
        int style = Math.floorMod(c.lyricsStyle, STYLES.length);
        int chosen = COLORS[Math.floorMod(c.lyricsColor, COLORS.length)];
        if (chosen < 0) chosen = CosmeticLayer.rainbow(time * 0.25f);

        // in Zeilen umbrechen
        String[] words = text.replace("\u00a7", "").trim().split("\\s+");
        int space = font.width(format + " ");
        int limit = Math.max(40, (int) (maxWidth / scale));
        List<List<Integer>> rows = new ArrayList<>();
        List<Integer> row = new ArrayList<>();
        int used = 0;
        for (int i = 0; i < words.length; i++) {
            int w = font.width(format + words[i]);
            if (!row.isEmpty() && used + space + w > limit) {
                rows.add(row);
                row = new ArrayList<>();
                used = 0;
            }
            used += (row.isEmpty() ? 0 : space) + w;
            row.add(i);
        }
        rows.add(row);

        float speed = c.lyricsSpeed / 100f;
        float in = Math.max(0, Math.min(1, age * speed / 0.35f));
        float ease = 1 - (1 - in) * (1 - in) * (1 - in);
        int animation = Math.floorMod(c.lyricsAnimation, Lyrics.ANIMATIONS.length);
        int alpha = (int) ((animation == 3 ? 255 : 255 * ease) * opacity);

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (animation == 0) g.pose().translate((1 - ease) * -120, 0);
        float pop = animation == 1 ? 0.4f + 0.6f * ease + (float) Math.sin(in * Math.PI) * 0.25f : 1;
        g.pose().scale(scale * pop, scale * pop);

        int wave = 0;
        for (int r = 0; r < rows.size(); r++) {
            int width = -space;
            for (int i : rows.get(r)) width += space + font.width(format + words[i]);
            int left = -width / 2, top = r * 12;
            if (style == 1) g.fill(left - 4, top - 2, left + width + 4, top + 10, argb(alpha / 2, 0x000000));
            for (int i : rows.get(r)) {
                String word = format + words[i];
                int w = font.width(word);
                int lift = animation == 3 ? Math.round((float) Math.sin(age * 6 * speed - wave++ * 0.9f) * 2) : 0;
                int[] look = colors(style, chosen, i, time);
                boolean now = i == current;
                int fill = now ? look[1] : look[0];
                // Clean: noch nicht gesungene Woerter sind grau
                if (style == 1 && current >= 0 && i > current) fill = 0x8A9099;
                int cx = left + (w + 1) / 2, cy = top + lift;
                if (look[2] != 0) {
                    int glow = now && (style == 2) ? 0xFF2FD0 : look[2];
                    Component shine = Component.literal(word);
                    int soft = (int) (alpha * (0.22f + 0.06f * Math.sin(time * 5)));
                    int[][] around = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}};
                    for (int[] o : around) g.centeredText(font, shine, cx + o[0], cy + o[1], argb(soft, glow));
                }
                g.centeredText(font, Component.literal(word), cx, cy, argb(alpha, fill));
                if (now && style == 1) g.fill(left, cy + 9, left + w, cy + 10, argb(alpha, chosen));
                left += w + space;
            }
        }
        g.pose().popMatrix();
    }
}
