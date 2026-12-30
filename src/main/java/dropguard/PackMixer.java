package dropguard;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Kopiert pro Kategorie die Dateien aus einem gewaehlten Pack in das Pack "Spezii-Mix". */
public class PackMixer {
    public static final String NAME = "Spezii-Mix";
    private static final String MARKER = "spezii.marker";

    public record Category(String label, String regex, String folder, String icon, String... preview) {
    }

    public static final Category[] CATEGORIES = {
            new Category("Mace", "mace(_.*)?", null, "mace", "item/mace"),
            new Category("Schwerter", ".*_sword(_.*)?", null, "netherite_sword",
                    "item/netherite_sword", "item/diamond_sword"),
            new Category("Werkzeuge", ".*_(axe|pickaxe|shovel|hoe)(_.*)?", null, "netherite_pickaxe",
                    "item/netherite_pickaxe", "item/netherite_axe"),
            new Category("R\u00fcstung", ".*_(helmet|chestplate|leggings|boots)(_.*)?",
                    "textures/entity/equipment/humanoid", "netherite_chestplate",
                    "item/netherite_helmet", "item/netherite_chestplate", "item/diamond_chestplate"),
            new Category("Elytra", "(broken_)?elytra(_.*)?", "textures/entity/equipment/wings/", "elytra",
                    "item/elytra"),
            new Category("Totem", "totem_of_undying(_.*)?", null, "totem_of_undying", "item/totem_of_undying"),
            new Category("Bogen", "(bow|crossbow)(_.*)?", null, "bow", "item/bow", "item/crossbow_standby"),
            new Category("Gapples", "(enchanted_)?golden_apple", null, "golden_apple", "item/golden_apple"),
            new Category("Kristall", "end_crystal(_.*)?", "textures/entity/end_crystal/", "end_crystal",
                    "item/end_crystal", "entity/end_crystal/end_crystal"),
            new Category("Obsidian", "obsidian", null, "obsidian", "block/obsidian"),
            new Category("Anchor", "respawn_anchor(_.*)?", null, "respawn_anchor",
                    "block/respawn_anchor_side4", "block/respawn_anchor_top"),
            new Category("Glowstone", "glowstone(_dust)?", null, "glowstone",
                    "block/glowstone", "item/glowstone_dust"),
            new Category("Pearls", "ender_pearl", null, "ender_pearl", "item/ender_pearl"),
    };

    private static final Pattern REFERENCE = Pattern.compile("\"(?:([a-z0-9_.-]+):)?([a-z0-9_./-]+)\"");

    private static Path packDir() {
        return Minecraft.getInstance().getResourcePackDirectory();
    }

    // Ordner der Instanz und der normale .minecraft-Ordner
    private static List<Path> sourceDirs() {
        List<Path> dirs = new ArrayList<>();
        dirs.add(packDir());
        String appdata = System.getenv("APPDATA");
        Path vanilla = appdata != null ? Path.of(appdata, ".minecraft", "resourcepacks")
                : Path.of(System.getProperty("user.home"), ".minecraft", "resourcepacks");
        if (Files.isDirectory(vanilla)) dirs.add(vanilla);
        return dirs;
    }

    private static Path find(String name) {
        for (Path dir : sourceDirs()) {
            Path p = dir.resolve(name);
            if (Files.exists(p)) return p;
        }
        return null;
    }

    public static List<String> listPacks() {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Path dir : sourceDirs()) {
            try (Stream<Path> files = Files.list(dir)) {
                files.filter(p -> !p.getFileName().toString().startsWith("Spezii-"))
                        .filter(p -> Files.isDirectory(p) || p.getFileName().toString().endsWith(".zip"))
                        .forEach(p -> names.add(p.getFileName().toString()));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return new ArrayList<>(names);
    }

    /** Ein Bild fuer die Vorschau, direkt aus dem Pack gelesen. */
    public record Picture(int size, int[] pixels) {
    }

    public static List<Picture> preview(String pack, Category category) {
        List<Picture> pictures = new ArrayList<>();
        Path source = pack == null ? null : find(pack);
        if (source == null) return pictures;
        try (FileSystem zip = Files.isDirectory(source) ? null : FileSystems.newFileSystem(source)) {
            Path root = zip == null ? source : zip.getPath("/");
            for (String texture : category.preview()) {
                Path file = root.resolve("assets/minecraft/textures/" + texture + ".png");
                if (!Files.isRegularFile(file)) continue;
                try (InputStream in = Files.newInputStream(file); NativeImage image = NativeImage.read(in)) {
                    // Animierte Texturen: nur das erste Bild; grosse Texturen verkleinern
                    int side = Math.min(image.getWidth(), image.getHeight());
                    int size = Math.min(side, 48);
                    int[] pixels = new int[size * size];
                    for (int y = 0; y < size; y++) {
                        for (int x = 0; x < size; x++) pixels[y * size + x] = image.getPixel(x * side / size, y * side / size);
                    }
                    pictures.add(new Picture(size, pixels));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return pictures;
    }

    /** Baut das Pack neu und aktiviert es. Gibt eine Meldung fuer das Menue zurueck. */
    public static String apply() {
        try {
            Path out = packDir().resolve(NAME);
            if (Files.exists(out) && !Files.exists(out.resolve(MARKER))) {
                return "Ordner " + NAME + " existiert schon, bitte umbenennen.";
            }
            delete(out);
            Files.createDirectories(out);
            Files.writeString(out.resolve(MARKER), "Spezii Essentials");

            int count = 0;
            JsonObject meta = null;
            for (Category category : CATEGORIES) {
                String choice = Config.INSTANCE.packChoice.get(category.label());
                if (choice == null) continue;
                Path source = find(choice);
                if (source == null) continue;
                try (FileSystem zip = Files.isDirectory(source) ? null : FileSystems.newFileSystem(source)) {
                    Path root = zip == null ? source : zip.getPath("/");
                    if (meta == null && Files.exists(root.resolve("pack.mcmeta"))) {
                        meta = JsonParser.parseString(Files.readString(root.resolve("pack.mcmeta")))
                                .getAsJsonObject().getAsJsonObject("pack");
                    }
                    count += copy(root, out, category);
                }
            }
            if (count == 0 || meta == null) {
                return "Keine passenden Dateien gefunden.";
            }
            meta.addProperty("description", "Gemischt mit Spezii Essentials");
            JsonObject full = new JsonObject();
            full.add("pack", meta);
            Files.writeString(out.resolve("pack.mcmeta"), full.toString());
            activate();
            return count + " Dateien gemischt. L\u00e4dt neu...";
        } catch (Exception e) {
            e.printStackTrace();
            return "Fehler: " + e.getClass().getSimpleName();
        }
    }

    private static int copy(Path root, Path out, Category category) throws IOException {
        Path assets = root.resolve("assets");
        if (!Files.isDirectory(assets)) return 0;
        Pattern name = Pattern.compile(category.regex());
        ArrayDeque<String> queue = new ArrayDeque<>();
        try (Stream<Path> files = Files.walk(assets)) {
            files.filter(Files::isRegularFile).forEach(file -> {
                String rel = root.relativize(file).toString().replace('\\', '/');
                String[] parts = rel.split("/", 3);
                if (parts.length < 3) return;
                String inner = parts[2];
                String base = file.getFileName().toString().split("\\.")[0];
                boolean itemFile = inner.startsWith("items/") || inner.startsWith("models/item/")
                        || inner.startsWith("textures/item/") || inner.startsWith("models/block/")
                        || inner.startsWith("textures/block/") || inner.startsWith("blockstates/");
                boolean inFolder = category.folder() != null && inner.startsWith(category.folder());
                if ((itemFile && name.matcher(base).matches()) || inFolder) queue.add(rel);
            });
        }

        Set<String> done = new HashSet<>();
        while (!queue.isEmpty()) {
            String rel = queue.poll();
            Path from = root.resolve(rel);
            if (!done.add(rel) || !Files.isRegularFile(from)) continue;
            Path to = out.resolve(rel).normalize();
            if (!to.startsWith(out)) continue;
            Files.createDirectories(to.getParent());
            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
            if (rel.endsWith(".png")) queue.add(rel + ".mcmeta");
            if (rel.endsWith(".json")) {
                // Verweise auf andere Modelle und Texturen mitnehmen
                Matcher m = REFERENCE.matcher(Files.readString(from));
                while (m.find()) {
                    String ns = m.group(1) == null ? "minecraft" : m.group(1);
                    queue.add("assets/" + ns + "/models/" + m.group(2) + ".json");
                    queue.add("assets/" + ns + "/textures/" + m.group(2) + ".png");
                }
            }
        }
        return done.size();
    }

    private static void delete(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path p : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
        }
    }

    private static void activate() {
        Minecraft client = Minecraft.getInstance();
        PackRepository repo = client.getResourcePackRepository();
        repo.reload();
        String id = "file/" + NAME;
        repo.removePack(id);
        repo.addPack(id);
        client.options.updateResourcePacks(repo);
        client.reloadResourcePacks();
    }
}
