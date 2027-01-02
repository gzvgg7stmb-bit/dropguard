package dropguard;

/** Echte Federfluegel, Umhaenge, Schweife und Gesichts-Teile. y nach unten, z = 2 ist der Ruecken. */
final class Feathers {
    private Feathers() {
    }

    private static float sin(float v) {
        return (float) Math.sin(v);
    }

    private static float cos(float v) {
        return (float) Math.cos(v);
    }

    private static int mix(int a, int b, float p) {
        int r = (int) (((a >> 16) & 255) * (1 - p) + ((b >> 16) & 255) * p);
        int g = (int) (((a >> 8) & 255) * (1 - p) + ((b >> 8) & 255) * p);
        int bl = (int) ((a & 255) * (1 - p) + (b & 255) * p);
        return (r << 16) | (g << 8) | bl;
    }

    // Eine Feder: runde Spitze, Kiel in der Mitte, Farbverlauf. angle 0 = nach unten, groesser = nach aussen
    private static void feather(CosmeticLayer.Mesh m, int s, float x, float y, float z, float angle, float length,
                                float width, int root, int tip, boolean stripes) {
        float dx = sin(angle), dy = cos(angle), nx = dy, ny = -dx;
        float[] along = {0, 0.3f, 0.55f, 0.78f, 0.93f, 1};
        float[] wide = {0.35f, 0.85f, 1f, 0.85f, 0.55f, 0.1f};
        for (int i = 0; i < 5; i++) {
            float a = along[i] * length, b = along[i + 1] * length;
            float wa = wide[i] * width / 2, wb = wide[i + 1] * width / 2;
            int color = mix(root, tip, i / 4f);
            if (stripes && i % 2 == 1) color = tip;
            // zwei Haelften leicht verschieden hell: wirkt wie Federfahnen
            m.quad(color, s * (x + dx * a + nx * wa), y + dy * a + ny * wa, z, s * (x + dx * b + nx * wb),
                    y + dy * b + ny * wb, z, s * (x + dx * b), y + dy * b, z + 0.12f, s * (x + dx * a), y + dy * a,
                    z + 0.12f);
            m.quad(CosmeticLayer.shade(color, 0.86f), s * (x + dx * a), y + dy * a, z + 0.12f, s * (x + dx * b),
                    y + dy * b, z + 0.12f, s * (x + dx * b - nx * wb), y + dy * b - ny * wb, z,
                    s * (x + dx * a - nx * wa), y + dy * a - ny * wa, z);
        }
        float q = 0.07f, end = length * 0.85f;
        m.quad(mix(root, 0xFFFFFF, 0.16f), s * (x + nx * q), y + ny * q, z + 0.2f, s * (x + dx * end), y + dy * end,
                z + 0.2f, s * (x + dx * end), y + dy * end, z + 0.2f, s * (x - nx * q), y - ny * q, z + 0.2f);
    }

    static boolean wing(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int s, int main, float time) {
        String shape = c.shape();
        if (shape.equals("demon") || shape.equals("dragon")) {
            bat(m, s, main, c.accent(), time, shape.equals("dragon"));
            return true;
        }
        if (!shape.equals("angel") && !shape.equals("feather") && !shape.equals("striped")
                && !shape.equals("peacock") && !shape.equals("macaw")) {
            return false;
        }
        m.plain = true;
        int a = c.accent();
        boolean stripes = shape.equals("striped"), rainbow = c.color() < 0;
        // Fluegelarm: Schulter -> Gelenk -> Spitze; die Hand schlaegt etwas spaeter
        float beat = sin(time * 2.4f - 0.9f);
        float wristX = 8.5f, wristY = -6.5f - beat * 0.8f;
        float tipX = 18.5f, tipY = -6f - beat * 3f;

        // Handschwingen (lang)
        for (int i = 0; i < 11; i++) {
            float p = i / 10f;
            float x = wristX + (tipX - wristX) * p, y = wristY + (tipY - wristY) * p;
            float angle = 0.12f + p * p * 1.35f + sin(time * 3 - i * 0.4f) * 0.035f;
            float length = 11 + sin(p * 2.6f) * 5;
            int tip = shape.equals("macaw") ? a : rainbow ? CosmeticLayer.rainbow(p * 0.7f + time * 0.2f) : a;
            int root = rainbow ? CosmeticLayer.rainbow(p * 0.7f + time * 0.2f + 0.15f) : main;
            feather(m, s, x, y, i * 0.04f, angle, length, 2.6f, root, tip, stripes);
            if (shape.equals("peacock") && i % 2 == 0) eye(m, s, x, y, i * 0.04f, angle, length * 0.74f, a);
        }
        // Armschwingen
        for (int i = 0; i < 9; i++) {
            float p = i / 9f;
            float x = 0.8f + (wristX - 0.8f) * p, y = -0.5f + (wristY + 0.5f) * p;
            float length = 9 + p * 3;
            int root = shape.equals("macaw") ? 0xFFC52E
                    : rainbow ? CosmeticLayer.rainbow(p * 0.4f + time * 0.2f - 0.3f) : main;
            int tip = shape.equals("macaw") ? a : rainbow ? CosmeticLayer.rainbow(p * 0.4f + time * 0.2f) : a;
            feather(m, s, x, y, 0.5f + i * 0.03f, -0.06f + p * 0.16f, length, 2.5f, root, tip, stripes);
            if (shape.equals("peacock") && i % 2 == 1) eye(m, s, x, y, 0.5f + i * 0.03f, -0.06f + p * 0.16f,
                    length * 0.74f, a);
        }
        // zwei Reihen Deckfedern, dann der Knochen mit kleinen Federn
        for (int layer = 0; layer < 3; layer++) {
            int count = 15 - layer * 2;
            for (int i = 0; i < count; i++) {
                float p = i / (count - 1f);
                float x, y;
                if (p < 0.5f) {
                    x = 0.8f + (wristX - 0.8f) * p * 2;
                    y = -0.5f + (wristY + 0.5f) * p * 2;
                } else {
                    x = wristX + (tipX - 2 - wristX) * (p - 0.5f) * 2;
                    y = wristY + (tipY - wristY) * (p - 0.5f) * 2;
                }
                float length = 6.5f - layer * 1.9f;
                int root = rainbow ? CosmeticLayer.rainbow(p * 0.7f + time * 0.2f + 0.3f)
                        : CosmeticLayer.shade(main, 0.9f + layer * 0.07f);
                int tip = mix(root, layer == 0 ? a : 0xFFFFFF, layer == 0 ? 0.35f : 0.18f);
                feather(m, s, x, y - 0.4f, 1.0f + layer * 0.45f + i * 0.01f, p * p * 0.8f, length,
                        2.1f - layer * 0.35f, root, tip, stripes && layer == 0);
            }
        }
        return true;
    }

    // Knochen: wird zur Spitze hin duenner, mit heller Kante
    private static void bone(CosmeticLayer.Mesh m, int s, float[] from, float[] to, float wide, float thin, int color) {
        float dx = to[0] - from[0], dy = to[1] - from[1];
        float len = (float) Math.max(0.01, Math.hypot(dx, dy));
        float nx = -dy / len, ny = dx / len;
        float a = wide / 2, b = thin / 2;
        m.quad(color, s * (from[0] + nx * a), from[1] + ny * a, from[2] + 0.5f, s * (to[0] + nx * b), to[1] + ny * b,
                to[2] + 0.5f, s * to[0], to[1], to[2] + 0.8f, s * from[0], from[1], from[2] + 0.8f);
        m.quad(CosmeticLayer.shade(color, 0.6f), s * from[0], from[1], from[2] + 0.8f, s * to[0], to[1], to[2] + 0.8f,
                s * (to[0] - nx * b), to[1] - ny * b, to[2] + 0.5f, s * (from[0] - nx * a), from[1] - ny * a,
                from[2] + 0.5f);
        m.quad(mix(color, 0xFFFFFF, 0.28f), s * (from[0] + nx * a * 0.25f), from[1] + ny * a * 0.25f, from[2] + 0.85f,
                s * (to[0] + nx * b * 0.25f), to[1] + ny * b * 0.25f, to[2] + 0.85f, s * to[0], to[1], to[2] + 0.85f,
                s * from[0], from[1], from[2] + 0.85f);
    }

    // gebogene Kralle
    private static void claw(CosmeticLayer.Mesh m, int s, float[] at, float dx, float dy) {
        float x = at[0], y = at[1], z = at[2] + 1;
        float mx = x + dx * 1.3f - dy * 0.5f, my = y + dy * 1.3f + dx * 0.5f;
        float ex = x + dx * 2.4f + dy * 0.2f, ey = y + dy * 2.4f - dx * 0.2f + 0.9f;
        m.quad(0xEDE3C8, s * (x - dy * 0.55f), y + dx * 0.55f, z, s * mx, my, z, s * ex, ey, z, s * (x + dy * 0.55f),
                y - dx * 0.55f, z);
    }

    // Fledermausfluegel: Arm, vier Finger, gezackte Flughaut mit Adern
    private static void bat(CosmeticLayer.Mesh m, int s, int main, int a, float time, boolean dragon) {
        m.plain = true;
        float big = dragon ? 1.2f : 1.05f;
        float beat = sin(time * 2.6f), late = sin(time * 2.6f - 0.9f);
        float[] root = {0.8f, -0.5f, 0};
        float[] elbow = {6.5f * big, -6.5f - beat * 0.6f, 0.4f};
        float[] wrist = {11 * big, -8.5f - beat * 1.5f, 0.6f};
        float[][] tips = {
                {23 * big, -11 - late * 3.5f, 0.2f}, {21.5f * big, -0.5f - late * 2.4f, 0.9f},
                {15.5f * big, 7.5f - late * 1.5f, 0.5f}, {8.5f * big, 10 - late * 0.8f, 0.9f}, {1, 8.5f, 0}};
        int dark = mix(main, 0x000000, 0.35f), skin = mix(main, a, 0.22f);
        // Haut zwischen den Fingern
        for (int f = 0; f < 4; f++) {
            membrane(m, s, f == 3 ? elbow : wrist, tips[f], tips[f + 1], f % 2 == 0 ? main : CosmeticLayer.shade(main, 0.82f),
                    dark, skin, time + f);
        }
        membrane(m, s, root, elbow, tips[3], CosmeticLayer.shade(main, 0.9f), dark, skin, time);
        membrane(m, s, elbow, wrist, tips[3], CosmeticLayer.shade(main, 0.95f), dark, skin, time + 2);
        int boneColor = mix(main, 0x000000, 0.55f);
        bone(m, s, root, elbow, 2.6f, 1.9f, boneColor);
        bone(m, s, elbow, wrist, 2.0f, 1.6f, boneColor);
        for (int f = 0; f < 4; f++) {
            float[] from = f == 3 ? elbow : wrist;
            // jeder Finger hat ein Gelenk und knickt leicht
            float[] joint = {from[0] + (tips[f][0] - from[0]) * 0.55f, from[1] + (tips[f][1] - from[1]) * 0.55f - 0.8f,
                    from[2] + 0.3f};
            bone(m, s, from, joint, 1.2f, 0.8f, boneColor);
            bone(m, s, joint, tips[f], 0.8f, 0.2f, boneColor);
            m.cube(s * joint[0], joint[1], joint[2] + 0.6f, 0.42f, boneColor);
            float dx = tips[f][0] - joint[0], dy = tips[f][1] - joint[1], len = (float) Math.hypot(dx, dy);
            claw(m, s, tips[f], dx / len, dy / len);
        }
        m.cube(s * elbow[0], elbow[1], 1, 0.9f, boneColor);
        m.cube(s * wrist[0], wrist[1], 1.2f, 1.0f, boneColor);
        claw(m, s, wrist, 0.15f, -0.99f);
        claw(m, s, elbow, -0.25f, -0.97f);
        // Dornen bzw. Schuppen am Arm
        for (int i = 1; i <= (dragon ? 7 : 4); i++) {
            float p = i / (dragon ? 8f : 5f);
            float x = p < 0.5f ? root[0] + (elbow[0] - root[0]) * p * 2 : elbow[0] + (wrist[0] - elbow[0]) * (p - 0.5f) * 2;
            float y = p < 0.5f ? root[1] + (elbow[1] - root[1]) * p * 2 : elbow[1] + (wrist[1] - elbow[1]) * (p - 0.5f) * 2;
            float h = dragon ? 2.2f : 1.4f;
            m.quad(i % 2 == 0 ? a : mix(a, 0x000000, 0.25f), s * (x - 0.7f), y - 0.6f, 1.3f, s * (x + 0.1f),
                    y - h - 0.8f, 1.3f, s * (x + 0.8f), y - 0.9f, 1.3f, s * x, y, 1.3f);
        }
    }

    // Hautfeld vom Gelenk bis zum ausgeschnittenen Rand zwischen zwei Spitzen
    private static void membrane(CosmeticLayer.Mesh m, int s, float[] hub, float[] a, float[] b, int color, int dark,
                                 int light, float time) {
        int parts = 7, bands = 5;
        float[][][] g = new float[parts + 1][bands + 1][3];
        for (int i = 0; i <= parts; i++) {
            float u = i / (float) parts, sag = 4 * u * (1 - u);
            float ex = a[0] + (b[0] - a[0]) * u, ey = a[1] + (b[1] - a[1]) * u, ez = a[2] + (b[2] - a[2]) * u;
            ex += (hub[0] - ex) * 0.24f * sag;
            ey += (hub[1] - ey) * 0.24f * sag;
            for (int j = 0; j <= bands; j++) {
                float v = j / (float) bands;
                g[i][j][0] = hub[0] + (ex - hub[0]) * v;
                g[i][j][1] = hub[1] + (ey - hub[1]) * v;
                g[i][j][2] = hub[2] + (ez - hub[2]) * v - sag * v * (0.9f + 0.25f * sin(time * 3 + v * 4));
            }
        }
        for (int i = 0; i < parts; i++) {
            float u = (i + 0.5f) / parts;
            for (int j = 0; j < bands; j++) {
                float v = (j + 0.5f) / bands;
                // in der Mitte durchscheinend heller, an den Knochen und am Rand dunkel
                float glow = 4 * u * (1 - u) * (float) Math.sin(v * 3.14159f);
                int c = mix(mix(color, dark, 1 - (float) Math.sqrt(glow)), light, glow * 0.8f);
                if (j == bands - 1) c = CosmeticLayer.shade(color, 0.7f);
                float[] p = g[i][j], q = g[i + 1][j], r = g[i + 1][j + 1], t = g[i][j + 1];
                m.quad(c, s * p[0], p[1], p[2], s * q[0], q[1], q[2], s * r[0], r[1], r[2], s * t[0], t[1], t[2]);
            }
        }
        // zwei Adern
        for (int i = 2; i <= 5; i += 3) {
            for (int j = 1; j < bands; j++) {
                float[] p = g[i][j], q = g[i + (j % 2 == 0 ? 0 : 1)][j + 1];
                float w = 0.16f * (1 - j / (float) (bands + 1));
                m.quad(mix(light, 0xFFFFFF, 0.12f), s * (p[0] - w), p[1], p[2] + 0.12f, s * (p[0] + w), p[1],
                        p[2] + 0.12f, s * (q[0] + w * 0.6f), q[1], q[2] + 0.12f, s * (q[0] - w * 0.6f), q[1],
                        q[2] + 0.12f);
            }
        }
    }

    // Pfauenauge
    private static void eye(CosmeticLayer.Mesh m, int s, float x, float y, float z, float angle, float at, int a) {
        float ex = s * (x + sin(angle) * at), ey = y + cos(angle) * at;
        int[] colors = {0xE8B93A, 0x16A085, a, 0x101040};
        for (int i = 0; i < 4; i++) {
            float r = 1.35f - i * 0.33f;
            m.quad(colors[i], ex, ey - r * 1.2f, z + 0.3f + i * 0.05f, ex + r, ey, z + 0.3f + i * 0.05f, ex,
                    ey + r * 1.2f, z + 0.3f + i * 0.05f, ex - r, ey, z + 0.3f + i * 0.05f);
        }
    }

    // Umhaenge und Schweife
    static boolean back(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int main, float time) {
        int a = c.accent();
        switch (c.shape()) {
            case "cape" -> {
                m.plain = true;
                int rows = 14, cols = 8;
                for (int r = 0; r < rows; r++) {
                    for (int k = 0; k < cols; k++) {
                        float[] q = new float[12];
                        int[][] corner = {{k, r}, {k + 1, r}, {k + 1, r + 1}, {k, r + 1}};
                        for (int i = 0; i < 4; i++) {
                            float u = corner[i][0] / (float) cols, v = corner[i][1] / (float) rows;
                            q[i * 3] = (u - 0.5f) * (8 + v * 5);
                            q[i * 3 + 1] = v * 19;
                            q[i * 3 + 2] = 2.6f + v * 4 + sin(time * 3 - v * 5 + u * 3) * v * 1.4f;
                        }
                        // Falten: Helligkeit folgt der Welle
                        float fold = 0.9f + 0.18f * cos(time * 3 - r / (float) rows * 5 + k / (float) cols * 9);
                        int base = c.color() < 0 ? CosmeticLayer.rainbow(r / 20f + time * 0.2f)
                                : mix(main, CosmeticLayer.shade(main, 0.55f), r / (float) rows);
                        boolean trim = r == rows - 1 || k == 0 || k == cols - 1;
                        boolean emblem = Math.abs(k - 3.5f) + Math.abs(r - 5) <= 2.5f;
                        m.quad(CosmeticLayer.shade(trim || emblem ? a : base, fold), q);
                    }
                }
                m.box(-4.6f, -0.4f, 1.6f, 4.6f, 1, 3, a);
            }
            case "tail", "ninetail" -> {
                m.plain = true;
                int tails = c.shape().equals("ninetail") ? 9 : 1;
                for (int t = 0; t < tails; t++) {
                    float spread = tails == 1 ? 0 : (t - 4) / 4f;
                    boolean thin = c.name().startsWith("Katzen") || c.name().startsWith("Teufels");
                    boolean dragon = c.name().startsWith("Drachen");
                    float x = 0, y = 11, z = 2.5f;
                    for (int i = 0; i < 14; i++) {
                        float p = i / 13f;
                        x += spread * 1.2f + (tails == 1 ? sin(p * 2.4f) * 0.95f : 0) + sin(time * 3 - i * 0.45f + t) * p * 0.55f;
                        y += tails == 1 ? 1.15f - p * 2.2f : -p * 1.3f + 0.3f;
                        z += 1.05f - p * 0.35f;
                        float half = thin ? 0.75f : dragon ? 2.1f - p * 1.7f : 1 + sin(p * 2.8f) * 1.4f;
                        if (tails > 1) half *= 0.7f;
                        int color = c.color() < 0 ? CosmeticLayer.rainbow(p + time * 0.2f)
                                : !dragon && !thin && i >= 10 ? a : main;
                        m.cube(x, y, z, half, CosmeticLayer.shade(color, i % 2 == 0 ? 1f : 0.88f));
                        if (dragon && i % 2 == 0) m.cube(x, y - half - 0.5f, z, 0.55f, a);
                    }
                    if (c.name().startsWith("Teufels")) {
                        m.quad(a, x, y - 3, z, x + 2.4f, y, z, x, y + 1, z, x - 2.4f, y, z);
                    }
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // Brillen und Masken; die Gesichtsflaeche liegt bei z = -4, Augen bei y = -4
    static boolean face(CosmeticLayer.Mesh m, Cosmetics.Cosmetic c, int main, float time) {
        int a = c.accent();
        switch (c.shape()) {
            case "glasses" -> {
                boolean dark = c.name().startsWith("Sonnen"), red = c.name().startsWith("3D");
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 2 - 1.5f, -5.2f, -4.6f, s * 2 + 1.5f, -4.8f, -4.2f, red ? 0xF4F4F4 : main);
                    m.box(s * 2 - 1.5f, -3.2f, -4.6f, s * 2 + 1.5f, -2.8f, -4.2f, red ? 0xF4F4F4 : main);
                    m.box(s * 3.5f - 0.2f, -5.2f, -4.6f, s * 3.5f + 0.2f, -2.8f, -4.2f, red ? 0xF4F4F4 : main);
                    m.box(s * 0.5f - 0.2f, -5.2f, -4.6f, s * 0.5f + 0.2f, -2.8f, -4.2f, red ? 0xF4F4F4 : main);
                    if (dark || red) {
                        m.box(s * 2 - 1.3f, -4.8f, -4.35f, s * 2 + 1.3f, -3.2f, -4.2f, red && s > 0 ? a : main);
                    }
                    if (dark) m.cube(s * 2 - 0.7f, -4.4f, -4.5f, 0.25f, 0x8FB4FF);
                    m.box(s * 4.2f - 0.2f, -4.6f, -4.4f, s * 4.2f + 0.2f, -4.2f, 0, red ? 0xF4F4F4 : main);
                }
                m.box(-0.5f, -4.6f, -4.5f, 0.5f, -4.2f, -4.2f, main);
            }
            case "heartglasses" -> {
                for (int s = -1; s <= 1; s += 2) {
                    float x = s * 2;
                    m.cube(x - 0.7f, -4.7f, -4.5f, 0.8f, main);
                    m.cube(x + 0.7f, -4.7f, -4.5f, 0.8f, main);
                    m.quad(main, x - 1.5f, -4.4f, -4.7f, x + 1.5f, -4.4f, -4.7f, x, -2.4f, -4.7f, x, -2.4f, -4.7f);
                    m.cube(x - 0.6f, -4.6f, -5.4f, 0.25f, a);
                }
                m.box(-0.8f, -4.8f, -4.6f, 0.8f, -4.4f, -4.2f, main);
            }
            case "starglasses" -> {
                float glow = 1 + sin(time * 5) * 0.08f;
                for (int s = -1; s <= 1; s += 2) {
                    float x = s * 2.2f, r = 2 * glow;
                    for (int i = 0; i < 5; i++) {
                        float w = i * 1.2566f - 1.5708f;
                        m.quad(i % 2 == 0 ? main : a, x + cos(w) * r, -4 + sin(w) * r, -4.6f,
                                x + cos(w + 0.63f) * r * 0.45f, -4 + sin(w + 0.63f) * r * 0.45f, -4.6f, x, -4, -4.6f,
                                x + cos(w - 0.63f) * r * 0.45f, -4 + sin(w - 0.63f) * r * 0.45f, -4.6f);
                    }
                }
            }
            case "visor" -> {
                for (int i = 0; i < 10; i++) {
                    float x = -4.5f + i * 0.9f;
                    float glow = 0.5f + 0.5f * sin(time * 5 - i * 0.6f);
                    m.box(x, -5, -4.7f, x + 0.9f, -3.2f, -4.3f, mix(main, a, glow));
                }
                for (int s = -1; s <= 1; s += 2) m.box(s * 4.5f - 0.3f, -4.8f, -4.5f, s * 4.5f + 0.3f, -3.6f, 0, main);
            }
            case "mask" -> {
                m.box(-4.4f, -3.2f, -4.6f, 4.4f, 0.1f, -4.1f, main);
                m.box(-4.6f, -3.2f, -4.2f, -4.1f, -1.6f, 4.4f, main);
                m.box(4.1f, -3.2f, -4.2f, 4.6f, -1.6f, 4.4f, main);
                m.box(-4.4f, -6.6f, -4.5f, 4.4f, -5.4f, -4.1f, a);
                m.box(1, -3, 4.4f, 2, 2 + sin(time * 4), 5, a);
            }
            case "foxmask" -> {
                m.box(-3.6f, -6.5f, -4.7f, 3.6f, -2, -4.2f, main);
                m.box(-1.4f, -3.4f, -5.8f, 1.4f, -1.6f, -4.6f, main);
                m.cube(0, -3.2f, -6, 0.45f, 0x151518);
                for (int s = -1; s <= 1; s += 2) {
                    m.quad(main, s * 3.6f, -6.5f, -4.5f, s * 3.4f, -9.5f, -4.5f, s * 1.4f, -6.5f, -4.5f, s * 2, -6.5f,
                            -4.5f);
                    m.box(s * 2 - 1, -4.9f, -4.9f, s * 2 + 1, -4.3f, -4.7f, 0x151518);
                    m.box(s * 2.4f - 0.7f, -3.5f, -4.85f, s * 2.4f + 0.7f, -2.9f, -4.7f, a);
                }
                m.box(-0.4f, -6.4f, -4.85f, 0.4f, -5, -4.7f, a);
            }
            case "nose" -> {
                float glow = 0.9f + sin(time * 4) * 0.15f;
                m.cube(0, -2.8f, -4.8f, glow, main);
                m.cube(-0.35f, -3.2f, -5.6f, 0.25f, a);
            }
            case "beard" -> {
                m.plain = true;
                for (int row = 0; row < 7; row++) {
                    float half = 4.2f - row * 0.5f;
                    for (float x = -half; x <= half; x += 1.1f) {
                        float drop = (float) Math.abs(sin(x * 2.3f + row)) * 0.5f;
                        m.cube(x, -1.8f + row * 0.9f + drop, -4.5f - (row % 2) * 0.2f, 0.65f,
                                (row + (int) (x + 5)) % 2 == 0 ? main : a);
                    }
                }
                m.box(-2.8f, -2.9f, -5, 2.8f, -2, -4.3f, main);
            }
            case "ears" -> {
                for (int s = -1; s <= 1; s += 2) {
                    float twitch = (float) Math.max(0, sin(time * 2 + s) - 0.9f) * 5;
                    if (c.name().startsWith("Hasen")) {
                        m.box(s * 2 - 1.1f, -14.5f + twitch, -1, s * 2 + 1.1f, -8, 0.6f, main);
                        m.box(s * 2 - 0.55f, -13.5f + twitch, -1.15f, s * 2 + 0.55f, -8.6f, -1, a);
                    } else if (c.name().startsWith("B\u00e4ren")) {
                        m.box(s * 3.2f - 1.4f, -10.4f, -1, s * 3.2f + 1.4f, -8, 0.6f, main);
                        m.box(s * 3.2f - 0.7f, -9.8f, -1.15f, s * 3.2f + 0.7f, -8.4f, -1, a);
                    } else {
                        for (int r = 0; r < 4; r++) {
                            float half = 1.6f - r * 0.4f;
                            m.box(s * 2.8f - half + s * r * 0.15f, -9 - r - twitch * r / 4, -1,
                                    s * 2.8f + half + s * r * 0.15f, -8 - r - twitch * r / 4, 0.6f, main);
                            if (r < 3) {
                                m.box(s * 2.8f - half * 0.5f, -9 - r - twitch * r / 4, -1.15f, s * 2.8f + half * 0.5f,
                                        -8 - r - twitch * r / 4, -1, a);
                            }
                        }
                    }
                }
            }
            case "flowers" -> {
                for (int i = 0; i < 14; i++) {
                    float w = i * 0.4488f, x = cos(w) * 4.6f, z = sin(w) * 4.6f, y = -7.6f + sin(w * 3) * 0.2f;
                    m.cube(x, y, z, 0.55f, 0x2E8B3A);
                    if (i % 2 == 0) {
                        int petal = c.color() < 0 ? CosmeticLayer.rainbow(i / 14f) : i % 4 == 0 ? main : a;
                        float ox = cos(w) * 0.5f, oz = sin(w) * 0.5f;
                        for (int k = 0; k < 5; k++) {
                            float q = k * 1.2566f;
                            m.cube(x + ox - sin(w) * cos(q) * 0.75f, y - 0.3f + sin(q) * 0.75f, z + oz + cos(w) * cos(q) * 0.75f,
                                    0.4f, petal);
                        }
                        m.cube(x + ox * 1.6f, y - 0.3f, z + oz * 1.6f, 0.4f, 0xFFD24A);
                    }
                }
            }
            case "headphones" -> {
                for (int i = 0; i <= 12; i++) {
                    float w = 3.14159f * i / 12f;
                    m.cube(-cos(w) * 5, -4.5f - sin(w) * 4.4f, 0, 0.65f, i > 4 && i < 8 ? a : main);
                }
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 4.8f - 0.8f, -5.6f, -1.8f, s * 4.8f + 0.8f, -2, 1.8f, main);
                    float beat = 0.7f + (float) Math.abs(sin(time * 5)) * 0.4f;
                    m.cube(s * 5.8f, -3.8f, 0, beat, c.color() < 0 ? CosmeticLayer.rainbow(time * 0.3f) : a);
                }
            }
            case "antlers" -> {
                for (int s = -1; s <= 1; s += 2) {
                    for (int i = 0; i < 7; i++) m.cube(s * (2 + i * 0.55f), -8.3f - i * 0.85f, 0, 0.55f - i * 0.03f, main);
                    for (int i = 1; i < 4; i++) {
                        m.cube(s * (3.1f + i * 0.15f), -9.9f - i * 0.8f, 0, 0.38f, main);
                        m.cube(s * (4.7f + i * 0.7f), -12.2f - i * 0.4f, 0, 0.38f, main);
                    }
                    m.cube(s * 5.6f, -13.5f, 0, 0.4f + sin(time * 4 + s) * 0.1f, a);
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
