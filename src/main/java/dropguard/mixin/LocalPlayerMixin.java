package dropguard.mixin;

import dropguard.Config;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
    // Blockiert die Drop-Taste (Q)
    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void dropguard$drop(boolean all, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (Config.isLocked(self.getMainHandItem())) cir.setReturnValue(false);
    }
}
