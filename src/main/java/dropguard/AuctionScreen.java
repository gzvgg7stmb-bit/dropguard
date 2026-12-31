package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class AuctionScreen extends Screen {
    private int selected = -1;
    private int minutes = 2;
    private boolean showRefunds;

    public AuctionScreen() {
        super(Component.literal("Spezii Auktion"));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String plain(double value) {
        return value == Math.floor(value) ? String.valueOf((long) value)
                : String.format(java.util.Locale.US, "%.2f", value);
    }

    private int slotX(int i) {
        return width / 2 - 98 + (i % 9) * 22;
    }

    private int slotY(int i) {
        return height / 2 - 72 + (i / 9) * 22;
    }

    private void button(GuiGraphicsExtractor g, Theme t, int mx, int my, int x, int y, int w, String label,
                        boolean active) {
        boolean hover = inside(mx, my, x, y, w, 17);
        MenuScreen.box(g, x, y, w, 17, hover ? t.hover() : t.tile(), active || hover ? t.accent() : 0x50FFFFFF);
        g.centeredText(font, Component.literal(label), x + w / 2, y + 5, t.text());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Theme t = Theme.current();
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 162, cy - 112, cx + 162, cy + 104, t.bottom());
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, Component.literal("Streamer Auktion"), cx, cy - 104, t.accent());

        if (showRefunds) {
            g.centeredText(font, Component.literal("Selbst zur\u00fcckzahlen (anklicken = erledigt)"), cx, cy - 88, t.sub());
            int row = 0;
            for (var entry : Auction.refunds.entrySet()) {
                if (row >= 7) break;
                button(g, t, mouseX, mouseY, cx - 100, cy - 72 + row++ * 20, 200,
                        "/pay " + entry.getKey() + " " + plain(entry.getValue()), false);
            }
        } else if (Auction.running()) {
            int left = Auction.secondsLeft();
            g.item(Auction.item, cx - 8, cy - 74);
            g.centeredText(font, Component.literal(Auction.item.getCount() + "x "
                    + Auction.item.getHoverName().getString()), cx, cy - 52, t.text());
            g.centeredText(font, Component.literal(String.format("Zeit: %d:%02d", left / 60, left % 60)),
                    cx, cy - 34, left <= 10 ? 0xFFFF5555 : 0xFF5CFF6A);
            g.centeredText(font, Component.literal(Auction.topName.isEmpty() ? "Noch kein Gebot"
                            : "H\u00f6chstes Gebot: " + Auction.money(Auction.topBid) + " von " + Auction.topName),
                    cx, cy - 16, 0xFFFFC52E);
            button(g, t, mouseX, mouseY, cx - 60, cy + 40, 120, "Auktion abbrechen", false);
        } else {
            g.centeredText(font, Component.literal("Item anklicken, Zeit w\u00e4hlen, starten"), cx, cy - 88, t.sub());
            for (int i = 0; i < 36; i++) {
                int x = slotX(i), y = slotY(i);
                g.fill(x, y, x + 20, y + 20, i == selected ? 0xFF5CFF6A : 0x60000000);
                ItemStack stack = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getInventory().getItem(i);
                if (!stack.isEmpty()) g.item(stack, x + 2, y + 2);
            }
            for (int m = 1; m <= 5; m++) {
                button(g, t, mouseX, mouseY, cx - 108 + (m - 1) * 44, cy + 22, 40, m + " Min", m == minutes);
            }
            button(g, t, mouseX, mouseY, cx - 60, cy + 44, 120, "Auktion starten", selected >= 0);
            g.centeredText(font, Component.literal(Auction.status), cx, cy + 66, 0xFFFFC52E);
        }
        if (!Auction.refunds.isEmpty() || showRefunds) {
            button(g, t, mouseX, mouseY, cx - 90, cy + 80, 90,
                    showRefunds ? "Auktion" : "Zur\u00fcck an " + Auction.refunds.size(), true);
        }
        button(g, t, mouseX, mouseY, cx - 154, cy + 80, 60, "Zur\u00fcck", false);
        button(g, t, mouseX, mouseY, cx + 4, cy + 80, 150,
                "Nach /pay \u00f6ffnen: " + (Config.INSTANCE.auctionAutoOpen ? "AN" : "AUS"),
                Config.INSTANCE.auctionAutoOpen);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mx = event.x(), my = event.y();
        int cx = width / 2, cy = height / 2;
        if (inside(mx, my, cx - 154, cy + 80, 60, 17)) {
            onClose();
            return true;
        }
        if (inside(mx, my, cx + 4, cy + 80, 150, 17)) {
            Config.INSTANCE.auctionAutoOpen = !Config.INSTANCE.auctionAutoOpen;
            return true;
        }
        if ((!Auction.refunds.isEmpty() || showRefunds) && inside(mx, my, cx - 90, cy + 80, 90, 17)) {
            showRefunds = !showRefunds;
            return true;
        }
        if (showRefunds) {
            int row = 0;
            for (String name : new java.util.ArrayList<>(Auction.refunds.keySet())) {
                if (row >= 7) break;
                if (inside(mx, my, cx - 100, cy - 72 + row++ * 20, 200, 17)) Auction.refunds.remove(name);
            }
            return true;
        }
        if (Auction.running()) {
            if (inside(mx, my, cx - 60, cy + 40, 120, 17)) Auction.cancel();
            return true;
        }
        for (int i = 0; i < 36; i++) {
            if (inside(mx, my, slotX(i), slotY(i), 20, 20)) {
                selected = i;
                return true;
            }
        }
        for (int m = 1; m <= 5; m++) {
            if (inside(mx, my, cx - 108 + (m - 1) * 44, cy + 22, 40, 17)) {
                minutes = m;
                return true;
            }
        }
        if (selected >= 0 && minecraft.player != null && inside(mx, my, cx - 60, cy + 44, 120, 17)) {
            Auction.start(minecraft.player.getInventory().getItem(selected), minutes);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.gui.setScreen(new MenuScreen());
    }

    @Override
    public void removed() {
        Config.save();
    }
}
