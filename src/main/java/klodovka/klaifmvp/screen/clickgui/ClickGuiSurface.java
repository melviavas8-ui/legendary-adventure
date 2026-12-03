package klodovka.klaifmvp.screen.clickgui;

import net.minecraft.client.input.KeyEvent;

public interface ClickGuiSurface {

    boolean visible();

    void opening();

    default void key(KeyEvent keyEvent) {
        this.key(keyEvent.key(), keyEvent.modifiers());
    }

    void syncTextInput();

    void release();

    void character(int var1);

    void render();

    boolean capturingBind();

    void mouse(int var1, int var2);

    void key(int var1, int var2);

    void scroll(double var1);

    boolean searchFocused();
}
