package dropguard.mixin;

import dropguard.Config;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectMixin {
    private static float factor() {
        return Config.INSTANCE.enabled && Config.INSTANCE.totemEnabled ? Config.INSTANCE.totemPop / 100f : 1f;
    }

    private static final String METHOD = "renderItemActivationAnimation";
    private static final String SCALE = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V";

    @ModifyArg(method = METHOD, at = @At(value = "INVOKE", target = SCALE), index = 0)
    private float dropguard$x(float v) {
        return v * factor();
    }

    @ModifyArg(method = METHOD, at = @At(value = "INVOKE", target = SCALE), index = 1)
    private float dropguard$y(float v) {
        return v * factor();
    }

    @ModifyArg(method = METHOD, at = @At(value = "INVOKE", target = SCALE), index = 2)
    private float dropguard$z(float v) {
        return v * factor();
    }
}
