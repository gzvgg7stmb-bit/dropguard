package dropguard.mixin;

import dropguard.Config;
import dropguard.MaceEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class TotemPopMixin {
    // Ereignis 35 = ein Totem ist gepoppt (bei dir oder bei anderen)
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void spezii$pop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        Config c = Config.INSTANCE;
        if (packet.getEventId() != 35 || client.level == null || !c.enabled || !c.pop.on) return;
        Entity entity = packet.getEntity(client.level);
        if (entity != null) MaceEffects.play(client.level, entity.getX(), entity.getY(), entity.getZ(), c.pop);
    }
}
