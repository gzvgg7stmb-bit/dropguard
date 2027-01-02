package dropguard;

/** Die animierten Erweiterungs-Cosmetics. y nach unten, -z vorne, z = 2 ist der Ruecken. */
final class Extras {
    private static final float TAU = (float) (Math.PI * 2);

    private Extras() {
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float cos(float v) {
        return (float) Math.cos(v);
    }

    private static float frac(float v) {
        return v - (float) Math.floor(v);
    }

    // Farbe fuer das i-te Teil: Regenbogen oder abwechselnd Haupt-/Zweitfarbe
    private static int col(Cosmetics.Cosmetic c, int i, float time) {
        if (c.color() < 0) return CosmeticLayer.rainbow(i * 0.09f + time * 0.3f);
        return i % 2 == 0 ? c.color() : c.accent();
    }

    static void glitter(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int main, float time) {
        for (int i = 0; i < 6; i++) {
            float life = frac(time * 0.8f + i * 0.37f);
            float size = sin(life * (float) Math.PI) * 0.45f;
            int round = (int) (time * 0.8f + i * 0.37f);
            float x = (frac((i * 7 + round * 3) * 0.213f) - 0.5f) * (c.slot() == 1 ? 34 : 14);
            float y = frac((i * 5 + round * 11) * 0.157f) * 14 + (c.slot() == 0 ? -17 : -5);
            float z = c.slot() == 1 ? 5 : (i % 2 == 0 ? -5 : 5);
            m.cube(x, y, z, size, i % 2 == 0 ? 0xFFFFFF : main);
        }
    }

    static boolean head(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int main, float time) {
        int a = c.accent();
        if (Feathers.face(m, c, main, time)) return true;
        switch (c.shape()) {
            case "floatcrown" -> {
                float y = -12 + sin(time * 2) * 0.8f;
                for (int i = 0; i < 8; i++) {
                    float w = i * TAU / 8 + time;
                    float x = cos(w) * 4.2f, z = sin(w) * 4.2f;
                    m.cube(x, y, z, 0.9f, main);
                    if (i % 2 == 0) {
                        m.box(x - 0.4f, y - 3, z - 0.4f, x + 0.4f, y - 0.9f, z + 0.4f, main);
                        m.cube(x, y - 3.8f - sin(time * 4 + i) * 0.5f, z, 0.55f, a);
                    }
                }
            }
            case "flamecrown" -> {
                for (int i = 0; i < 12; i++) {
                    float w = i * TAU / 12;
                    float x = cos(w) * 4, z = sin(w) * 4;
                    float high = 2 + sin(time * 9 + i * 2.3f) * 1.2f + (i % 3 == 0 ? 1 : 0);
                    m.box(x - 0.8f, -8.6f - high, z - 0.8f, x + 0.8f, -8, z + 0.8f, main);
                    m.cube(x, -9.2f - high - frac(time + i * 0.3f) * 3, z, 0.35f, a);
                }
            }
            case "saturn" -> {
                for (int i = 0; i < 28; i++) {
                    float w = i * TAU / 28 + time * 1.2f;
                    float x = cos(w) * 7, z = sin(w) * 7;
                    m.cube(x, -7 + x * 0.3f, z, 0.6f, i % 4 == 0 ? a : main);
                    if (i % 2 == 0) m.cube(x * 1.25f, -7 + x * 0.375f, z * 1.25f, 0.3f, a);
                }
            }
            case "cloud" -> {
                float drift = sin(time) * 0.8f;
                for (int i = 0; i < 5; i++) {
                    m.cube(-4 + i * 2 + drift, -14 - (i % 2) * 1.2f - (i == 2 ? 1 : 0), 0, 1.8f, main);
                }
                for (int i = 0; i < 6; i++) {
                    float fall = frac(time * 1.4f + i * 0.41f);
                    float x = -4 + i * 1.6f + drift;
                    m.box(x - 0.15f, -12 + fall * 4, (i % 3 - 1) * 1.5f - 0.15f, x + 0.15f, -11 + fall * 4,
                            (i % 3 - 1) * 1.5f + 0.15f, a);
                }
            }
            case "propeller" -> {
                m.box(-4.4f, -9.6f, -4.4f, 4.4f, -7.8f, 4.4f, main);
                m.box(-3.5f, -8.4f, -7, 3.5f, -7.8f, -4.4f, a);
                m.box(-0.4f, -11.8f, -0.4f, 0.4f, -9.6f, 0.4f, 0x44444C);
                for (int blade = 0; blade < 2; blade++) {
                    float w = time * 12 + blade * (float) Math.PI;
                    for (int i = 1; i <= 4; i++) m.cube(cos(w) * i * 1.3f, -12, sin(w) * i * 1.3f, 0.6f, a);
                }
            }
            case "dizzy" -> {
                for (int i = 0; i < 4; i++) {
                    float w = i * TAU / 4 + time * 3;
                    float x = cos(w) * 6, z = sin(w) * 6, y = -10 + sin(w * 2) * 0.8f;
                    m.box(x - 0.35f, y - 1.3f, z - 0.35f, x + 0.35f, y + 1.3f, z + 0.35f, main);
                    m.box(x - 1.3f, y - 0.35f, z - 0.35f, x + 1.3f, y + 0.35f, z + 0.35f, main);
                    m.cube(x, y, z, 0.6f, a);
                }
            }
            case "antenna" -> {
                for (int s = -1; s <= 1; s += 2) {
                    float x = s * 2;
                    for (int i = 0; i < 5; i++) {
                        x += s * 0.35f + sin(time * 5 + s + i * 0.5f) * 0.12f * i;
                        m.cube(x, -8.5f - i * 1.1f, 0, 0.45f, main);
                    }
                    m.cube(x, -14.6f, 0, 1.1f + sin(time * 6 + s) * 0.25f, a);
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ein Fluegel; s = -1 links, 1 rechts
    static boolean wing(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int s, int main, float time) {
        int a = c.accent();
        if (Feathers.wing(m, c, s, main, time)) return true;
        switch (c.shape()) {
            case "garland" -> { // Aeste mit blinkenden Lichtern
                int[] lamps = {0xFF3B4E, 0xFFE03B, 0x39FF88, 0x3D8BFF, 0xFF6FB5};
                for (int branch = 0; branch < 4; branch++) {
                    float endX = 17 - branch * 2.5f, endY = -10 + branch * 6;
                    for (int i = 1; i <= 8; i++) {
                        float p = i / 8f;
                        float x = s * endX * p, y = endY * p - sin(p * (float) Math.PI) * 3;
                        m.cube(x, y, 0.4f, 0.75f - p * 0.3f, main);
                        float sag = sin(p * TAU * 2) * sin(p * TAU * 2) * 1.8f;
                        boolean lit = (int) (time * 4 + i + branch) % 3 != 0;
                        m.cube(x, y + 1 + sag, 0.2f, lit ? 0.6f : 0.35f,
                                c.shape().equals("garland") && i % 2 == 0 ? a : lamps[(i + branch) % lamps.length]);
                    }
                }
            }
            case "flame" -> {
                for (int i = 0; i < 10; i++) {
                    float x = i * 1.9f;
                    float top = -sin(i / 9f * (float) Math.PI * 0.8f) * 8;
                    float len = 5 + i * 0.8f + sin(time * 8 + i * 1.7f) * 2.2f;
                    m.quad(main, s * x, top, 0, s * (x + 2.2f), top - 0.5f, 0, s * (x + 3), top + len, 0,
                            s * (x + 1), top + len * 0.6f, 0);
                    m.quad(a, s * (x + 0.4f), top, -0.2f, s * (x + 1.8f), top, -0.2f, s * (x + 1.8f),
                            top + len * 0.45f, -0.2f, s * (x + 0.9f), top + len * 0.35f, -0.2f);
                    float life = frac(time * 1.3f + i * 0.29f);
                    m.cube(s * (x + 2.5f), top + len - life * 9, 0, (1 - life) * 0.6f, a);
                }
            }
            case "plasma" -> {
                for (int band = 0; band < 4; band++) {
                    for (int i = 1; i <= 12; i++) {
                        float x = i * 1.5f;
                        float y = (band - 1.7f) * i * 0.6f + sin(time * 4 - i * 0.55f + band) * 1.6f;
                        m.cube(s * x, y, band * 0.3f, 0.95f - i * 0.05f, col(c, band + i / 3, time));
                    }
                }
            }
            case "mech" -> {
                float open = 0.75f + sin(time * 1.3f) * 0.25f;
                for (int i = 0; i < 5; i++) {
                    float angle = (-0.75f + i * 0.42f) * open;
                    float len = 17 - i * 1.6f;
                    float dx = cos(angle) * s, dy = sin(angle);
                    m.quad(CosmeticLayer.shade(main, 1 - i * 0.09f), dx * 3, dy * 3 - 1, i * 0.25f, dx * len,
                            dy * len - 0.6f, i * 0.25f, dx * (len - 3), dy * (len - 3) + 2.4f, i * 0.25f, dx * 3,
                            dy * 3 + 1.4f, i * 0.25f);
                    float run = frac(time * 0.9f - i * 0.12f);
                    m.cube(dx * len * run, dy * len * run, -0.2f, 0.55f, a);
                }
                m.cube(s * 1.8f, 0, 0, 1.8f, main);
                m.cube(s * 1.8f, 0, -1.6f, 0.8f, a);
            }
            case "leaf" -> {
                for (int i = 0; i < 14; i++) {
                    float p = (i % 7) / 6f;
                    float x = 2 + p * 15, y = -sin(p * 2.4f) * 8 + (i / 7) * 4.5f + sin(time * 3 + i) * 0.5f;
                    m.quad(i % 3 == 0 ? a : main, s * x, y - 2, (i / 7) * 0.4f, s * (x + 2), y, (i / 7) * 0.4f,
                            s * (x + 0.6f), y + 4, (i / 7) * 0.4f, s * (x - 1.4f), y + 1, (i / 7) * 0.4f);
                }
            }
            case "swordfan" -> {
                for (int i = 0; i < 5; i++) {
                    float angle = -0.9f + i * 0.45f;
                    float push = 6 + sin(time * 2.5f - i * 0.6f) * 1.5f;
                    float dx = cos(angle) * s, dy = sin(angle);
                    float nx = -dy * 0.7f, ny = dx * 0.7f;
                    float far = push + 11;
                    m.quad(main, dx * push + nx, dy * push + ny, 0, dx * far, dy * far, 0, dx * push - nx,
                            dy * push - ny, 0, dx * (push - 1), dy * (push - 1), 0);
                    m.quad(a, dx * push + nx * 3, dy * push + ny * 3, -0.2f, dx * push - nx * 3,
                            dy * push - ny * 3, -0.2f, dx * (push - 1) - nx * 3, dy * (push - 1) - ny * 3, -0.2f,
                            dx * (push - 1) + nx * 3, dy * (push - 1) + ny * 3, -0.2f);
                    m.cube(dx * (push - 2.6f), dy * (push - 2.6f), 0, 0.6f, a);
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    static boolean shoulder(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int main, float time) {
        int a = c.accent();
        switch (c.shape()) {
            case "flutter" -> {
                for (int i = 0; i < 3; i++) {
                    float w = time * (1.2f + i * 0.3f) + i * 2.1f;
                    float side = i == 1 ? 1 : -1;
                    float x = side * 9 + cos(w) * 2.5f, y = -5 + i * 2 + sin(w * 1.7f) * 2, z = sin(w) * 3;
                    float flap = sin(time * 16 + i) * 1.4f;
                    for (int s = -1; s <= 1; s += 2) {
                        m.quad(i % 2 == 0 ? main : a, x, y, z, x + s * 2.2f, y - 1.4f - flap, z, x + s * 2,
                                y + 1 - flap, z, x, y + 0.7f, z);
                    }
                    m.cube(x, y + 0.2f, z, 0.35f, 0x222222);
                }
            }
            case "flame" -> {
                for (int s = -1; s <= 1; s += 2) {
                    for (int i = 0; i < 7; i++) {
                        float life = frac(time * 1.5f + i / 7f);
                        m.cube(s * 7 + sin(time * 6 + i) * life * 1.5f, -0.5f - life * 8, cos(i * 2.0f) * 1.2f,
                                (1 - life) * 1.5f, life < 0.5f ? main : a);
                    }
                }
            }
            case "minimoon" -> {
                float y = -5 + sin(time * 2) * 0.7f;
                m.box(-11, y - 1.5f, -2, -7, y + 1.5f, 2, main);
                m.box(-10.5f, y - 2.1f, -1.5f, -7.5f, y + 2.1f, 1.5f, main);
                m.cube(-9 + cos(time) * 1.6f, y - 0.4f, sin(time) * 2.1f, 0.8f, a);
                m.cube(-9 + cos(time * 2.5f) * 4, y + sin(time * 2.5f), sin(time * 2.5f) * 4, 0.6f, 0xFFFFFF);
            }
            case "cubes" -> {
                for (int i = 0; i < 6; i++) {
                    float w = i * TAU / 6 + time * 2;
                    int side = i % 2 == 0 ? -1 : 1;
                    m.cube(side * 9 + cos(w) * 2.5f, -4 + sin(w) * 3, sin(w + i) * 2.5f, 0.9f + sin(time * 3 + i) * 0.3f,
                            col(c, i, time));
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // Aura um den Koerper: y = 24 ist der Boden
    static boolean aura(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int main, float time) {
        switch (c.shape()) {
            case "helix" -> {
                for (int i = 0; i < 40; i++) {
                    float p = frac(i / 20f + time * 0.3f);
                    float w = p * TAU * 2 + (i < 20 ? 0 : (float) Math.PI) + time * 2;
                    m.cube(cos(w) * 10, 24 - p * 36, sin(w) * 10, 0.35f + p * 0.55f, col(c, i / 3, time));
                }
            }
            case "vortex" -> {
                for (int i = 0; i < 48; i++) {
                    float p = frac(i * 0.0618f + time * 0.25f);
                    float w = i * 2.4f + time * 6;
                    float r = 5 + p * p * 10;
                    m.cube(cos(w) * r, 24 - p * 34, sin(w) * r, 0.3f + p * 0.6f, col(c, i, time));
                }
            }
            case "shield" -> {
                for (int i = 0; i < 6; i++) {
                    float w = i * TAU / 6 + time;
                    float y = 6 + sin(time * 2 + i * TAU / 3) * 4;
                    float x = cos(w) * 13, z = sin(w) * 13, tx = -sin(w) * 3, tz = cos(w) * 3;
                    int color = col(c, i, time);
                    // Rahmen aus vier Kanten, damit man durchschauen kann
                    float[][] p = {{x, y - 6, z}, {x + tx, y, z + tz}, {x, y + 6, z}, {x - tx, y, z - tz}};
                    for (int k = 0; k < 4; k++) {
                        float[] from = p[k], to = p[(k + 1) % 4];
                        m.quad(color, from[0], from[1], from[2], to[0], to[1], to[2], to[0], to[1] + 0.9f, to[2],
                                from[0], from[1] + 0.9f, from[2]);
                    }
                    m.cube(x, y, z, 0.6f + sin(time * 5 + i) * 0.2f, c.accent());
                }
            }
            case "bolts" -> {
                int flash = (int) (time * 9);
                for (int b = 0; b < 4; b++) {
                    float w = b * TAU / 4 + (flash + b) * 1.9f;
                    float x = cos(w) * 11, z = sin(w) * 11, y = -8 + frac((flash + b * 3) * 0.37f) * 14;
                    for (int i = 0; i < 7; i++) {
                        float nx = x + (frac((flash + i * 5 + b) * 0.313f) - 0.5f) * 5;
                        float ny = y + 2.6f;
                        m.quad(col(c, i == 3 ? 1 : 0, time), x - 0.5f, y, z, x + 0.5f, y, z, nx + 0.5f, ny, z,
                                nx - 0.5f, ny, z);
                        x = nx;
                        y = ny;
                    }
                }
            }
            case "blades" -> {
                for (int i = 0; i < 5; i++) {
                    float w = i * TAU / 5 + time * 1.8f;
                    float x = cos(w) * 13, z = sin(w) * 13, y = 8 + sin(time * 3 + i * 1.3f) * 4;
                    m.box(x - 0.6f, y - 6, z - 0.3f, x + 0.6f, y + 3, z + 0.3f, c.color() < 0 ? main : c.color());
                    m.cube(x, y - 6.6f, z, 0.4f, c.color());
                    m.box(x - 1.8f, y + 3, z - 0.5f, x + 1.8f, y + 4, z + 0.5f, c.accent());
                    m.box(x - 0.4f, y + 4, z - 0.4f, x + 0.4f, y + 6.5f, z + 0.4f, c.accent());
                }
            }
            case "fireflies" -> {
                for (int i = 0; i < 26; i++) {
                    float w = i * 2.4f + time * (0.3f + i % 4 * 0.12f);
                    float r = 8 + sin(time + i) * 4 + i % 3 * 2;
                    float glow = 0.25f + Math.max(0, sin(time * 3 + i * 1.7f)) * 0.55f;
                    m.cube(cos(w) * r, -6 + i * 29 % 30 + sin(time * 1.7f + i) * 2, sin(w) * r, glow, col(c, i, time));
                }
            }
            case "bubbles" -> {
                for (int i = 0; i < 18; i++) {
                    float p = frac(time * 0.28f + i * 0.137f);
                    float w = i * 2.4f;
                    float r = 8 + i % 4 * 2 + sin(time * 2 + i) * 1.2f, size = 0.5f + i % 3 * 0.4f;
                    float x = cos(w) * r, y = 24 - p * 36, z = sin(w) * r;
                    m.cube(x, y, z, size * (p > 0.92f ? 1.8f : 1), col(c, 0, time));
                    m.cube(x - size * 0.6f, y - size * 0.6f, z - size, size * 0.3f, 0xFFFFFF);
                }
            }
            case "hearts" -> {
                for (int i = 0; i < 8; i++) {
                    float p = frac(time * 0.22f + i / 8f);
                    float w = i * 2.4f + time * 0.6f;
                    float x = cos(w) * 11, y = 22 - p * 34, z = sin(w) * 11;
                    float u = 0.55f + sin(time * 6 + i) * 0.08f;
                    int color = col(c, i, time);
                    m.cube(x - 2 * u, y - u, z, u, color);
                    m.cube(x + 2 * u, y - u, z, u, color);
                    m.box(x - 3 * u, y - u, z - u, x + 3 * u, y + u, z + u, color);
                    m.box(x - 2 * u, y + u, z - u, x + 2 * u, y + 2 * u, z + u, color);
                    m.cube(x, y + 2.8f * u, z, u * 0.8f, color);
                }
            }
            case "notes" -> {
                for (int i = 0; i < 8; i++) {
                    float w = i * TAU / 8 + time * 0.9f;
                    float x = cos(w) * 12, z = sin(w) * 12, y = 6 + i % 3 * 5 - Math.abs(sin(time * 4 + i)) * 4;
                    int color = col(c, i, time);
                    m.cube(x, y, z, 1.1f, color);
                    m.box(x + 0.5f, y - 5, z - 0.3f, x + 1.1f, y, z + 0.3f, color);
                    m.box(x + 1.1f, y - 5, z - 0.3f, x + 2.6f, y - 3.8f, z + 0.3f, color);
                }
            }
            case "magic" -> { // Zauberkreis am Boden
                for (int i = 0; i < 36; i++) {
                    float w = i * TAU / 36 + time * 0.7f;
                    m.cube(cos(w) * 14, 23.5f, sin(w) * 14, 0.5f, main);
                    if (i % 2 == 0) m.cube(cos(-w * 1.0f) * 9, 23.5f, sin(-w) * 9, 0.4f, c.accent());
                }
                for (int i = 0; i < 5; i++) {
                    float from = i * TAU / 5 - time * 0.5f, to = from + TAU * 2 / 5;
                    for (int k = 0; k < 10; k++) {
                        float p = k / 10f;
                        m.cube((cos(from) * (1 - p) + cos(to) * p) * 12, 23.6f, (sin(from) * (1 - p) + sin(to) * p) * 12,
                                0.35f, c.accent());
                    }
                    float rise = frac(time * 0.6f + i * 0.2f);
                    m.cube(cos(from) * 12, 23 - rise * 14, sin(from) * 12, (1 - rise) * 0.8f, main);
                }
            }
            case "pulse" -> {
                for (int ring = 0; ring < 3; ring++) {
                    float p = frac(time * 0.6f + ring / 3f);
                    float r = 5 + p * 13;
                    for (int i = 0; i < 26; i++) {
                        float w = i * TAU / 26;
                        m.cube(cos(w) * r, 23.4f - sin(p * (float) Math.PI) * 3, sin(w) * r, (1 - p) * 0.8f + 0.15f,
                                c.color() < 0 ? CosmeticLayer.rainbow(ring / 3f + time * 0.3f)
                                        : ring == 1 ? c.accent() : main);
                    }
                }
            }
            case "planets" -> {
                int[] colors = {main, c.accent(), 0xC1440E, 0xD8DEE9};
                for (int i = 0; i < 4; i++) {
                    float w = time * (1.4f - i * 0.22f) + i * 1.9f;
                    float r = 9 + i * 3, size = 1.8f - i * 0.25f;
                    float x = cos(w) * r, y = 2 + i * 4 + sin(w) * 3, z = sin(w) * r;
                    m.cube(x, y, z, size, colors[i]);
                    m.cube(x + cos(time * 5 + i) * 3, y, z + sin(time * 5 + i) * 3, 0.45f, 0xFFFFFF);
                    for (int k = 1; k <= 5; k++) {
                        m.cube(cos(w - k * 0.18f) * r, 2 + i * 4 + sin(w - k * 0.18f) * 3, sin(w - k * 0.18f) * r, 0.2f,
                                colors[i]);
                    }
                }
            }
            case "petals" -> {
                for (int i = 0; i < 28; i++) {
                    float p = frac(time * 0.18f + i * 0.0731f);
                    float w = i * 2.4f + p * 4;
                    float r = 7 + i % 5 * 2;
                    float x = cos(w) * r, y = -12 + p * 36, z = sin(w) * r;
                    float turn = time * 4 + i;
                    m.quad(col(c, i, time), x - cos(turn), y, z - sin(turn), x, y - 0.8f, z, x + cos(turn), y,
                            z + sin(turn), x, y + 0.8f, z);
                }
            }
            case "embers" -> {
                for (int i = 0; i < 36; i++) {
                    float p = frac(time * (0.45f + i % 3 * 0.12f) + i * 0.0917f);
                    float w = i * 2.4f;
                    float r = 6 + i % 4 * 2 - p * 3;
                    m.cube(cos(w) * r + sin(time * 4 + i) * p, 24 - p * 30, sin(w) * r, (1 - p) * 1.1f,
                            p < 0.4f ? main : c.accent());
                }
            }
            case "comets" -> {
                for (int i = 0; i < 4; i++) {
                    float head = time * 2.6f + i * TAU / 4;
                    for (int k = 0; k < 10; k++) {
                        float w = head - k * 0.13f;
                        m.cube(cos(w) * 13, 8 + sin(w * 0.5f + i * 2) * 13, sin(w) * 13, 1.2f - k * 0.11f,
                                c.color() < 0 ? CosmeticLayer.rainbow(k * 0.06f + i * 0.25f + time * 0.3f)
                                        : k < 2 ? c.accent() : main);
                    }
                }
            }
            case "gifts" -> {
                int[] boxes = {main, 0x1F8A2E, 0x2563EB, 0xA855F7, 0xFF6FB5};
                for (int i = 0; i < 5; i++) {
                    float w = i * TAU / 5 + time * 1.1f;
                    float x = cos(w) * 13, z = sin(w) * 13, y = 8 + sin(time * 2.5f + i * 1.3f) * 6;
                    m.cube(x, y, z, 1.7f, boxes[i]);
                    m.box(x - 0.4f, y - 1.85f, z - 1.85f, x + 0.4f, y + 1.85f, z + 1.85f, c.accent());
                    m.box(x - 1.85f, y - 1.85f, z - 0.4f, x + 1.85f, y + 1.85f, z + 0.4f, c.accent());
                    m.cube(x - 0.8f, y - 2.3f, z, 0.5f, c.accent());
                    m.cube(x + 0.8f, y - 2.3f, z, 0.5f, c.accent());
                }
            }
            case "lights" -> {
                int[] lamps = {0xFF3B4E, 0xFFE03B, 0x39FF88, 0x3D8BFF};
                for (int i = 0; i < 48; i++) {
                    float p = i / 48f;
                    float w = p * TAU * 3 + time * 0.6f;
                    float r = 8 + p * 4;
                    float x = cos(w) * r, y = -2 + p * 24, z = sin(w) * r;
                    m.cube(x, y, z, 0.35f, main);
                    if (i % 3 == 0) {
                        boolean lit = (int) (time * 3 + i / 3) % 2 == 0;
                        m.cube(x, y + 1, z, lit ? 0.8f : 0.45f, lit ? lamps[i / 3 % 4] : c.accent());
                    }
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
