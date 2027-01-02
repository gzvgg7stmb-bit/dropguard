package dropguard;

/** Die neuen Tiere. Fuesse bei y = 0, nach oben ist negativ, vorne ist -z. */
final class Critters {
    private static final int DARK = 0x151518, WHITE = 0xFFFFFF;

    private Critters() {
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float cos(float v) {
        return (float) Math.cos(v);
    }

    // Auge mit Glanzpunkt, blinzelt ab und zu
    private static void eye(CosmeticLayer.Mesh m, float x, float y, float z, float size, float time) {
        boolean blink = time % 4 < 0.15f;
        m.box(x - size, y - (blink ? 0.12f : size), z - 0.2f, x + size, y + (blink ? 0.12f : size), z, DARK);
        if (!blink) m.box(x - size * 0.7f, y - size * 0.7f, z - 0.3f, x - size * 0.1f, y - size * 0.1f, z - 0.2f, WHITE);
    }

    static float[] draw(CosmeticLayer.Mesh m, String kind, int c, int a, float time, float step, float hop,
                        float idle) {
        return switch (kind) {
            case "tiger", "lion", "leopard", "cow", "pig", "sheep", "giraffe", "zebra", "elephant", "horse", "deer",
                    "bear", "koala", "redpanda", "husky", "dalmatian", "shiba", "siamese", "kitsune" ->
                    beast(m, kind, c, a, time, step, idle);
            case "hedgehog" -> {
                m.box(-3.5f, -5.5f, -3, 3.5f, -1, 4.5f, c);
                for (int row = 0; row < 6; row++) {
                    for (int i = 0; i < 7; i++) {
                        float x = -3.3f + i * 1.1f, z = -1.5f + row * 1.2f;
                        float y = -5.5f - cos(x * 0.4f) * 0.8f;
                        m.quad(CosmeticLayer.shade(a, (i + row) % 2 == 0 ? 1f : 1.35f), x - 0.55f, y, z, x, y - 2,
                                z + 1.1f, x + 0.55f, y, z, x, y, z + 0.4f);
                    }
                }
                m.box(-2.4f, -4.8f, -5.5f, 2.4f, -1.2f, -3, c);
                m.box(-1, -3.4f, -7, 1, -1.8f, -5.5f, c);
                m.cube(0, -3.2f, -7.1f, 0.5f, DARK);
                for (int s = -1; s <= 1; s += 2) {
                    eye(m, s * 1.3f, -3.8f, -5.5f, 0.45f, time);
                    m.cube(s * 2, -5, -3.6f, 0.6f, a);
                    m.box(s * 2 - 0.7f, -1, -2.5f + s * step, s * 2 + 0.7f, 0, -1 + s * step, a);
                    m.box(s * 2 - 0.7f, -1, 2.5f - s * step, s * 2 + 0.7f, 0, 4 - s * step, a);
                }
                yield new float[]{-6.5f, -3.5f, 4.8f};
            }
            case "frog" -> {
                float y = -hop * 1.4f;
                m.box(-3.5f, y - 5, -3, 3.5f, y - 1, 3.5f, c);
                m.box(-2.8f, y - 3.4f, -3.2f, 2.8f, y - 1, -3, a);
                m.box(-2.4f, y - 3.2f, -3.35f, 2.4f, y - 2.9f, -3.2f, 0x2F6B34);
                float puff = Math.max(0, sin(time * 3)) * 0.8f;
                m.cube(0, y - 1.8f, -3.2f, puff, a);
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 2.1f - 1.2f, y - 7, -2.8f, s * 2.1f + 1.2f, y - 5, -0.4f, c);
                    m.box(s * 2.1f - 0.8f, y - 6.7f, -3, s * 2.1f + 0.8f, y - 5.3f, -2.8f, WHITE);
                    eye(m, s * 2.1f, y - 6, -3, 0.45f, time);
                    m.box(s * 3.5f - 1, y - 2.5f, 0, s * 3.5f + 1, y - 0.6f, 3.5f, c);
                    m.box(s * 3.8f - 1.3f, y - 0.6f, -1.5f, s * 3.8f + 1.3f, y, 1.5f, CosmeticLayer.shade(c, 0.8f));
                    m.box(s * 1.8f - 0.9f, y - 1, -4, s * 1.8f + 0.9f, y, -2.6f, CosmeticLayer.shade(c, 0.8f));
                    m.cube(s * 1.5f, y - 5.1f, 0.5f, 0.5f, 0x2F6B34);
                }
                yield new float[]{y - 5, 0, 7};
            }
            case "duck" -> {
                float w = step * 0.35f;
                m.box(-3 + w, -6.5f, -3, 3 + w, -1.5f, 4, c);
                m.box(-1.5f + w, -7.5f, 3, 1.5f + w, -5.5f, 5.2f, c);
                m.box(-2.4f + w, -11.5f + idle, -4.5f, 2.4f + w, -6.5f + idle, 0, c);
                m.box(-1.6f + w, -9 + idle, -6.8f, 1.6f + w, -8, -4.5f, a);
                m.box(-1.3f + w, -8 + idle, -6.3f, 1.3f + w, -7.5f + idle, -4.5f, CosmeticLayer.shade(a, 0.75f));
                for (int s = -1; s <= 1; s += 2) {
                    eye(m, s * 1.4f + w, -10 + idle, -4.5f, 0.45f, time);
                    float flap = Math.max(0, sin(time * 5)) * 0.9f;
                    m.box(s * 3.2f - 0.4f + w + s * flap, -5.8f - flap, -2, s * 3.2f + 0.4f + w + s * flap, -2.8f - flap, 3,
                            CosmeticLayer.shade(c, 0.85f));
                    m.box(s * 1.4f - 0.3f, -1.5f, s * step, s * 1.4f + 0.3f, -0.4f, 0.6f + s * step, a);
                    m.box(s * 1.4f - 1.1f, -0.5f, -2 + s * step, s * 1.4f + 1.1f, 0, 0.8f + s * step, a);
                }
                m.cube(w, -12 + idle, -2, 0.5f, c);
                yield new float[]{-11.5f + idle, -2, 4.8f};
            }
            case "crab" -> {
                float w = sin(time * 6) * 0.6f;
                m.box(-4.5f, -5, -2.5f, 4.5f, -1.8f, 2.5f, c);
                m.box(-3, -6, -1.8f, 3, -5, 1.8f, c);
                m.box(-2.5f, -3, -2.7f, 2.5f, -2, -2.5f, a);
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 1.6f - 0.25f, -7.8f, -1.8f, s * 1.6f + 0.25f, -5.5f, -1.3f, c);
                    m.cube(s * 1.6f, -8.2f, -1.6f, 0.7f, WHITE);
                    eye(m, s * 1.6f, -8.2f, -2.3f, 0.4f, time);
                    float snap = Math.max(0, sin(time * 4 + s)) * 0.9f;
                    m.box(s * 5.5f - 0.5f, -4.5f, -3.5f, s * 5.5f + 0.5f, -3.2f, -1, c);
                    m.box(s * 6 - 1.4f, -6.5f - snap, -5.5f, s * 6 + 1.4f, -5 - snap, -3, c);
                    m.box(s * 6 - 1.4f, -4.5f, -5.5f, s * 6 + 1.4f, -3.2f, -3, c);
                    m.cube(s * 6, -5.8f - snap, -5.6f, 0.35f, a);
                    for (int i = 0; i < 3; i++) {
                        float z = -1.2f + i * 1.5f, move = w * (i % 2 == 0 ? s : -s);
                        m.box(s > 0 ? 4.5f : -6.5f, -3.2f, z, s > 0 ? 6.5f : -4.5f, -2.5f, z + 0.6f, c);
                        m.box(s * 6.5f - 0.35f, -2.5f, z + move, s * 6.5f + 0.35f, 0, z + 0.6f + move, CosmeticLayer.shade(c, 0.8f));
                    }
                }
                yield new float[]{-6, 0, 6};
            }
            case "octopus", "jellyfish" -> {
                boolean jelly = kind.equals("jellyfish");
                float y = (jelly ? -12 : -6) + sin(time * 2) * (jelly ? 2 : 0.4f);
                float pump = jelly ? sin(time * 4) * 0.5f : 0;
                m.box(-3.6f - pump, y - 6, -3.6f - pump, 3.6f + pump, y, 3.6f + pump, c);
                m.box(-2.8f - pump, y - 7.4f, -2.8f - pump, 2.8f + pump, y - 6, 2.8f + pump, c);
                m.cube(-1.6f, y - 6.6f, -2.9f - pump, 0.5f, a);
                m.cube(2, y - 5, -3.7f - pump, 0.35f, a);
                for (int i = 0; i < 8; i++) {
                    float w = i * 0.7854f + 0.39f;
                    for (int k = 0; k < (jelly ? 7 : 5); k++) {
                        float out = 2.6f + (jelly ? 0 : k * 0.75f);
                        float wave = sin(time * 4 - k * 0.9f + i) * k * 0.18f;
                        float yy = jelly ? y + 0.6f + k * 1.25f : Math.min(-0.6f, y + 0.5f + k * 1.8f);
                        m.cube(cos(w) * out + wave, yy, sin(w) * out, (jelly ? 0.4f : 0.9f) - k * 0.04f,
                                k % 2 == 0 ? c : a);
                    }
                }
                for (int s = -1; s <= 1; s += 2) {
                    eye(m, s * 1.6f, y - 3, -3.6f - pump, 0.75f, time);
                    m.box(s * 2.7f - 0.5f, y - 1.9f, -3.75f - pump, s * 2.7f + 0.5f, y - 1.3f, -3.6f - pump, 0xFF7BA9);
                }
                m.box(-0.5f, y - 1.6f, -3.75f - pump, 0.5f, y - 1.1f, -3.6f - pump, DARK);
                yield new float[]{y - 7.4f, 0, 5.6f};
            }
            case "butterfly" -> {
                float y = -14 + sin(time * 3) * 2;
                float flap = sin(time * 12) * 3.5f;
                for (int i = 0; i < 4; i++) m.cube(0, y, -1.8f + i * 1.2f, 0.8f - i * 0.08f, a);
                m.cube(0, y - 0.6f, -3.2f, 1.1f, a);
                for (int s = -1; s <= 1; s += 2) {
                    eye(m, s * 0.6f, y - 0.8f, -4.3f, 0.35f, time);
                    m.quad(a, s * 0.3f, y - 1.5f, -3.5f, s * 0.5f, y - 1.5f, -3.5f, s * 2.3f, y - 5, -5, s * 2, y - 5, -5);
                    m.cube(s * 2.2f, y - 5.2f, -5.1f, 0.35f, a);
                    m.quad(a, s * 0.6f, y, -2, s * 9, y - 5 - flap, -4, s * 8, y - 1 - flap, 0, s * 0.6f, y, 0.5f);
                    m.quad(c, s * 1.2f, y - 0.2f, -1.6f, s * 8.2f, y - 4.6f - flap * 0.93f, -3.4f, s * 7.2f,
                            y - 1.4f - flap * 0.93f, -0.4f, s * 1.2f, y - 0.2f, 0.1f);
                    m.quad(CosmeticLayer.shade(c, 0.8f), s * 0.6f, y, 0.5f, s * 6, y - flap * 0.7f, 1, s * 5,
                            y + 1 - flap * 0.6f, 4, s * 0.6f, y, 2.5f);
                    m.cube(s * 6, y - 2.8f - flap * 0.72f, -1.8f, 0.6f, WHITE);
                }
                yield new float[]{y - 2, -3.2f, 3};
            }
            case "ladybug" -> {
                m.box(-3.8f, -5, -2.5f, 3.8f, -1.2f, 4.2f, c);
                m.box(-2.8f, -6.2f, -1.5f, 2.8f, -5, 3.2f, c);
                m.box(-0.2f, -6.3f, -1.5f, 0.2f, -6.2f, 3.2f, DARK);
                for (int s = -1; s <= 1; s += 2) {
                    m.cube(s * 1.5f, -6.1f, 0, 0.55f, DARK);
                    m.cube(s * 1.7f, -6.1f, 2.2f, 0.45f, DARK);
                    m.cube(s * 3.7f, -3.4f, 1, 0.65f, DARK);
                }
                m.box(-2.4f, -4.8f, -5, 2.4f, -1.2f, -2.5f, DARK);
                for (int s = -1; s <= 1; s += 2) {
                    m.cube(s * 1.2f, -3.4f, -5, 0.75f, WHITE);
                    eye(m, s * 1.2f, -3.4f, -5.7f, 0.45f, time);
                    m.box(s * 1.4f - 0.15f, -6.8f + idle, -4, s * 1.4f + 0.15f, -4.8f, -3.7f, DARK);
                    m.cube(s * 1.4f, -7 + idle, -3.85f, 0.4f, DARK);
                    for (int i = 0; i < 3; i++) {
                        float z = -1 + i * 2, move = step * 0.4f * (i % 2 == 0 ? s : -s);
                        m.box(s * 3.6f - 0.4f, -1.2f, z + move, s * 3.6f + 0.4f, 0, z + 0.7f + move, DARK);
                    }
                }
                yield new float[]{-6.2f, -1, 5.6f};
            }
            case "slime" -> {
                float squish = sin(time * 5) * 0.7f;
                float y = -hop;
                float w = 4 + squish * 0.5f, h = 7 - squish;
                m.box(-w, y - h, -w, w, y, w, c);
                m.box(-w + 0.8f, y - h - 0.5f, -w + 0.8f, w - 0.8f, y - h, w - 0.8f, CosmeticLayer.shade(c, 1.15f));
                m.box(-w + 0.6f, y - h + 0.6f, -w - 0.1f, -w + 1.8f, y - h + 2.4f, -w, 0xDFFFD6);
                for (int s = -1; s <= 1; s += 2) {
                    eye(m, s * 1.7f, y - h * 0.55f, -w, 0.75f, time);
                    m.box(s * 2.9f - 0.5f, y - h * 0.35f, -w - 0.15f, s * 2.9f + 0.5f, y - h * 0.35f + 0.6f, -w, 0xFF8AA8);
                }
                m.box(-0.9f, y - h * 0.3f, -w - 0.15f, 0.9f, y - h * 0.3f + 0.5f, -w, a);
                yield new float[]{y - h - 0.5f, 0, w * 1.6f};
            }
            case "robot" -> {
                float y = -2 + sin(time * 3) * 0.6f;
                m.box(-3, y - 6, -2.5f, 3, y, 2.5f, c);
                m.box(-2, y - 5, -2.7f, 2, y - 2, -2.5f, DARK);
                for (int i = 0; i < 3; i++) {
                    m.cube(-1.2f + i * 1.2f, y - 3.5f, -2.8f, 0.4f, (int) (time * 3 + i) % 3 == 0 ? a : 0x2A4A55);
                }
                m.box(-3.4f, y - 12, -3, 3.4f, y - 6.6f, 3, c);
                m.box(-2.8f, y - 11.2f, -3.2f, 2.8f, y - 7.8f, -3, DARK);
                m.box(-0.2f, y - 14, -0.2f, 0.2f, y - 12, 0.2f, c);
                m.cube(0, y - 14.3f, 0, 0.6f, sin(time * 6) > 0 ? a : 0xFF3B4E);
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 1.4f - 0.6f, y - 10.2f, -3.35f, s * 1.4f + 0.6f, y - 9, -3.2f, a);
                    m.cube(s * 3.6f, y - 9.3f, 0, 0.8f, a);
                    m.box(s * 4 - 0.6f, y - 5.5f, -0.6f, s * 4 + 0.6f, y - 2 + s * step, 0.6f, c);
                    m.cube(s * 4, y - 1.4f + s * step, 0, 0.75f, DARK);
                    m.cube(s * 1.6f, y + 0.8f, 0, 0.8f, DARK);
                    m.cube(s * 1.6f, y + 2 + sin(time * 20) * 0.4f, 0, 0.45f, 0xFFC52E);
                }
                m.box(-1.4f, y - 8.6f, -3.35f, 1.4f, y - 8.2f, -3.2f, a);
                yield new float[]{y - 12, 0, 6.8f};
            }
            case "phoenix" -> {
                float y = -14 + sin(time * 3) * 2;
                float flap = sin(time * 8) * 4;
                m.box(-2.2f, y - 4, -2.5f, 2.2f, y + 1, 3, c);
                m.box(-1.4f, y - 2.5f, -2.8f, 1.4f, y + 0.5f, -2.5f, a);
                m.box(-2, y - 8, -4, 2, y - 4, 0, c);
                m.box(-0.6f, y - 5.8f, -5.8f, 0.6f, y - 4.8f, -4, 0xFFB000);
                for (int i = 0; i < 3; i++) {
                    m.quad(i == 1 ? a : 0xFF2A00, -0.5f, y - 8, -2 + i, 0, y - 11 - sin(time * 7 + i), -0.5f + i * 1.4f, 0.5f,
                            y - 8, -2 + i, 0, y - 8, -1.5f + i);
                }
                for (int s = -1; s <= 1; s += 2) {
                    eye(m, s * 1.1f, y - 6.4f, -4, 0.45f, time);
                    for (int i = 0; i < 6; i++) {
                        float x = s * (2 + i * 1.5f), lift = flap * (i + 1) / 6f;
                        m.quad(i < 2 ? c : i < 4 ? 0xFF8A00 : a, x, y - 3 - lift, 0, x + s * 1.9f, y - 3.4f - lift * 1.15f, 0,
                                x + s * 1.6f, y + 2.5f - lift + i * 0.3f, 0.8f, x, y + 0.5f - lift, 0.6f);
                    }
                }
                for (int t = -1; t <= 1; t++) {
                    for (int i = 0; i < 6; i++) {
                        float wave = sin(time * 5 - i * 0.7f + t) * i * 0.25f;
                        m.cube(t * i * 0.45f + wave, y + 0.5f + i * 0.9f, 3.5f + i * 1.2f, 0.75f - i * 0.08f,
                                i < 2 ? c : i < 4 ? a : 0xFF2A00);
                    }
                }
                yield new float[]{y - 8, -2, 4};
            }
            default -> null;
        };
    }

    // Vierbeiner mit eigenen Merkmalen
    private static float[] beast(CosmeticLayer.Mesh m, String kind, int c, int a, float time, float step, float idle) {
        boolean tall = kind.equals("giraffe") || kind.equals("horse") || kind.equals("deer") || kind.equals("zebra");
        boolean heavy = kind.equals("elephant") || kind.equals("bear") || kind.equals("cow");
        float leg = tall ? 6.5f : 3.8f;
        float wide = heavy ? 3.8f : 3.1f;
        int legColor = kind.equals("redpanda") ? 0x3A1A10 : kind.equals("siamese") || kind.equals("sheep") ? a : c;
        int paw = switch (kind) {
            case "cow", "pig", "sheep", "giraffe", "zebra", "horse", "deer" -> 0x2A1E18;
            case "tiger", "husky", "shiba", "kitsune" -> 0xF6F1E8;
            default -> CosmeticLayer.shade(legColor, 0.75f);
        };
        for (int s = -1; s <= 1; s += 2) {
            for (int f = 0; f < 2; f++) {
                float z = (f == 0 ? -3.8f : 2.8f) + (f == 0 ? s : -s) * step;
                float x = s * (wide - 1.1f);
                m.box(x - 1, -leg, z, x + 1, -1, z + 2, legColor);
                m.box(x - 1.1f, -1, z - 0.4f, x + 1.1f, 0, z + 2.1f, paw);
            }
        }
        float y = -leg;
        m.box(-wide, y - 5.4f, -4.5f, wide, y, 5.5f, c);
        m.box(-wide + 0.7f, y, -3.8f, wide - 0.7f, y + 0.3f, 4.8f, kind.equals("cow") ? 0xF5A3B5 : CosmeticLayer.shade(c, 1.2f));
        float top = y - (kind.equals("giraffe") ? 16 : tall ? 10.5f : 8.8f) + idle;
        float front = tall ? -8.5f : -8.2f;
        if (tall) m.box(-1.4f, top + 4, -5.5f, 1.4f, y - 3, -3, c);
        m.box(-3, top, front, 3, top + 5.5f, front + 5, c);
        int muzzle = switch (kind) {
            case "cow", "pig" -> 0xF5A3B5;
            case "siamese" -> a;
            case "lion", "bear", "deer", "tiger", "leopard", "husky", "shiba", "kitsune", "redpanda" -> 0xF8EFE0;
            case "zebra", "horse" -> 0x2A2220;
            default -> CosmeticLayer.shade(c, 1.15f);
        };
        if (!kind.equals("elephant")) {
            m.box(-1.6f, top + 3, front - 1.9f, 1.6f, top + 5.5f, front, muzzle);
            if (kind.equals("pig")) {
                for (int s = -1; s <= 1; s += 2) m.cube(s * 0.65f, top + 4.1f, front - 2, 0.35f, a);
            } else {
                m.box(-0.7f, top + 3, front - 2.2f, 0.7f, top + 3.8f, front - 1.9f, kind.equals("koala") ? a : DARK);
                m.box(-0.15f, top + 3.8f, front - 2.05f, 0.15f, top + 4.6f, front - 1.9f, DARK);
                m.box(-0.9f, top + 4.6f, front - 2.05f, 0.9f, top + 4.9f, front - 1.9f, DARK);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            eye(m, s * 1.7f, top + 2.1f, front, 0.6f, time);
            float twitch = Math.max(0, sin(time * 2.3f + s * 2) - 0.92f) * 8;
            switch (kind) {
                case "elephant" -> {
                    float flap = sin(time * 3) * 0.7f;
                    m.box(s * 4.6f - 1.7f, top - 0.5f, front + 2.5f + flap, s * 4.6f + 1.7f, top + 5.5f, front + 3.3f + flap, c);
                    m.box(s * 4.7f - 1.1f, top + 0.4f, front + 2.35f + flap, s * 4.7f + 1.1f, top + 4.4f, front + 2.5f + flap, a);
                    m.box(s * 1.5f - 0.3f, top + 4.2f, front - 2, s * 1.5f + 0.3f, top + 4.9f, front, 0xF4EEDC);
                }
                case "koala", "bear" -> {
                    float r = kind.equals("koala") ? 1.7f : 1.1f;
                    m.cube(s * 2.8f, top - 0.4f, front + 2.5f, r, c);
                    m.cube(s * 2.8f, top - 0.4f, front + 2.5f - r, r * 0.45f, kind.equals("koala") ? 0xF4F4F4 : a);
                }
                case "cow" -> {
                    m.box(s * 3.9f - 1, top + 0.8f, front + 2.4f, s * 3.9f + 1, top + 2, front + 3.4f, c);
                    m.box(s * 2 - 0.4f, top - 1.8f + twitch * 0.1f, front + 2.6f, s * 2 + 0.4f, top, front + 3.3f, 0xEDE3C8);
                }
                case "pig", "sheep" -> m.box(s * 3.3f - 0.8f, top + 0.3f + twitch * 0.2f, front + 1.8f, s * 3.3f + 0.8f,
                        top + 2.3f, front + 3, kind.equals("pig") ? a : legColor);
                case "husky", "tiger", "leopard", "lion", "shiba", "siamese", "kitsune", "redpanda", "dalmatian" -> {
                    if (kind.equals("dalmatian")) {
                        m.box(s * 3.5f - 0.6f, top + 0.5f, front + 1.5f, s * 3.5f + 0.6f, top + 4.5f, front + 3.5f, a);
                    } else {
                        int ear = kind.equals("siamese") ? a : kind.equals("redpanda") ? 0xF8EFE0 : c;
                        m.quad(ear, s * 3.1f, top, front + 2, s * 2.6f + s * twitch * 0.1f, top - 3 + twitch * 0.2f, front + 2.4f,
                                s * 1, top, front + 2, s * 2, top, front + 3.4f);
                        m.quad(0xFF9EC0, s * 2.7f, top - 0.2f, front + 1.9f, s * 2.4f, top - 2.1f, front + 2.1f, s * 1.5f,
                                top - 0.2f, front + 1.9f, s * 2, top - 0.2f, front + 1.9f);
                    }
                }
                default -> {
                    m.box(s * 2.2f - 0.7f, top - 2.2f + twitch * 0.2f, front + 2.4f, s * 2.2f + 0.7f, top, front + 3.4f, c);
                    m.box(s * 2.2f - 0.3f, top - 1.7f + twitch * 0.2f, front + 2.25f, s * 2.2f + 0.3f, top - 0.2f, front + 2.4f, 0xE8A0A0);
                }
            }
        }
        float wag = sin(time * 4);
        switch (kind) {
            case "tiger", "zebra" -> {
                for (int i = 0; i < 4; i++) {
                    float z = -3.4f + i * 2.5f;
                    m.box(-wide - 0.1f, y - 5.5f, z, wide + 0.1f, y - 5.4f, z + 0.9f, a);
                    for (int s = -1; s <= 1; s += 2) {
                        m.box(s * wide - 0.1f, y - 5.4f, z, s * wide + 0.1f, y - 2 - (i % 2), z + 0.9f, a);
                    }
                }
                for (int i = -1; i <= 1; i++) m.box(i * 1.2f - 0.3f, top - 0.1f, front + 0.3f, i * 1.2f + 0.3f, top + 1.2f, front - 0.1f, a);
            }
            case "leopard", "dalmatian", "cow", "giraffe" -> {
                float r = kind.equals("cow") || kind.equals("giraffe") ? 1.2f : 0.55f;
                for (int i = 0; i < 9; i++) {
                    float z = -3.5f + (i * 3.7f) % 8, yy = y - 4.4f + (i * 1.9f) % 3.4f;
                    float s = i % 2 == 0 ? 1 : -1;
                    m.box(s * wide - 0.15f, yy - r, z - r, s * wide + 0.15f, yy + r * 0.8f, z + r, a);
                    m.box(-wide + 1 + (i * 2.3f) % (wide * 2 - 2) - r * 0.6f, y - 5.55f, z - r * 0.6f,
                            -wide + 1 + (i * 2.3f) % (wide * 2 - 2) + r * 0.6f, y - 5.4f, z + r * 0.6f, a);
                }
                if (kind.equals("giraffe")) {
                    for (int s = -1; s <= 1; s += 2) {
                        m.box(s * 1.1f - 0.25f, top - 3, front + 2.8f, s * 1.1f + 0.25f, top, front + 3.3f, c);
                        m.cube(s * 1.1f, top - 3.3f, front + 3, 0.55f, a);
                    }
                    for (int i = 0; i < 5; i++) m.cube(i % 2 == 0 ? 1.4f : -1.4f, top + 5 + i * 1.7f, -4.5f, 0.55f, a);
                }
            }
            case "lion" -> {
                for (int i = 0; i < 18; i++) {
                    float w = i * 0.349f;
                    m.cube(cos(w) * 3.7f, top + 2.6f + sin(w) * 3.7f, front + 2.6f, 1.25f, i % 2 == 0 ? a : CosmeticLayer.shade(a, 1.25f));
                    m.cube(cos(w) * 3, top + 2.6f + sin(w) * 3, front + 4.2f, 1.2f, a);
                }
            }
            case "sheep" -> {
                for (int i = 0; i < 5; i++) {
                    for (int k = 0; k < 4; k++) {
                        m.cube(-2.7f + k * 1.8f, y - 5.6f - ((i + k) % 2) * 0.5f, -3.5f + i * 2, 1.15f, c);
                    }
                    for (int s = -1; s <= 1; s += 2) m.cube(s * 3.2f, y - 2.5f - (i % 2), -3.5f + i * 2, 1.15f, c);
                }
                for (int k = 0; k < 4; k++) m.cube(-2 + k * 1.35f, top - 0.2f, front + 2.5f, 0.95f, c);
            }
            case "elephant" -> {
                for (int i = 0; i < 6; i++) {
                    float curl = i * i * 0.08f * (1 + sin(time * 2));
                    m.cube(sin(time * 3 - i * 0.6f) * i * 0.15f, top + 3.5f + i * 1.05f - curl, front - 0.8f - i * 0.25f - curl * 0.5f,
                            1.15f - i * 0.1f, c);
                }
            }
            case "horse" -> {
                for (int i = 0; i < 7; i++) m.cube(0, top + i * 1.1f - 0.3f, front + 5.2f + sin(time * 5 - i) * 0.25f, 0.9f, a);
                m.cube(0, top - 0.5f, front + 2, 0.9f, a);
            }
            case "husky", "shiba", "siamese", "kitsune", "redpanda" -> {
                m.box(-3.05f, top + 2.9f, front - 0.1f, 3.05f, top + 5.55f, front, kind.equals("siamese") ? a : 0xF8EFE0);
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 1.7f - 0.7f, top + 0.6f, front - 0.12f, s * 1.7f + 0.7f, top + 1.1f, front,
                            kind.equals("kitsune") ? a : 0xF8EFE0);
                }
            }
            default -> {
            }
        }
        if (kind.equals("deer")) {
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 0; i < 4; i++) m.cube(s * (1 + i * 0.4f), top - 0.6f - i, front + 3.2f, 0.4f, 0x5A3A1C);
                m.cube(s * 2.5f, top - 2.2f, front + 2.6f, 0.4f, 0x5A3A1C);
                for (int i = 0; i < 3; i++) m.cube(s * (wide + 0.05f), y - 4.5f + (i % 2), -2 + i * 2.5f, 0.4f, a);
            }
        }
        // Schwanz
        switch (kind) {
            case "kitsune" -> {
                for (int t = -2; t <= 2; t++) {
                    for (int i = 0; i < 6; i++) {
                        float sway = sin(time * 3 - i * 0.5f + t) * i * 0.2f;
                        m.cube(t * i * 0.65f + sway, y - 4 - i * 1.25f + Math.abs(t) * i * 0.25f, 6.2f + i * 0.7f,
                                0.9f + sin(i * 0.55f) * 0.7f, i >= 4 ? a : c);
                    }
                }
            }
            case "husky", "shiba", "redpanda" -> {
                for (int i = 0; i < 5; i++) {
                    int color = kind.equals("redpanda") ? (i % 2 == 0 ? c : 0xF8EFE0) : i == 4 ? 0xF8EFE0 : c;
                    if (kind.equals("redpanda")) {
                        m.cube(wag * i * 0.35f, y - 4 - i * 0.4f, 6 + i * 1.7f, 1.6f, color);
                    } else {
                        m.cube(wag * i * 0.25f, y - 4.5f - sin(i * 0.8f) * 3, 6 + sin(i * 0.6f) * 2, 1.4f, color);
                    }
                }
            }
            case "pig" -> {
                for (int i = 0; i < 10; i++) {
                    float w = i * 0.75f;
                    m.cube(cos(w) * 0.9f, y - 3.5f + sin(w) * 0.9f, 5.8f + i * 0.22f, 0.35f, a);
                }
            }
            case "bear", "sheep", "koala" -> m.cube(0, y - 4, 6, 1.1f, c);
            case "deer" -> m.box(-1, y - 5.5f, 5.5f, 1, y - 3, 6.8f, a);
            default -> {
                for (int i = 0; i < 6; i++) {
                    int color = i >= 4 ? (kind.equals("elephant") ? c : a)
                            : kind.equals("tiger") && i % 2 == 1 ? a : c;
                    float thick = kind.equals("horse") || kind.equals("zebra") ? 0.5f + i * 0.12f : 0.65f;
                    float drop = kind.equals("horse") || kind.equals("zebra") || kind.equals("cow") ? i * 0.8f : -i * 1.0f;
                    m.cube(wag * i * 0.35f, y - 4.5f + drop, 5.9f + i * 0.55f, thick, color);
                }
            }
        }
        return new float[]{top, front + 2.5f, 6};
    }
}
