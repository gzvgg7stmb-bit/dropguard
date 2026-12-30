package dropguard.mixin;

import dropguard.Config;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectMixin {
    private static final String METHOD = "renderItemActivationAnimation";
    private static final String SCALE = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V";

    @ModifyArg(method = METHOD, at = @At(value = "INVOKE", target = SCALE), index = 0, require = 0)
    private static float dropguard$x(float v) {
        return v * Config.INSTANCE.totemPop / 100f;
    }

    @ModifyArg(method = METHOD, at = @At(value = "INVOKE", target = SCALE), index = 1, require = 0)
    private static float dropguard$y(float v) {
        return v * Config.INSTANCE.totemPop / 100f;
    }

    @ModifyArg(method = METHOD, at = @At(value = "INVOKE", target = SCALE), index = 2, require = 0)
    private static float dropguard$z(float v) {
        return v * Config.INSTANCE.totemPop / 100f;
    }
}
