package klodovka.klaifmvp.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.client.OptionInstance.IntRange;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Options.class)
public abstract class OptionsMixin {

    @ModifyArgs(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;<init>(Ljava/lang/String;Lnet/minecraft/client/OptionInstance$TooltipSupplier;Lnet/minecraft/client/OptionInstance$CaptionBasedToString;Lnet/minecraft/client/OptionInstance$ValueSet;Lcom/mojang/serialization/Codec;Ljava/lang/Object;Lnet/minecraft/client/OptionInstance$ValueUpdateListener;)V"))
    private void daamky$allowOneFps(Args args) {
        if ("options.framerateLimit".equals(args.get(0))) {
            args.set(3, new IntRange(1, 260));
            args.set(4, Codec.intRange(1, 260));
        }
    }
}
