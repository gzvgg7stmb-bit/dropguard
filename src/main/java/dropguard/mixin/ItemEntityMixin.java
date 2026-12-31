package dropguard.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dropguard.Config;
import dropguard.Scaled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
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

    @Unique
    private final RandomSource spezii$random = RandomSource.create();

    @Inject(method = SUBMIT, at = @At("HEAD"), cancellable = true)
    private void spezii$push(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                             CameraRenderState camera, CallbackInfo ci) {
        float s = ((Scaled) state).spezii$scale();
        pose.pushPose();
        pose.scale(s, s, s);
        int mode = Config.INSTANCE.enabled ? Config.INSTANCE.lootMode : 0;
        if (mode < 1 || mode > 5 || state.item.isEmpty()) return; // normales Spiel

        AABB box = state.item.getModelBoundingBox();
        float lift = (float) -box.minY + 0.0625f;
        float bob = (float) Math.sin(state.ageInTicks / 10f + state.bobOffset) * 0.1f + 0.1f;
        float spin = state.ageInTicks / 20f + state.bobOffset;
        pose.pushPose();
        if (mode == 5) { // flach liegend
            float depth = (float) box.getZsize();
            pose.translate(0, 0.03f + depth / 2 + (state.count - 1) * depth * 0.75f, 0);
            pose.mulPose(Axis.YP.rotation(state.bobOffset));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.translate(0, (float) -(box.minY + box.maxY) / 2, 0);
        } else {
            pose.translate(0, bob + lift, 0);
            Minecraft client = Minecraft.getInstance();
            if ((mode == 2 || mode == 3) && client.player != null) {
                double dx = client.player.getX() - state.x, dz = client.player.getZ() - state.z;
                pose.mulPose(Axis.YP.rotation((float) Math.atan2(dx, dz)));
            } else {
                pose.mulPose(Axis.YP.rotation(spin));
            }
            if (mode == 1 || mode == 2) pose.scale(1, 1, 0.08f);
            if (mode == 4) pose.scale(1, 1, 2.5f);
        }
        ItemEntityRenderer.submitMultipleFromCount(pose, collector, state.lightCoords, state, spezii$random, box);
        pose.popPose();
        pose.popPose(); // beim Abbrechen laeuft der RETURN-Teil nicht
        ci.cancel();
    }

    @Inject(method = SUBMIT, at = @At("RETURN"))
    private void spezii$pop(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                            CameraRenderState camera, CallbackInfo ci) {
        pose.popPose();
    }
}
