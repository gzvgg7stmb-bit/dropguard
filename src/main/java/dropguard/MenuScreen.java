package dropguard;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

public class MenuScreen extends Screen {
    private enum Page { MAIN, MACE, DROP, TOTEM }

    private Page page = Page.MAIN;

    public MenuScreen() {
        super(Component.literal("Spezii Essentials"));
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        int x = width / 2 - 100;
        int y = height / 2 - 65;

        if (page == Page.MAIN) {
            tile(0, "Mace Animation", Page.MACE);
            tile(1, "Drop Guard", Page.DROP);
            tile(2, "Totem Gr\u00f6\u00dfe", Page.TOTEM);
            tile(3, "Kommt bald", null);
            tile(4, "Kommt bald", null);
            tile(5, "Kommt bald", null);
            return;
        }

        if (page == Page.MACE) {
            toggle(x, y, "Schockwelle", () -> c.shockwave, () -> c.shockwave = !c.shockwave);
            toggle(x, y + 24, "Blitzfunken", () -> c.sparks, () -> c.sparks = !c.sparks);
            toggle(x, y + 48, "Flammen", () -> c.flames, () -> c.flames = !c.flames);
            toggle(x, y + 72, "Explosion", () -> c.explosion, () -> c.explosion = !c.explosion);
        } else if (page == Page.TOTEM) {
            slider(x, y, "Totem in der Hand", c.totemHeld, v -> c.totemHeld = v);
            slider(x, y + 24, "Totem beim Poppen", c.totemPop, v -> c.totemPop = v);
        } else if (page == Page.DROP && minecraft.player != null) {
            for (int i = 0; i < 36; i++) {
                ItemStack stack = minecraft.player.getInventory().getItem(i);
                if (stack.isEmpty()) continue;
                Button button = Button.builder(Component.empty(), b -> Config.toggleLock(stack))
                        .bounds(slotX(i), slotY(i), 20, 20).build();
                button.setTooltip(Tooltip.create(stack.getHoverName()));
                addRenderableWidget(button);
            }
        }

        addRenderableWidget(Button.builder(Component.literal("Zur\u00fcck"), b -> onClose())
                .bounds(x, height / 2 + 75, 200, 20).build());
    }

    // Inventar: oben die 3 Reihen, unten die Hotbar
    private int slotX(int i) {
        return width / 2 - 98 + (i % 9) * 22;
    }

    private int slotY(int i) {
        int row = i < 9 ? 3 : i / 9 - 1;
        return height / 2 - 55 + row * 22 + (i < 9 ? 6 : 0);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        String heading = switch (page) {
            case MAIN -> "Spezii Essentials";
            case MACE -> "Mace Animation";
            case DROP -> "Drop Guard - Item anklicken zum Sperren";
            case TOTEM -> "Totem Gr\u00f6\u00dfe";
        };
        g.centeredText(font, Component.literal(heading), width / 2, height / 2 - 90, 0xFFFF5555);

        if (page == Page.DROP && minecraft.player != null) {
            for (int i = 0; i < 36; i++) {
                ItemStack stack = minecraft.player.getInventory().getItem(i);
                if (stack.isEmpty()) continue;
                g.item(stack, slotX(i) + 2, slotY(i) + 2);
                if (Config.isLocked(stack)) LockIcon.draw(g, slotX(i), slotY(i));
            }
        }
    }

    // Escape oder "Zurueck": erst zum Hauptmenue, dann schliessen
    @Override
    public void onClose() {
        if (page == Page.MAIN) {
            super.onClose();
        } else {
            page = Page.MAIN;
            rebuildWidgets();
        }
    }

    private void tile(int index, String name, Page target) {
        int x = width / 2 - 124 + (index % 2) * 128;
        int y = height / 2 - 65 + (index / 2) * 44;
        Button button = Button.builder(Component.literal(name), b -> {
            page = target;
            rebuildWidgets();
        }).bounds(x, y, 120, 40).build();
        button.active = target != null;
        addRenderableWidget(button);
    }

    private void toggle(int x, int y, String name, BooleanSupplier get, Runnable flip) {
        addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), b -> {
            flip.run();
            b.setMessage(label(name, get.getAsBoolean()));
        }).bounds(x, y, 200, 20).build());
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "AN" : "AUS"));
    }

    // Bereich 10% bis 200%
    private void slider(int x, int y, String name, int start, IntConsumer set) {
        addRenderableWidget(new AbstractSliderButton(x, y, 200, 20,
                Component.literal(name + ": " + start + "%"), (start - 10) / 190.0) {
            private int percent() {
                return 10 + (int) Math.round(value * 190);
            }

            @Override
            protected void updateMessage() {
                setMessage(Component.literal(name + ": " + percent() + "%"));
            }

            @Override
            protected void applyValue() {
                set.accept(percent());
            }
        });
    }

    @Override
    public void removed() {
        Config.save();
    }
}
