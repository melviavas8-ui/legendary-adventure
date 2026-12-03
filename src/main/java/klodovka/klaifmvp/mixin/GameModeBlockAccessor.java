package klodovka.klaifmvp.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiPlayerGameMode.class)
public interface GameModeBlockAccessor {

    @Invoker("ensureHasSentCarriedItem")
    void daamky$syncCarriedItem();

    @Invoker("startPrediction")
    void daamky$startPrediction(ClientLevel level, PredictiveAction predictiveAction);

    @Accessor("destroyDelay")
    void setDestroyDelay(int var1);

    @Accessor("destroyProgress")
    float daamky$getDestroyProgress();

    @Accessor("destroyProgress")
    void setDestroyProgress(float var1);

    @Accessor("destroyBlockPos")
    BlockPos getDestroyBlockPos();

    @Accessor("destroyBlockPos")
    void setDestroyBlockPos(BlockPos pos);

    @Accessor("isDestroying")
    boolean daamky$isDestroying();
}
