package dropguard.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dropguard.Config;
import dropguard.Scaled;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityMixin {
    private static final String EXTRACT = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;"
            + "Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V";
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(method = EXTRACT, at = @At("TAIL"))
    private void spezii$extract(ItemEntity entity, ItemEntityRenderState state, float delta, CallbackInfo ci) {
        ((Scaled) state).spezii$setScale(Config.dropFactor(entity.getItem()));
    }

    @Inject(method = SUBMIT, at = @At("HEAD"))
    private void spezii$push(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                             CameraRenderState camera, CallbackInfo ci) {
        float s = ((Scaled) state).spezii$scale();
        pose.pushPose();
        pose.scale(s, s, s);
    }

    @Inject(method = SUBMIT, at = @At("RETURN"))
    private void spezii$pop(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                            CameraRenderState camera, CallbackInfo ci) {
        pose.popPose();
    }
}
