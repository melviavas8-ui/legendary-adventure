package klodovka.klaifmvp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.authlib.GameProfile;
import klodovka.klaifmvp.chat.ChatSenderCache;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChatListener.class)
public abstract class ChatListenerMixin {

    @WrapOperation(method = "showMessageToPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;addPlayerMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"))
    private void daamky$rememberSender(
        ChatComponent chatComponent, 
        Component text, 
        MessageSignature messageSignature, 
        GuiMessageTag guiMessageTag, 
        Operation<Void> operation, 
        @Local(argsOnly = true) GameProfile gameProfile) {
        ChatSenderCache.remember(text, gameProfile);
        operation.call(new Object[] { chatComponent, text, messageSignature, guiMessageTag });
    }
}
