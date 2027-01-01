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
    public static final String[] POSITIONS = {"Oben", "Mitte", "Unten"};

    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("spezii-lyrics");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private record Song(String artist, String title, double position, boolean playing, long seen) {
        String key() {
            return artist + " - " + title;
        }
    }

    private static volatile Song song = null;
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
                String[] part = line.split("\t", 5);
                if (part.length < 5) {
                    song = null;
                    status = "Kein Song gefunden";
                    continue;
                }
                Song next = new Song(part[3], part[4], Double.parseDouble(part[1]), part[2].equals("1"),
                        System.nanoTime());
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
                    for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonArray()) {
                        JsonObject result = element.getAsJsonObject();
                        JsonElement synced = result.get("syncedLyrics");
                        if (synced != null && !synced.isJsonNull()) {
                            found = Lrc.parse(synced.getAsString());
                            break;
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
        int y = c.lyricsPosition == 0 ? 40 : c.lyricsPosition == 1 ? g.guiHeight() / 2 - 40 : g.guiHeight() - 75;
        LyricsRender.draw(g, font, line, g.guiWidth() / 2, y, g.guiWidth() * 2 / 3, scale, age, word);
    }

    // Position des Gegners auf den Bildschirm umrechnen (Ich-Perspektive)
    private static boolean besideTarget(GuiGraphicsExtractor g, Font font, String line, float age, int word,
                                        float scale, float partial) {
        Minecraft client = Minecraft.getInstance();
        LivingEntity enemy = target;
        if (enemy == null || client.player == null || System.currentTimeMillis() > targetUntil
                || !enemy.isAlive() || enemy.level() != client.level || !client.options.getCameraType().isFirstPerson()) {
            return false;
        }
        double ex = lerp(partial, enemy.xo, enemy.getX()), ey = lerp(partial, enemy.yo, enemy.getY());
        double ez = lerp(partial, enemy.zo, enemy.getZ());
        double dx = ex - lerp(partial, client.player.xo, client.player.getX());
        double dy = ey + enemy.getBbHeight() * 0.75 - lerp(partial, client.player.yo, client.player.getY())
                - client.player.getEyeHeight();
        double dz = ez - lerp(partial, client.player.zo, client.player.getZ());
        double yaw = Math.toRadians(client.player.getViewYRot(partial));
        double pitch = Math.toRadians(client.player.getViewXRot(partial));
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.5) return false;
        double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(client.options.fov().get()) / 2);
        double side = dx * rx + dz * rz + 0.7; // knapp rechts neben dem Gegner
        int x = (int) (g.guiWidth() / 2.0 + side / depth * focal);
        int y = (int) (g.guiHeight() / 2.0 - (dx * ux + dy * uy + dz * uz) / depth * focal);
        float small = Math.max(0.6f, scale * 0.55f);
        int half = (int) (60 * small);
        x = Math.max(half + 4, Math.min(g.guiWidth() - half - 4, x + half));
        y = Math.max(4, Math.min(g.guiHeight() - 50, y - 6));
        LyricsRender.draw(g, font, line, x, y, half * 2, small, age, word);
        return true;
    }

    private static double lerp(float p, double from, double to) {
        return from + (to - from) * p;
    }
}
