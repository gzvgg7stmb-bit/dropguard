package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Auswahl der Cosmetics: je Platz (Kopf, Ruecken, ...) eines gleichzeitig. */
public class CosmeticScreen extends Screen {
    private static final int PER_PAGE = 12;
    private int slot = 0;
    private int page = 0;

    public CosmeticScreen() {
        super(Component.literal("Spezii Cosmetics"));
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
        return width / 2 - 154 + (i % 2) * 156;
    }

    private int entryY(int i) {
        return height / 2 - 66 + (i / 2) * 21;
    }

    private void button(GuiGraphicsExtractor g, Theme t, int mx, int my, int x, int y, int w, String label,
                        boolean active) {
        boolean hover = inside(mx, my, x, y, w, 17);
        MenuScreen.box(g, x, y, w, 17, hover ? t.hover() : t.tile(), active || hover ? t.accent() : 0x50FFFFFF);
        g.centeredText(font, Component.literal(label), x + w / 2, y + 5, t.text());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 162, cy - 112, cx + 162, cy + 104, t.bottom());
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, Component.literal("Cosmetics  (F5 im Spiel zum Ansehen)"), cx, cy - 106, t.accent());

        for (int i = 0; i < Cosmetics.SLOTS.length; i++) {
            button(g, t, mouseX, mouseY, cx - 154 + i * 78, cy - 90, 74, Cosmetics.SLOTS[i], i == slot);
        }
        List<Cosmetics.Cosmetic> entries = list();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            Cosmetics.Cosmetic cos = entries.get(page * PER_PAGE + i);
            int x = entryX(i), y = entryY(i);
            boolean on = Config.INSTANCE.equipped.contains(cos.id());
            boolean hover = inside(mouseX, mouseY, x, y, 152, 18);
            int rarity = Cosmetics.RARITY_COLORS[cos.rarity()];
            MenuScreen.box(g, x, y, 152, 18, hover || on ? t.hover() : t.tile(), on ? 0xFF5CFF6A : rarity);
            // Farbmuster
            g.fill(x + 6, y + 5, x + 14, y + 13, cos.color() < 0 ? 0xFFFF6FB5 : 0xFF000000 | cos.color());
            g.fill(x + 10, y + 9, x + 14, y + 13, 0xFF000000 | cos.accent());
            g.centeredText(font, Component.literal(cos.name()), x + 82, y + 5, on ? 0xFF5CFF6A : t.text());
        }
        // Infozeile zum Eintrag unter der Maus
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            Cosmetics.Cosmetic cos = entries.get(page * PER_PAGE + i);
            if (inside(mouseX, mouseY, entryX(i), entryY(i), 152, 18)) {
                g.centeredText(font, Component.literal(Cosmetics.RARITIES[cos.rarity()]), cx, cy + 66,
                        Cosmetics.RARITY_COLORS[cos.rarity()]);
            }
        }
        button(g, t, mouseX, mouseY, cx - 154, cy + 80, 60, "Zur\u00fcck", false);
        button(g, t, mouseX, mouseY, cx - 58, cy + 80, 20, "<", false);
        g.centeredText(font, Component.literal((page + 1) + " / " + pages()), cx, cy + 85, t.text());
        button(g, t, mouseX, mouseY, cx + 38, cy + 80, 20, ">", false);
        button(g, t, mouseX, mouseY, cx + 76, cy + 80, 78, "Alle ablegen", false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        int cx = width / 2, cy = height / 2;
        for (int i = 0; i < Cosmetics.SLOTS.length; i++) {
            if (inside(mx, my, cx - 154 + i * 78, cy - 90, 74, 17)) {
                slot = i;
                page = 0;
                return true;
            }
        }
        List<Cosmetics.Cosmetic> entries = list();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            if (inside(mx, my, entryX(i), entryY(i), 152, 18)) {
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
