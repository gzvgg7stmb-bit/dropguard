package dropguard;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;

/** Song von Windows holen, Lyrics suchen, animiert anzeigen. */
public final class Lyrics {
    public static final String[] ANIMATIONS = {"Einfliegen", "Pop", "Einblenden", "Welle"};
    public static final String[] POSITIONS = {"Schwebend", "Oben", "Mitte", "Unten"};

    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("spezii-lyrics");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private record Song(String artist, String title, double position, boolean playing, long seen, double duration) {
        String key() {
            return artist + " - " + title;
        }
    }

    private static volatile Song song = null;
    private static final SongClock clock = new SongClock();
    private static volatile Process process = null;
    private static volatile List<Lrc.Line> lines = List.of();
    private static volatile String linesFor = "";
    public static volatile String status = "";
    private static long retry = 0;

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(Lyrics::stop));
    }

    private Lyrics() {
    }

    public static void tick(Minecraft client) {
        Config c = Config.INSTANCE;
        if (!c.enabled || !c.lyrics) {
            stop();
            return;
        }
        if (process == null && System.currentTimeMillis() > retry) start();
    }

    private static synchronized void stop() {
        if (process != null) process.destroy();
        process = null;
        song = null;
        retry = 0;
    }

    private static synchronized void start() {
        retry = System.currentTimeMillis() + 15_000;
        if (!System.getProperty("os.name").toLowerCase().startsWith("windows")) {
            status = "Nur unter Windows";
            return;
        }
        try (InputStream script = Lyrics.class.getResourceAsStream("/spezii/nowplaying.ps1")) {
            Files.createDirectories(FOLDER);
            Path file = FOLDER.resolve("nowplaying.ps1");
            Files.copy(script, file, StandardCopyOption.REPLACE_EXISTING);
            Process started = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-File", file.toString(),
                    String.valueOf(ProcessHandle.current().pid()))
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            process = started;
            status = "Warte auf Musik...";
            Thread reader = new Thread(() -> read(started), "spezii-lyrics");
            reader.setDaemon(true);
            reader.start();
        } catch (Exception e) {
            status = "Start fehlgeschlagen";
        }
    }

    private static void read(Process running) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(running.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null && process == running) {
                String[] part = line.split("\t", 7);
                if (part.length < 7) {
                    song = null;
                    status = "Kein Song gefunden";
                    continue;
                }
                boolean playing = part[2].equals("1");
                double duration = Double.parseDouble(part[5]);
                long now = System.nanoTime();
                double position = clock.update(part[3] + " - " + part[4], Double.parseDouble(part[1]),
                        Double.parseDouble(part[6]), playing, duration, now);
                Song next = new Song(part[3], part[4], position, playing, now, duration);
                song = next;
                if (!next.key().equals(linesFor)) load(next);
            }
        } catch (Exception ignored) {
            // Prozess beendet
        }
        if (process == running) {
            process = null;
            song = null;
            status = "Keine Verbindung zu Windows";
        }
    }

    // Erst eigene .lrc-Datei, sonst die freie Datenbank LRCLIB
    private static void load(Song next) {
        String key = next.key();
        linesFor = key;
        lines = List.of();
        try {
            Path own = FOLDER.resolve(key.replaceAll("[\\\\/:*?\"<>|]", "_") + ".lrc");
            if (Files.exists(own)) {
                lines = Lrc.parse(Files.readString(own));
                status = key;
                return;
            }
        } catch (Exception ignored) {
            // kaputte Datei: online suchen
        }
        status = "Suche Lyrics...";
        String url = "https://lrclib.net/api/search?track_name=" + encode(next.title())
                + "&artist_name=" + encode(next.artist());
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                .header("User-Agent", "SpeziiEssentials (Minecraft Mod)").build();
        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).whenComplete((response, error) -> {
            if (!key.equals(linesFor)) return; // schon der naechste Song
            List<Lrc.Line> found = List.of();
            try {
                if (error == null && response.statusCode() == 200) {
                    // die Version nehmen, deren Laenge am besten zum Song passt (kein Remix)
                    double best = Double.MAX_VALUE;
                    for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonArray()) {
                        JsonObject result = element.getAsJsonObject();
                        JsonElement synced = result.get("syncedLyrics");
                        if (synced == null || synced.isJsonNull()) continue;
                        JsonElement length = result.get("duration");
                        double off = next.duration() <= 0 || length == null || length.isJsonNull() ? 1000
                                : Math.abs(length.getAsDouble() - next.duration());
                        if (off < best) {
                            best = off;
                            found = Lrc.parse(synced.getAsString());
                        }
                    }
                }
            } catch (RuntimeException ignored) {
                // unerwartete Antwort
            }
            lines = found;
            status = found.isEmpty() ? "Keine Lyrics: " + key : key;
        });
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    // Zuletzt getroffener Gegner: 4 Sekunden steht der Text neben ihm
    private static LivingEntity target = null;
    private static long targetUntil = 0;

    public static void hit(Entity entity) {
        if (entity instanceof LivingEntity living) {
            target = living;
            targetUntil = System.currentTimeMillis() + 4000;
        }
    }

    public static void draw(GuiGraphicsExtractor g, Font font, float partial) {
        Config c = Config.INSTANCE;
        Song now = song;
        List<Lrc.Line> text = lines;
        if (!c.enabled || !c.lyrics || now == null || text.isEmpty() || !now.key().equals(linesFor)) return;
        double time = now.position() + (now.playing() ? (System.nanoTime() - now.seen()) / 1.0e9 : 0)
                + c.lyricsOffset / 10.0;
        int index = Lrc.at(text, time);
        if (index < 0 || text.get(index).text().isEmpty()) return;
        String line = text.get(index).text();
        float age = (float) (time - text.get(index).time());
        float length = index + 1 < text.size() ? (float) (text.get(index + 1).time() - text.get(index).time()) : 5;
        int word = c.lyricsWords ? LyricsRender.wordAt(line, age, length) : -1;
        float scale = c.lyricsSize / 100f;
        if (c.lyricsEnemy && besideTarget(g, font, line, age, word, scale, partial)) return;
        int place = Math.floorMod(c.lyricsPlace, POSITIONS.length);
        if (place == 0 && floating(g, font, line, index, age, word, scale, partial)) return;
        int y = place <= 1 ? 40 : place == 2 ? g.guiHeight() / 2 - 40 : g.guiHeight() - 75;
        LyricsRender.draw(g, font, line, g.guiWidth() / 2, y, g.guiWidth() * 2 / 3, scale, age, word);
    }

    // Welt-Punkt auf den Bildschirm: {x, y, Abstand nach vorne, Pixel pro Block}
    private static double[] project(GuiGraphicsExtractor g, double x, double y, double z, float partial) {
        Minecraft client = Minecraft.getInstance();
        return view(g, x - lerp(partial, client.player.xo, client.player.getX()),
                y - lerp(partial, client.player.yo, client.player.getY()) - client.player.getEyeHeight(),
                z - lerp(partial, client.player.zo, client.player.getZ()), partial);
    }

    // dasselbe fuer einen Punkt relativ zu den Augen
    private static double[] view(GuiGraphicsExtractor g, double dx, double dy, double dz, float partial) {
        Minecraft client = Minecraft.getInstance();
        double yaw = Math.toRadians(client.player.getViewYRot(partial));
        double pitch = Math.toRadians(client.player.getViewXRot(partial));
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.5) return null;
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(client.options.fov().get()) / 2);
        double sx = g.guiWidth() / 2.0 + (dx * rx + dz * rz) / depth * focal;
        double sy = g.guiHeight() / 2.0 - (dx * ux + dy * uy + dz * uz) / depth * focal;
        return new double[]{sx, sy, depth, focal / depth};
    }

    private static boolean besideTarget(GuiGraphicsExtractor g, Font font, String line, float age, int word,
                                        float scale, float partial) {
        Minecraft client = Minecraft.getInstance();
        LivingEntity enemy = target;
        if (enemy == null || client.player == null || System.currentTimeMillis() > targetUntil
                || !enemy.isAlive() || enemy.level() != client.level || !client.options.getCameraType().isFirstPerson()) {
            return false;
        }
        double[] at = project(g, lerp(partial, enemy.xo, enemy.getX()),
                lerp(partial, enemy.yo, enemy.getY()) + enemy.getBbHeight() * 0.75,
                lerp(partial, enemy.zo, enemy.getZ()), partial);
        if (at == null) return false;
        float small = Math.max(0.6f, scale * 0.55f);
        int half = (int) (60 * small);
        // knapp rechts neben dem Gegner
        int x = Math.max(half + 4, Math.min(g.guiWidth() - half - 4, (int) (at[0] + 0.7 * at[3]) + half));
        int y = Math.max(4, Math.min(g.guiHeight() - 50, (int) at[1] - 6));
        LyricsRender.draw(g, font, line, x, y, half * 2, small, age, word);
        return true;
    }

    /** Eine Zeile, die in einer Blickrichtung schwebt. Sie laeuft mit dir mit und ruckelt so nicht. */
    private static final class Floater {
        String text;
        int index;
        double yaw, pitch;
        float tilt;
        long born;
        boolean following;
    }

    private static Floater current = null, previous = null;
    private static long lastFrame = 0;

    private static double turn(double degrees) {
        return ((degrees % 360) + 540) % 360 - 180;
    }

    private static boolean floating(GuiGraphicsExtractor g, Font font, String line, int index, float age, int word,
                                    float scale, float partial) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !client.options.getCameraType().isFirstPerson()) return false;
        long now = System.nanoTime();
        float passed = Math.min(0.1f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;

        // Wunschplatz: etwas ueber der Bildmitte, abwechselnd links und rechts
        double wantYaw = client.player.getViewYRot(partial) + (index % 2 == 0 ? -13 : 13);
        double wantPitch = Math.max(-75, Math.min(60, client.player.getViewXRot(partial) - 9 - (index % 3) * 3));

        if (current == null || current.index != index || !current.text.equals(line)) {
            previous = current;
            current = new Floater();
            current.text = line;
            current.index = index;
            current.yaw = wantYaw;
            current.pitch = wantPitch;
            current.tilt = (index % 2 == 0 ? -1 : 1) * (4 + (index * 7) % 6);
            current.born = System.currentTimeMillis();
        }
        // Erst wenn du dich weit wegdrehst, schwebt der Text weich nach
        double offYaw = turn(wantYaw - current.yaw), offPitch = wantPitch - current.pitch;
        if (Math.abs(offYaw) > 32 || Math.abs(offPitch) > 20) current.following = true;
        if (current.following) {
            double follow = 1 - Math.exp(-6 * passed);
            current.yaw += offYaw * follow;
            current.pitch += offPitch * follow;
            if (Math.abs(offYaw) < 5 && Math.abs(offPitch) < 4) current.following = false;
        }
        // Die alte Zeile schwebt nach oben weg
        float gone = (System.currentTimeMillis() - current.born) / 900f;
        if (previous != null && gone < 1) {
            LyricsRender.opacity = (1 - gone) * 0.7f;
            hang(g, font, previous, gone * 11, scale, 10, -1, partial);
            LyricsRender.opacity = 1;
        }
        hang(g, font, current, 0, scale, age, word, partial);
        return true;
    }

    // schraeg und leicht wippend
    private static void hang(GuiGraphicsExtractor g, Font font, Floater floater, float rise, float scale, float age,
                             int word, float partial) {
        double yaw = Math.toRadians(floater.yaw), pitch = Math.toRadians(floater.pitch - rise);
        double[] at = view(g, -Math.sin(yaw) * Math.cos(pitch) * 5, -Math.sin(pitch) * 5,
                Math.cos(yaw) * Math.cos(pitch) * 5, partial);
        if (at == null) return;
        double time = (System.nanoTime() / 1.0e9) % 1000;
        float angle = (float) Math.toRadians(floater.tilt + Math.sin(time * 1.1 + floater.index) * 1.8);
        g.pose().pushMatrix();
        g.pose().translate((float) at[0], (float) (at[1] + Math.sin(time * 1.6 + floater.index) * 3));
        g.pose().rotate(angle);
        LyricsRender.draw(g, font, floater.text, 0, 0, g.guiWidth() / 2, scale, age, word);
        g.pose().popMatrix();
    }

    private static double lerp(float p, double from, double to) {
        return from + (to - from) * p;
    }
}
