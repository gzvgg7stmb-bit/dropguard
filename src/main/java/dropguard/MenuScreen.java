package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class MenuScreen extends Screen {
    private enum Page { MAIN, DROP, LOOT, EFFECTS, ITEMS, DROPSIZE, TOTEM, PACKS }

    private static final Page[] TILES = {
            Page.DROP, Page.LOOT, Page.EFFECTS, Page.ITEMS, Page.DROPSIZE, Page.TOTEM};
    private static final String[] NAMES = {
            "Drop Protection", "Dropped Loot", "Effects", "Items & Textures", "Dropped Size", "Totem Pop Size", "Cosmetics", "Tiere", "Auktion"};
    private static final String[] INFOS = {
            "Items sch\u00fctzen", "6 Looks", "Kill & Mace", "Hand & Packs", "Am Boden", "mit Vorschau", "H\u00fcte & Fl\u00fcgel", "20 Begleiter", "Bieten mit /pay"};
    private static final int[] COLORS = {
            0, 0xFFFFFF, 0xFF3B4E, 0xFF8A1F, 0xFFE03B, 0x5CFF6A, 0x2EE6D6, 0x3D8BFF,
            0x8A5CFF, 0xE07BFF, 0xFF6FB5, 0xB48CFF, 0x9FE8FF, 0x8B0000, 0x00A86B, 0x222222};

    /** Ein Knopf (slider == null) oder ein Regler im eigenen Stil. */
    private record Control(int x, int y, int w, int h, Supplier<String> label, Runnable click,
                           BooleanSupplier active, IntSupplier slider, IntConsumer setter, int min, int max) {
    }

    private final List<Control> controls = new ArrayList<>();
    private Control dragging;
    private Page page = Page.MAIN;
    private int tab = 0;  // 0 = Mace, 1 = Kill, 2 = Totem Pop
    private long previewStart = System.currentTimeMillis();
    private String query = "";
    private Item selected;
    private String message = "";
    private int category = 0;
    private List<PackMixer.Picture> pictures = List.of();

    public MenuScreen() {
        super(Lang.lit("Spezii Essentials"));
    }

    // ---------- Masse ----------
    private int tileW() {
        return new int[]{88, 96, 102}[Math.floorMod(Config.INSTANCE.menuSize, 3)];
    }

    private int tileH() {
        return new int[]{42, 46, 50}[Math.floorMod(Config.INSTANCE.menuSize, 3)];
    }

    private int tileX(int i) {
        return width / 2 - (tileW() * 3 + 12) / 2 + (i % 3) * (tileW() + 6);
    }

    private int tileY(int i) {
        return height / 2 - 72 + (i / 3) * (tileH() + 5);
    }

    private int footerY() {
        return height / 2 + 93;
    }

    private int footerX(int i) {
        return width / 2 - 153 + i * 103;
    }

    private int leftX() {
        return width / 2 - 154;
    }

    private int rightX() {
        return width / 2 + 2;
    }

    // ---------- Aufbau ----------
    private void button(int x, int y, int w, int h, Supplier<String> label, BooleanSupplier active, Runnable click) {
        controls.add(new Control(x, y, w, h, label, click, active, null, null, 0, 0));
    }

    private void button(int x, int y, int w, int h, String label, Runnable click) {
        button(x, y, w, h, () -> label, () -> false, click);
    }

    private void toggle(int x, int y, int w, String name, BooleanSupplier get, Runnable flip) {
        button(x, y, w, 14, () -> name + ": " + (get.getAsBoolean() ? "AN" : "AUS"), get, flip);
    }

    private void slider(int x, int y, int w, String name, int min, int max, IntSupplier get, IntConsumer set) {
        controls.add(new Control(x, y, w, 14, () -> name + " " + get.getAsInt() + "%", null, () -> false,
                get, set, min, max));
    }

    private void open(Page next) {
        page = next;
        message = "";
        previewStart = System.currentTimeMillis();
        rebuildWidgets();
    }

    @Override
    protected void init() {
        controls.clear();
        dragging = null;
        if (page == Page.MAIN) return;
        Config c = Config.INSTANCE;
        int l = leftX(), y = height / 2;

        switch (page) {
            case DROP -> {
                toggle(l, y + 46, 150, "Schutz", () -> c.dropProtect, () -> c.dropProtect = !c.dropProtect);
                button(rightX(), y + 46, 152, 14, "Alle entsperren", () -> c.locked.clear());
            }
            case EFFECTS -> initEffects(l, y);
            case LOOT -> {
                for (int i = 0; i < LOOT_MODES.length; i++) {
                    int mode = i;
                    button(l, y - 60 + i * 19, 148, 16, () -> LOOT_MODES[mode], () -> c.lootMode == mode,
                            () -> c.lootMode = mode);
                }
            }
            case ITEMS -> {
                slider(l, y - 60, 148, "Items in Hand", 10, 200, () -> c.handSize, v -> c.handSize = v);
                slider(l, y - 40, 148, "Totem in Hand", 10, 200, () -> c.totemHeld, v -> c.totemHeld = v);
                button(l, y - 16, 148, 18, "Resource Packs mischen", () -> open(Page.PACKS));
                button(l, y + 6, 148, 18, "Items selbst pixeln", () -> minecraft.gui.setScreen(new PixelScreen()));
            }
            case TOTEM -> {
                toggle(l, y - 60, 148, "Totem Pop", () -> c.totemEnabled, () -> c.totemEnabled = !c.totemEnabled);
                slider(l, y - 40, 148, "Pop Gr\u00f6\u00dfe", 10, 200, () -> c.totemPop, v -> c.totemPop = v);
                button(l, y - 20, 148, 18, "Nochmal abspielen", () -> previewStart = System.currentTimeMillis());
            }
            case DROPSIZE -> initDropSize();
            case PACKS -> initPacks();
            default -> {
            }
        }

        button(l, y + 68, 80, 18, "Zur\u00fcck", this::onClose);
        button(width / 2 + 54, y + 68, 100, 18, "Zur\u00fccksetzen", this::reset);
    }

    private void reset() {
        Config c = Config.INSTANCE;
        switch (page) {
            case DROP -> {
                c.locked.clear();
                c.dropProtect = true;
            }
            case EFFECTS -> {
                c.mace = Config.defaultMace();
                c.kill = new Config.Fx();
                c.pop = new Config.Fx();
                c.killPlayers = true;
                c.killMobs = true;
            }
            case ITEMS -> {
                c.handSize = 100;
                c.totemHeld = 100;
            }
            case TOTEM -> {
                c.totemPop = 100;
                c.totemEnabled = true;
            }
            case DROPSIZE -> c.dropScale.clear();
            case PACKS -> c.packChoice.clear();
            case LOOT -> c.lootMode = 0;
            default -> {
            }
        }
        rebuildWidgets();
    }

    private Config.Fx fx() {
        return tab == 0 ? Config.INSTANCE.mace : tab == 1 ? Config.INSTANCE.kill : Config.INSTANCE.pop;
    }

    private void initEffects(int l, int y) {
        Config c = Config.INSTANCE;
        String[] tabs = {"Mace", "Kill", "Totem Pop"};
        for (int i = 0; i < 3; i++) {
            int index = i;
            button(l + i * 103, y - 72, 101, 14, () -> tabs[index], () -> tab == index, () -> {
                tab = index;
                previewStart = System.currentTimeMillis();
                rebuildWidgets();
            });
        }
        toggle(l, y - 56, 148, "Effekte", () -> fx().on, () -> fx().on = !fx().on);
        int top = y - 40;
        if (tab == 1) {
            toggle(l, top, 73, "Spieler", () -> c.killPlayers, () -> c.killPlayers = !c.killPlayers);
            toggle(l + 75, top, 73, "Mobs", () -> c.killMobs, () -> c.killMobs = !c.killMobs);
            top += 16;
        }
        button(l, top, 18, 14, "<", () -> fx().type = Math.floorMod(fx().type - 1, MaceEffects.TYPES.length));
        button(l + 20, top, 108, 14, () -> MaceEffects.TYPES[Math.floorMod(fx().type, MaceEffects.TYPES.length)],
                () -> fx().active.contains(fx().type), () -> fx().type = (fx().type + 1) % MaceEffects.TYPES.length);
        button(l + 130, top, 18, 14, ">", () -> fx().type = (fx().type + 1) % MaceEffects.TYPES.length);
        // Anwenden: nur diesen Effekt an- oder abschalten, die anderen bleiben
        button(l, top + 16, 148, 14, () -> fx().active.contains(fx().type) ? "Entfernen" : "Anwenden",
                () -> fx().active.contains(fx().type), () -> {
                    if (!fx().active.remove(fx().type)) fx().active.add(fx().type);
                });
        slider(l, top + 32, 148, "Gr\u00f6\u00dfe", 25, 200, () -> fx().size, v -> fx().size = v);
        slider(l, top + 48, 148, "Dichte", 25, 200, () -> fx().density, v -> fx().density = v);
        slider(l, top + 64, 148, "Tempo", 25, 200, () -> fx().speed, v -> fx().speed = v);
    }

    private int colorX(int i) {
        return rightX() + 4 + (i % 8) * 18;
    }

    private int colorY(int i) {
        return height / 2 + 32 + (i / 8) * 16 - 1;
    }

    private void initDropSize() {
        Config c = Config.INSTANCE;
        EditBox box = new EditBox(font, width / 2 - 100, height / 2 - 74, 200, 16, Lang.lit("Suche"));
        box.setValue(query);
        box.setResponder(text -> query = text);
        addRenderableWidget(box);
        setInitialFocus(box);
        if (selected == null) return;
        String key = Config.id(new ItemStack(selected));
        slider(width / 2 - 100, height / 2 + 34, 200, "Gr\u00f6\u00dfe am Boden", 50, 500,
                () -> c.dropScale.getOrDefault(key, 100), v -> {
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
            box(g, x, y, 20, 20, marked ? t.hover() : t.tile(), list.get(i) == selected ? t.accent() : 0x40FFFFFF);
            g.item(new ItemStack(list.get(i)), x + 2, y + 2);
        }
        Component label = selected == null ? Lang.lit("Item suchen und anklicken")
                : new ItemStack(selected).getHoverName();
        g.centeredText(font, label, width / 2, height / 2 + 22, t.sub());
    }

    private int catX(int i) {
        return width / 2 - 76 + (i % 7) * 22;
    }

    private int catY(int i) {
        return height / 2 - 74 + (i / 7) * 22;
    }

    private void initPacks() {
        List<String> packs = PackMixer.listPacks();
        button(width / 2 - 110, height / 2 - 18, 20, 18, "<", () -> cycle(packs, -1));
        button(width / 2 + 90, height / 2 - 18, 20, 18, ">", () -> cycle(packs, 1));
        button(width / 2 - 50, height / 2 + 68, 80, 18, "Anwenden", () -> message = PackMixer.apply());
        if (packs.isEmpty()) message = "Keine Packs gefunden.";
        loadPreview();
    }

    private void cycle(List<String> packs, int step) {
        String key = PackMixer.CATEGORIES[category].label();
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
        g.centeredText(font, Lang.lit(c.label()), width / 2, height / 2 - 28, t.accent());
        String pack = Config.INSTANCE.packChoice.getOrDefault(c.label(), "Standard").replace(".zip", "")
                .replaceAll("\u00a7.", "");
        if (pack.length() > 28) pack = pack.substring(0, 27) + ".";
        g.centeredText(font, Lang.lit(pack), width / 2, height / 2 - 13, t.text());

        box(g, width / 2 - 90, height / 2 + 6, 180, 56, t.tile(), t.accent());
        if (!Config.INSTANCE.packChoice.containsKey(c.label())) {
            g.centeredText(font, Lang.lit("Mit < > ein Pack w\u00e4hlen"), width / 2, height / 2 + 30, t.sub());
        } else if (pictures.isEmpty()) {
            g.centeredText(font, Lang.lit("Keine Vorschau in diesem Pack"), width / 2, height / 2 + 30, t.sub());
        } else {
            int startX = width / 2 - pictures.size() * 56 / 2 + 4;
            for (int i = 0; i < pictures.size(); i++) drawPicture(g, pictures.get(i), startX + i * 56, height / 2 + 10, 48);
        }
        g.centeredText(font, Lang.lit(message), width / 2, height / 2 + 98, t.text());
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
        return height / 2 - 58 + row * 22 + (i < 9 ? 6 : 0);
    }

    // ---------- Eingabe ----------
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        Config c = Config.INSTANCE;

        for (Control control : controls) {
            if (!inside(mx, my, control.x(), control.y(), control.w(), control.h())) continue;
            if (control.slider() != null) {
                dragging = control;
                drag(mx);
            } else {
                control.click().run();
            }
            return true;
        }
        if (page == Page.MAIN) {
            if (inside(mx, my, width / 2 - 156, height / 2 - 102, 48, 16)) {
                minecraft.gui.setScreen(new LyricsScreen());
                return true;
            }
            if (inside(mx, my, width / 2 + 108, height / 2 - 102, 48, 16)) {
                c.english = !c.english;
                return true;
            }
            for (int i = 0; i < NAMES.length; i++) {
                if (inside(mx, my, tileX(i), tileY(i), tileW(), tileH())) {
                    if (i == 8) minecraft.gui.setScreen(new AuctionScreen());
                    else if (i >= TILES.length) minecraft.gui.setScreen(new CosmeticScreen(i == TILES.length ? 0 : 4));
                    else open(TILES[i]);
                    return true;
                }
            }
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
        if (page == Page.DROP && minecraft.player != null) {
            for (int i = 0; i < 36; i++) {
                ItemStack stack = minecraft.player.getInventory().getItem(i);
                if (!stack.isEmpty() && inside(mx, my, slotX(i), slotY(i), 20, 20)) {
                    Config.toggleLock(stack);
                    return true;
                }
            }
        }
        if (page == Page.EFFECTS) {
            for (int i = 0; i < COLORS.length; i++) {
                if (inside(mx, my, colorX(i), colorY(i), 14, 14)) {
                    fx().color = COLORS[i];
                    return true;
                }
            }
        }
        if (page == Page.DROPSIZE) {
            List<Item> list = results();
            for (int i = 0; i < list.size(); i++) {
                if (inside(mx, my, gridX(i), gridY(i), 20, 20)) {
                    selected = list.get(i);
                    rebuildWidgets();
                    return true;
                }
            }
        }
        if (page == Page.PACKS) {
            for (int i = 0; i < PackMixer.CATEGORIES.length; i++) {
                if (inside(mx, my, catX(i), catY(i), 20, 20)) {
                    category = i;
                    loadPreview();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            drag(event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    private void drag(double mx) {
        double p = Math.max(0, Math.min(1, (mx - dragging.x() - 3) / (dragging.w() - 6)));
        dragging.setter().accept(dragging.min() + (int) Math.round(p * (dragging.max() - dragging.min())));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- Zeichnen ----------
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        background(g, t, width / 2 - 162, height / 2 - 112, width / 2 + 162,
                height / 2 + (page == Page.MAIN ? 116 : 92));
        super.extractRenderState(g, mouseX, mouseY, delta);

        if (page == Page.MAIN) {
            g.pose().pushMatrix();
            g.pose().translate(width / 2f, height / 2f - 100);
            g.pose().scale(2f, 2f);
            int first = font.width("Spezii "), second = font.width("Essentials");
            int start = -(first + second) / 2;
            g.centeredText(font, Lang.lit("Spezii"), start + font.width("Spezii") / 2, 0, t.accent());
            g.centeredText(font, Lang.lit("Essentials"), start + first + second / 2, 0, t.text());
            g.pose().popMatrix();
            drawMain(g, t, mouseX, mouseY);
            boolean overLyrics = inside(mouseX, mouseY, width / 2 - 156, height / 2 - 102, 48, 16);
            box(g, width / 2 - 156, height / 2 - 102, 48, 16, overLyrics ? t.hover() : t.tile(),
                    overLyrics ? t.text() : 0xFF1ED760);
            g.centeredText(font, Component.literal("Lyrics"), width / 2 - 132, height / 2 - 98, 0xFF1ED760);
            boolean overLang = inside(mouseX, mouseY, width / 2 + 108, height / 2 - 102, 48, 16);
            box(g, width / 2 + 108, height / 2 - 102, 48, 16, overLang ? t.hover() : t.tile(),
                    overLang ? t.text() : t.accent());
            g.centeredText(font, Component.literal(Config.INSTANCE.english ? "EN" : "DE"), width / 2 + 132,
                    height / 2 - 98, t.text());
            return;
        }

        // Kopfzeile: Symbol und Name oben links
        int tile = page == Page.PACKS ? 3 : page.ordinal() - 1;
        String heading = page == Page.PACKS ? "Packs mischen" : NAMES[tile];
        box(g, leftX(), height / 2 - 106, 308, 26, t.tile(), t.accent());
        icon(g, tile, leftX() + 8, height / 2 - 101);
        text(g, heading, leftX() + 32, height / 2 - 97, t.text());

        switch (page) {
            case DROP -> drawInventory(g, t);
            case EFFECTS -> drawEffects(g, t);
            case ITEMS -> drawItems(g, t);
            case TOTEM -> drawTotem(g, t);
            case DROPSIZE -> drawDropSize(g, t, mouseX, mouseY);
            case PACKS -> drawPacks(g, t, mouseX, mouseY);
            case LOOT -> drawLoot(g, t);
            default -> {
            }
        }
        for (Control control : controls) drawControl(g, t, control, mouseX, mouseY);
    }

    private void text(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.centeredText(font, Lang.lit(text), x + font.width(Lang.tr(text)) / 2, y, color);
    }

    private void drawControl(GuiGraphicsExtractor g, Theme t, Control c, int mouseX, int mouseY) {
        boolean hover = inside(mouseX, mouseY, c.x(), c.y(), c.w(), c.h());
        int edge = c.active().getAsBoolean() || hover ? t.accent() : 0x50FFFFFF;
        box(g, c.x(), c.y(), c.w(), c.h(), hover ? t.hover() : t.tile(), edge);
        if (c.slider() != null) {
            float p = (c.slider().getAsInt() - c.min()) / (float) (c.max() - c.min());
            p = Math.max(0, Math.min(1, p));
            int knob = c.x() + 3 + (int) (p * (c.w() - 10));
            g.fill(c.x() + 3, c.y() + 2, knob, c.y() + c.h() - 2, (t.accent() & 0x00FFFFFF) | 0x55000000);
            g.fill(knob, c.y() + 1, knob + 4, c.y() + c.h() - 1, t.accent());
        }
        g.centeredText(font, Lang.lit(c.label().get()), c.x() + c.w() / 2, c.y() + (c.h() - 8) / 2, t.text());
    }

    private void previewBox(GuiGraphicsExtractor g, Theme t, String title) {
        box(g, rightX(), height / 2 - 55, 152, 118, 0xA0000000, t.accent());
        text(g, title, rightX() + 7, height / 2 - 50, t.sub());
    }

    private void drawInventory(GuiGraphicsExtractor g, Theme t) {
        g.centeredText(font, Lang.lit("Item anklicken zum Sperren"), width / 2, height / 2 - 72, t.sub());
        if (minecraft.player == null) return;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = minecraft.player.getInventory().getItem(i);
            boolean locked = Config.INSTANCE.locked.contains(Config.id(stack)) && !stack.isEmpty();
            box(g, slotX(i), slotY(i), 20, 20, t.tile(), locked ? t.accent() : 0x30FFFFFF);
            if (stack.isEmpty()) continue;
            g.item(stack, slotX(i) + 2, slotY(i) + 2);
            if (locked) LockIcon.draw(g, slotX(i), slotY(i));
        }
    }

    private void drawEffects(GuiGraphicsExtractor g, Theme t) {
        Config.Fx fx = fx();
        for (int i = 0; i < COLORS.length; i++) {
            int x = colorX(i), y = colorY(i);
            if (fx.color == COLORS[i]) g.fill(x - 2, y - 2, x + 16, y + 16, 0xFFFFFFFF);
            g.fill(x, y, x + 14, y + 14, 0xFF000000 | COLORS[i]);
            if (COLORS[i] == 0) g.centeredText(font, Lang.lit("O"), x + 7, y + 3, 0xFFFFFFFF);
        }
        box(g, rightX(), height / 2 - 55, 152, 82, 0xA0000000, t.accent());
        text(g, "Vorschau", rightX() + 7, height / 2 - 50, t.sub());
        if (!fx.on) {
            g.centeredText(font, Lang.lit("Effekte sind aus"), rightX() + 76, height / 2 - 28, t.sub());
        } else {
            g.pose().pushMatrix();
            g.pose().translate(rightX() + 76, height / 2f - 23);
            g.pose().scale(0.55f, 0.55f);
            drawEffectPreview(g, fx, 0, 0);
            g.pose().popMatrix();
        }
        drawActive(g, t, fx);
    }

    // Uebersicht der aktiven Effekte, hoechstens zwei Zeilen
    private void drawActive(GuiGraphicsExtractor g, Theme t, Config.Fx fx) {
        List<String> lines = new ArrayList<>();
        String line = "Aktiv (" + fx.active.size() + "):";
        int shown = 0;
        for (int type : fx.active) {
            String name = MaceEffects.TYPES[Math.floorMod(type, MaceEffects.TYPES.length)];
            if (font.width(line + " " + name + ",") > 142) {
                if (lines.size() == 1) break;
                lines.add(line);
                line = name + ",";
            } else {
                line += " " + name + ",";
            }
            shown++;
        }
        if (line.endsWith(",")) line = line.substring(0, line.length() - 1);
        if (shown < fx.active.size()) line += " +" + (fx.active.size() - shown);
        lines.add(line);
        for (int i = 0; i < lines.size(); i++) {
            text(g, lines.get(i), rightX() + 6, height / 2 + 6 + i * 10, t.text());
        }
    }

    // Flache Nachbildung des Effekts
    private void drawEffectPreview(GuiGraphicsExtractor g, Config.Fx fx, int cx, int cy) {
        float time = (System.currentTimeMillis() - previewStart) / 1400f * fx.speed / 100f;
        float p = time % 1f;
        float size = 0.35f + 0.65f * fx.size / 200f;
        int count = Math.max(6, 36 * fx.density / 100);
        int[] defaults = {0xFFFFFF, 0x9FE8FF, 0xFF8A1F, 0xFFD27F, 0xF4E9FF, 0xFF3B6E, 0x2EE6D6, 0xFFE03B,
                0xEAF6FF, 0x5CFF6A, 0xB04CFF, 0x7FD8FF, 0xFFB7D5, 0x3DE0E0, 0x6FD6E8, 0xFF6A00,
                0xD8D8D8, 0xC9B6EC, 0x303048, 0x6CFFD2,
                0x5CFF6A, 0x9A9AA8, 0xFFE9A0, 0x8FD0FF, 0xB00020, 0xFFFFFF, 0x8A8A8A, 0x4FE3FF,
                0xFFB02E, 0x6FE0B0, 0x1FB8C9, 0x8CFF66};
        // Bewegungsart der Vorschau je Effekt
        int[] styles = {0, 1, 2, 3, 1, 5, 6, 7, 7, 5, 1, 2, 5, 0, 2, 7, 6, 1, 3, 5,
                5, 5, 1, 1, 7, 3, 2, 1, 1, 1, 2, 5};
        int type = Math.floorMod(fx.type, defaults.length);
        int color = 0xFF000000 | (fx.color == 0 ? defaults[type] : fx.color);
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            float own = (p + (i * 0.618f) % 1f) % 1f;
            float x, y;
            int dot = 2;
            switch (styles[type]) {
                case 0 -> {
                    x = (float) Math.cos(a) * p * 68;
                    y = (float) Math.sin(a) * p * 24 + 20;
                }
                case 2 -> {
                    x = (float) Math.sin(i * 2.4 + time * 4) * 26;
                    y = 28 - own * 60;
                }
                case 3 -> {
                    x = (float) Math.cos(a * 3) * p * 44 * ((i % 5) / 5f + 0.4f);
                    y = (float) Math.sin(a * 3) * p * 36 * ((i % 5) / 5f + 0.4f);
                    dot = 2 + (int) ((1 - p) * 6);
                }
                case 5 -> {
                    x = (float) Math.cos(a) * 36;
                    y = 24 - own * 52;
                    dot = 3;
                }
                case 6 -> {
                    x = (float) Math.cos(i * 0.45 + time * 5) * 26;
                    y = 34 - (i / (float) count) * 66;
                }
                default -> {
                    x = (float) Math.cos(a + i) * own * 62;
                    y = (float) Math.sin(a + i) * own * 40 + (styles[type] == 7 ? own * own * 22 : 0);
                }
            }
            int px = cx + (int) (x * size), py = cy + (int) (y * size);
            g.fill(px, py, px + dot, py + dot, color);
        }
    }

    private static final String[] LOOT_MODES = {
            "Original", "2D Items", "2D zur Kamera", "3D zur Kamera", "3D Items", "Flach am Boden"};

    // Grasblock mit einem Schwert darauf, so wie der gewaehlte Look
    private void drawLoot(GuiGraphicsExtractor g, Theme t) {
        previewBox(g, t, "So sieht es aus");
        int mode = Config.INSTANCE.lootMode, cx = rightX() + 76;
        float time = (System.currentTimeMillis() % 100000) / 1000f;
        bigItem(g, new ItemStack(Items.GRASS_BLOCK), cx, height / 2 + 32, 3.4f);
        float bob = mode == 5 ? 0 : (float) Math.sin(time * 2) * 2;
        float spin = mode == 0 || mode == 1 || mode == 4 ? (float) Math.cos(time * 2) : 1;
        if (Math.abs(spin) < 0.08f) spin = 0.08f;
        int layers = mode == 0 ? 2 : mode == 3 || mode == 4 ? 4 : 1;
        for (int i = layers - 1; i >= 0; i--) { // mehrere Lagen = Dicke
            g.pose().pushMatrix();
            g.pose().translate(cx + i * 1.2f * (mode == 3 ? 1 : spin), height / 2f + (mode == 5 ? 18 : -2) + bob);
            if (mode == 5) {
                g.pose().scale(1f, 0.45f);
                g.pose().rotate(0.6f);
            } else {
                g.pose().scale(spin, 1f);
            }
            g.pose().scale(2.2f, 2.2f);
            g.item(new ItemStack(Items.DIAMOND_SWORD), -8, -8);
            g.pose().popMatrix();
        }
    }

    private void drawItems(GuiGraphicsExtractor g, Theme t) {
        previewBox(g, t, "Vorschau Hand");
        float hand = Config.INSTANCE.handSize / 100f;
        bigItem(g, new ItemStack(Items.NETHERITE_SWORD), rightX() + 44, height / 2 + 12, 2.4f * hand);
        bigItem(g, new ItemStack(Items.TOTEM_OF_UNDYING), rightX() + 112, height / 2 + 12,
                2.4f * hand * Config.INSTANCE.totemHeld / 100f);
    }

    private void bigItem(GuiGraphicsExtractor g, ItemStack stack, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.item(stack, -8, -8);
        g.pose().popMatrix();
    }

    // Nachgestellte Pop-Animation in einem kleinen Bildschirm, laeuft in Schleife
    private void drawTotem(GuiGraphicsExtractor g, Theme t) {
        previewBox(g, t, "Bildschirm-Vorschau");
        int x = rightX() + 8, y = height / 2 - 36;
        frame(g, x, y, 136, 92, 0xA0FFFFFF);
        if (!Config.INSTANCE.totemEnabled) {
            g.centeredText(font, Lang.lit("Originalgr\u00f6\u00dfe"), x + 68, y + 6, t.sub());
        }
        float p = ((System.currentTimeMillis() - previewStart) % 2600) / 2000f;
        if (p > 1) return;
        float factor = Config.INSTANCE.totemEnabled ? Config.INSTANCE.totemPop / 100f : 1f;
        float grow = (float) Math.sin(Math.min(1f, p * 1.4f) * Math.PI / 2);
        float scale = 2.6f * factor * (0.3f + 0.7f * grow);
        float py = y + 70 - 26 * grow;
        g.pose().pushMatrix();
        g.pose().translate(x + 68, py);
        g.pose().rotate((float) Math.sin(p * Math.PI * 6) * 0.35f * (1 - p));
        g.pose().scale(scale, scale);
        g.item(new ItemStack(Items.TOTEM_OF_UNDYING), -8, -8);
        g.pose().popMatrix();
    }

    private void drawMain(GuiGraphicsExtractor g, Theme t, int mouseX, int mouseY) {
        for (int i = 0; i < NAMES.length; i++) {
            int x = tileX(i), y = tileY(i), w = tileW(), h = tileH();
            boolean hover = inside(mouseX, mouseY, x, y, w, h);
            if (hover) y -= 2; // Kachel hebt sich an
            box(g, x, y, w, h, hover ? t.hover() : t.tile(), hover ? t.text() : t.accent());
            g.pose().pushMatrix();
            g.pose().translate(x + w / 2f - 12, y + 3);
            g.pose().scale(1.5f, 1.5f);
            icon(g, i, 0, 0);
            g.pose().popMatrix();
            boolean info = h >= 58;
            g.centeredText(font, Lang.lit(NAMES[i]), x + w / 2, y + h - (info ? 21 : 13), t.text());
            if (info) g.centeredText(font, Lang.lit(INFOS[i]), x + w / 2, y + h - 11, t.sub());
        }
        String[] footer = {
                "Gr\u00f6\u00dfe: " + new String[]{"Klein", "Mittel", "Gro\u00df"}[Math.floorMod(Config.INSTANCE.menuSize, 3)],
                "Mod: " + (Config.INSTANCE.enabled ? "AN" : "AUS"),
                "Look: " + t.name()};
        for (int i = 0; i < 3; i++) {
            int x = footerX(i), y = footerY();
            boolean hover = inside(mouseX, mouseY, x, y, 100, 18);
            box(g, x, y, 100, 18, hover ? t.hover() : t.tile(), hover ? t.text() : t.accent());
            g.centeredText(font, Lang.lit(footer[i]), x + 50, y + 5, t.text());
        }
    }

    // Klobige Kachel mit abgerundeten Pixel-Ecken und Schatten
    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int edge) {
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
        Item[] items = {Items.AIR, Items.DIAMOND_SWORD, Items.MACE, Items.PAINTING, Items.EMERALD, Items.TOTEM_OF_UNDYING,
                Items.GOLDEN_HELMET, Items.BONE, Items.GOLD_INGOT};
        g.item(new ItemStack(items[index]), x, y);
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
            open(page == Page.PACKS ? Page.ITEMS : Page.MAIN);
        }
    }

    @Override
    public void removed() {
        Config.save();
    }
}
