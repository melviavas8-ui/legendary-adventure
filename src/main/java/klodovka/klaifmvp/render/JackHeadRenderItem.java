package klodovka.klaifmvp.render;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class JackHeadRenderItem {

    public static ItemStack visibleStack(ItemStack stack) {
        if (stack != null && stack.is(Items.PLAYER_HEAD)) {
            ServerData currentServer = Minecraft.getInstance().getCurrentServer();
            if (currentServer != null && currentServer.ip != null && currentServer.ip.toLowerCase(Locale.ROOT).contains("reallyworld")) {
                String var2 = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
                return !var2.contains("голова джека") && 
                    !var2.contains("jack's head") && 
                    !var2.contains("jack head") ? stack : new ItemStack(Items.CARVED_PUMPKIN);
            } else {
                return stack;
            }
        } else {
            return stack;
        }
    }

    private JackHeadRenderItem() {
    }
}
