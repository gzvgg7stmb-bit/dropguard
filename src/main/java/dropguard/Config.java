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

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static boolean isLocked(ItemStack stack) {
        return !stack.isEmpty() && INSTANCE.locked.contains(id(stack));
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
