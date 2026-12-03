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

    @Accessor("deklaifmvpDelay")
    void setDeklaifmvpDelay(int var1);

    @Accessor("deklaifmvpProgress")
    float daamky$getDeklaifmvpProgress();

    @Accessor("deklaifmvpProgress")
    void setDeklaifmvpProgress(float var1);

    @Accessor("deklaifmvpBlockPos")
    BlockPos getDeklaifmvpBlockPos();

    @Accessor("deklaifmvpBlockPos")
    void setDeklaifmvpBlockPos(BlockPos pos);

    @Accessor("isDeklaifmvping")
    boolean daamky$isDeklaifmvping();
}
