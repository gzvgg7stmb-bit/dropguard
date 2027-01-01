package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

public class LyricsScreen extends Screen {
    public LyricsScreen() {
        super(Lang.lit("Spezii Lyrics"));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private String[] labels() {
        Config c = Config.INSTANCE;
        return new String[]{"Lyrics: " + (c.lyrics ? "AN" : "AUS"),
                "Animation: " + Lyrics.ANIMATIONS[Math.floorMod(c.lyricsAnimation, Lyrics.ANIMATIONS.length)],
                "Position: " + Lyrics.POSITIONS[Math.floorMod(c.lyricsPosition, Lyrics.POSITIONS.length)],
                "Farbe wechseln"};
    }

    private String[] values() {
        Config c = Config.INSTANCE;
        return new String[]{"Gr\u00f6\u00dfe: " + c.lyricsSize + "%", "Tempo: " + c.lyricsSpeed + "%",
                "Versatz: " + (c.lyricsOffset / 10.0) + " s"};
    }

    private void button(GuiGraphicsExtractor g, Theme t, int mx, int my, int x, int y, int w, String label,
                        boolean active) {
        boolean hover = inside(mx, my, x, y, w, 17);
        MenuScreen.box(g, x, y, w, 17, hover ? t.hover() : t.tile(), active || hover ? t.accent() : 0x50FFFFFF);
        g.centeredText(font, Lang.lit(label), x + w / 2, y + 5, t.text());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 162, cy - 112, cx + 162, cy + 104, t.bottom());
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, Lang.lit("Song Lyrics (Spotify & Amazon Music)"), cx, cy - 104, t.accent());
        String[] labels = labels(), values = values();
        for (int i = 0; i < labels.length; i++) {
            button(g, t, mouseX, mouseY, cx - 154, cy - 88 + i * 21, 148, labels[i], i == 0 && Config.INSTANCE.lyrics);
        }
        for (int i = 0; i < values.length; i++) {
            int y = cy - 88 + i * 21;
            button(g, t, mouseX, mouseY, cx + 6, y, 18, "-", false);
            g.centeredText(font, Lang.lit(values[i]), cx + 80, y + 5, t.text());
            button(g, t, mouseX, mouseY, cx + 136, y, 18, "+", false);
        }
        MenuScreen.box(g, cx - 154, cy + 2, 308, 60, 0x90000000, t.accent());
        // Vorschau wiederholt die Animation alle 3 Sekunden
        Lyrics.show(g, font, Lang.tr("So sehen deine Lyrics aus"), cx, cy + 28, 290,
                (System.currentTimeMillis() % 3000) / 1000f);
        String status = Lyrics.status;
        if (status.length() > 48) status = status.substring(0, 45) + "...";
        g.centeredText(font, Lang.lit(status), cx, cy + 68, 0xFFFFC52E);
        button(g, t, mouseX, mouseY, cx - 154, cy + 82, 60, "Zur\u00fcck", false);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        Config c = Config.INSTANCE;
        double mx = event.x(), my = event.y();
        int cx = width / 2, cy = height / 2;
        for (int i = 0; i < 4; i++) {
            if (!inside(mx, my, cx - 154, cy - 88 + i * 21, 148, 17)) continue;
            if (i == 0) c.lyrics = !c.lyrics;
            if (i == 1) c.lyricsAnimation = (c.lyricsAnimation + 1) % Lyrics.ANIMATIONS.length;
            if (i == 2) c.lyricsPosition = (c.lyricsPosition + 1) % Lyrics.POSITIONS.length;
            if (i == 3) c.lyricsColor = (c.lyricsColor + 1) % Lyrics.COLORS.length;
            Config.save();
            return true;
        }
        for (int i = 0; i < 3; i++) {
            int y = cy - 88 + i * 21;
            int step = inside(mx, my, cx + 6, y, 18, 17) ? -1 : inside(mx, my, cx + 136, y, 18, 17) ? 1 : 0;
            if (step == 0) continue;
            if (i == 0) c.lyricsSize = clamp(c.lyricsSize + step * 25, 50, 300);
            if (i == 1) c.lyricsSpeed = clamp(c.lyricsSpeed + step * 25, 25, 300);
            if (i == 2) c.lyricsOffset = clamp(c.lyricsOffset + step * 5, -100, 100);
            Config.save();
            return true;
        }
        if (inside(mx, my, cx - 154, cy + 82, 60, 17)) {
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.gui.setScreen(new MenuScreen());
    }
}
