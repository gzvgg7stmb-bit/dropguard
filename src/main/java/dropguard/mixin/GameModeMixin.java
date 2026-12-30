package dropguard.mixin;

import dropguard.Config;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class GameModeMixin {
    // Blockiert das Wegwerfen aus dem Inventar
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void dropguard$input(int containerId, int slot, int button, ContainerInput input, Player player, CallbackInfo ci) {
        AbstractContainerMenu menu = player.containerMenu;
        boolean throwSlot = input == ContainerInput.THROW && slot >= 0 && slot < menu.slots.size()
                && Config.isLocked(menu.slots.get(slot).getItem());
        boolean clickOutside = slot == -999 && input == ContainerInput.PICKUP
                && Config.isLocked(menu.getCarried());
        if (throwSlot || clickOutside) ci.cancel();
    }
}
