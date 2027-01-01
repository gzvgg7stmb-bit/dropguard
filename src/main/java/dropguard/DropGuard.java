package dropguard;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;

public class DropGuard implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.dropguard.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("dropguard", "main"))));

        Auction.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Auction.tick(client);
            Share.tick(client);
            Lyrics.tick(client);
            while (menu.consumeClick()) client.gui.setScreen(new MenuScreen());
            if (client.level != null && !client.isPaused()) MaceEffects.tick(client.level);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && Config.INSTANCE.enabled) {
                if (player.getMainHandItem().is(Items.MACE) && Config.INSTANCE.mace.on) {
                    MaceEffects.play(level, entity.getX(), entity.getY(), entity.getZ(), Config.INSTANCE.mace);
                }
                MaceEffects.watch(entity);
                Lyrics.hit(entity);
            }
            return InteractionResult.PASS;
        });

        // Auktionsfenster
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("dropguard", "auction"), (g, delta) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.gui.hud.isHidden()) return;
            Auction.drawWindow(g, client.font);
        });

        // Song-Lyrics
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("dropguard", "lyrics"), (g, delta) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.gui.hud.isHidden()) return;
            Lyrics.draw(g, client.font, delta.getGameTimeDeltaPartialTick(false));
        });

        // Schloss in der Hotbar
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("dropguard", "locks"), (g, delta) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || client.gui.hud.isHidden() || client.player.isSpectator()) return;
            for (int i = 0; i < 9; i++) {
                if (Config.isLocked(client.player.getInventory().getItem(i))) {
                    LockIcon.draw(g, g.guiWidth() / 2 - 88 + i * 20, g.guiHeight() - 19);
                }
            }
        });
    }
}
