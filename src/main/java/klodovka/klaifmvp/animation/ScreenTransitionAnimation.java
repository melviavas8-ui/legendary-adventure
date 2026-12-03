package klodovka.klaifmvp.animation;

import java.util.Map;
import java.util.WeakHashMap;
import klodovka.klaifmvp.module.impl.visual.BetterMinecraftModule;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;

public final class ScreenTransitionAnimation {

    private static final Map<Screen, State> STATES = new WeakHashMap<>();

    public static float beginFrame(Screen screen) {
        State state = STATES.get(screen);
        if (state == null) {
            return 0.0F;
        } else {
            state.offset = screen instanceof AbstractContainerScreen && 
                BetterMinecraftModule.animates("Открытие инвентаря") ? 18.0F * (1.0F - progress(screen)) : 0.0F;
            return state.offset;
        }
    }

    public static float offset(Screen screen) {
        State state = STATES.get(screen);
        return state != null && BetterMinecraftModule.animates("Открытие инвентаря") ? state.offset : 0.0F;
    }

    public static MouseButtonEvent input(Screen screen, MouseButtonEvent mouseEvent) {
        float var2 = offset(screen);
        return var2 == 0.0F ? mouseEvent : new MouseButtonEvent(mouseEvent.x(), mouseEvent.y() - var2, mouseEvent.buttonInfo());
    }

    private ScreenTransitionAnimation() {
    }

    public static float progress(Screen screen) {
        State state = STATES.get(screen);
        return state == null ? 1.0F : OpenAnimation.progress(state.openedAt, System.nanoTime());
    }

    public static void opened(Screen screen) {
        STATES.put(screen, new State(System.nanoTime()));
    }

    static final class State {

        private final long openedAt;

        private float offset;

        private State(long openedAt) {
            this.openedAt = openedAt;
        }
    }
}
