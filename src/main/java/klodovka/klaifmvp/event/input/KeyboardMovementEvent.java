package klodovka.klaifmvp.event.input;

import lombok.Generated;
import klodovka.klaifmvp.event.Event;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

public final class KeyboardMovementEvent extends Event {

    private Vec2 moveVector;

    private Input keyPresses;

    private final KeyboardInput keyboardInput;

    public void setJump(boolean var1) {
        Input input = this.keyPresses;
        this.keyPresses = new Input(input.forward(), input.backward(), input.left(), input.right(), var1, input.shift(), input.sprint());
    }

    public KeyboardMovementEvent(KeyboardInput keyboardInput, Input keyPresses, Vec2 moveVector) {
        this.keyboardInput = keyboardInput;
        this.keyPresses = keyPresses;
        this.moveVector = moveVector;
    }

    public void setMoveVector(Vec2 vector) {
        this.moveVector = vector == null ? Vec2.ZERO : vector;
    }

    public void setShift(boolean var1) {
        Input input = this.keyPresses;
        this.keyPresses = new Input(input.forward(), input.backward(), input.left(), input.right(), input.jump(), var1, input.sprint());
    }

    @Generated
    public KeyboardInput getKeyboardInput() {
        return this.keyboardInput;
    }

    public void setSprint(boolean var1) {
        Input input = this.keyPresses;
        this.keyPresses = new Input(input.forward(), input.backward(), input.left(), input.right(), input.jump(), input.shift(), var1);
    }

    @Generated
    public Input getKeyPresses() {
        return this.keyPresses;
    }

    public void setKeyPresses(Input input) {
        this.keyPresses = input == null ? Input.EMPTY : input;
    }

    public void clearMovement(boolean var1, boolean var2) {
        Input input = this.keyPresses;
        this.keyPresses = new Input(false, false, false, false, var1 && input.jump(), var2 && input.shift(), false);
        this.moveVector = Vec2.ZERO;
    }

    @Generated
    public Vec2 getMoveVector() {
        return this.moveVector;
    }
}
