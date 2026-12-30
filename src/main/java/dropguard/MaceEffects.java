package dropguard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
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
        for (int i = 0; i < 40; i++) {
            double a = Math.random() * Math.PI * 2;
            double vx = Math.cos(a) * 0.3, vz = Math.sin(a) * 0.3;
            if (c.sparks) level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y + 1, z, vx * 3, Math.random() - 0.3, vz * 3);
            if (c.flames) level.addParticle(ParticleTypes.FLAME, x, y + 0.5, z, vx, Math.random() * 0.2, vz);
        }
    }

    public static void tick(Level current) {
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
