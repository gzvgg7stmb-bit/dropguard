package dropguard.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dropguard.Config;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class HandItemMixin {
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void dropguard$push(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                SubmitNodeCollector collector, int light, CallbackInfo ci) {
        pose.pushPose();
        if (Config.INSTANCE.enabled && context.firstPerson()) {
            float s = Config.INSTANCE.handSize / 100f;
            if (stack.is(Items.TOTEM_OF_UNDYING)) s *= Config.INSTANCE.totemHeld / 100f;
            pose.scale(s, s, s);
        }
    }

    @Inject(method = "renderItem", at = @At("RETURN"))
    private void dropguard$pop(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                               SubmitNodeCollector collector, int light, CallbackInfo ci) {
        pose.popPose();
    }
}
