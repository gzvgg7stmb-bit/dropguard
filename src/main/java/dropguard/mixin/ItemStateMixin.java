package dropguard.mixin;

import dropguard.Scaled;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public class ItemStateMixin implements Scaled {
    @Unique
    private float spezii$value = 1f;

    @Override
    public float spezii$scale() {
        return spezii$value;
    }

    @Override
    public void spezii$setScale(float scale) {
        spezii$value = scale;
    }
}
