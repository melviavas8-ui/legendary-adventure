package klodovka.klaifmvp.mixin;

import klodovka.klaifmvp.chat.NameProtection;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Font.class)
public abstract class ProtectedFontMixin {

    @ModifyVariable(method = "width(Ljava/lang/String;)I", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private String daamky$protectString(String var1) {
        return NameProtection.protect(var1);
    }

    @ModifyVariable(method = { "width(Lnet/minecraft/network/chat/FormattedText;)I", "substrByWidth(Lnet/minecraft/network/chat/FormattedText;I)Lnet/minecraft/network/chat/FormattedText;", "wordWrapHeight(Lnet/minecraft/network/chat/FormattedText;I)I", "split(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;", "splitIgnoringLanguage(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;" }, at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private FormattedText daamky$protectFormattedText(FormattedText text) {
        return NameProtection.protect(text);
    }

    @ModifyVariable(method = "width(Lnet/minecraft/util/FormattedCharSequence;)I", at = @At("HEAD"), ordinal = 0, argsOnly = true)
    private FormattedCharSequence daamky$protectSequence(FormattedCharSequence text) {
        return NameProtection.protect(text);
    }
}
