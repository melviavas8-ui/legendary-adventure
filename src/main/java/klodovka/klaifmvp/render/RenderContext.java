package klodovka.klaifmvp.render;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;

public final class RenderContext {

    public static long overlayStartTime = -1L;

    private static final State2D STATE_2D = new State2D();

    private static final State3D STATE_3D = new State3D();

    public static State3D state3D() {
        return STATE_3D;
    }

    public static void exit2D() {
        STATE_2D.clear();
    }

    private RenderContext() {
    }

    public static GuiGraphicsExtractor currentGuiGraphicsExtractor() {
        return STATE_2D.getGuiGraphicsExtractor();
    }

    public static boolean isIn2D() {
        return STATE_2D.isActive();
    }

    public static void enter2D(Gui gui, GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        State2D state2D = STATE_2D;
        state2D.active = true;
        state2D.gui = gui;
        state2D.guiGraphicsExtractor = guiGraphicsExtractor;
        state2D.deltaTracker = deltaTracker;
    }

    public static Gui currentGui() {
        return STATE_2D.getGui();
    }

    public static void exit3D() {
        STATE_3D.clear();
    }

    public static void enter3D(GameRenderer gameRenderer, DeltaTracker deltaTracker) {
        State3D state3D = STATE_3D;
        state3D.active = true;
        state3D.gameRenderer = gameRenderer;
        state3D.deltaTracker = deltaTracker;
    }

    public static State2D state2D() {
        return STATE_2D;
    }

    public static DeltaTracker currentDeltaTracker() {
        return STATE_2D.getDeltaTracker();
    }

    public static final class State2D {

        private DeltaTracker deltaTracker;

        private boolean active;

        private Gui gui;

        private GuiGraphicsExtractor guiGraphicsExtractor;

        public Gui getGui() {
            return this.gui;
        }

        public boolean isActive() {
            return this.active;
        }

        public GuiGraphicsExtractor getGuiGraphicsExtractor() {
            return this.guiGraphicsExtractor;
        }

        private void clear() {
            this.active = false;
            this.gui = null;
            this.guiGraphicsExtractor = null;
            this.deltaTracker = null;
        }

        public DeltaTracker getDeltaTracker() {
            return this.deltaTracker;
        }
    }

    public static final class State3D {

        private GameRenderer gameRenderer;

        private boolean active;

        private DeltaTracker deltaTracker;

        private void clear() {
            this.active = false;
            this.gameRenderer = null;
            this.deltaTracker = null;
        }

        public boolean isActive() {
            return this.active;
        }

        public GameRenderer getGameRenderer() {
            return this.gameRenderer;
        }

        public DeltaTracker getDeltaTracker() {
            return this.deltaTracker;
        }
    }
}
