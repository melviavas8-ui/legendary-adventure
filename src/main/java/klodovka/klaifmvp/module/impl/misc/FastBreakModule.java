package klodovka.klaifmvp.module.impl.misc;

import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.Module;
import klodovka.klaifmvp.module.ModuleCategory;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;

public final class FastBreakModule extends Module {

    public final NumberSetting breakSpeed = this.register(new NumberSetting("Speed", 0.8, 0.1, 10.0, 0.1, ""));

    public static void applyTestProgress(MultiPlayerGameMode multiPlayerGameMode, BlockPos pos, boolean var2) {
        Minecraft client = Minecraft.getInstance();
        if (multiPlayerGameMode != null && client.player != null && !client.player.isCreative() && client.level != null && pos != null) {
            GameModeBlockAccessor gameModeBlockAccessor = (GameModeBlockAccessor) multiPlayerGameMode;
            if (pos.equals(gameModeBlockAccessor.getDestroyBlockPos())) {
                float destroyProgress = client.level.getBlockState(pos).getDestroyProgress(client.player, client.level, pos);
                if (!(destroyProgress <= 0.0F)) {
                    gameModeBlockAccessor.setDestroyDelay(0);
                    float var6 = var2 ? 1.0F : Math.max(0.0F, Math.min(0.95F, 0.999F - destroyProgress));
                    float var7 = gameModeBlockAccessor.daamky$getDestroyProgress();
                    if (var2) {
                        gameModeBlockAccessor.setDestroyProgress(1.0F);
                    } else if (var7 < var6) {
                        gameModeBlockAccessor.setDestroyProgress(var6);
                    }
                }
            }
        }
    }

    public FastBreakModule() {
        super("FastBreak", "Ускоряет ломание после заданного порога", ModuleCategory.MISC, -1);
    }

    public static void applyTestProgress(MultiPlayerGameMode multiPlayerGameMode, BlockPos pos) {
        applyTestProgress(multiPlayerGameMode, pos, true);
    }

    public static void beforeDestroyBlock(MultiPlayerGameMode multiPlayerGameMode) {
        Minecraft client = Minecraft.getInstance();
        FastBreakModule enabled = ModuleManager.INSTANCE.getEnabled(FastBreakModule.class);
        if (enabled != null && client.player != null && !client.player.isCreative() && client.level != null) {
            GameModeBlockAccessor gameModeBlockAccessor = (GameModeBlockAccessor) multiPlayerGameMode;
            gameModeBlockAccessor.setDestroyDelay(0);
            float var4 = enabled.breakSpeed.getValue().floatValue();
            float var5 = gameModeBlockAccessor.daamky$getDestroyProgress();
            if (var4 <= 1.0F) {
                if (var5 > var4) {
                    gameModeBlockAccessor.setDestroyProgress(1.0F);
                }
            } else {
                BlockPos destroyBlockPos = gameModeBlockAccessor.getDestroyBlockPos();
                if (destroyBlockPos != null) {
                    float destroyProgress = client.level.getBlockState(destroyBlockPos)
                        .getDestroyProgress(client.player, client.level, destroyBlockPos);
                    if (destroyProgress > 0.0F) {
                        float var8 = var4 * 10.0F;
                        gameModeBlockAccessor.setDestroyProgress(Math.min(1.0F, var5 + destroyProgress * (var8 - 1.0F)));
                    }
                }
            }
        }
    }
}
