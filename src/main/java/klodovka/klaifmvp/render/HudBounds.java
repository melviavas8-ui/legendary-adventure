package klodovka.klaifmvp.render;

import klodovka.klaifmvp.render.WorldProjection.ScreenBounds;

public final class HudBounds {

    private static ScreenBounds scoreboard;

    private HudBounds() {
    }

    public static ScreenBounds scoreboard() {
        return scoreboard;
    }

    public static void beginHudFrame() {
        scoreboard = null;
    }

    public static void setScoreboard(float minX, float minY, float maxX, float maxY) {
        scoreboard = new ScreenBounds(minX, minY, maxX, maxY);
    }
}
