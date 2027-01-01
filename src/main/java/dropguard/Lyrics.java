package dropguard;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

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
    public static final int[] COLORS = {0xFFFFFF, 0x1ED760, 0x25D1DA, 0xFFD24A, 0xFF6FB5, 0xB77BFF, -1};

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

    public static void draw(GuiGraphicsExtractor g, Font font) {
        Config c = Config.INSTANCE;
        Song now = song;
        List<Lrc.Line> text = lines;
        if (!c.enabled || !c.lyrics || now == null || text.isEmpty() || !now.key().equals(linesFor)) return;
        double time = now.position() + (now.playing() ? (System.nanoTime() - now.seen()) / 1.0e9 : 0)
                + c.lyricsOffset / 10.0;
        int index = Lrc.at(text, time);
        if (index < 0 || text.get(index).text().isEmpty()) return;
        int y = c.lyricsPosition == 0 ? 40 : c.lyricsPosition == 1 ? g.guiHeight() / 2 - 40 : g.guiHeight() - 70;
        show(g, font, text.get(index).text(), g.guiWidth() / 2, y, g.guiWidth() - 20,
                (float) (time - text.get(index).time()));
    }

    // Eine Zeile mit Animation; age = Sekunden seit die Zeile dran ist
    static void show(GuiGraphicsExtractor g, Font font, String text, int x, int y, int maxWidth, float age) {
        Config c = Config.INSTANCE;
        float scale = Math.min(c.lyricsSize / 100f, maxWidth / (float) Math.max(1, font.width(text)));
        float in = Math.max(0, Math.min(1, age * c.lyricsSpeed / 100f / 0.35f));
        float ease = 1 - (1 - in) * (1 - in) * (1 - in);
        int rgb = COLORS[Math.floorMod(c.lyricsColor, COLORS.length)];
        if (rgb < 0) rgb = CosmeticLayer.rainbow((System.currentTimeMillis() % 4000) / 4000f);
        int animation = Math.floorMod(c.lyricsAnimation, ANIMATIONS.length);
        int alpha = animation == 3 ? 255 : Math.max(8, (int) (255 * ease));
        int color = (alpha << 24) | rgb;

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (animation == 0) g.pose().translate((1 - ease) * -120, 0);
        float pop = animation == 1 ? 0.4f + 0.6f * ease + (float) Math.sin(in * Math.PI) * 0.25f : 1;
        g.pose().scale(scale * pop, scale * pop);
        if (animation == 3) {
            int left = -font.width(text) / 2, i = 0;
            for (int point : text.codePoints().toArray()) {
                String letter = new String(Character.toChars(point));
                int width = font.width(letter);
                int wave = Math.round((float) Math.sin(age * 6 * c.lyricsSpeed / 100f - i++ * 0.5f) * 2);
                g.centeredText(font, Component.literal(letter), left + (width + 1) / 2, wave, color);
                left += width;
            }
        } else {
            g.centeredText(font, Component.literal(text), 0, 0, color);
        }
        g.pose().popMatrix();
    }
}
