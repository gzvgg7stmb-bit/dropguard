package dropguard;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Auktion ueber den Chat. Das Item wird NIE automatisch uebergeben. */
public final class Auction {
    public static ItemStack item = ItemStack.EMPTY;
    public static String topName = "";
    public static double topBid = 0;
    public static String status = "";
    private static long end = 0;
    private static long endedAt = 0;
    /** Was jeder insgesamt bezahlt hat (laufende Auktion). */
    private static final Map<String, Double> paid = new LinkedHashMap<>();
    /** Geld, das du selbst zurueckzahlen musst. */
    public static final Map<String, Double> refunds = new LinkedHashMap<>();
    private static int lastWarning = 0;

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

    // Mehrere Zahlungen derselben Person werden addiert
    private static void bid(PayParser.Payment payment) {
        double total = paid.merge(payment.name(), payment.amount(), Double::sum);
        if (total > topBid) {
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

    private static void say(String text) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        String clean = text.replace("\u00a7", "");
        client.player.connection.sendChat(clean.length() > 250 ? clean.substring(0, 250) : clean);
    }

    private static String label() {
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
        lastWarning = length * 60;
        status = "L\u00e4uft";
        Minecraft client = Minecraft.getInstance();
        String me = client.player == null ? "NAME" : client.player.getName().getString();
        say("AUKTION: " + label() + " fuer " + length + " Min! Bieten mit: /pay " + me
                + " Betrag (wer nicht gewinnt, bekommt es zurueck)");
    }

    public static void cancel() {
        if (!running()) return;
        close(null);
        status = "Abgebrochen";
        say("Auktion abgebrochen.");
    }

    public static void tick(Minecraft client) {
        if (!running()) return;
        if (client.player == null) { // Server verlassen: Auktion verfaellt
            close(null);
            status = "Abgebrochen (Server verlassen)";
            return;
        }
        int left = secondsLeft();
        for (int mark : new int[]{60, 30, 10}) {
            if (left == mark && lastWarning > mark) {
                lastWarning = mark;
                say("Noch " + mark + " Sekunden! " + (topName.isEmpty() ? "Noch kein Gebot."
                        : "Hoechstes Gebot: " + money(topBid) + " von " + topName));
            }
        }
        if (left > 0) return;
        close(topName);
        if (topName.isEmpty()) {
            status = "Beendet ohne Gebot";
            say("Auktion vorbei: keine Gebote.");
            return;
        }
        boolean there = false;
        for (int i = 0; i < 36; i++) {
            if (ItemStack.isSameItemSameComponents(client.player.getInventory().getItem(i), item)) there = true;
        }
        status = there ? "Gewinner: " + topName + " - Item selbst \u00fcbergeben!"
                : "Achtung: Item nicht mehr im Inventar!";
        say("Auktion vorbei! " + label() + " geht an " + topName + " fuer " + money(topBid) + ".");
    }
}
