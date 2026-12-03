package klodovka.klaifmvp.mixin;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "baritone.utils.PlayerMovementInput", remap = false)
public abstract class PlayerMovementInputMixin extends ClientInput {

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    protected void daamky$vanillaMovementVector(CallbackInfo callback) {
        float var2 = impulse(this.keyPresses.forward(), this.keyPresses.backward());
        float var3 = impulse(this.keyPresses.left(), this.keyPresses.right());
        this.moveVector = new Vec2(var3, var2).normalized();
    }

    private static float impulse(boolean var0, boolean var1) {
        return var0 == var1 ? 0.0F : (var0 ? 1.0F : -1.0F);
    }
}
