package dropguard;

import com.mojang.blaze3d.platform.NativeImage;
import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BooleanSupplier;

/** Pixel-Editor: Item aussuchen, bemalen, als eigenes Pack "Spezii-Pixel" speichern. */
public class PixelScreen extends Screen {
    public static final String PACK = "Spezii-Pixel";

    private static final int[] PALETTE = {
            0xFF000000, 0xFF3F3F3F, 0xFF7F7F7F, 0xFFBFBFBF, 0xFFFFFFFF, 0xFF5C3A1E, 0xFF8B5A2B, 0xFFC89B6D,
            0xFF7A0000, 0xFFD40000, 0xFFFF3B4E, 0xFFFF8A1F, 0xFFFFC52E, 0xFFFFF36B, 0xFF1F6B1F, 0xFF36B336,
            0xFF8CFF66, 0xFF00796B, 0xFF2EE6D6, 0xFFB5F5FF, 0xFF0B2E7A, 0xFF2563EB, 0xFF60A5FA, 0xFF2A0F4A,
            0xFF6D28D9, 0xFFA855F7, 0xFFE07BFF, 0xFFFF6FB5, 0xFFFFC0DA, 0xFFFFD9B3, 0xFF4A4E69, 0xFF9A8C98};
    private static final String[] TOOLS = {"Stift", "Radierer", "F\u00fcllen", "Pipette"};

    private record Btn(int x, int y, int w, int h, String label, BooleanSupplier active, Runnable run) {
    }

    private final List<Btn> buttons = new ArrayList<>();
    private final ArrayDeque<int[]> undo = new ArrayDeque<>();
    private String query = "";
    private Item item;
    private String texture;  // z. B. "item/mace"
    private int size = 16;
    private int[] pixels;
    private int color = 0xFFFF3B4E;
    private int tool = 0;
    private String message = "";

    public PixelScreen() {
        super(Component.literal("Spezii Pixel"));
    }

    private int canvasX() {
        return width / 2 - 154;
    }

    private int canvasY() {
        return height / 2 - 82;
    }

    private int cell() {
        return Math.max(1, 160 / size);
    }

    private void button(int x, int y, int w, String label, BooleanSupplier active, Runnable run) {
        buttons.add(new Btn(x, y, w, 16, label, active, run));
    }

    @Override
    protected void init() {
        buttons.clear();
        int right = width / 2 + 20;
        int y = height / 2;
        if (item == null) {
            EditBox search = new EditBox(font, width / 2 - 100, y - 78, 200, 16, Component.literal("Suche"));
            search.setValue(query);
            search.setResponder(text -> query = text);
            addRenderableWidget(search);
            setInitialFocus(search);
            button(width / 2 - 40, y + 72, 80, "Zur\u00fcck", () -> false, this::onClose);
            return;
        }
        EditBox hex = new EditBox(font, right, y - 14, 90, 14, Component.literal("Farbcode"));
        hex.setMaxLength(7);
        hex.setValue(String.format("#%06X", color & 0xFFFFFF));
        hex.setResponder(text -> {
            String t = text.replace("#", "");
            if (t.matches("[0-9a-fA-F]{6}")) color = 0xFF000000 | Integer.parseInt(t, 16);
        });
        addRenderableWidget(hex);
        for (int i = 0; i < TOOLS.length; i++) {
            int index = i;
            button(right + (i % 2) * 68, y + 4 + (i / 2) * 18, 66, TOOLS[i], () -> tool == index, () -> tool = index);
        }
        button(right, y + 42, 66, "Zur\u00fcck-Schritt", () -> false, this::undo);
        button(right + 68, y + 42, 66, "Original", () -> false, this::resetItem);
        button(right, y + 62, 134, "Speichern", () -> false, this::save);
        button(canvasX(), y + 82, 80, "Anderes Item", () -> false, () -> {
            item = null;
            message = "";
            rebuildWidgets();
        });
    }

    // ---------- Item laden ----------
    private List<Item> results() {
        List<Item> found = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) {
            found.addAll(List.of(Items.MACE, Items.NETHERITE_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_AXE,
                    Items.TOTEM_OF_UNDYING, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ELYTRA, Items.END_CRYSTAL,
                    Items.OBSIDIAN, Items.GLOWSTONE, Items.BOW, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_HELMET));
            return found;
        }
        for (Item candidate : BuiltInRegistries.ITEM) {
            if (candidate == Items.AIR) continue;
            ItemStack stack = new ItemStack(candidate);
            if (Config.id(stack).contains(q) || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) {
                found.add(candidate);
                if (found.size() >= 56) break;
            }
        }
        return found;
    }

    private int gridX(int i) {
        return width / 2 - 154 + (i % 14) * 22;
    }

    private int gridY(int i) {
        return height / 2 - 54 + (i / 14) * 22;
    }

    private void open(Item chosen) {
        String name = BuiltInRegistries.ITEM.getKey(chosen).getPath();
        for (String candidate : new String[]{"item/" + name, "block/" + name, "item/" + name + "_standby"}) {
            if (load(candidate)) {
                item = chosen;
                texture = candidate;
                undo.clear();
                message = "";
                rebuildWidgets();
                return;
            }
        }
        message = "Dieses Item hat keine einfache Textur.";
    }

    // Laedt die Textur so, wie sie gerade im Spiel aussieht
    private boolean load(String path) {
        Identifier id = Identifier.withDefaultNamespace("textures/" + path + ".png");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resource.isEmpty()) return false;
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int side = Math.min(image.getWidth(), image.getHeight());
            size = Math.min(side, 32);
            pixels = new int[size * size];
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) pixels[y * size + x] = image.getPixel(x * side / size, y * side / size);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    // ---------- Malen ----------
    private void remember() {
        undo.push(pixels.clone());
        if (undo.size() > 40) undo.removeLast();
    }

    private void undo() {
        if (!undo.isEmpty()) pixels = undo.pop();
    }

    private void paint(double mx, double my) {
        int x = (int) Math.floor((mx - canvasX()) / cell());
        int y = (int) Math.floor((my - canvasY()) / cell());
        if (x < 0 || y < 0 || x >= size || y >= size) return;
        int index = y * size + x;
        if (tool == 0) pixels[index] = color;
        else if (tool == 1) pixels[index] = 0;
        else if (tool == 2) fillArea(x, y, pixels[index]);
        else if ((pixels[index] >>> 24) != 0) {
            color = pixels[index];
            tool = 0;
            rebuildWidgets();
        }
    }

    private void fillArea(int startX, int startY, int old) {
        if (old == color) return;
        ArrayDeque<int[]> open = new ArrayDeque<>();
        open.add(new int[]{startX, startY});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            int x = p[0], y = p[1];
            if (x < 0 || y < 0 || x >= size || y >= size || pixels[y * size + x] != old) continue;
            pixels[y * size + x] = color;
            open.add(new int[]{x + 1, y});
            open.add(new int[]{x - 1, y});
            open.add(new int[]{x, y + 1});
            open.add(new int[]{x, y - 1});
        }
    }

    // ---------- Speichern ----------
    private Path file() {
        return Minecraft.getInstance().getResourcePackDirectory().resolve(PACK)
                .resolve("assets/minecraft/textures/" + texture + ".png");
    }

    private void save() {
        try {
            Path pack = Minecraft.getInstance().getResourcePackDirectory().resolve(PACK);
            Files.createDirectories(file().getParent());
            try (NativeImage image = new NativeImage(size, size, true)) {
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) image.setPixel(x, y, pixels[y * size + x]);
                }
                image.writeToFile(file());
            }
            int format = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES).major();
            JsonObject info = new JsonObject();
            info.addProperty("description", "Eigene Pixel aus Spezii Essentials");
            info.addProperty("min_format", format);
            info.addProperty("max_format", format);
            JsonObject meta = new JsonObject();
            meta.add("pack", info);
            Files.writeString(pack.resolve("pack.mcmeta"), meta.toString());
            reload();
            message = "Gespeichert! L\u00e4dt neu...";
        } catch (Exception e) {
            e.printStackTrace();
            message = "Fehler beim Speichern";
        }
    }

    private void resetItem() {
        try {
            if (Files.deleteIfExists(file())) {
                reload();
                message = "Original wird geladen. \u00d6ffne das Item gleich neu.";
            } else {
                load(texture);
                message = "";
            }
        } catch (Exception e) {
            e.printStackTrace();
            message = "Fehler";
        }
    }

    private static void reload() {
        Minecraft client = Minecraft.getInstance();
        PackRepository repo = client.getResourcePackRepository();
        repo.reload();
        String id = "file/" + PACK;
        repo.removePack(id);
        repo.addPack(id);  // ganz oben, damit es alle anderen Packs ueberdeckt
        client.options.updateResourcePacks(repo);
        client.reloadResourcePacks();
    }

    // ---------- Eingabe ----------
    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        for (Btn b : buttons) {
            if (inside(mx, my, b.x(), b.y(), b.w(), b.h())) {
                b.run().run();
                return true;
            }
        }
        if (item == null) {
            List<Item> list = results();
            for (int i = 0; i < list.size(); i++) {
                if (inside(mx, my, gridX(i), gridY(i), 20, 20)) {
                    open(list.get(i));
                    return true;
                }
            }
        } else {
            for (int i = 0; i < PALETTE.length; i++) {
                if (inside(mx, my, width / 2 + 20 + (i % 8) * 17, height / 2 - 82 + (i / 8) * 16, 15, 14)) {
                    color = PALETTE[i];
                    if (tool == 1 || tool == 3) tool = 0;
                    rebuildWidgets();
                    return true;
                }
            }
            if (inside(mx, my, canvasX(), canvasY(), size * cell(), size * cell())) {
                if (tool != 3) remember();
                paint(mx, my);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (item != null && tool < 2 && event.button() == 0) {
            paint(event.x(), event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    // ---------- Zeichnen ----------
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        g.fill(width / 2 - 162, height / 2 - 112, width / 2 + 162, height / 2 + 104, t.bottom());
        MenuScreen.box(g, width / 2 - 162, height / 2 - 112, 324, 22, t.tile(), t.accent());
        g.centeredText(font, Component.literal("Pixel-Editor"), width / 2, height / 2 - 105, t.accent());
        super.extractRenderState(g, mouseX, mouseY, delta);

        if (item == null) {
            List<Item> list = results();
            for (int i = 0; i < list.size(); i++) {
                boolean hover = inside(mouseX, mouseY, gridX(i), gridY(i), 20, 20);
                MenuScreen.box(g, gridX(i), gridY(i), 20, 20, hover ? t.hover() : t.tile(),
                        hover ? t.accent() : 0x40FFFFFF);
                g.item(new ItemStack(list.get(i)), gridX(i) + 2, gridY(i) + 2);
            }
        } else {
            int c = cell();
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int px = canvasX() + x * c, py = canvasY() + y * c;
                    g.fill(px, py, px + c, py + c, (x + y) % 2 == 0 ? 0xFF555555 : 0xFF444444);
                    int value = pixels[y * size + x];
                    if ((value >>> 24) != 0) g.fill(px, py, px + c, py + c, value);
                }
            }
            for (int i = 0; i < PALETTE.length; i++) {
                int x = width / 2 + 20 + (i % 8) * 17, y = height / 2 - 82 + (i / 8) * 16;
                if (PALETTE[i] == color) g.fill(x - 1, y - 1, x + 16, y + 15, 0xFFFFFFFF);
                g.fill(x, y, x + 15, y + 14, PALETTE[i]);
            }
            g.fill(width / 2 + 116, height / 2 - 14, width / 2 + 154, height / 2, color);
        }
        for (Btn b : buttons) {
            boolean hover = inside(mouseX, mouseY, b.x(), b.y(), b.w(), b.h());
            MenuScreen.box(g, b.x(), b.y(), b.w(), b.h(), hover ? t.hover() : t.tile(),
                    b.active().getAsBoolean() || hover ? t.accent() : 0x50FFFFFF);
            g.centeredText(font, Component.literal(b.label()), b.x() + b.w() / 2, b.y() + 4, t.text());
        }
        g.centeredText(font, Component.literal(message), width / 2 + 40, height / 2 + 90, t.text());
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(new MenuScreen());
    }
}
