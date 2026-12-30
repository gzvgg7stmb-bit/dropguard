package dropguard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class MaceEffects {
    private static final class Wave {
        final Level level;
        final double x, y, z;
        int age;

        Wave(Level level, double x, double y, double z) {
            this.level = level;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final List<Wave> WAVES = new ArrayList<>();

    public static void hit(Level level, Entity target) {
        double x = target.getX(), y = target.getY(), z = target.getZ();
        Config c = Config.INSTANCE;

        if (c.shockwave) {
            // Boden unter dem Ziel suchen (max. 6 Bloecke)
            BlockPos pos = BlockPos.containing(x, y - 0.1, z);
            for (int i = 0; i < 6 && level.getBlockState(pos).isAir(); i++) pos = pos.below();
            if (!level.getBlockState(pos).isAir()) WAVES.add(new Wave(level, x, pos.getY() + 1.05, z));
        }
        if (c.explosion) level.addParticle(ParticleTypes.EXPLOSION, x, y + 1, z, 0, 0, 0);
        if (c.sonic) level.addParticle(ParticleTypes.SONIC_BOOM, x, y + 1, z, 0, 0, 0);
        for (int i = 0; i < 40; i++) {
            double a = Math.random() * Math.PI * 2;
            double vx = Math.cos(a) * 0.3, vz = Math.sin(a) * 0.3;
            if (c.stars) level.addParticle(ParticleTypes.END_ROD, x, y + 1, z, vx, Math.random() * 0.4, vz);
            if (c.totemSparks) level.addParticle(ParticleTypes.TOTEM_OF_UNDYING, x, y + 1, z, vx, Math.random() * 0.6, vz);
            if (c.hearts && i < 8) level.addParticle(ParticleTypes.HEART, x + vx * 3, y + 1 + Math.random(), z + vz * 3, 0, 0, 0);
            if (c.sparks) level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, vx * 3, Math.random() - 0.3, vz * 3);
            if (c.flames) level.addParticle(ParticleTypes.FLAME, x, y + 0.5, z, vx, Math.random() * 0.2, vz);
        }
    }

    private static LivingEntity watched;
    private static int watchTicks;

    // Merkt sich das zuletzt getroffene Ziel fuer den Kill-Effekt
    public static void watch(Entity target) {
        if (target instanceof LivingEntity living) {
            watched = living;
            watchTicks = 40;
        }
    }

    private static void tickKill() {
        if (watched == null) return;
        if (watched.isDeadOrDying()) {
            if (Config.INSTANCE.enabled && Config.INSTANCE.killEffect) {
                for (int i = 0; i < 60; i++) {
                    double a = i * 0.4;
                    watched.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                            watched.getX() + Math.cos(a) * 0.7, watched.getY() + i * 0.05,
                            watched.getZ() + Math.sin(a) * 0.7, 0, 0.03, 0);
                }
            }
            if (Config.INSTANCE.enabled && Config.INSTANCE.killFirework) {
                for (int i = 0; i < 80; i++) {
                    watched.level().addParticle(ParticleTypes.FIREWORK, watched.getX(), watched.getY() + 1.5,
                            watched.getZ(), (Math.random() - 0.5) * 0.6, (Math.random() - 0.3) * 0.6,
                            (Math.random() - 0.5) * 0.6);
                }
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
            w.age++;
            double radius = w.age * 0.55;
            int points = 12 + w.age * 6;
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                double dx = Math.cos(a), dz = Math.sin(a);
                double px = w.x + dx * radius, pz = w.z + dz * radius;
                BlockState ground = w.level.getBlockState(BlockPos.containing(px, w.y - 0.5, pz));
                if (ground.isAir()) continue;
                w.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), px, w.y, pz, dx, 2.0, dz);
                if (i % 3 == 0) w.level.addParticle(ParticleTypes.CLOUD, px, w.y, pz, dx * 0.1, 0.02, dz * 0.1);
            }
        }
    }
}
