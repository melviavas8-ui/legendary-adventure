package klodovka.klaifmvp.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatComponent.class)
public interface ChatRefreshInvoker {

    @Invoker("daamky$refreshUnhookChat")
    void daamky$refreshUnhookChat(boolean var1);
}
