package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Kleines rotes Schloss, 7x9 Pixel. */
public class LockIcon {
    private static final int RED = 0xFFE53935;
    private static final int DARK = 0xFF7F1010;

    public static void draw(GuiGraphicsExtractor g, int x, int y) {
        // Buegel
        g.fill(x + 2, y, x + 5, y + 1, RED);
        g.fill(x + 1, y + 1, x + 2, y + 4, RED);
        g.fill(x + 5, y + 1, x + 6, y + 4, RED);
        // Koerper
        g.fill(x, y + 4, x + 7, y + 9, RED);
        // Schluesselloch
        g.fill(x + 3, y + 5, x + 4, y + 8, DARK);
    }
}
