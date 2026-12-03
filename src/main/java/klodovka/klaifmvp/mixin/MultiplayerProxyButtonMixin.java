package klodovka.klaifmvp.mixin;

import java.lang.reflect.Field;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
public abstract class MultiplayerProxyButtonMixin {

    @Unique
    private static final int DAAMKY_PROXY_BUTTON_X = 5;

    @Unique
    private static volatile Field daamky$proxyButtonField;

    @Unique
    private static volatile boolean daamky$proxyButtonLookupDone;

    @Inject(method = "tick", at = @At("HEAD"))
    private void daamky$moveProxyButtonTopLeft(CallbackInfo callback) {
        if (!daamky$proxyButtonLookupDone || daamky$proxyButtonField != null) {
            try {
                Field daamky$proxyButtonField2 = daamky$proxyButtonField;
                if (daamky$proxyButtonField2 == null) {
                    Class type = Class.forName("ru.fiw.proxyserver.ProxyServer");
                    daamky$proxyButtonField2 = type.getDeclaredField("proxyMenuButton");
                    daamky$proxyButtonField2.setAccessible(true);
                    daamky$proxyButtonField = daamky$proxyButtonField2;
                    daamky$proxyButtonLookupDone = true;
                }
                if (daamky$proxyButtonField2.get(null) instanceof AbstractWidget abstractWidget && abstractWidget.getX() != 5) {
                    abstractWidget.setX(5);
                }
            } catch (Throwable failure) {
                daamky$proxyButtonLookupDone = true;
            }
        }
    }
}
