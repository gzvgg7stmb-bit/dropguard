package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Auswahl der Cosmetics: je Platz (Kopf, Ruecken, ...) eines gleichzeitig. */
public class CosmeticScreen extends Screen {
    private static final int PER_PAGE = 12;
    private int slot;
    private int page = 0;
    private boolean turning = true;
    private float angle = 0.5f;
    private long last = System.currentTimeMillis();

    public CosmeticScreen(int slot) {
        super(Lang.lit("Spezii Cosmetics"));
        this.slot = slot;
    }

    private List<Cosmetics.Cosmetic> list() {
        return Cosmetics.ALL.stream().filter(c -> c.slot() == slot).toList();
    }

    private int pages() {
        return Math.max(1, (list().size() + PER_PAGE - 1) / PER_PAGE);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int entryX(int i) {
        return width / 2 - 156 + (i % 2) * 108;
    }

    private int entryY(int i) {
        return height / 2 - 66 + (i / 2) * 21;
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
        g.centeredText(font, Lang.lit(Share.status.isEmpty() ? "Cosmetics  (F5)" : Share.status), cx, cy - 106, t.accent());

        for (int i = 0; i < Cosmetics.SLOTS.length; i++) {
            button(g, t, mouseX, mouseY, cx - 154 + i * 62, cy - 90, 60, Cosmetics.SLOTS[i], i == slot);
        }
        List<Cosmetics.Cosmetic> entries = list();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            Cosmetics.Cosmetic cos = entries.get(page * PER_PAGE + i);
            int x = entryX(i), y = entryY(i);
            boolean on = Config.INSTANCE.equipped.contains(cos.id());
            boolean hover = inside(mouseX, mouseY, x, y, 104, 18);
            int rarity = Cosmetics.RARITY_COLORS[cos.rarity()];
            MenuScreen.box(g, x, y, 104, 18, hover || on ? t.hover() : t.tile(), on ? 0xFF5CFF6A : rarity);
            g.fill(x + 3, y + 4, x + 5, y + 14, cos.color() < 0 ? 0xFFFF6FB5 : 0xFF000000 | cos.color());
            g.centeredText(font, Lang.lit(cos.name()), x + 54, y + 5, on ? 0xFF5CFF6A : t.text());
        }
        preview(g, t, mouseX, mouseY, entries);
        // Infozeile zum Eintrag unter der Maus
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            Cosmetics.Cosmetic cos = entries.get(page * PER_PAGE + i);
            if (inside(mouseX, mouseY, entryX(i), entryY(i), 104, 18)) {
                g.centeredText(font, Lang.lit(Cosmetics.RARITIES[cos.rarity()]), cx - 110, cy + 66,
                        Cosmetics.RARITY_COLORS[cos.rarity()]);
            }
        }
        if (slot == 4) {
            button(g, t, mouseX, mouseY, cx - 60, cy + 61, 120,
                    "Tier mit Hut: " + (Config.INSTANCE.petHat ? "AN" : "AUS"), Config.INSTANCE.petHat);
        }
        button(g, t, mouseX, mouseY, cx + 82, cy - 110, 76,
                "Teilen: " + (Config.INSTANCE.share ? "AN" : "AUS"), Config.INSTANCE.share);
        button(g, t, mouseX, mouseY, cx - 158, cy - 110, 76,
                "Andere: " + (Config.INSTANCE.showOthers ? "AN" : "AUS"), Config.INSTANCE.showOthers);
        button(g, t, mouseX, mouseY, cx - 154, cy + 80, 60, "Zur\u00fcck", false);
        button(g, t, mouseX, mouseY, cx - 58, cy + 80, 20, "<", false);
        g.centeredText(font, Lang.lit((page + 1) + " / " + pages()), cx, cy + 85, t.text());
        button(g, t, mouseX, mouseY, cx + 38, cy + 80, 20, ">", false);
        button(g, t, mouseX, mouseY, cx + 76, cy + 80, 78, "Alle ablegen", false);
    }

    // Ausgeruestetes plus das Teil unter der Maus (zum Anprobieren)
    private void preview(GuiGraphicsExtractor g, Theme t, int mouseX, int mouseY, List<Cosmetics.Cosmetic> entries) {
        Cosmetics.Cosmetic hovered = null;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            if (inside(mouseX, mouseY, entryX(i), entryY(i), 104, 18)) hovered = entries.get(page * PER_PAGE + i);
        }
        List<Cosmetics.Cosmetic> worn = new java.util.ArrayList<>();
        for (Cosmetics.Cosmetic cos : Cosmetics.ALL) {
            boolean replaced = hovered != null && cos.slot() == hovered.slot();
            if (!replaced && Config.INSTANCE.equipped.contains(cos.id())) worn.add(cos);
        }
        if (hovered != null) worn.add(hovered);
        long now = System.currentTimeMillis();
        if (turning) angle += (now - last) * 0.0012f;
        last = now;
        int left = width / 2 + 60, top = height / 2 - 68;
        MenuScreen.box(g, left, top, 98, 126, 0x90000000, t.accent());
        CosmeticPreview.draw(g, worn, slot == 4, angle, left, top, 98, 126);
        g.centeredText(font, Lang.lit("Vorschau"), left + 49, top + 5, t.sub());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        int cx = width / 2, cy = height / 2;
        if (inside(mx, my, cx + 82, cy - 110, 76, 17)) {
            Config.INSTANCE.share = !Config.INSTANCE.share;
            Config.save();
            return true;
        }
        if (inside(mx, my, cx - 158, cy - 110, 76, 17)) {
            Config.INSTANCE.showOthers = !Config.INSTANCE.showOthers;
            Config.save();
            return true;
        }
        if (inside(mx, my, cx + 60, cy - 68, 98, 126)) {
            turning = !turning; // Klick auf die Vorschau haelt sie an
            return true;
        }
        for (int i = 0; i < Cosmetics.SLOTS.length; i++) {
            if (inside(mx, my, cx - 154 + i * 62, cy - 90, 60, 17)) {
                slot = i;
                page = 0;
                return true;
            }
        }
        if (slot == 4 && inside(mx, my, cx - 60, cy + 61, 120, 17)) {
            Config.INSTANCE.petHat = !Config.INSTANCE.petHat;
            return true;
        }
        List<Cosmetics.Cosmetic> entries = list();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            if (inside(mx, my, entryX(i), entryY(i), 104, 18)) {
                Cosmetics.Cosmetic cos = entries.get(page * PER_PAGE + i);
                boolean was = Config.INSTANCE.equipped.contains(cos.id());
                // pro Platz nur ein Teil
                for (Cosmetics.Cosmetic other : entries) Config.INSTANCE.equipped.remove(other.id());
                if (!was) Config.INSTANCE.equipped.add(cos.id());
                return true;
            }
        }
        if (inside(mx, my, cx - 154, cy + 80, 60, 17)) onClose();
        else if (inside(mx, my, cx - 58, cy + 80, 20, 17)) page = Math.floorMod(page - 1, pages());
        else if (inside(mx, my, cx + 38, cy + 80, 20, 17)) page = Math.floorMod(page + 1, pages());
        else if (inside(mx, my, cx + 76, cy + 80, 78, 17)) Config.INSTANCE.equipped.clear();
        else return super.mouseClicked(event, doubleClick);
        return true;
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.gui.setScreen(new MenuScreen());
    }

    @Override
    public void removed() {
        Config.save();
    }
}
