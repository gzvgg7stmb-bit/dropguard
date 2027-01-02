package dropguard;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;

/** Die Tiere. Fuesse bei y = 0, nach oben ist negativ, vorne ist -z. */
public final class Pets {
    private Pets() {
    }

    /** Zeichnet das Tier und gibt {Kopf-Oberkante, Kopf-z, Kopfbreite} fuer den Hut zurueck. */
    static float[] draw(PoseStack pose, SubmitNodeCollector out, Cosmetics.Cosmetic pet, float time, float speed) {
        CosmeticLayer.Mesh m = new CosmeticLayer.Mesh();
        int c = pet.color(), a = pet.accent(), dark = 0x151518;
        float step = (float) Math.sin(time * 11) * 1.6f * speed;
        float hop = (float) Math.abs(Math.sin(time * 9)) * 3 * speed;
        float idle = (float) Math.sin(time * 2) * 0.3f;
        float[] head = Critters.draw(m, pet.shape(), c, a, time, step, hop, idle);
        if (head != null) {
            m.submit(pose, out);
            return head;
        }
        switch (pet.shape()) {
            case "penguin", "owl", "parrot" -> {
                boolean flies = !pet.shape().equals("penguin");
                float lift = flies ? 9 + (float) Math.sin(time * 3) * 1.5f : 0;
                float waddle = flies ? 0 : step * 0.4f;
                float flap = flies ? (float) Math.sin(time * 14) * 3 : Math.abs(step);
                m.box(-3 + waddle, -9 - lift, -2.5f, 3 + waddle, -1 - lift, 2.5f, c);
                m.box(-2 + waddle, -7.5f - lift, -2.8f, 2 + waddle, -1.5f - lift, -2.5f, a);
                m.box(-3 + waddle, -14 - lift + idle, -3, 3 + waddle, -9 - lift + idle, 3, c);
                for (int s = -1; s <= 1; s += 2) {
                    m.quad(CosmeticLayer.shade(c, 0.8f), s * 3 + waddle, -8 - lift, -1, s * (6 + flap * 0.5f) + waddle,
                            -5 - lift - flap, 0, s * (5 + flap * 0.3f) + waddle, -2 - lift - flap, 1,
                            s * 3 + waddle, -3 - lift, 1);
                    m.cube(s * 1.4f + waddle, -12.3f - lift + idle, -3.1f, pet.shape().equals("owl") ? 0.9f : 0.5f,
                            pet.shape().equals("owl") ? 0xFFC52E : dark);
                    m.box(s * 1.5f - 1 + waddle, -1 - lift, -3, s * 1.5f + 1 + waddle, -lift, 0.5f, 0xFF9A1F);
                    if (pet.shape().equals("owl")) m.cube(s * 2.6f, -14.6f - lift + idle, 0, 0.8f, c);
                }
                m.box(-0.8f + waddle, -11.3f - lift + idle, -4.4f, 0.8f + waddle, -10 - lift + idle, -3, 0xFF9A1F);
                if (pet.shape().equals("parrot")) m.box(-1, -3 - lift, 2.5f, 1, 2 - lift, 4, a);
                head = new float[]{-14 - lift + idle, 0, 6};
            }
            case "dragon", "enderdragon" -> {
                float lift = 10 + (float) Math.sin(time * 3) * 2;
                float flap = (float) Math.sin(time * 6) * 4;
                m.box(-2.5f, -lift - 5, -4, 2.5f, -lift, 4, c);
                m.box(-2, -lift - 1, -3.5f, 2, -lift + 0.4f, 3.5f, a);
                m.box(-3, -lift - 9, -8, 3, -lift - 4, -3, c);
                m.box(-2, -lift - 6.5f, -10.5f, 2, -lift - 4, -8, c);
                for (int s = -1; s <= 1; s += 2) {
                    m.cube(s * 1.8f, -lift - 7.3f, -8.1f, 0.6f, a);
                    m.box(s * 2 - 0.5f, -lift - 11.5f, -5, s * 2 + 0.5f, -lift - 9, -4, a);
                    m.quad(CosmeticLayer.shade(c, 0.7f), s * 2.5f, -lift - 4, -2, s * 12, -lift - 8 - flap, -1,
                            s * 10, -lift - 3 - flap * 0.6f, 3, s * 2.5f, -lift - 3, 2);
                    m.quad(a, s * 2.5f, -lift - 4.4f, -2.2f, s * 12, -lift - 8.4f - flap, -1.2f,
                            s * 12, -lift - 7.6f - flap, -0.8f, s * 2.5f, -lift - 3.6f, -1.8f);
                    m.box(s * 2 - 0.8f, -lift, -2.5f, s * 2 + 0.8f, -lift + 2.5f, -1, c);
                }
                for (int i = 0; i < 5; i++) {
                    float x = (float) Math.sin(time * 3 - i * 0.8f) * i * 0.5f, w = 1.6f - i * 0.25f;
                    m.cube(x, -lift - 2.5f + i * 0.3f, 4.8f + i * 1.8f, w, c);
                    m.cube(x, -lift - 2.8f - w + i * 0.3f, 4.8f + i * 1.8f, 0.4f, a);
                }
                head = new float[]{-lift - 9, -5.5f, 6};
            }
            case "bee", "bat" -> {
                boolean bee = pet.shape().equals("bee");
                float lift = 13 + (float) Math.sin(time * 4) * 2;
                float flap = (float) Math.sin(time * (bee ? 40 : 12)) * (bee ? 2 : 4);
                m.box(-3, -lift - 5, -3.5f, 3, -lift, 3.5f, c);
                if (bee) {
                    for (int i = 0; i < 2; i++) m.box(-3.1f, -lift - 5.1f, -1 + i * 2.6f, 3.1f, -lift + 0.1f, 0.2f + i * 2.6f, a);
                    m.cube(0, -lift - 2, 4.3f, 0.5f, a);
                }
                for (int s = -1; s <= 1; s += 2) {
                    m.cube(s * 1.5f, -lift - 3, -3.6f, 0.7f, bee ? dark : 0xFF3B4E);
                    m.box(s * 1.5f - 0.3f, -lift - (bee ? 7.5f : 7), -2.8f, s * 1.5f + 0.3f, -lift - 5, -2.2f, bee ? a : c);
                    if (bee) {
                        m.quad(0xDDF4FF, s, -lift - 5, -1, s * 6, -lift - 8 - flap, -2, s * 6, -lift - 8 - flap, 2,
                                s, -lift - 5, 2);
                    } else {
                        m.quad(a, s * 3, -lift - 4, 0, s * 11, -lift - 7 - flap, 0, s * 9, -lift - 1 - flap * 0.5f, 0,
                                s * 3, -lift - 1, 0);
                    }
                }
                head = new float[]{-lift - 5, 0, 6};
            }
            case "turtle" -> {
                m.box(-4.5f, -5.5f, -4, 4.5f, -2, 4.5f, a);
                m.box(-3, -7, -2.5f, 3, -5.5f, 3, c);
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 4 - 1.2f, -2, -4 + s * step, s * 4 + 1.2f, 0, -1.6f + s * step, c);
                    m.box(s * 4 - 1.2f, -2, 2 - s * step, s * 4 + 1.2f, 0, 4.4f - s * step, c);
                    m.cube(s * 1.3f, -5 + idle, -8.1f, 0.45f, dark);
                }
                m.box(-2.2f, -6.5f + idle, -8, 2.2f, -2.5f + idle, -4, c);
                head = new float[]{-6.5f + idle, -6, 4.5f};
            }
            case "axolotl" -> {
                m.box(-3, -5, -3, 3, -1, 5, c);
                m.box(-4, -7 + idle, -8, 4, -2 + idle, -3, c);
                for (int s = -1; s <= 1; s += 2) {
                    for (int i = 0; i < 3; i++) {
                        float wave = (float) Math.sin(time * 4 + i) * 0.4f;
                        m.box(s > 0 ? 4 : -6.5f, -6.8f + i * 1.7f + idle + wave, -5, s > 0 ? 6.5f : -4,
                                -6 + i * 1.7f + idle + wave, -4, a);
                    }
                    m.cube(s * 2.3f, -5 + idle, -8.1f, 0.55f, dark);
                    m.box(s * 3 - 0.7f, -1.5f, -2 + s * step, s * 3 + 0.7f, 0, -0.5f + s * step, a);
                    m.box(s * 3 - 0.7f, -1.5f, 3 - s * step, s * 3 + 0.7f, 0, 4.5f - s * step, a);
                }
                for (int i = 0; i < 4; i++) {
                    m.cube((float) Math.sin(time * 5 - i) * i * 0.6f, -3, 6 + i * 1.6f, 1.4f - i * 0.25f, c);
                }
                head = new float[]{-7 + idle, -5.5f, 8};
            }
            case "snowman" -> {
                float y = -hop;
                m.box(-4, y - 7, -4, 4, y, 4, c);
                m.box(-3, y - 12, -3, 3, y - 7, 3, c);
                m.box(-2.6f, y - 17, -2.6f, 2.6f, y - 12, 2.6f, c);
                m.box(-3.1f, y - 12.6f, -3.1f, 3.1f, y - 11.4f, 3.1f, 0xD40000);
                m.box(-0.5f, y - 14.5f, -5, 0.5f, y - 13.5f, -2.6f, a);
                for (int s = -1; s <= 1; s += 2) {
                    m.cube(s * 1.2f, y - 15.6f, -2.7f, 0.45f, dark);
                    m.quad(0x6B4423, s * 3, y - 10, 0, s * 7.5f, y - 13 + idle * 3, 0, s * 7.5f, y - 12.3f + idle * 3, 0,
                            s * 3, y - 9, 0);
                }
                m.cube(0, y - 10, -3.1f, 0.4f, dark);
                m.cube(0, y - 8.4f, -3.1f, 0.4f, dark);
                head = new float[]{y - 17, 0, 5.2f};
            }
            case "ghost" -> {
                float y = -10 + (float) Math.sin(time * 2.5f) * 2;
                m.box(-3.5f, y - 8, -3, 3.5f, y, 3, c);
                for (int i = 0; i < 4; i++) {
                    float len = 1.5f + (float) Math.sin(time * 6 + i * 1.7f);
                    m.box(-3.5f + i * 1.9f, y, -3, -2.2f + i * 1.9f, y + len + 0.5f, 3, c);
                }
                for (int s = -1; s <= 1; s += 2) m.cube(s * 1.5f, y - 5, -3.1f, 0.65f, a);
                m.cube(0, y - 2.7f, -3.1f, 0.55f, a);
                head = new float[]{y - 8, 0, 7};
            }
            default -> {
                head = fourLegs(m, pet.shape(), c, a, time, step, pet.shape().equals("bunny") ? hop : 0, idle);
            }
        }
        m.submit(pose, out);
        return head;
    }

    // Hund, Katze, Fuchs, Wolf, Panda, Hase, Rentier, Einhorn, Waschbaer
    static float[] fourLegs(CosmeticLayer.Mesh m, String kind, int c, int a, float time, float step, float hop,
                                    float idle) {
        boolean tall = kind.equals("reindeer") || kind.equals("unicorn");
        float leg = tall ? 7 : 3.5f;
        float y = -leg - hop;
        int legColor = kind.equals("panda") || kind.equals("raccoon") ? a : c;
        for (int s = -1; s <= 1; s += 2) {
            m.box(s * 2 - 1, y, -3.8f + s * step, s * 2 + 1, -hop, -1.8f + s * step, legColor);
            m.box(s * 2 - 1, y, 2.8f - s * step, s * 2 + 1, -hop, 4.8f - s * step, legColor);
        }
        m.box(-3.2f, y - 5, -4.5f, 3.2f, y, 5.5f, c);
        float top = y - (tall ? 11 : 8.5f) + idle;
        float front = tall ? -8.5f : -8;
        if (tall) m.box(-1.5f, top + 3, -6, 1.5f, y - 3, -3.5f, c);
        m.box(-3, top, front, 3, top + 5.5f, front + 5, c);
        int snout = kind.equals("panda") || kind.equals("raccoon") ? 0xF2F2F2 : a;
        m.box(-1.5f, top + 3, front - 2, 1.5f, top + 5.5f, front, snout);
        m.cube(0, top + 3.3f, front - 2.1f, 0.55f, kind.equals("reindeer") ? 0xFF2A2A : 0x151518);
        for (int s = -1; s <= 1; s += 2) {
            if (kind.equals("panda") || kind.equals("raccoon")) {
                m.box(s * 1.6f - 1.1f, top + 1.2f, front - 0.15f, s * 1.6f + 1.1f, top + 3, front, a);
                m.cube(s * 1.5f, top + 2, front - 0.3f, 0.4f, 0xFFFFFF);
            } else {
                m.cube(s * 1.5f, top + 2, front - 0.1f, 0.5f, 0x151518);
            }
            switch (kind) {
                case "dog" -> m.box(s * 3.4f - 0.6f, top + 0.5f, front + 1.5f, s * 3.4f + 0.6f, top + 4.5f, front + 3.5f, 0x6B4423);
                case "bunny" -> m.box(s * 1.5f - 0.7f, top - 5 + (s > 0 ? idle * 3 : 0), front + 2, s * 1.5f + 0.7f, top, front + 3, c);
                case "panda" -> m.cube(s * 2.6f, top - 0.4f, front + 2.5f, 1.1f, a);
                default -> {
                    m.box(s * 2.1f - 0.9f, top - 1.5f, front + 2, s * 2.1f + 0.9f, top, front + 3.5f, c);
                    m.cube(s * 2.3f, top - 1.9f, front + 2.7f, 0.5f, kind.equals("fox") ? 0x2A1A10 : c);
                }
            }
            if (kind.equals("reindeer")) {
                m.box(s * 1.6f - 0.3f, top - 5, front + 3, s * 1.6f + 0.3f, top, front + 3.6f, 0x5A3A1C);
                m.cube(s * 2.8f, top - 4.5f, front + 3.3f, 0.5f, 0x5A3A1C);
                m.cube(s * 2.3f, top - 2.5f, front + 3.3f, 0.45f, 0x5A3A1C);
            }
        }
        if (kind.equals("unicorn")) {
            m.box(-0.45f, top - 4.5f, front + 1, 0.45f, top, front + 1.9f, 0xFFD24A);
            for (int i = 0; i < 4; i++) m.cube(0, top + i * 1.6f, front + 5.4f, 0.9f, i % 2 == 0 ? a : 0x8AD8FF);
        }
        float wag = (float) Math.sin(time * (kind.equals("dog") ? 9 : 3));
        switch (kind) {
            case "bunny", "panda" -> m.cube(0, y - 3, 6.3f, 1.3f, kind.equals("panda") ? a : 0xFFFFFF);
            case "fox", "raccoon", "wolf" -> {
                for (int i = 0; i < 4; i++) {
                    int color = kind.equals("raccoon") ? (i % 2 == 0 ? c : a) : (i == 3 ? a : c);
                    m.cube(wag * i * 0.4f, y - 3.5f - i * 0.3f, 6.2f + i * 1.6f, i == 3 ? 1.1f : 1.5f, color);
                }
            }
            case "unicorn" -> {
                for (int i = 0; i < 4; i++) m.cube(wag * i * 0.3f, y - 4 + i * 1.2f, 6 + i * 0.7f, 0.9f, i % 2 == 0 ? a : 0x8AD8FF);
            }
            case "reindeer" -> m.cube(0, y - 4.5f, 6.2f, 1, a);
            default -> {
                for (int i = 0; i < 4; i++) m.cube(wag * i * 0.6f, y - 5 - i * 1.3f, 5.8f + i * 0.5f, 0.7f, i == 3 ? a : c);
            }
        }
        return new float[]{top, front + 2.5f, 6};
    }
}
