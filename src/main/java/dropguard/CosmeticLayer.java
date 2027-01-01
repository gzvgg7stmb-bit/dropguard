package dropguard;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet die ausgeruesteten Cosmetics an den Spieler. Masse in Modell-Pixeln (1/16 Block). */
public class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    /** Eine Flaeche mit vier Ecken. */
    record Face(float[] p, int color) {
    }

    static float brightness = 1f; // dunkel in Hoehlen und Raeumen
    static final List<Face> captured = new ArrayList<>();

    static final class Mesh {
        final List<Face> faces = new ArrayList<>();

        void quad(int color, float... p) {
            faces.add(new Face(p, color));
        }

        // Quader von Ecke zu Ecke, Seiten leicht abgedunkelt
        void box(float x1, float y1, float z1, float x2, float y2, float z2, int c) {
            quad(shade(c, 1.0f), x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
            quad(shade(c, 0.55f), x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2);
            quad(shade(c, 0.85f), x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1);
            quad(shade(c, 0.75f), x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
            quad(shade(c, 0.7f), x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
            quad(shade(c, 0.9f), x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1);
        }

        void cube(float x, float y, float z, float half, int c) {
            box(x - half, y - half, z - half, x + half, y + half, z + half, c);
        }

        // Zerlegt grosse Flaechen in kleine "Pixel" mit Struktur und Farbverlauf
        private void detail() {
            List<Face> fine = new ArrayList<>();
            for (int index = 0; index < faces.size(); index++) {
                float[] p = faces.get(index).p();
                int color = faces.get(index).color();
                int across = cells(p, 0, 1, 3, 2), down = cells(p, 0, 3, 1, 2);
                for (int i = 0; i < across; i++) {
                    for (int j = 0; j < down; j++) {
                        float[] q = new float[12];
                        point(p, i / (float) across, j / (float) down, q, 0);
                        point(p, (i + 1) / (float) across, j / (float) down, q, 3);
                        point(p, (i + 1) / (float) across, (j + 1) / (float) down, q, 6);
                        point(p, i / (float) across, (j + 1) / (float) down, q, 9);
                        int hash = (index * 73 + i * 151 + j * 283) % 17;
                        float grain = 0.91f + hash * 0.011f;
                        float fade = down > 1 ? 1.08f - 0.22f * j / (down - 1f) : 1f;
                        fine.add(new Face(q, shade(color, grain * fade * brightness)));
                    }
                }
            }
            faces.clear();
            faces.addAll(fine);
        }

        private static int cells(float[] p, int a, int b, int c, int d) {
            double first = Math.sqrt(sq(p[b * 3] - p[a * 3]) + sq(p[b * 3 + 1] - p[a * 3 + 1])
                    + sq(p[b * 3 + 2] - p[a * 3 + 2]));
            double second = Math.sqrt(sq(p[d * 3] - p[c * 3]) + sq(p[d * 3 + 1] - p[c * 3 + 1])
                    + sq(p[d * 3 + 2] - p[c * 3 + 2]));
            return Math.max(1, Math.min(6, (int) Math.round(Math.max(first, second) / 1.2)));
        }

        private static float sq(float v) {
            return v * v;
        }

        // Punkt im Viereck: u von Ecke 0 nach 1, v von oben nach unten
        private static void point(float[] p, float u, float v, float[] out, int at) {
            for (int k = 0; k < 3; k++) {
                float top = p[k] + (p[3 + k] - p[k]) * u;
                float bottom = p[9 + k] + (p[6 + k] - p[9 + k]) * u;
                out[at + k] = top + (bottom - top) * v;
            }
        }

        void submit(PoseStack pose, SubmitNodeCollector collector) {
            if (faces.isEmpty()) return;
            detail();
            if (collector == null) { // fuer die Vorschau im Menue einsammeln
                for (Face face : faces) {
                    float[] p = new float[12];
                    for (int i = 0; i < 4; i++) {
                        Vector3f v = pose.last().pose().transformPosition(face.p()[i * 3] / 16f,
                                face.p()[i * 3 + 1] / 16f, face.p()[i * 3 + 2] / 16f, new Vector3f());
                        p[i * 3] = v.x * 16;
                        p[i * 3 + 1] = v.y * 16;
                        p[i * 3 + 2] = v.z * 16;
                    }
                    captured.add(new Face(p, face.color()));
                }
                faces.clear();
                return;
            }
            List<Face> copy = List.copyOf(faces);
            faces.clear();
            collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (matrix, buffer) -> {
                for (Face face : copy) {
                    float[] p = face.p();
                    int c = face.color();
                    // beide Seiten, damit nichts von hinten verschwindet
                    for (int side = 0; side < 2; side++) {
                        for (int i = 0; i < 4; i++) {
                            int v = side == 0 ? i : 3 - i;
                            buffer.addVertex(matrix, p[v * 3] / 16f, p[v * 3 + 1] / 16f, p[v * 3 + 2] / 16f)
                                    .setColor((c >> 16) & 255, (c >> 8) & 255, c & 255, 255);
                        }
                    }
                }
            });
        }
    }

    static int shade(int color, float factor) {
        int r = Math.min(255, (int) (((color >> 16) & 255) * factor));
        int g = Math.min(255, (int) (((color >> 8) & 255) * factor));
        int b = Math.min(255, (int) ((color & 255) * factor));
        return (r << 16) | (g << 8) | b;
    }

    static int rainbow(float h) {
        float x = (h % 1f + 1f) % 1f * 6f;
        float f = x - (int) x;
        int up = (int) (255 * f), down = 255 - up;
        return switch ((int) x) {
            case 0 -> 0xFF0000 | (up << 8);
            case 1 -> (down << 16) | 0x00FF00;
            case 2 -> 0x00FF00 | up;
            case 3 -> (down << 8) | 0x0000FF;
            case 4 -> (up << 16) | 0x0000FF;
            default -> 0xFF0000 | down;
        };
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Minecraft client = Minecraft.getInstance();
        Config c = Config.INSTANCE;
        // Vorerst nur die eigenen Cosmetics
        if (!c.enabled || state.isInvisible || client.player == null || client.level == null) return;
        Entity entity = client.level.getEntity(state.id);
        if (entity == null) return;
        boolean own = state.id == client.player.getId();
        if (!own && !(c.share && c.showOthers)) return;
        java.util.Set<String> worn = own ? c.equipped : Share.of(entity.getUUID());
        if (worn.isEmpty()) return;
        float time = (System.currentTimeMillis() % 100000) / 1000f;
        for (Cosmetics.Cosmetic cos : Cosmetics.ALL) {
            if (!worn.contains(cos.id())) continue;
            int main = cos.color() < 0 ? rainbow(time * 0.25f) : cos.color();
            // Auren leuchten selbst, alles andere richtet sich nach dem Licht
            int level = Math.max((light >> 4) & 15, (light >> 20) & 15);
            brightness = cos.slot() == 3 ? 1f : 0.4f + 0.6f * level / 15f;
            pose.pushPose();
            if (cos.slot() == 4) {
                pet(pose, collector, cos, state, time, entity, worn);
            } else if (cos.slot() == 0) {
                getParentModel().head.translateAndRotate(pose);
                head(pose, collector, cos, main, time);
            } else {
                getParentModel().body.translateAndRotate(pose);
                if (cos.slot() == 1) back(pose, collector, cos, main, time);
                else if (cos.slot() == 2) shoulder(pose, collector, cos, main, time);
                else aura(pose, collector, cos, main, time);
            }
            pose.popPose();
            if (cos.slot() < 3 && cos.rarity() >= 2) {
                pose.pushPose();
                (cos.slot() == 0 ? getParentModel().head : getParentModel().body).translateAndRotate(pose);
                Mesh glitter = new Mesh();
                Extras.glitter(glitter, cos, main, time);
                glitter.submit(pose, collector);
                pose.popPose();
            }
        }
    }

    // Position jedes Tieres in der Welt, wird weich nachgezogen
    private static final class PetState {
        double x, y, z;
        float yaw, speed;
        long time;
    }

    private static final java.util.Map<Integer, PetState> PETS = new java.util.HashMap<>();

    private void pet(PoseStack pose, SubmitNodeCollector out, Cosmetics.Cosmetic cos, AvatarRenderState state,
                     float time, Entity entity, java.util.Set<String> worn) {
        if (entity.isSwimming() || entity instanceof LivingEntity living && living.isFallFlying()) return;
        if (PETS.size() > 200) PETS.clear();
        PetState pet = PETS.computeIfAbsent(state.id, id -> new PetState());
        double body = Math.toRadians(state.bodyRot);
        // Zielpunkt: schraeg links hinter dem Spieler
        double wantX = state.x + Math.cos(body) * 0.9 + Math.sin(body) * 0.7;
        double wantZ = state.z + Math.sin(body) * 0.9 - Math.cos(body) * 0.7;
        long now = System.nanoTime();
        float passed = Math.min(0.1f, (now - pet.time) / 1.0e9f);
        pet.time = now;
        double dx = wantX - pet.x, dy = state.y - pet.y, dz = wantZ - pet.z;
        if (dx * dx + dy * dy + dz * dz > 36) { // zu weit weg: herbeiholen
            pet.x = wantX;
            pet.y = state.y;
            pet.z = wantZ;
            dx = dy = dz = 0;
        }
        float follow = 1 - (float) Math.exp(-4 * passed);
        pet.x += dx * follow;
        pet.y += dy * (1 - (float) Math.exp(-10 * passed));
        pet.z += dz * follow;
        double moving = Math.sqrt(dx * dx + dz * dz);
        float wantYaw = moving > 0.25 ? (float) Math.toDegrees(Math.atan2(-dx, dz)) : state.bodyRot;
        float turn = ((wantYaw - pet.yaw) % 360 + 540) % 360 - 180;
        pet.yaw += turn * (1 - (float) Math.exp(-8 * passed));
        pet.speed += ((float) Math.min(1, moving * 1.5) - pet.speed) * follow;

        // Welt-Abstand in den Modellraum des Spielers umrechnen
        double theta = Math.toRadians(180 - state.bodyRot);
        double ox = pet.x - state.x, oy = pet.y - state.y, oz = pet.z - state.z;
        double mx = -(ox * Math.cos(theta) - oz * Math.sin(theta)) / 0.9375;
        double mz = (ox * Math.sin(theta) + oz * Math.cos(theta)) / 0.9375;
        pose.translate(mx, 1.501 - oy / 0.9375, mz);
        pose.mulPose(Axis.YP.rotationDegrees(pet.yaw - state.bodyRot));
        float[] head = Pets.draw(pose, out, cos, time, pet.speed);

        // Hut des Spielers auch auf dem Tier
        if (worn == Config.INSTANCE.equipped && !Config.INSTANCE.petHat) return;
        for (Cosmetics.Cosmetic hat : Cosmetics.ALL) {
            if (hat.slot() != 0 || !worn.contains(hat.id())) continue;
            pose.pushPose();
            pose.translate(0, head[0] / 16f, head[1] / 16f);
            pose.scale(head[2] / 8f, head[2] / 8f, head[2] / 8f);
            pose.translate(0, 8 / 16f, 0);
            head(pose, out, hat, hat.color() < 0 ? rainbow(time * 0.25f) : hat.color(), time);
            pose.popPose();
        }
    }

    // Kopf: y = -8 ist die Oberkante, -z ist vorne
    static void head(PoseStack pose, SubmitNodeCollector out, Cosmetics.Cosmetic cos, int main, float time) {
        Mesh m = new Mesh();
        int a = cos.accent();
        if (Extras.head(m, cos, main, time)) {
            m.submit(pose, out);
            return;
        }
        switch (cos.shape()) {
            case "santa" -> {
                m.box(-4.6f, -9.4f, -4.6f, 4.6f, -7.4f, 4.6f, a);
                float sway = (float) Math.sin(time * 3) * 0.4f;
                for (int i = 0; i < 6; i++) {
                    float w = 4f - i * 0.6f, x = i * i * 0.18f + (i > 3 ? sway : 0);
                    float y = -9.4f - i * 1.4f + (i > 3 ? (i - 3) * 1.2f : 0);
                    m.box(x - w, y - 1.5f, -w, x + w, y, w, main);
                }
                m.cube(5.6f + sway, -13.6f, 0, 1.3f, a);
            }
            case "witch", "wizard" -> {
                m.box(-7, -8.8f, -7, 7, -8, 7, main);
                for (int i = 0; i < 8; i++) {
                    float w = 4.4f - i * 0.52f;
                    float bend = cos.shape().equals("witch") && i > 4 ? (i - 4) * 0.9f : 0;
                    m.box(-w, -10.2f - i * 1.4f, -w + bend, w, -8.8f - i * 1.4f, w + bend, i == 0 ? a : main);
                }
                if (cos.shape().equals("wizard")) {
                    float glow = 0.5f + (float) Math.sin(time * 4) * 0.2f;
                    m.cube(0, -12.5f, -3.9f, glow, a);
                    m.cube(1.4f, -15f, -2.5f, glow * 0.8f, a);
                    m.cube(0, -20.5f, 0, glow + 0.3f, a);
                }
            }
            case "crown" -> {
                m.box(-4.4f, -9.6f, -4.4f, 4.4f, -8.2f, -3.6f, main);
                m.box(-4.4f, -9.6f, 3.6f, 4.4f, -8.2f, 4.4f, main);
                m.box(-4.4f, -9.6f, -3.6f, -3.6f, -8.2f, 3.6f, main);
                m.box(3.6f, -9.6f, -3.6f, 4.4f, -8.2f, 3.6f, main);
                for (int sx = -1; sx <= 1; sx++) {
                    for (int sz = -1; sz <= 1; sz++) {
                        if (sx == 0 && sz == 0) continue;
                        float tall = sx == 0 || sz == 0 ? 2.4f : 1.6f;
                        m.box(sx * 4 - 0.6f, -9.6f - tall, sz * 4 - 0.6f, sx * 4 + 0.6f, -9.6f, sz * 4 + 0.6f, main);
                    }
                }
                m.cube(0, -8.9f, -4.6f, 0.6f, a);
            }
            case "halo" -> {
                float y = -12f + (float) Math.sin(time * 2) * 0.5f;
                for (int i = 0; i < 20; i++) {
                    double ang = i * Math.PI / 10 + time;
                    int col = cos.color() < 0 ? rainbow(i / 20f + time * 0.25f) : main;
                    m.cube((float) Math.cos(ang) * 4, y, (float) Math.sin(ang) * 4, 0.65f, col);
                }
            }
            case "horns" -> {
                for (int s = -1; s <= 1; s += 2) {
                    m.cube(s * 3.6f, -8.8f, -2, 1.1f, main);
                    m.cube(s * 4.6f, -10.2f, -2, 0.85f, main);
                    m.cube(s * 4.9f, -11.6f, -2.2f, 0.6f, a);
                    m.cube(s * 4.6f, -12.6f, -2.5f, 0.35f, a);
                }
            }
            case "tophat" -> {
                m.box(-5.5f, -8.8f, -5.5f, 5.5f, -8, 5.5f, main);
                m.box(-3.6f, -10.2f, -3.6f, 3.6f, -8.8f, 3.6f, a);
                m.box(-3.5f, -15, -3.5f, 3.5f, -10.2f, 3.5f, main);
            }
            case "cap" -> {
                m.box(-4.4f, -9.6f, -4.4f, 4.4f, -7.6f, 4.4f, main);
                m.box(-3.5f, -8.2f, -7.4f, 3.5f, -7.6f, -4.4f, main);
                m.cube(0, -9.8f, 0, 0.7f, a);
            }
            case "party" -> {
                for (int i = 0; i < 7; i++) {
                    float w = 2.8f - i * 0.4f;
                    m.box(-w, -9f - i, -w, w, -8f - i, w, i % 2 == 0 ? main : a);
                }
                m.cube(0, -15.6f, 0, 0.9f, a);
            }
            case "catears" -> {
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 3 - 1.5f, -9.6f, -1.5f, s * 3 + 1.5f, -8, -0.5f, main);
                    m.box(s * 3.4f - 0.8f, -11, -1.5f, s * 3.4f + 0.8f, -9.6f, -0.5f, main);
                    m.cube(s * 3, -9, -1.7f, 0.45f, a);
                }
            }
            case "bunny" -> {
                float twitch = (float) Math.max(0, Math.sin(time * 2.5)) * 0.8f;
                for (int s = -1; s <= 1; s += 2) {
                    float tip = s > 0 ? twitch : 0;
                    m.box(s * 2 - 1, -13, -0.5f, s * 2 + 1, -8, 0.5f, main);
                    m.box(s * 2 - 1 + tip, -16 + tip, -0.5f, s * 2 + 1 + tip, -13, 0.5f, main);
                    m.box(s * 2 - 0.4f, -13, -0.7f, s * 2 + 0.4f, -9, -0.5f, a);
                }
            }
            case "antlers" -> {
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 3 - 0.5f, -12, -0.5f, s * 3 + 0.5f, -8, 0.5f, main);
                    m.cube(s * 4.2f, -12, 0, 0.6f, main);
                    m.box(s * 5.2f - 0.5f, -15, -0.5f, s * 5.2f + 0.5f, -12, 0.5f, main);
                    m.cube(s * 6.4f, -13.8f, 0, 0.5f, main);
                    m.cube(s * 2, -11, 0, 0.5f, main);
                }
                m.cube(0, -2.6f, -4.5f, 0.7f, a); // rote Nase
            }
            default -> { // Blumenkranz
                for (int i = 0; i < 16; i++) {
                    double ang = i * Math.PI / 8;
                    float x = (float) Math.cos(ang) * 4.6f, z = (float) Math.sin(ang) * 4.6f;
                    m.cube(x, -8.2f, z, 0.7f, main);
                    if (i % 2 == 0) m.cube(x, -9, z, 0.6f, i % 4 == 0 ? a : 0xFFF36B);
                }
            }
        }
        m.submit(pose, out);
    }

    // Ruecken: z = 2 ist die Rueckenflaeche
    static void back(PoseStack pose, SubmitNodeCollector out, Cosmetics.Cosmetic cos, int main, float time) {
        Mesh m = new Mesh();
        int a = cos.accent();
        String shape = cos.shape();
        switch (shape) {
            case "backpack" -> {
                m.box(-3.5f, 1.5f, 2, 3.5f, 10, 5.5f, main);
                m.box(-2.5f, 6, 5.5f, 2.5f, 9, 6.3f, a);
                m.box(-3.6f, 1.4f, 2, 3.6f, 3.4f, 5.7f, a);
                m.submit(pose, out);
            }
            case "blade" -> {
                pose.translate(0, 6 / 16f, 3 / 16f);
                pose.mulPose(Axis.ZP.rotationDegrees(40));
                m.box(-0.9f, -12, 0, 0.9f, 4, 0.6f, main);
                m.box(-2.6f, 4, -0.2f, 2.6f, 5, 0.8f, a);
                m.box(-0.6f, 5, 0, 0.6f, 8.5f, 0.6f, a);
                m.submit(pose, out);
            }
            case "jetpack" -> {
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 2 - 1.5f, 1, 2, s * 2 + 1.5f, 9, 5, main);
                    float len = 2 + (float) Math.sin(time * 25 + s) * 1.2f;
                    m.box(s * 2 - 1, 9, 2.5f, s * 2 + 1, 9 + len, 4.5f, a);
                    m.box(s * 2 - 0.5f, 9 + len, 3, s * 2 + 0.5f, 10.5f + len, 4, 0xFFF36B);
                }
                m.submit(pose, out);
            }
            case "rings" -> {
                for (int ring = 0; ring < 2; ring++) {
                    float r = 7 + ring * 4;
                    for (int i = 0; i < 24; i++) {
                        double ang = i * Math.PI / 12 + time * (ring == 0 ? 1 : -0.7);
                        m.cube((float) Math.cos(ang) * r, 4 + (float) Math.sin(ang) * r, 4 + ring,
                                i % 4 == 0 ? 1.1f : 0.5f, ring == 0 ? main : a);
                    }
                }
                m.submit(pose, out);
            }
            default -> wings(pose, out, cos, main, time);
        }
    }

    private static float arch(float i) {
        return -(float) Math.sin(i / 8f * Math.PI * 0.8f) * 6;
    }

    static void wings(PoseStack pose, SubmitNodeCollector out, Cosmetics.Cosmetic cos, int main, float time) {
        String shape = cos.shape();
        int a = cos.accent();
        boolean fast = shape.equals("fairy") || shape.equals("butterfly");
        float flap = 28 + (float) Math.sin(time * (fast ? 7 : 2.4f)) * (fast ? 22 : 14);
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(s / 16f, 3 / 16f, 2.4f / 16f);
            pose.mulPose(Axis.YP.rotationDegrees(-s * flap));
            Mesh m = new Mesh();
            if (!Extras.wing(m, cos, s, main, time)) switch (shape) {
                case "angel" -> {
                    // oberer Fluegelknochen
                    for (int i = 0; i < 9; i++) {
                        float x = i * 2.1f, lift = arch(i);
                        m.box(s * x, lift - 1.2f, -0.2f, s * (x + 2.3f), lift + 0.6f, 1.1f, main);
                    }
                    // drei Lagen spitze Federn: lang hinten, kurz vorne
                    for (int layer = 0; layer < 3; layer++) {
                        int count = 12 - layer * 2;
                        for (int i = 0; i < count; i++) {
                            float pos = i * (18f / count), lift = arch(pos / 2.1f);
                            float len = (7 + pos * 0.65f) * (1 - layer * 0.28f)
                                    + (float) Math.sin(time * 2.4f - i * 0.4f) * 0.4f;
                            float z = 0.9f - layer * 0.5f, lean = 0.8f + pos * 0.14f;
                            int color = layer == 0 ? (i % 2 == 0 ? a : shade(a, 0.9f))
                                    : shade(main, i % 2 == 0 ? 1f : 0.93f);
                            float x = pos + 0.2f, w = 18f / count + 0.4f;
                            m.quad(color, s * x, lift, z, s * (x + w), lift, z, s * (x + w + lean * 0.8f),
                                    lift + len * 0.75f, z, s * (x + lean), lift + len, z);
                            // heller Federkiel
                            m.quad(0xFFFFFF, s * (x + w * 0.45f), lift, z - 0.1f, s * (x + w * 0.6f), lift, z - 0.1f,
                                    s * (x + lean + 0.2f), lift + len * 0.8f, z - 0.1f, s * (x + lean),
                                    lift + len * 0.8f, z - 0.1f);
                        }
                    }
                }
                case "demon", "dragon" -> {
                    float[][] tips = shape.equals("demon")
                            ? new float[][]{{18, -7}, {16, 4}, {11, 9}, {5, 10}}
                            : new float[][]{{22, -9}, {21, 3}, {15, 11}, {7, 13}};
                    for (int i = 0; i < tips.length; i++) {
                        float[] tip = tips[i];
                        float[] next = i + 1 < tips.length ? tips[i + 1] : new float[]{0, 8};
                        // Haut zwischen zwei Fingern
                        m.quad(shade(main, i % 2 == 0 ? 1f : 0.8f), 0, 0, 0.2f, s * tip[0], tip[1], 0.2f,
                                s * (tip[0] + next[0]) * 0.42f, (tip[1] + next[1]) * 0.42f, 0.2f,
                                s * next[0], next[1], 0.2f);
                        // Knochen
                        m.quad(a, 0, -0.6f, 0, s * tip[0], tip[1] - 0.3f, 0, s * tip[0], tip[1] + 0.4f, 0, 0, 0.6f, 0);
                        m.cube(s * tip[0], tip[1], 0, 0.6f, a);
                    }
                }
                case "butterfly", "fairy" -> {
                    float alphaScale = shape.equals("fairy") ? 0.85f : 1f;
                    m.quad(main, 0, 0, 0, s * 8 * alphaScale, -10, 0, s * 15 * alphaScale, -7, 0, s * 9, 3, 0);
                    m.quad(shade(main, 0.85f), 0, 1, 0, s * 9, 4, 0, s * 10, 10, 0, s * 3, 9, 0);
                    m.cube(s * 10, -6, 0, 1.4f, a);
                    m.cube(s * 7, 6, 0, 0.9f, a);
                    m.cube(s * 15 * alphaScale, -7, 0, 0.6f, a);
                    m.cube(s * 8 * alphaScale, -10, 0, 0.6f, a);
                }
                default -> { // Kristall: schwebende Splitter
                    for (int i = 0; i < 6; i++) {
                        float x = 4 + i * 2.7f, y = -i * 1.5f + (float) Math.sin(time * 2 + i) * 0.8f;
                        float len = 9 - i * 0.8f;
                        m.quad(i % 2 == 0 ? main : a, s * x, y - 3, 0, s * (x + 1.6f), y, 0,
                                s * (x + 0.4f), y + len, 0, s * (x - 0.8f), y, 0);
                    }
                }
            }
            m.submit(pose, out);
            pose.popPose();
        }
    }

    // Schultern: rechts und links neben dem Kopf
    static void shoulder(PoseStack pose, SubmitNodeCollector out, Cosmetics.Cosmetic cos, int main, float time) {
        Mesh m = new Mesh();
        if (Extras.shoulder(m, cos, main, time)) {
            m.submit(pose, out);
            return;
        }
        int a = cos.accent();
        float bob = (float) Math.sin(time * 2.2f) * 0.8f;
        switch (cos.shape()) {
            case "orb" -> {
                m.cube(-9, -4 + bob, 0, 1.7f, main);
                for (int i = 0; i < 4; i++) {
                    double ang = time * 3 + i * Math.PI / 2;
                    m.cube(-9 + (float) Math.cos(ang) * 3, -4 + bob, (float) Math.sin(ang) * 3, 0.4f, a);
                }
            }
            case "shard" -> {
                float x = 9, y = -4 + bob, w = 1.6f;
                m.quad(main, x, y - 4, 0, x + w, y, 0, x, y + 4, 0, x - w, y, 0);
                m.quad(shade(main, 0.75f), x, y - 4, 0, x, y, w, x, y + 4, 0, x, y, -w);
                m.cube(x, y, 0, 0.5f, a);
            }
            case "ghost" -> {
                float x = -9, y = -5 + bob;
                m.box(x - 2, y - 2.5f, -2, x + 2, y + 2, 2, main);
                for (int i = 0; i < 3; i++) m.cube(x - 1.4f + i * 1.4f, y + 2.6f + (i == 1 ? 0.6f : 0), 0, 0.6f, main);
                m.cube(x - 0.8f, y - 0.6f, -2.1f, 0.4f, a);
                m.cube(x + 0.8f, y - 0.6f, -2.1f, 0.4f, a);
            }
            case "pads" -> {
                for (int s = -1; s <= 1; s += 2) {
                    m.box(s * 4 - (s < 0 ? 4.8f : 0), -1.4f, -2.8f, s * 4 + (s > 0 ? 4.8f : 0), 1.6f, 2.8f, main);
                    m.cube(s * 7, -2.2f, 0, 0.8f, a);
                }
            }
            default -> {
                float x = 9, y = -4 + bob, r = 1.5f + (float) Math.sin(time * 4) * 0.3f;
                m.box(x - 0.5f, y - r * 2, -0.5f, x + 0.5f, y + r * 2, 0.5f, main);
                m.box(x - r * 2, y - 0.5f, -0.5f, x + r * 2, y + 0.5f, 0.5f, main);
                m.cube(x, y, 0, 1, a);
            }
        }
        m.submit(pose, out);
    }

    // Aura rund um den Koerper, y = 24 ist der Boden
    static void aura(PoseStack pose, SubmitNodeCollector out, Cosmetics.Cosmetic cos, int main, float time) {
        Mesh m = new Mesh();
        if (Extras.aura(m, cos, main, time)) {
            m.submit(pose, out);
            return;
        }
        int a = cos.accent();
        switch (cos.shape()) {
            case "orbit" -> {
                for (int i = 0; i < 18; i++) {
                    double ang = i * Math.PI / 9 + time * 1.5;
                    float y = 10 + (float) Math.sin(ang * 2 + time) * 8;
                    int col = cos.color() < 0 ? rainbow(i / 18f + time * 0.2f) : (i % 2 == 0 ? main : a);
                    m.cube((float) Math.cos(ang) * 12, y, (float) Math.sin(ang) * 12, i % 3 == 0 ? 0.8f : 0.45f, col);
                }
            }
            case "floor" -> {
                for (int i = 0; i < 32; i++) {
                    double ang = i * Math.PI / 16 + time * 0.8;
                    float high = 0.5f + (float) Math.abs(Math.sin(time * 4 + i)) * 2.5f;
                    float x = (float) Math.cos(ang) * 11, z = (float) Math.sin(ang) * 11;
                    m.box(x - 0.7f, 23.6f - high, z - 0.7f, x + 0.7f, 23.6f, z + 0.7f, i % 2 == 0 ? main : a);
                }
            }
            default -> { // Schneeflocken
                for (int i = 0; i < 24; i++) {
                    float fall = (time * 6 + i * 7.3f) % 34;
                    double ang = i * 2.4 + time * 0.3;
                    float r = 8 + i % 5 * 1.6f;
                    m.cube((float) Math.cos(ang) * r, -10 + fall, (float) Math.sin(ang) * r, 0.45f, i % 3 == 0 ? a : main);
                }
            }
        }
        m.submit(pose, out);
    }
}
