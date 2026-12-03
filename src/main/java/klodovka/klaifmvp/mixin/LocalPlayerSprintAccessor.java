package klodovka.klaifmvp.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LocalPlayer.class)
public interface LocalPlayerSprintAccessor {

    @Accessor("sprintTriggerTime")
    void daamky$setSprintTriggerTime(int var1);

    @Accessor("wasSprinting")
    void daamky$setWasSprinting(boolean var1);

    @Accessor("wasSprinting")
    boolean daamky$getWasSprinting();

    @Invoker("sendIsSprintingIfNeeded")
    void daamky$sendSprintState();
}
