package klodovka.klaifmvp.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LocalPlayer.class)
public interface LocalPlayerPositionAccessor {

    @Accessor("yRotLast")
    float daamky$getLastSentYaw();

    @Accessor("xRotLast")
    float daamky$getLastSentPitch();

    @Accessor("positionReminder")
    void daamky$setPositionReminder(int var1);
}
