package dropguard;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("dropguard.json");
    public static Config INSTANCE = load();

    public Set<String> locked = new HashSet<>();
    /** Einstellungen fuer einen Effekt. */
    public static class Fx {
        public boolean on = true;
        public int type = 0;
        public int size = 100;
        public int density = 100;
        public int speed = 100;
        public int color = 0;  // 0 = Originalfarbe, sonst 0xRRGGBB
        // Alle angewendeten Effekte; "type" ist nur der gerade angezeigte
        public java.util.Set<Integer> active = new java.util.LinkedHashSet<>();
    }

    public Fx mace = defaultMace();
    public Fx kill = new Fx();
    public Fx pop = new Fx();
    public boolean killPlayers = true;
    public boolean killMobs = true;
    public boolean dropProtect = true;
    public boolean totemEnabled = true;
    public int totemHeld = 100;  // Prozent
    public int totemPop = 100;   // Prozent

    public int handSize = 100;   // Prozent
    public boolean enabled = true;
    public int theme = 0;
    public int menuSize = 1;

    public java.util.Map<String, Integer> dropScale = new java.util.HashMap<>();  // Prozent
    public java.util.Map<String, String> packChoice = new java.util.HashMap<>();

    public java.util.Set<String> equipped = new java.util.HashSet<>();  // Cosmetics

    public boolean auctionAutoOpen = true;
    public java.util.List<String> auctionHistory = new java.util.ArrayList<>();
    public double auctionStart = 0;
    public boolean english = false;
    public int lootMode = 0;  // Dropped Loot, 0 = wie im Spiel
    public boolean lyrics = false;
    public int lyricsSize = 150, lyricsSpeed = 100, lyricsOffset = 0;  // Versatz in Zehntelsekunden
    public int lyricsPosition = 2, lyricsColor = 0, lyricsAnimation = 0;
    public int lyricsPlace = 0;  // 0 = schwebend, 1 oben, 2 mitte, 3 unten
    public int lyricsStyle = 0;
    public boolean lyricsBold = false, lyricsItalic = false, lyricsWords = true, lyricsEnemy = true;
    public boolean share = false;      // Cosmetics mit anderen teilen
    public boolean showOthers = true;  // Cosmetics der anderen anzeigen
    public boolean petHat = true;  // Tier traegt den ausgeruesteten Hut

    public static Fx defaultMace() {
        Fx fx = new Fx();
        fx.active.add(0);  // Schockwelle
        return fx;
    }

    public static float dropFactor(ItemStack stack) {
        if (!INSTANCE.enabled || stack.isEmpty()) return 1f;
        return INSTANCE.dropScale.getOrDefault(id(stack), 100) / 100f;
    }

    public static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static boolean isLocked(ItemStack stack) {
        return INSTANCE.enabled && INSTANCE.dropProtect && !stack.isEmpty() && INSTANCE.locked.contains(id(stack));
    }

    public static void toggleLock(ItemStack stack) {
        if (stack.isEmpty()) return;
        String key = id(stack);
        if (!INSTANCE.locked.remove(key)) INSTANCE.locked.add(key);
        save();
    }

    private static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return new Config();
    }

    public static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(INSTANCE));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
