package klodovka.klaifmvp.automation;

import java.util.Objects;

public final class StateMachine<S extends Enum<S>> {

    private S state;

    private final S initialState;

    private long enteredTick;

    private long transitionCount;

    public boolean is(S var1) {
        return this.state == var1;
    }

    public long enteredTick() {
        return this.enteredTick;
    }

    public boolean transition(S state, long enteredTick) {
        Objects.requireNonNull(state, "next");
        if (this.state == state) {
            return false;
        } else {
            this.state = (S) state;
            this.enteredTick = enteredTick;
            this.transitionCount++;
            return true;
        }
    }

    public long ticksInState(long var1) {
        return Math.max(0L, var1 - this.enteredTick);
    }

    public void reset(long enteredTick) {
        this.state = this.initialState;
        this.enteredTick = enteredTick;
        this.transitionCount = 0L;
    }

    public S state() {
        return this.state;
    }

    public StateMachine(S state) {
        this.initialState = Objects.requireNonNull((S) state, "initialState");
        this.state = (S) state;
    }

    public long transitionCount() {
        return this.transitionCount;
    }
}
