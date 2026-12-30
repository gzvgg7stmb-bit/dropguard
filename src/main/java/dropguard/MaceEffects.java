package dropguard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Effekte fuer Mace-Treffer und Kills. Nur fuer dich sichtbar. */
public class MaceEffects {
    public static final String[] TYPES = {
            "Schockwelle", "Funken", "Flammen", "Explosion", "Sternenregen", "Herzen", "Spirale", "Feuerwerk",
            "Schneesturm", "Noten", "Enderportal", "Blitzs\u00e4ule", "Kirschbl\u00fcten", "Schallwelle",
            "Seelen", "Lavaspritzer", "Tornado", "Verzauberung", "Tinte", "Leuchtstaub",
            "Gl\u00fccksfunken", "Zornwolken", "Kritisch", "Magietreffer", "Herzsplitter", "Schwerthiebe",
            "Rauchs\u00e4ule", "Meeresruf", "Wachsglanz", "Kupferfunken", "Sculk-Seelen", "Konfetti"};

    private static final class Wave {
        final Level level;
        final double x, y, z;
        final Config.Fx fx;
        float age;

        Wave(Level level, double x, double y, double z, Config.Fx fx) {
            this.level = level;
            this.x = x;
            this.y = y;
            this.z = z;
            this.fx = fx;
        }
    }

    private static final List<Wave> WAVES = new ArrayList<>();
    private static LivingEntity watched;
    private static int watchTicks;

    public static void play(Level level, double x, double y, double z, Config.Fx fx) {
        for (int type : fx.active) {
            playOne(level, x, y, z, fx, Math.floorMod(type, TYPES.length));
        }
    }

    private static void playOne(Level level, double x, double y, double z, Config.Fx fx, int type) {
        double size = fx.size / 100.0, speed = fx.speed / 100.0;
        int count = Math.max(1, 40 * fx.density / 100);
        if (type == 0) { // Boden unter dem Ziel suchen
            BlockPos pos = BlockPos.containing(x, y - 0.1, z);
            for (int i = 0; i < 6 && level.getBlockState(pos).isAir(); i++) pos = pos.below();
            if (!level.getBlockState(pos).isAir()) WAVES.add(new Wave(level, x, pos.getY() + 1.05, z, fx));
            return;
        }
        if (type == 3) {
            for (int i = 0; i < Math.max(1, count / 10); i++) {
                level.addParticle(ParticleTypes.EXPLOSION, x + (Math.random() - 0.5) * size * 2,
                        y + 1 + (Math.random() - 0.5) * size, z + (Math.random() - 0.5) * size * 2, 0, 0, 0);
            }
            return;
        }
        for (int i = 0; i < count; i++) {
            double a = Math.random() * Math.PI * 2;
            double vx = Math.cos(a) * 0.3 * size * speed, vz = Math.sin(a) * 0.3 * size * speed;
            double vy = (Math.random() - 0.3) * 0.5 * size * speed;
            switch (type) {
                case 1 -> add(level, fx, ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, vx * 3, vy, vz * 3);
                case 2 -> add(level, fx, ParticleTypes.FLAME, x, y + 0.5, z, vx / 2, Math.abs(vy) / 2, vz / 2);
                case 4 -> add(level, fx, ParticleTypes.END_ROD, x, y + 1, z, vx / 2, vy, vz / 2);
                case 5 -> add(level, fx, ParticleTypes.HEART, x + vx * 3, y + 1 + Math.random() * size, z + vz * 3, 0, 0, 0);
                case 6 -> {
                    double turn = i * 0.45;
                    add(level, fx, ParticleTypes.SOUL_FIRE_FLAME, x + Math.cos(turn) * 0.8 * size,
                            y + i * 2.5 * size / count, z + Math.sin(turn) * 0.8 * size, 0, 0.03 * speed, 0);
                }
                case 7 -> add(level, fx, ParticleTypes.FIREWORK, x, y + 1.5, z, vx, vy, vz);
                case 8 -> add(level, fx, ParticleTypes.SNOWFLAKE, x, y + 1.5, z, vx, vy, vz);
                case 9 -> add(level, fx, ParticleTypes.NOTE, x + vx * 4, y + 1 + Math.random() * size, z + vz * 4,
                        Math.random(), 0, 0);
                case 10 -> add(level, fx, ParticleTypes.PORTAL, x, y + 1, z, vx * 4, vy * 4, vz * 4);
                case 11 -> add(level, fx, ParticleTypes.ELECTRIC_SPARK, x + vx / 2, y + i * 5.0 * size / count,
                        z + vz / 2, 0, 0.1 * speed, 0);
                case 12 -> add(level, fx, ParticleTypes.CHERRY_LEAVES, x + vx * 6, y + 2 + Math.random() * size,
                        z + vz * 6, 0, 0, 0);
                case 13 -> {
                    if (i % 10 == 0) add(level, fx, ParticleTypes.SONIC_BOOM, x, y + 0.5 + i * 0.05 * size, z, 0, 0, 0);
                }
                case 14 -> add(level, fx, ParticleTypes.SOUL, x + vx * 3, y + 0.3, z + vz * 3, 0,
                        0.08 * speed, 0);
                case 15 -> add(level, fx, ParticleTypes.LAVA, x + vx, y + 0.5, z + vz, 0, 0, 0);
                case 16 -> {
                    double turn = i * 0.6, radius = (0.2 + 1.2 * i / count) * size;
                    add(level, fx, ParticleTypes.CLOUD, x + Math.cos(turn) * radius, y + i * 3.0 * size / count,
                            z + Math.sin(turn) * radius, -Math.sin(turn) * 0.1 * speed, 0.02,
                            Math.cos(turn) * 0.1 * speed);
                }
                case 17 -> add(level, fx, ParticleTypes.ENCHANT, x, y + 2, z, vx * 4, vy * 4, vz * 4);
                case 18 -> add(level, fx, ParticleTypes.SQUID_INK, x, y + 1, z, vx, vy, vz);
                case 19 -> add(level, fx, ParticleTypes.GLOW, x + vx * 4, y + 1 + vy * 3, z + vz * 4, 0, 0, 0);
                case 20 -> add(level, fx, ParticleTypes.HAPPY_VILLAGER, x + vx * 4, y + 1 + vy * 3, z + vz * 4, 0, 0, 0);
                case 21 -> add(level, fx, ParticleTypes.ANGRY_VILLAGER, x + vx * 4, y + 1 + Math.random() * size,
                        z + vz * 4, 0, 0, 0);
                case 22 -> add(level, fx, ParticleTypes.CRIT, x, y + 1, z, vx * 4, vy * 4, vz * 4);
                case 23 -> add(level, fx, ParticleTypes.ENCHANTED_HIT, x, y + 1, z, vx * 4, vy * 4, vz * 4);
                case 24 -> add(level, fx, ParticleTypes.DAMAGE_INDICATOR, x, y + 1, z, vx, vy, vz);
                case 25 -> {
                    if (i % 4 == 0) add(level, fx, ParticleTypes.SWEEP_ATTACK, x + vx * 5, y + 1 + vy * 2,
                            z + vz * 5, 0, 0, 0);
                }
                case 26 -> add(level, fx, ParticleTypes.CAMPFIRE_COSY_SMOKE, x + vx, y + 0.3, z + vz, 0,
                        0.08 * speed, 0);
                case 27 -> add(level, fx, ParticleTypes.NAUTILUS, x, y + 2, z, vx * 4, vy * 4, vz * 4);
                case 28 -> add(level, fx, ParticleTypes.WAX_ON, x + vx * 3, y + 1 + vy * 3, z + vz * 3,
                        vx * 20, vy * 20, vz * 20);
                case 29 -> add(level, fx, ParticleTypes.SCRAPE, x + vx * 3, y + 1 + vy * 3, z + vz * 3,
                        vx * 20, vy * 20, vz * 20);
                case 30 -> add(level, fx, ParticleTypes.SCULK_SOUL, x + vx * 2, y + 0.3, z + vz * 2, 0,
                        0.08 * speed, 0);
                default -> add(level, fx, ParticleTypes.COMPOSTER, x + vx * 5, y + 1 + vy * 4, z + vz * 5, 0, 0, 0);
            }
        }
    }

    // Mit eigener Farbe werden farbige Staubpartikel benutzt
    private static void add(Level level, Config.Fx fx, ParticleOptions original,
                            double x, double y, double z, double vx, double vy, double vz) {
        if (fx.color == 0) {
            level.addParticle(original, x, y, z, vx, vy, vz);
        } else {
            level.addParticle(new DustParticleOptions(fx.color, 1.3f),
                    x + vx * Math.random() * 4, y + vy * Math.random() * 4, z + vz * Math.random() * 4, vx, vy, vz);
        }
    }

    // Merkt sich das zuletzt getroffene Ziel fuer den Kill-Effekt
    public static void watch(Entity target) {
        if (target instanceof LivingEntity living) {
            watched = living;
            watchTicks = 40;
        }
    }

    private static void tickKill() {
        if (watched == null) return;
        Config c = Config.INSTANCE;
        if (watched.isDeadOrDying()) {
            boolean wanted = watched instanceof Player ? c.killPlayers : c.killMobs;
            if (c.enabled && c.kill.on && wanted) {
                play(watched.level(), watched.getX(), watched.getY(), watched.getZ(), c.kill);
            }
            watched = null;
        } else if (--watchTicks <= 0) {
            watched = null;
        }
    }

    public static void tick(Level current) {
        tickKill();
        WAVES.removeIf(w -> w.level != current || w.age >= 12);
        for (Wave w : WAVES) {
            w.age += w.fx.speed / 100f;
            double radius = w.age * 0.55 * w.fx.size / 100.0;
            int points = Math.max(6, (int) ((12 + w.age * 6) * w.fx.density / 100));
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                double dx = Math.cos(a), dz = Math.sin(a);
                double px = w.x + dx * radius, pz = w.z + dz * radius;
                BlockState ground = w.level.getBlockState(BlockPos.containing(px, w.y - 0.5, pz));
                if (ground.isAir()) continue;
                if (w.fx.color != 0) {
                    w.level.addParticle(new DustParticleOptions(w.fx.color, 1.5f), px, w.y + 0.1, pz, 0, 0, 0);
                } else {
                    w.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), px, w.y, pz, dx, 2.0, dz);
                    if (i % 3 == 0) w.level.addParticle(ParticleTypes.CLOUD, px, w.y, pz, dx * 0.1, 0.02, dz * 0.1);
                }
            }
        }
    }
}
