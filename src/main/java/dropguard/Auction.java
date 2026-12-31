package dropguard;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Auktion mit eigenem Fenster, ohne Chat-Nachrichten. Das Item wird NIE automatisch uebergeben. */
public final class Auction {
    public static ItemStack item = ItemStack.EMPTY;
    public static String topName = "";
    public static double topBid = 0;
    public static String status = "";
    public static double startBid = 0;
    private static long end = 0;
    private static long endedAt = 0;
    /** Was jeder insgesamt bezahlt hat (laufende Auktion). */
    private static final Map<String, Double> paid = new LinkedHashMap<>();
    /** Geld, das du selbst zurueckzahlen musst. */
    public static final Map<String, Double> refunds = new LinkedHashMap<>();

    private Auction() {
    }

    public static void register() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !Config.INSTANCE.enabled) return;
            PayParser.Payment payment = PayParser.read(message.getString());
            if (payment == null) return;
            if (running() && secondsLeft() > 0) {
                bid(payment);
            } else if (running() || System.currentTimeMillis() - endedAt < 60_000) {
                refunds.merge(payment.name(), payment.amount(), Double::sum); // zu spaet bezahlt
            } else if (Config.INSTANCE.auctionAutoOpen) {
                Minecraft client = Minecraft.getInstance();
                client.execute(() -> client.gui.setScreen(new AuctionScreen()));
            }
        });
    }

    public static boolean running() {
        return end != 0;
    }

    public static int secondsLeft() {
        return running() ? (int) Math.max(0, (end - System.currentTimeMillis() + 999) / 1000) : 0;
    }

    static String money(double value) {
        return String.format(java.util.Locale.GERMANY, "%,.0f", value);
    }

    private static void remember(String line) {
        java.util.List<String> history = Config.INSTANCE.auctionHistory;
        history.add(0, line);
        while (history.size() > 7) history.remove(history.size() - 1);
        Config.save();
    }

    // Gebote der laufenden Auktion, hoechstes zuerst
    public static java.util.List<Map.Entry<String, Double>> bids() {
        return paid.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed()).toList();
    }

    // Fenster am Bildschirmrand, bleibt beim Spielen offen
    public static void drawWindow(GuiGraphicsExtractor g, Font font) {
        if (!running()) return;
        Theme t = Theme.current();
        var list = bids();
        int rows = Math.min(5, list.size());
        int w = 150, h = 56 + Math.max(1, rows) * 10, x = g.guiWidth() - w - 6, y = 6;
        MenuScreen.box(g, x, y, w, h, 0xC0101018, t.accent());
        int left = secondsLeft();
        g.centeredText(font, Lang.lit("Auktion"), x + w / 2, y + 5, t.accent());
        g.item(item, x + 6, y + 14);
        g.centeredText(font, net.minecraft.network.chat.Component.literal(label()), x + w / 2 + 8, y + 18, 0xFFFFFFFF);
        g.centeredText(font, Lang.lit(String.format("Zeit: %d:%02d", left / 60, left % 60)), x + w / 2, y + 34,
                left <= 10 ? 0xFFFF5555 : 0xFF5CFF6A);
        if (list.isEmpty()) {
            g.centeredText(font, Lang.lit("Startgebot: " + money(startBid)), x + w / 2, y + 46, 0xFFFFC52E);
        }
        for (int i = 0; i < rows; i++) {
            var bid = list.get(i);
            g.centeredText(font, net.minecraft.network.chat.Component.literal((i + 1) + ". " + bid.getKey() + "  "
                    + money(bid.getValue())), x + w / 2, y + 46 + i * 10,
                    bid.getKey().equals(topName) ? 0xFFFFC52E : 0xFFB0B0B8);
        }
    }

    // Mehrere Zahlungen derselben Person werden addiert
    private static void bid(PayParser.Payment payment) {
        double total = paid.merge(payment.name(), payment.amount(), Double::sum);
        if (total >= startBid && total > topBid) { // unter dem Startgebot zaehlt nicht
            topBid = total;
            topName = payment.name();
        }
    }

    // Alle ausser dem Gewinner bekommen ihr Geld zurueck
    private static void close(String winner) {
        paid.forEach((name, sum) -> {
            if (!name.equals(winner)) refunds.merge(name, sum, Double::sum);
        });
        paid.clear();
        end = 0;
        endedAt = System.currentTimeMillis();
    }

    public static String label() {
        return item.getCount() + "x " + item.getHoverName().getString();
    }

    public static void start(ItemStack stack, int minutes) {
        if (running() || stack.isEmpty()) return; // nur eine Auktion gleichzeitig
        item = stack.copy();
        topName = "";
        topBid = 0;
        paid.clear();
        int length = Math.max(1, Math.min(5, minutes));
        end = System.currentTimeMillis() + length * 60_000L;
        status = "L\u00e4uft";
    }

    public static void cancel() {
        if (!running()) return;
        close(null);
        status = "Abgebrochen";
    }

    public static void tick(Minecraft client) {
        if (!running()) return;
        if (client.player == null) { // Server verlassen: Auktion verfaellt
            close(null);
            status = "Abgebrochen (Server verlassen)";
            return;
        }
        int left = secondsLeft();
        if (left > 0) return;
        close(topName);
        if (topName.isEmpty()) {
            status = "Beendet ohne Gebot";
            return;
        }
        boolean there = false;
        for (int i = 0; i < 36; i++) {
            if (ItemStack.isSameItemSameComponents(client.player.getInventory().getItem(i), item)) there = true;
        }
        status = there ? "Gewinner: " + topName + " - Item selbst \u00fcbergeben!"
                : "Achtung: Item nicht mehr im Inventar!";
        remember(label() + ": " + topName + " - " + money(topBid));
    }
}
