package dropguard;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

public class MenuScreen extends Screen {
    public MenuScreen() {
        super(Component.literal("Drop Guard"));
    }

    @Override
    protected void init() {
        Config c = Config.INSTANCE;
        int x = width / 2 - 100;
        int y = height / 2 - 75;
        toggle(x, y, "Schockwelle", () -> c.shockwave, () -> c.shockwave = !c.shockwave);
        toggle(x, y + 24, "Blitzfunken", () -> c.sparks, () -> c.sparks = !c.sparks);
        toggle(x, y + 48, "Flammen", () -> c.flames, () -> c.flames = !c.flames);
        toggle(x, y + 72, "Explosion", () -> c.explosion, () -> c.explosion = !c.explosion);
        slider(x, y + 100, "Totem in der Hand", c.totemHeld, v -> c.totemHeld = v);
        slider(x, y + 124, "Totem beim Poppen", c.totemPop, v -> c.totemPop = v);
        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
                .bounds(x, y + 154, 200, 20).build());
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
