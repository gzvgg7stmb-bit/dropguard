package dropguard;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Dreht eine Puppe (oder ein Tier) mit den Cosmetics im Menue. */
final class CosmeticPreview {
    private CosmeticPreview() {
    }

    static void draw(GuiGraphicsExtractor g, List<Cosmetics.Cosmetic> worn, boolean petView, float angle,
                     int left, int top, int w, int h) {
        float time = (System.currentTimeMillis() % 100000) / 1000f;
        PoseStack pose = new PoseStack();
        CosmeticLayer.captured.clear();
        CosmeticLayer.brightness = 1f;
        Cosmetics.Cosmetic pet = null, hat = null;
        for (Cosmetics.Cosmetic cos : worn) {
            if (cos.slot() == 4) pet = cos;
            if (cos.slot() == 0) hat = cos;
        }
        if (petView) {
            if (pet != null) {
                float[] head = Pets.draw(pose, null, pet, time, 0);
                if (hat != null && Config.INSTANCE.petHat) {
                    pose.translate(0, head[0] / 16f, head[1] / 16f);
                    pose.scale(head[2] / 8f, head[2] / 8f, head[2] / 8f);
                    pose.translate(0, 8 / 16f, 0);
                    CosmeticLayer.head(pose, null, hat, color(hat, time), time);
                }
            }
        } else {
            CosmeticLayer.Mesh body = new CosmeticLayer.Mesh();
            body.box(-4, -8, -4, 4, 0, 4, 0xC68E6E);
            body.box(-4, 0, -2, 4, 12, 2, 0x3C5A8C);
            body.box(-8, 0, -2, -4, 12, 2, 0xC68E6E);
            body.box(4, 0, -2, 8, 12, 2, 0xC68E6E);
            body.box(-4, 12, -2, -0.1f, 24, 2, 0x2C3040);
            body.box(0.1f, 12, -2, 4, 24, 2, 0x2C3040);
            body.box(-2.5f, -4.5f, -4.2f, -0.8f, -3.2f, -4, 0x202028); // Augen zeigen die Vorderseite
            body.box(0.8f, -4.5f, -4.2f, 2.5f, -3.2f, -4, 0x202028);
            body.submit(pose, null);
            for (Cosmetics.Cosmetic cos : worn) {
                int main = color(cos, time);
                switch (cos.slot()) {
                    case 0 -> CosmeticLayer.head(pose, null, cos, main, time);
                    case 1 -> CosmeticLayer.back(pose, null, cos, main, time);
                    case 2 -> CosmeticLayer.shoulder(pose, null, cos, main, time);
                    case 3 -> CosmeticLayer.aura(pose, null, cos, main, time);
                    default -> {
                    }
                }
                if (cos.slot() < 3 && cos.rarity() >= 2) {
                    CosmeticLayer.Mesh glitter = new CosmeticLayer.Mesh();
                    Extras.glitter(glitter, cos, main, time);
                    glitter.submit(pose, null);
                }
            }
        }

        float scale = petView ? 4f : 2.3f;
        float cx = left + w / 2f;
        float cy = petView ? top + h - 18 : top + h / 2f - 2;
        float sin = (float) Math.sin(angle), cos = (float) Math.cos(angle);
        // hinterste Flaechen zuerst malen
        record Flat(float[] x, float[] y, float depth, int color) {
        }
        List<Flat> flats = new ArrayList<>();
        for (var face : CosmeticLayer.captured) {
            float[] x = new float[4], y = new float[4];
            float depth = 0;
            for (int i = 0; i < 4; i++) {
                float px = face.p()[i * 3], py = face.p()[i * 3 + 1], pz = face.p()[i * 3 + 2];
                x[i] = cx + (px * cos - pz * sin) * scale;
                y[i] = cy + py * scale;
                depth += px * sin + pz * cos;
            }
            flats.add(new Flat(x, y, depth, 0xFF000000 | face.color()));
        }
        CosmeticLayer.captured.clear();
        flats.sort(Comparator.comparingDouble((Flat f) -> f.depth()).reversed());
        for (Flat f : flats) fill(g, f.x(), f.y(), f.color(), left + 2, top + 2, left + w - 2, top + h - 2);
    }

    private static int color(Cosmetics.Cosmetic cos, float time) {
        return cos.color() < 0 ? CosmeticLayer.rainbow(time * 0.25f) : cos.color();
    }

    // Viereck Zeile fuer Zeile ausfuellen
    private static void fill(GuiGraphicsExtractor g, float[] x, float[] y, int color,
                             int minX, int minY, int maxX, int maxY) {
        float low = Math.min(Math.min(y[0], y[1]), Math.min(y[2], y[3]));
        float high = Math.max(Math.max(y[0], y[1]), Math.max(y[2], y[3]));
        float[] hits = new float[4];
        for (int row = Math.max(minY, (int) low); row < Math.min(maxY, (int) Math.ceil(high)); row++) {
            int count = 0;
            float line = row + 0.5f;
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                if ((y[i] <= line) != (y[j] <= line)) {
                    hits[count++] = x[i] + (line - y[i]) / (y[j] - y[i]) * (x[j] - x[i]);
                }
            }
            Arrays.sort(hits, 0, count);
            for (int i = 0; i + 1 < count; i += 2) {
                int from = Math.max(minX, Math.round(hits[i]));
                int to = Math.min(maxX, Math.max(Math.round(hits[i]) + 1, Math.round(hits[i + 1])));
                if (to > from) g.fill(from, row, to, row + 1, color);
            }
        }
    }
}
