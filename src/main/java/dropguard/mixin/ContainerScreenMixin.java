package dropguard.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dropguard.Config;
import dropguard.LockIcon;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class ContainerScreenMixin {
    @Shadow protected Slot hoveredSlot;

    // Taste L ueber einem Item: sperren / entsperren
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void dropguard$key(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (event.key() == InputConstants.KEY_L && hoveredSlot != null && hoveredSlot.hasItem()) {
            Config.toggleLock(hoveredSlot.getItem());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void dropguard$slot(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        if (Config.isLocked(slot.getItem())) LockIcon.draw(g, slot.x, slot.y);
    }
}
