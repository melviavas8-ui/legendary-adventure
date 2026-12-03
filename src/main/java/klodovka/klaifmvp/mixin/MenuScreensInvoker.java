package klodovka.klaifmvp.mixin;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MenuScreens.class)
public interface MenuScreensInvoker {

    @Invoker("getConstructor")
    static <T extends AbstractContainerMenu> ScreenConstructor<T, ?> daamky$invseeConstructor(MenuType<T> menuType) {
        throw new AssertionError();
    }
}
