package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.bot.BotManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Minecraft.class, priority = 2000)
public abstract class BotMinecraftMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void bots$tick(CallbackInfo callback) {
        BotManager.INSTANCE.tick();
        if (BotManager.INSTANCE.consumeAbortVanillaTick()) {
            callback.cancel();
        }
    }

    @Inject(method = "setLevel", at = @At("HEAD"), cancellable = true)
    private void bots$level(ClientLevel level, CallbackInfo callback) {
        if (BotManager.INSTANCE.isolatedContext()) {
            ((Minecraft) (Object) (Object) (Object) this).level = level;
            callback.cancel();
        }
    }

    @Inject(method = "setScreenAndShow", at = @At("HEAD"), cancellable = true)
    private void bots$screen(Screen screen, CallbackInfo callback) {
        if (BotManager.INSTANCE.background()) {
            callback.cancel();
        }
    }

    @Inject(method = "getCameraEntity", at = @At("HEAD"), cancellable = true)
    private void bots$localCamera(CallbackInfoReturnable<Entity> callback) {
        if (BotManager.INSTANCE.background()) {
            callback.setReturnValue(((Minecraft) (Object) (Object) (Object) this).player);
        }
    }

    @Inject(method = "setCameraEntity", at = @At("HEAD"), cancellable = true)
    private void bots$keepVisibleCamera(Entity entity, CallbackInfo callback) {
        if (BotManager.INSTANCE.background()) {
            callback.cancel();
        }
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void bots$disconnect(Screen screen, boolean var2, boolean var3, CallbackInfo callback) {
        if (!BotManager.INSTANCE.isolatedContext()) {
            BotManager.INSTANCE.clear();
        }
    }
}
