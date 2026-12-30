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
    public boolean shockwave = true;
    public boolean sparks = false;
    public boolean flames = false;
    public boolean explosion = false;
    public int totemHeld = 100;  // Prozent
    public int totemPop = 100;   // Prozent

    public int handSize = 100;   // Prozent
    public boolean killEffect = false;
    public boolean stars = false;
    public boolean hearts = false;
    public boolean sonic = false;
    public boolean totemSparks = false;
    public boolean killFirework = false;
    public boolean enabled = true;
    public int theme = 0;
    public int menuSize = 1;

    public java.util.Map<String, Integer> dropScale = new java.util.HashMap<>();  // Prozent
    public java.util.Map<String, String> packChoice = new java.util.HashMap<>();

    public static float dropFactor(ItemStack stack) {
        if (!INSTANCE.enabled || stack.isEmpty()) return 1f;
        return INSTANCE.dropScale.getOrDefault(id(stack), 100) / 100f;
    }

    public static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static boolean isLocked(ItemStack stack) {
        return INSTANCE.enabled && !stack.isEmpty() && INSTANCE.locked.contains(id(stack));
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
