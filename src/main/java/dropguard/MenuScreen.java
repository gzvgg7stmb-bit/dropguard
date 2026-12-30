package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

public class MenuScreen extends Screen {
    private enum Page { MAIN, DROP, LOOT, EFFECTS, ITEMS, DROPSIZE, TOTEM, PACKS }

    private static final Page[] TILES = {
            Page.DROP, Page.LOOT, Page.EFFECTS, Page.ITEMS, Page.DROPSIZE, Page.TOTEM};
    private static final String[] NAMES = {
            "Drop Protection", "Dropped Loot", "Effects", "Items & Textures", "Dropped Size", "Totem Pop Size"};
    private static final String[] INFOS = {
            "Items sch\u00fctzen", "Kommt bald", "Kill & Mace", "Hand & Packs", "Am Boden", "mit Vorschau"};

    private Page page = Page.MAIN;
    private long previewStart = -10000;
    private String query = "";
    private Item selected;
    private String message = "";
    private int category = 0;
    private List<PackMixer.Picture> pictures = List.of();

    public MenuScreen() {
        super(Component.literal("Spezii Essentials"));
    }

    // Masse der Kacheln je nach Menuegroesse
    private int tileW() {
        return new int[]{88, 96, 102}[Math.floorMod(Config.INSTANCE.menuSize, 3)];
    }

    private int tileH() {
        return new int[]{54, 58, 62}[Math.floorMod(Config.INSTANCE.menuSize, 3)];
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
                addRenderableWidget(Button.builder(Component.literal("Resource Packs mischen"), b -> {
                    page = Page.PACKS;
                    message = "";
                    rebuildWidgets();
                }).bounds(x, y + 54, 200, 20).build());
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
            case DROPSIZE -> initDropSize(y);
            case PACKS -> initPacks(y);
            default -> {
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Zur\u00fcck"), b -> onClose())
                .bounds(x, height / 2 + 66, page == Page.PACKS ? 98 : 200, 20).build());
    }

    private void initDropSize(int y) {
        Config c = Config.INSTANCE;
        EditBox box = new EditBox(font, width / 2 - 100, height / 2 - 74, 200, 16, Component.literal("Suche"));
        box.setValue(query);
        box.setResponder(text -> query = text);
        addRenderableWidget(box);
        setInitialFocus(box);
        if (selected == null) return;
        String key = Config.id(new ItemStack(selected));
        slider(width / 2 - 100, height / 2 + 36, "Gr\u00f6\u00dfe am Boden", c.dropScale.getOrDefault(key, 100), 50, 500, v -> {
            if (v == 100) c.dropScale.remove(key);
            else c.dropScale.put(key, v);
        });
    }

    // Suchergebnisse, ohne Suche: eingestellte, beliebte und eigene Items
    private List<Item> results() {
        Set<Item> found = new LinkedHashSet<>();
        String q = query.toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                if (Config.INSTANCE.dropScale.containsKey(Config.id(new ItemStack(item)))) found.add(item);
            }
            found.addAll(List.of(Items.ELYTRA, Items.MACE, Items.TOTEM_OF_UNDYING, Items.NETHERITE_SWORD,
                    Items.NETHERITE_CHESTPLATE, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.END_CRYSTAL,
                    Items.DIAMOND));
            if (minecraft.player != null) {
                for (int i = 0; i < 36; i++) {
                    ItemStack stack = minecraft.player.getInventory().getItem(i);
                    if (!stack.isEmpty()) found.add(stack.getItem());
                }
            }
        } else {
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                ItemStack stack = new ItemStack(item);
                if (Config.id(stack).contains(q)
                        || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) {
                    found.add(item);
                }
                if (found.size() >= 27) break;
            }
        }
        return found.stream().limit(27).toList();
    }

    private int gridX(int i) {
        return width / 2 - 99 + (i % 9) * 22;
    }

    private int gridY(int i) {
        return height / 2 - 53 + (i / 9) * 22;
    }

    private void drawDropSize(GuiGraphicsExtractor g, Theme t, int mouseX, int mouseY) {
        List<Item> list = results();
        for (int i = 0; i < list.size(); i++) {
            int x = gridX(i), y = gridY(i);
            boolean marked = list.get(i) == selected || inside(mouseX, mouseY, x, y, 20, 20);
            g.fill(x, y, x + 20, y + 20, marked ? t.hover() : t.tile());
            if (list.get(i) == selected) frame(g, x, y, 20, 20, t.accent());
            g.item(new ItemStack(list.get(i)), x + 2, y + 2);
        }
        Component label = selected == null ? Component.literal("Item suchen und anklicken")
                : new ItemStack(selected).getHoverName();
        g.centeredText(font, label, width / 2, height / 2 + 20, t.sub());
    }

    private int catX(int i) {
        return width / 2 - 76 + (i % 7) * 22;
    }

    private int catY(int i) {
        return height / 2 - 74 + (i / 7) * 22;
    }

    private void initPacks(int y) {
        List<String> packs = PackMixer.listPacks();
        addRenderableWidget(Button.builder(Component.literal("<"), b -> cycle(packs, -1))
                .bounds(width / 2 - 110, height / 2 - 18, 20, 18).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> cycle(packs, 1))
                .bounds(width / 2 + 90, height / 2 - 18, 20, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Anwenden"), b -> message = PackMixer.apply())
                .bounds(width / 2 + 2, height / 2 + 66, 98, 20).build());
        if (packs.isEmpty()) message = "Keine Packs gefunden.";
        loadPreview();
    }

    private void cycle(List<String> packs, int step) {
        String key = PackMixer.CATEGORIES[category].label();
        // Position 0 = Standard, danach alle Packs
        int now = packs.indexOf(Config.INSTANCE.packChoice.get(key)) + 1;
        int next = Math.floorMod(now + step, packs.size() + 1);
        if (next == 0) Config.INSTANCE.packChoice.remove(key);
        else Config.INSTANCE.packChoice.put(key, packs.get(next - 1));
        loadPreview();
    }

    private void loadPreview() {
        PackMixer.Category c = PackMixer.CATEGORIES[category];
        pictures = PackMixer.preview(Config.INSTANCE.packChoice.get(c.label()), c);
    }

    private static ItemStack iconStack(PackMixer.Category c) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(c.icon())));
    }

    private void drawPacks(GuiGraphicsExtractor g, Theme t, int mouseX, int mouseY) {
        for (int i = 0; i < PackMixer.CATEGORIES.length; i++) {
            PackMixer.Category c = PackMixer.CATEGORIES[i];
            int x = catX(i), y = catY(i);
            boolean marked = i == category || inside(mouseX, mouseY, x, y, 20, 20);
            box(g, x, y, 20, 20, marked ? t.hover() : t.tile(), i == category ? t.accent() : 0x40FFFFFF);
            g.item(iconStack(c), x + 2, y + 2);
            if (Config.INSTANCE.packChoice.containsKey(c.label())) g.fill(x + 15, y + 2, x + 18, y + 5, t.accent());
        }
        PackMixer.Category c = PackMixer.CATEGORIES[category];
        g.centeredText(font, Component.literal(c.label()), width / 2, height / 2 - 28, t.accent());
        String pack = Config.INSTANCE.packChoice.getOrDefault(c.label(), "Standard").replace(".zip", "")
                .replaceAll("\u00a7.", "");
        if (pack.length() > 28) pack = pack.substring(0, 27) + ".";
        g.centeredText(font, Component.literal(pack), width / 2, height / 2 - 13, t.text());

        box(g, width / 2 - 90, height / 2 + 6, 180, 56, t.tile(), t.accent());
        if (!Config.INSTANCE.packChoice.containsKey(c.label())) {
            g.centeredText(font, Component.literal("Mit < > ein Pack w\u00e4hlen"), width / 2, height / 2 + 30, t.sub());
        } else if (pictures.isEmpty()) {
            g.centeredText(font, Component.literal("Keine Vorschau in diesem Pack"), width / 2, height / 2 + 30, t.sub());
        } else {
            int startX = width / 2 - pictures.size() * 56 / 2 + 4;
            for (int i = 0; i < pictures.size(); i++) drawPicture(g, pictures.get(i), startX + i * 56, height / 2 + 10, 48);
        }
        g.centeredText(font, Component.literal(message), width / 2, height / 2 + 96, t.text());
    }

    private static void drawPicture(GuiGraphicsExtractor g, PackMixer.Picture picture, int x, int y, int target) {
        int n = picture.size();
        for (int py = 0; py < n; py++) {
            for (int px = 0; px < n; px++) {
                int color = picture.pixels()[py * n + px];
                if ((color >>> 24) == 0) continue;
                g.fill(x + px * target / n, y + py * target / n,
                        x + (px + 1) * target / n, y + (py + 1) * target / n, color);
            }
        }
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
        if (page == Page.DROPSIZE && event.button() == 0) {
            List<Item> list = results();
            for (int i = 0; i < list.size(); i++) {
                if (inside(event.x(), event.y(), gridX(i), gridY(i), 20, 20)) {
                    selected = list.get(i);
                    rebuildWidgets();
                    return true;
                }
            }
        }
        if (page == Page.PACKS && event.button() == 0) {
            for (int i = 0; i < PackMixer.CATEGORIES.length; i++) {
                if (inside(event.x(), event.y(), catX(i), catY(i), 20, 20)) {
                    category = i;
                    loadPreview();
                    return true;
                }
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

        background(g, t, left, top, right, bottom);

        super.extractRenderState(g, mouseX, mouseY, delta);

        // Titel doppelt so gross
        String heading = page == Page.MAIN ? "Spezii Essentials"
                : page == Page.PACKS ? "Packs mischen" : NAMES[page.ordinal() - 1];
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f - 106);
        g.pose().scale(2f, 2f);
        if (page == Page.MAIN) {
            int first = font.width("Spezii "), second = font.width("Essentials");
            int start = -(first + second) / 2;
            g.centeredText(font, Component.literal("Spezii"), start + font.width("Spezii") / 2, 0, t.accent());
            g.centeredText(font, Component.literal("Essentials"), start + first + second / 2, 0, t.text());
        } else {
            g.centeredText(font, Component.literal(heading), 0, 0, t.accent());
        }
        g.pose().popMatrix();

        switch (page) {
            case MAIN -> drawMain(g, t, mouseX, mouseY);
            case DROP -> drawInventory(g, t);
            case DROPSIZE -> drawDropSize(g, t, mouseX, mouseY);
            case PACKS -> drawPacks(g, t, mouseX, mouseY);
            case LOOT -> g.centeredText(font, Component.literal("Dieses Modul kommt bald."),
                    width / 2, height / 2 - 10, t.sub());
            case TOTEM -> drawPreview(g);
            default -> {
            }
        }
    }

    private void drawMain(GuiGraphicsExtractor g, Theme t, int mouseX, int mouseY) {
        for (int i = 0; i < TILES.length; i++) {
            int x = tileX(i), y = tileY(i), w = tileW(), h = tileH();
            boolean hover = inside(mouseX, mouseY, x, y, w, h);
            if (hover) y -= 2; // Kachel hebt sich an
            box(g, x, y, w, h, hover ? t.hover() : t.tile(), hover ? t.text() : t.accent());
            g.pose().pushMatrix();
            g.pose().translate(x + w / 2f - 16, y + 4);
            g.pose().scale(2f, 2f);
            icon(g, i, 0, 0);
            g.pose().popMatrix();
            boolean info = h >= 58;
            g.centeredText(font, Component.literal(NAMES[i]), x + w / 2, y + h - (info ? 21 : 13), t.text());
            if (info) g.centeredText(font, Component.literal(INFOS[i]), x + w / 2, y + h - 11, t.sub());
        }
        String[] footer = {
                "Gr\u00f6\u00dfe: " + new String[]{"Klein", "Mittel", "Gro\u00df"}[Math.floorMod(Config.INSTANCE.menuSize, 3)],
                "Mod: " + (Config.INSTANCE.enabled ? "AN" : "AUS"),
                "Look: " + t.name()};
        for (int i = 0; i < 3; i++) {
            int x = footerX(i), y = footerY();
            boolean hover = inside(mouseX, mouseY, x, y, 100, 18);
            box(g, x, y, 100, 18, hover ? t.hover() : t.tile(), hover ? t.text() : t.accent());
            g.centeredText(font, Component.literal(footer[i]), x + 50, y + 5, t.text());
        }
    }

    // Klobige Kachel mit abgerundeten Pixel-Ecken und Schatten
    private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
        g.fill(x + 2, y + h, x + w - 1, y + h + 3, 0x70000000);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, fill);
        g.fill(x + 3, y, x + w - 3, y + 2, edge);
        g.fill(x + 3, y + h - 2, x + w - 3, y + h, edge);
        g.fill(x, y + 3, x + 2, y + h - 3, edge);
        g.fill(x + w - 2, y + 3, x + w, y + h - 3, edge);
        g.fill(x + 1, y + 1, x + 3, y + 3, edge);
        g.fill(x + w - 3, y + 1, x + w - 1, y + 3, edge);
        g.fill(x + 1, y + h - 3, x + 3, y + h - 1, edge);
        g.fill(x + w - 3, y + h - 3, x + w - 1, y + h - 1, edge);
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

    private void background(GuiGraphicsExtractor g, Theme t, int left, int top, int right, int bottom) {
        int height = bottom - top, width = right - left;
        for (int y = 0; y < height; y += 4) {
            g.fill(left, top + y, right, Math.min(bottom, top + y + 4), mix(t.top(), t.bottom(), y / (float) height));
        }
        long time = System.currentTimeMillis();
        int look = Math.floorMod(Config.INSTANCE.theme, 3);
        if (look == 0) { // Galaxie: Nebel und Sterne
            for (int i = 0; i < 26; i++) {
                int cx = left + 30 + (int) (i * 9.5);
                int cy = top + 110 + (int) (Math.sin(i * 0.35 + time * 0.0005) * 45);
                g.fill(cx - 16, cy - 7, cx + 16, cy + 7, 0x14B04CFF);
                g.fill(cx - 8, cy - 14, cx + 8, cy + 14, 0x103D6BFF);
            }
            for (int i = 0; i < 70; i++) {
                int x = left + 3 + (i * 97) % (width - 8), y = top + 3 + (i * 53) % (height - 8);
                int alpha = 40 + (int) (100 * (1 + Math.sin(time * 0.003 + i)));
                g.fill(x, y, x + 1, y + 1, (alpha << 24) | 0xFFFFFF);
                if (i % 11 == 0) {
                    g.fill(x - 2, y, x + 3, y + 1, (alpha / 2 << 24) | 0xFFFFFF);
                    g.fill(x, y - 2, x + 1, y + 3, (alpha / 2 << 24) | 0xFFFFFF);
                }
            }
        } else if (look == 1) { // Wasser: Wellen oben, Blasen steigen auf
            for (int x = 0; x < width; x += 3) {
                int wave = (int) (Math.sin(x * 0.07 + time * 0.003) * 4);
                g.fill(left + x, top, left + x + 3, top + 6 + wave, 0x804FE3FF);
                g.fill(left + x, top, left + x + 3, top + 3 + wave / 2, 0xA0D8F8FF);
            }
            for (int i = 0; i < 28; i++) {
                int x = left + 6 + (i * 73) % (width - 14);
                int y = bottom - 6 - (int) ((time / (18 + i % 5 * 4) + i * 41) % (height - 16));
                int r = 2 + i % 3;
                g.fill(x, y, x + r, y + 1, 0x90CFF4FF);
                g.fill(x, y + r, x + r, y + r + 1, 0x90CFF4FF);
                g.fill(x - 1, y + 1, x, y + r, 0x90CFF4FF);
                g.fill(x + r, y + 1, x + r + 1, y + r, 0x90CFF4FF);
            }
        } else { // Lava: Lavasee unten, Funken steigen auf
            for (int x = 0; x < width; x += 3) {
                int a = (int) (Math.sin(x * 0.05 + time * 0.0015) * 5);
                int b = (int) (Math.sin(x * 0.11 - time * 0.002) * 3);
                g.fill(left + x, bottom - 18 + a, left + x + 3, bottom, 0x90C62B00);
                g.fill(left + x, bottom - 10 + b, left + x + 3, bottom, 0xC0FF6A00);
                g.fill(left + x, bottom - 3 + b / 2, left + x + 3, bottom, 0xFFFFC52E);
            }
            for (int i = 0; i < 36; i++) {
                int x = left + 4 + (i * 89) % (width - 8) + (int) (Math.sin(time * 0.002 + i) * 3);
                int rise = (int) ((time / (22 + i % 4 * 7) + i * 37) % (height - 24));
                int alpha = Math.max(0, 220 - rise);
                g.fill(x, bottom - 18 - rise, x + 2, bottom - 16 - rise, (alpha << 24) | 0xFF9A1F);
            }
        }
        frame(g, left - 1, top - 1, width + 2, height + 2, t.accent());
    }

    private static int mix(int a, int b, float p) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = (a >>> shift) & 255, to = (b >>> shift) & 255;
            result |= (int) (from + (to - from) * p) << shift;
        }
        return result;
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

    private void slider(int x, int y, String name, int start, IntConsumer set) {
        slider(x, y, name, start, 10, 200, set);
    }

    private void slider(int x, int y, String name, int start, int min, int max, IntConsumer set) {
        addRenderableWidget(new AbstractSliderButton(x, y, 200, 20,
                Component.literal(name + ": " + start + "%"), (start - min) / (double) (max - min)) {
            private int percent() {
                return min + (int) Math.round(value * (max - min));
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
