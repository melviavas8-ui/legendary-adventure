package klodovka.klaifmvp.mixin;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FirstPersonHandsAndItems.class)
public interface FirstPersonHandHeightAccessor {

    @Accessor("mainHandHeight")
    float daamky$getMainHandHeight();
}
