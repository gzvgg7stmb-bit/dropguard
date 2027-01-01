package dropguard;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tauscht die angezogenen Cosmetics ueber den eigenen kleinen Server aus. */
public final class Share {
    private static final String SERVER = "https://spezii.till-borgards.workers.dev";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** Was die anderen tragen. Wird nur als Ganzes ersetzt. */
    private static volatile Map<UUID, Set<String>> others = Map.of();
    private static volatile boolean busy = false;
    public static volatile String status = "";
    private static long next = 0;
    private static Set<String> lastItems = Set.of();
    private static boolean wasSharing = false;

    private Share() {
    }

    public static Set<String> of(UUID uuid) {
        return others.getOrDefault(uuid, Set.of());
    }

    public static void tick(Minecraft client) {
        if (client.player == null) return;
        Config c = Config.INSTANCE;
        UUID me = client.player.getUUID();
        if (!c.share || !c.enabled) {
            others = Map.of();
            status = "";
            if (wasSharing) { // beim Ausschalten den eigenen Eintrag leeren
                wasSharing = false;
                send(me, Set.of());
            }
            return;
        }
        wasSharing = true;
        Set<String> items = new HashSet<>(c.equipped);
        long now = System.currentTimeMillis();
        boolean changed = !items.equals(lastItems);
        if (busy || now < next && !(changed && now > next - 25_000)) return;
        next = now + 30_000;
        lastItems = items;
        sync(me, items);
    }

    // Liste holen; steht dort nicht das Richtige ueber mich, neu senden
    private static void sync(UUID me, Set<String> items) {
        busy = true;
        HttpRequest get = HttpRequest.newBuilder(URI.create(SERVER + "/all")).timeout(Duration.ofSeconds(10)).build();
        HTTP.sendAsync(get, HttpResponse.BodyHandlers.ofString()).whenComplete((response, error) -> {
            busy = false;
            if (error != null || response.statusCode() != 200) {
                status = "Server nicht erreichbar";
                return;
            }
            try {
                Map<UUID, Set<String>> result = new HashMap<>();
                for (Map.Entry<String, JsonElement> entry : JsonParser.parseString(response.body())
                        .getAsJsonObject().entrySet()) {
                    Set<String> worn = new HashSet<>();
                    for (JsonElement item : entry.getValue().getAsJsonArray()) worn.add(item.getAsString());
                    result.put(UUID.fromString(entry.getKey()), worn);
                }
                Set<String> mine = result.remove(me);
                others = Map.copyOf(result);
                status = "Verbunden";
                if (!items.equals(mine)) send(me, items);
            } catch (RuntimeException e) {
                status = "Server nicht erreichbar";
            }
        });
    }

    private static void send(UUID me, Set<String> items) {
        JsonArray list = new JsonArray();
        items.stream().limit(5).forEach(list::add);
        String body = "{\"uuid\":\"" + me + "\",\"items\":" + new Gson().toJson(list) + "}";
        HttpRequest post = HttpRequest.newBuilder(URI.create(SERVER + "/set")).timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HTTP.sendAsync(post, HttpResponse.BodyHandlers.discarding()).exceptionally(e -> null);
    }
}
