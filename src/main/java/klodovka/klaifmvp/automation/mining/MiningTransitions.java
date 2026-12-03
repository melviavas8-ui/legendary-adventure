package klodovka.klaifmvp.automation.mining;

public final class MiningTransitions {

    private static State restartState(boolean var0, boolean var1) {
        if (var1) {
            return State.WARPING;
        } else {
            return var0 ? State.RETURNING : State.MINING;
        }
    }

    public static State next(State state, Signal signal, boolean var2, boolean var3, boolean var4) {
        if (signal == Signal.STOP) {
            return State.IDLE;
        } else if (signal == Signal.FAIL) {
            return State.ERROR;
        } else if (signal == Signal.UNSAFE && state != State.IDLE && state != State.ERROR) {
            return State.PAUSED;
        } else {
            return switch(state) {
                case ERROR ->
                    signal == Signal.START ? startState(var2, var4) : state;
                case WARPING ->
                    signal == Signal.TELEPORT_DONE ? (var2 ? State.ROUTING : State.MINING) : state;
                case DEPOSITING ->
                    signal == Signal.ARRIVED ? State.MINING : state;
                case RETURNING ->
                    signal == Signal.INVENTORY_FULL ? (var3 ? State.TO_DEPOSIT : State.MINING) : state;
                case TO_DEPOSIT ->
                    signal == Signal.ARRIVED ? State.OPENING_DEPOSIT : state;
                case OPENING_DEPOSIT ->
                    signal == Signal.CONTAINER_OPEN ? State.DEPOSITING : state;
                case MINING ->
                    signal == Signal.DEPOSIT_DONE ? restartState(var2, var4) : state;
                case IDLE ->
                    signal == Signal.ARRIVED ? State.MINING : state;
                case PAUSED, ROUTING ->
                    state;
            };
        }
    }

    private static State startState(boolean var0, boolean var1) {
        if (var1) {
            return State.WARPING;
        } else {
            return var0 ? State.ROUTING : State.MINING;
        }
    }

    public static State resume(State state, boolean var1, boolean var2) {
        return state != null && state != State.PAUSED && state != State.ERROR && state != State.IDLE ? state : startState(var1, var2);
    }

    private MiningTransitions() {
    }

    public static enum Signal {

        START,
        TELEPORT_DONE,
        ARRIVED,
        INVENTORY_FULL,
        CONTAINER_OPEN,
        DEPOSIT_DONE,
        UNSAFE,
        FAIL,
        STOP
    }

    public static enum State {

        IDLE,
        WARPING,
        ROUTING,
        MINING,
        TO_DEPOSIT,
        OPENING_DEPOSIT,
        DEPOSITING,
        RETURNING,
        PAUSED,
        ERROR
    }
}
