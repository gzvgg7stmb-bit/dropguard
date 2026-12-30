package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

public class MenuScreen extends Screen {
    private enum Page { MAIN, DROP, LOOT, EFFECTS, ITEMS, DROPSIZE, TOTEM }

    private static final Page[] TILES = {
            Page.DROP, Page.LOOT, Page.EFFECTS, Page.ITEMS, Page.DROPSIZE, Page.TOTEM};
    private static final String[] NAMES = {
            "Drop Protection", "Dropped Loot", "Effects", "Items & Textures", "Dropped Size", "Totem Pop Size"};
    private static final String[] INFOS = {
            "Items sch\u00fctzen", "Kommt bald", "Kill & Mace", "Gr\u00f6\u00dfe in Hand", "Kommt bald", "mit Vorschau"};

    private Page page = Page.MAIN;
    private long previewStart = -10000;

    public MenuScreen() {
        super(Component.literal("Spezii Essentials"));
    }

    // Masse der Kacheln je nach Menuegroesse
    private int tileW() {
        return new int[]{88, 96, 102}[Math.floorMod(Config.INSTANCE.menuSize, 3)];
    }

    private int tileH() {
        return new int[]{48, 56, 62}[Math.floorMod(Config.INSTANCE.menuSize, 3)];
    }

    private int tileX(int i) {
        return width / 2 - (tileW() * 3 + 12) / 2 + (i % 3) * (tileW() + 6);
    }

    private int tileY(int i) {
        return height / 2 - 70 + (i / 3) * (tileH() + 6);
    }

    private int footerY() {
        return height / 2 + 66;
    }

    private int footerX(int i) {
        return width / 2 - 153 + i * 103;
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        int x = width / 2 - 100;
        int y = height / 2 - 65;
        if (page == Page.MAIN) return; // Hauptmenue wird selbst gezeichnet

        switch (page) {
            case EFFECTS -> {
                int l = width / 2 - 152, r = width / 2 + 2;
                half(l, y, "Schockwelle", () -> c.shockwave, () -> c.shockwave = !c.shockwave);
                half(l, y + 22, "Blitzfunken", () -> c.sparks, () -> c.sparks = !c.sparks);
                half(l, y + 44, "Flammen", () -> c.flames, () -> c.flames = !c.flames);
                half(l, y + 66, "Explosion", () -> c.explosion, () -> c.explosion = !c.explosion);
                half(l, y + 88, "Sternenregen", () -> c.stars, () -> c.stars = !c.stars);
                half(r, y, "Herzen", () -> c.hearts, () -> c.hearts = !c.hearts);
                half(r, y + 22, "Schallwelle", () -> c.sonic, () -> c.sonic = !c.sonic);
                half(r, y + 44, "Totem-Funken", () -> c.totemSparks, () -> c.totemSparks = !c.totemSparks);
                half(r, y + 66, "Kill: Seelenfeuer", () -> c.killEffect, () -> c.killEffect = !c.killEffect);
                half(r, y + 88, "Kill: Feuerwerk", () -> c.killFirework, () -> c.killFirework = !c.killFirework);
            }
            case ITEMS -> {
                slider(x, y, "Items in der Hand", c.handSize, v -> c.handSize = v);
                slider(x, y + 24, "Totem in der Hand", c.totemHeld, v -> c.totemHeld = v);
            }
            case TOTEM -> {
                slider(x, y, "Totem beim Poppen", c.totemPop, v -> c.totemPop = v);
                addRenderableWidget(Button.builder(Component.literal("Vorschau abspielen"),
                        b -> previewStart = System.currentTimeMillis()).bounds(x, y + 24, 200, 20).build());
            }
            case DROP -> {
                if (minecraft.player == null) break;
                for (int i = 0; i < 36; i++) {
                    ItemStack stack = minecraft.player.getInventory().getItem(i);
                    if (stack.isEmpty()) continue;
                    Button button = Button.builder(Component.empty(), b -> Config.toggleLock(stack))
                            .bounds(slotX(i), slotY(i), 20, 20).build();
                    button.setTooltip(Tooltip.create(stack.getHoverName()));
                    addRenderableWidget(button);
                }
            }
            default -> {
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Zur\u00fcck"), b -> onClose())
                .bounds(x, height / 2 + 66, 200, 20).build());
    }

    private int slotX(int i) {
        return width / 2 - 98 + (i % 9) * 22;
    }

    private int slotY(int i) {
        int row = i < 9 ? 3 : i / 9 - 1;
        return height / 2 - 55 + row * 22 + (i < 9 ? 6 : 0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (page == Page.MAIN && event.button() == 0) {
            double mx = event.x(), my = event.y();
            for (int i = 0; i < TILES.length; i++) {
                if (inside(mx, my, tileX(i), tileY(i), tileW(), tileH())) {
                    page = TILES[i];
                    rebuildWidgets();
                    return true;
                }
            }
            Config c = Config.INSTANCE;
            if (inside(mx, my, footerX(0), footerY(), 100, 18)) {
                c.menuSize = (c.menuSize + 1) % 3;
                return true;
            }
            if (inside(mx, my, footerX(1), footerY(), 100, 18)) {
                c.enabled = !c.enabled;
                return true;
            }
            if (inside(mx, my, footerX(2), footerY(), 100, 18)) {
                c.theme = (c.theme + 1) % Theme.ALL.length;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        int left = width / 2 - 162, right = width / 2 + 162;
        int top = height / 2 - 112, bottom = height / 2 + 92;

        g.fill(left, top, right, bottom, t.panel());
        frame(g, left, top, right - left, bottom - top, t.accent());
        decorate(g, t, left, top, right, bottom);

        super.extractRenderState(g, mouseX, mouseY, delta);

        // Titel doppelt so gross
        String heading = page == Page.MAIN ? "Spezii Essentials" : NAMES[page.ordinal() - 1];
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f - 104);
        g.pose().scale(2f, 2f);
        g.centeredText(font, Component.literal(heading), 0, 0, t.accent());
        g.pose().popMatrix();

        switch (page) {
            case MAIN -> drawMain(g, t, mouseX, mouseY);
            case DROP -> drawInventory(g, t);
            case LOOT, DROPSIZE -> g.centeredText(font, Component.literal("Dieses Modul kommt bald."),
                    width / 2, height / 2 - 10, t.sub());
            case ITEMS -> g.centeredText(font, Component.literal("Resource Packs mischen kommt bald."),
                    width / 2, height / 2 - 10, t.sub());
            case TOTEM -> drawPreview(g);
            default -> {
            }
        }
    }

    private void drawMain(GuiGraphicsExtractor g, Theme t, int mouseX, int mouseY) {
        g.centeredText(font, Component.literal("Design: " + t.name()), width / 2, height / 2 - 85, t.sub());
        for (int i = 0; i < TILES.length; i++) {
            int x = tileX(i), y = tileY(i), w = tileW(), h = tileH();
            boolean hover = inside(mouseX, mouseY, x, y, w, h);
            g.fill(x, y, x + w, y + h, hover ? t.hover() : t.tile());
            frame(g, x, y, w, h, hover ? t.accent() : (t.accent() & 0x00FFFFFF) | 0x66000000);
            icon(g, i, x + w / 2 - 8, y + h / 2 - 20);
            g.centeredText(font, Component.literal(NAMES[i]), x + w / 2, y + h / 2, t.text());
            g.centeredText(font, Component.literal(INFOS[i]), x + w / 2, y + h / 2 + 11, t.sub());
        }
        String[] footer = {
                "Gr\u00f6\u00dfe: " + new String[]{"Klein", "Mittel", "Gro\u00df"}[Math.floorMod(Config.INSTANCE.menuSize, 3)],
                "Mod: " + (Config.INSTANCE.enabled ? "AN" : "AUS"),
                "Design wechseln"};
        for (int i = 0; i < 3; i++) {
            int x = footerX(i), y = footerY();
            g.fill(x, y, x + 100, y + 18, inside(mouseX, mouseY, x, y, 100, 18) ? t.hover() : t.tile());
            frame(g, x, y, 100, 18, t.accent());
            g.centeredText(font, Component.literal(footer[i]), x + 50, y + 5, t.text());
        }
    }

    private void icon(GuiGraphicsExtractor g, int index, int x, int y) {
        if (index == 0) { // eigenes rotes Schloss
            g.pose().pushMatrix();
            g.pose().translate(x + 1, y - 1);
            g.pose().scale(2f, 2f);
            LockIcon.draw(g, 0, 0);
            g.pose().popMatrix();
            return;
        }
        Item[] items = {Items.AIR, Items.DIAMOND_SWORD, Items.MACE, Items.PAINTING, Items.EMERALD, Items.TOTEM_OF_UNDYING};
        g.item(new ItemStack(items[index]), x, y);
    }

    private void drawInventory(GuiGraphicsExtractor g, Theme t) {
        g.centeredText(font, Component.literal("Item anklicken zum Sperren"), width / 2, height / 2 - 70, t.sub());
        if (minecraft.player == null) return;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = minecraft.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            g.item(stack, slotX(i) + 2, slotY(i) + 2);
            if (Config.isLocked(stack)) LockIcon.draw(g, slotX(i), slotY(i));
        }
    }

    // Nachgestellte Pop-Animation (2 Sekunden), ungefaehr wie im Spiel
    private void drawPreview(GuiGraphicsExtractor g) {
        float p = (System.currentTimeMillis() - previewStart) / 2000f;
        if (p < 0 || p > 1) return;
        float grow = (float) Math.sin(Math.min(1f, p * 1.4f) * Math.PI / 2);
        float scale = height / 32f * Config.INSTANCE.totemPop / 100f * (0.3f + 0.7f * grow);
        float y = height * 0.85f - height * 0.35f * grow;
        if (p > 0.75f) y += (p - 0.75f) * 4 * height * 0.6f;
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, y);
        g.pose().rotate((float) Math.sin(p * Math.PI * 6) * 0.35f * (1 - p));
        g.pose().scale(scale, scale);
        g.item(new ItemStack(Items.TOTEM_OF_UNDYING), -8, -8);
        g.pose().popMatrix();
    }

    private static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    // Jedes Design hat seine eigene Verzierung
    private void decorate(GuiGraphicsExtractor g, Theme t, int left, int top, int right, int bottom) {
        long time = System.currentTimeMillis();
        if (Config.INSTANCE.theme == 0) { // Rot: dicke Ecken
            for (int[] c : new int[][]{{left, top, 1, 1}, {right, top, -1, 1}, {left, bottom, 1, -1}, {right, bottom, -1, -1}}) {
                g.fill(Math.min(c[0], c[0] + 24 * c[2]), Math.min(c[1], c[1] + 3 * c[3]),
                        Math.max(c[0], c[0] + 24 * c[2]), Math.max(c[1], c[1] + 3 * c[3]), t.accent());
                g.fill(Math.min(c[0], c[0] + 3 * c[2]), Math.min(c[1], c[1] + 24 * c[3]),
                        Math.max(c[0], c[0] + 3 * c[2]), Math.max(c[1], c[1] + 24 * c[3]), t.accent());
            }
        } else if (Config.INSTANCE.theme == 1) { // Ozean: bewegte Welle
            for (int x = left + 1; x < right - 1; x += 2) {
                int wave = (int) (Math.sin(x * 0.06 + time * 0.003) * 3);
                g.fill(x, bottom - 6 + wave, x + 2, bottom - 1, 0x552EE6D6);
            }
        } else { // Galaxie: funkelnde Sterne
            for (int i = 0; i < 45; i++) {
                int x = left + 4 + (i * 97) % (right - left - 8);
                int y = top + 4 + (i * 53) % (bottom - top - 8);
                int alpha = 40 + (int) (100 * (1 + Math.sin(time * 0.003 + i)));
                g.fill(x, y, x + 1 + i % 2, y + 1 + i % 2, (alpha << 24) | 0xFFFFFF);
            }
        }
    }

    @Override
    public void onClose() {
        if (page == Page.MAIN) {
            super.onClose();
        } else {
            page = Page.MAIN;
            previewStart = -10000;
            rebuildWidgets();
        }
    }

    private void half(int x, int y, String name, BooleanSupplier get, Runnable flip) {
        addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), b -> {
            flip.run();
            b.setMessage(label(name, get.getAsBoolean()));
        }).bounds(x, y, 150, 20).build());
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "AN" : "AUS"));
    }

    // Bereich 10% bis 200%
    private void slider(int x, int y, String name, int start, IntConsumer set) {
        addRenderableWidget(new AbstractSliderButton(x, y, 200, 20,
                Component.literal(name + ": " + start + "%"), (start - 10) / 190.0) {
            private int percent() {
                return 10 + (int) Math.round(value * 190);
            }

            @Override
            protected void updateMessage() {
                setMessage(Component.literal(name + ": " + percent() + "%"));
            }

            @Override
            protected void applyValue() {
                set.accept(percent());
            }
        });
    }

    @Override
    public void removed() {
        Config.save();
    }
}
