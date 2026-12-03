package klodovka.klaifmvp.combat;

import klodovka.klaifmvp.mixin.ClientPredictionAccessor;
import klodovka.klaifmvp.mixin.GameModeBlockAccessor;
import klodovka.klaifmvp.module.ModuleManager;
import klodovka.klaifmvp.module.impl.player.AutoToolModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class AttackPreparation {

    private static int preparationDepth;

    private AttackPreparation() {
    }

    public static boolean hasWallBetween(Minecraft client, LocalPlayer player, LivingEntity entity) {
        Vec3 eyePosition = player.getEyePosition(1.0F);
        Vec3 vector = entity.getEyePosition(1.0F).subtract(eyePosition);
        double var5 = vector.length();
        if (Double.isFinite(var5) && !(var5 < 0.001)) {
            Vec3 vector2 = vector.scale(1.0 / var5);
            for (double var8 = 0.0; var8 < var5; var8 += 0.5) {
                if (!client.level.getBlockState(BlockPos.containing(eyePosition.add(vector2.scale(var8)))).isAir()) {
                    return true;
                }
            }
            return false;
        } else {
            return false;
        }
    }

    private static void sendAction(Minecraft client, LocalPlayer player, BlockPos pos, Action action) {
        BlockStatePredictionHandler blockStatePredictionHandler = ((ClientPredictionAccessor) client.level).daamky$getBlockStatePredictionHandler();
        try (BlockStatePredictionHandler blockStatePredictionHandler2 = blockStatePredictionHandler.startPredicting()) {
            player.connection.send(new ServerboundPlayerActionPacket(action, pos, Direction.UP, blockStatePredictionHandler2.currentSequence()));
        }
    }

    public static boolean isPreparingAttack() {
        return preparationDepth > 0;
    }

    public static void prepareAttack(Minecraft client, LocalPlayer player, LivingEntity entity) {
        if (client != null && 
            client.level != null && 
            client.gameMode != null && 
            player != null && 
            entity != null && 
            player.connection != null && 
            player.level() == client.level && 
            entity.level() == client.level) {
            Vec3 eyePosition = player.getEyePosition(1.0F);
            Vec3 vector = entity.getEyePosition(1.0F).subtract(eyePosition);
            double var5 = vector.length();
            if (Double.isFinite(var5) && !(var5 < 0.001)) {
                Vec3 vector2 = vector.scale(1.0 / var5);
                boolean var8 = false;
                preparationDepth++;
                try {
                    for (double var9 = 0.0; var9 < var5; var9 += 0.5) {
                        BlockPos pos = BlockPos.containing(eyePosition.add(vector2.scale(var9)));
                        if (!client.level.getBlockState(pos).isAir()) {
                            if (!var8) {
                                AutoToolModule enabled = ModuleManager.INSTANCE.getEnabled(AutoToolModule.class);
                                if (enabled != null) {
                                    enabled.restoreForWallBypass();
                                }
                                ((GameModeBlockAccessor) client.gameMode).daamky$syncCarriedItem();
                                var8 = true;
                            }
                            sendAction(client, player, pos, Action.START_DEKLAIFMVP_BLOCK);
                            sendAction(client, player, pos, Action.STOP_DEKLAIFMVP_BLOCK);
                        }
                    }
                } finally {
                    preparationDepth--;
                }
            }
        }
    }
}
