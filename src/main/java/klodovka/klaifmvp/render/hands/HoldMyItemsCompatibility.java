package klodovka.klaifmvp.render.hands;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import klodovka.klaifmvp.module.impl.visual.M9BayonetModule;
import klodovka.klaifmvp.module.impl.visual.SwingAnimationModule;
import klodovka.klaifmvp.screen.editor.HandsEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;

public final class HoldMyItemsCompatibility {

    private static long forceGroundStyleUntil;

    private static int auraAttackIndex;

    private static final String RESET_MAIN_HAND_SWING = "hMI5_0$resetMainHandSwing";

    private static final String ACCESSOR_CLASS = "com.holdmylua.source.access.LivingEntityAccessor";

    private static final Method RESET_METHOD = findResetMethod();

    private static final long ATTACK_STYLE_WINDOW_NANOS = 250000000L;

    private static volatile boolean modActive;

    private HoldMyItemsCompatibility() {
    }

    // $VF: Removed empty exception range
    private static Method findResetMethod() {
        try {
            Class type = Class.forName("com.holdmylua.source.access.LivingEntityAccessor", false, HoldMyItemsCompatibility.class.getClassLoader());
            return type.getMethod("hMI5_0$resetMainHandSwing", boolean.class);
        } catch (NoSuchMethodException | ClassNotFoundException failure) {
            return null;
        }
    }

    public static boolean isModActive() {
        return modActive;
    }

    public static void refreshModActive() {
        modActive = computeModActive();
    }

    public static void beginMainHandAttack(LocalPlayer player) {
        if (player != null && 
            SwingAnimationModule.isHoldMyItemsActive() && 
            RESET_METHOD != null && 
            RESET_METHOD.getDeclaringClass()
            .isInstance(player)) {
            try {
                RESET_METHOD.invoke(player, false);
                boolean var1 = auraAttackIndex++ % 3 != 2;
                forceGroundStyleUntil = var1 ? System.nanoTime() + 250000000L : 0L;
            } catch (InvocationTargetException | IllegalAccessException failure) {
            }
        }
    }

    public static boolean shouldUseGroundAttackStyle(AbstractClientPlayer player) {
        return player != null && player == Minecraft.getInstance().player && System.nanoTime() < forceGroundStyleUntil;
    }

    public static void resetTransientState() {
        auraAttackIndex = 0;
        forceGroundStyleUntil = 0L;
    }

    private static boolean computeModActive() {
        if (!SwingAnimationModule.isHoldMyItemsActive()) {
            return false;
        } else {
            LocalPlayer player = Minecraft.getInstance().player;
            return HandsEditorScreen.active() || 
                player == null || 
                !M9BayonetModule.active() || 
                !BayonetRenderer.isSword(player.getMainHandItem());
        }
    }
}
